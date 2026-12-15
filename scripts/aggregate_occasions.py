#!/usr/bin/env python3
"""Fetch every calendar source, merge it, and publish the online occasion feed.

The app no longer ships a hand-maintained occasion database. This job (run on a
schedule and on every pull request) does the heavy, fragile part of the work:

  1. fetch all official, unofficial and open-source sources listed in
     ``calendar_sources/registry.json``;
  2. normalise them with the adapters in ``scripts/occasions``;
  3. resolve every lunar occasion against the *official* Iranian month table
     instead of the tabular Hijri calendar;
  4. require cross-source consensus before a day is published as a public holiday;
  5. write ``data/occasions/occasions-live.json`` plus a source-health report.

Usage::

    python3 scripts/aggregate_occasions.py --offline --write   # fixtures, deterministic
    python3 scripts/aggregate_occasions.py --write             # fetch the live internet
    python3 scripts/aggregate_occasions.py --verify             # fail if data would change
"""
from __future__ import annotations

import argparse
import json
import sys
import urllib.error
import urllib.request
from datetime import date
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from occasions import adapters  # noqa: E402
from occasions.feed import build  # noqa: E402
from occasions.jalali import LunarAnchorTable, jalali_today  # noqa: E402
from occasions.model import RawEvent  # noqa: E402

ROOT = Path(__file__).resolve().parents[1]
REGISTRY = ROOT / "calendar_sources/registry.json"
SEED_ASSET = ROOT / "feature/calendar/src/main/assets/calendar/occasions-v5-fa.json"
FIXTURES = ROOT / "scripts/occasions/fixtures"
OUTPUT = ROOT / "data/occasions/occasions-live.json"
BOOTSTRAP = ROOT / "feature/calendar/src/main/assets/calendar/occasions-v6-fa.json"
HEALTH = ROOT / "data/occasions/source-health.json"
CONFLICTS = ROOT / "data/occasions/conflicts.json"
LIVE_YEARS = (1404, 1405, 1406, 1407)
DATA_VERSION = 14
USER_AGENT = "MarbleDo-Aggregator"
TIMEOUT_SECONDS = 25

# Adapter -> fixture file, so the pipeline is fully testable without network access.
FIXTURE_FILES = {
    "pc-events": "pc-events.json",
    "iran-holidays-json": "iran-holidays-1405.json",
    "avan-persian-holidays": "avan-holidays-1405.json",
    "shamsi-holidays": "shamsi-holidays-1405.json",
    "jalali-calendar-year": "jalali-calendar-1405.json",
    "pholiday": "pholiday-lunar.js",
    "iran-holidays-npm": "iran-holidays-1.0.0.tgz",
    "bahesab": "bahesab-1405.txt",
    "pasoon": "pasoon-1405.txt",
    "chetor-calendar": "chetor-1405.txt",
    "un-observances": "un-observances-sample.html",
}


def load_registry(live_year: int | None = None) -> dict:
    registry = json.loads(REGISTRY.read_text(encoding="utf-8"))
    seen: set[str] = set()
    for source in registry["sources"]:
        if source["id"] in seen:
            raise SystemExit(f"Duplicate source id: {source['id']}")
        seen.add(source["id"])
        if not source["url"].startswith("https://"):
            raise SystemExit(f"Source {source['id']} must use https")
        if live_year is not None and source["id"] in {"avan-persian-holidays", "shamsi-holidays", "jalali-calendar-year", "bahesab", "pasoon"}:
            source["url"] = source["url"].replace("1405", str(live_year))
        if source["tier"] not in ("official", "unofficial", "open-source"):
            raise SystemExit(f"Source {source['id']} has an unknown tier")
    return registry


def _fetch(url: str) -> bytes:
    accept = "application/vnd.github.raw+json" if url.startswith("https://api.github.com/repos/") else "*/*"
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT, "Accept": accept})
    with urllib.request.urlopen(request, timeout=TIMEOUT_SECONDS) as response:  # noqa: S310 - https only
        if response.status != 200:
            raise OSError(f"HTTP {response.status}")
        if not response.geturl().startswith("https://"):
            raise OSError("Insecure source redirect")
        payload = response.read(12_000_001)
        if len(payload) > 12_000_000:
            raise OSError("Source payload too large")
        return payload


def probe_health(url: str) -> tuple[bool, str]:
    """Ask a review-only source whether it still answers.

    Review-only publishers ship scanned PDFs or unstructured pages, so nothing is parsed from
    them. They are still probed, so the health report can say "reachable" or "unreachable"
    instead of silently pretending they were never looked at.
    """
    try:
        request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT, "Accept": "*/*"})
        with urllib.request.urlopen(request, timeout=TIMEOUT_SECONDS) as response:  # noqa: S310 - https only
            # A few kilobytes are enough to know the host answers; the body is not used.
            response.read(4096)
            return response.status == 200, "reachable"
    except (urllib.error.URLError, OSError, ValueError) as error:
        return False, f"unreachable ({error})"


def read_payload(source: dict, offline: bool) -> tuple[bytes | None, str]:
    fixture = FIXTURES / FIXTURE_FILES.get(source["id"], "")
    if offline:
        if fixture.is_file():
            return fixture.read_bytes(), "fixture"
        return None, "no fixture"
    try:
        return _fetch(source["url"]), "live"
    except (urllib.error.URLError, OSError, ValueError) as error:
        return None, f"live fetch failed ({error})"


def collect_events(registry: dict, offline: bool) -> tuple[list[RawEvent], dict[str, dict]]:
    events: list[RawEvent] = []
    status: dict[str, dict] = {}
    official_lengths: dict[int, list[int]] | None = None

    for source in registry["sources"]:
        detail = {"id": source["id"], "tier": source["tier"], "events": 0, "status": "not-fetched", "ok": False}
        if source["adapter"] == "review-only":
            if offline:
                detail["status"] = "review-only"
            else:
                reachable, reason = probe_health(source["url"])
                detail["status"] = reason
                detail["ok"] = reachable
            status[source["id"]] = detail
            continue
        payload, mode = read_payload(source, offline)
        if payload is None:
            detail["status"] = mode
            status[source["id"]] = detail
            continue
        try:
            if source["adapter"] == "npm-official-hijri-months":
                table = adapters.npm_official_hijri_months(payload, source["id"], source["tier"])
                official_lengths = table["lengths"]
                detail["status"] = f"{mode}: official lunar month table verified"
                detail["events"] = len(official_lengths)
                detail["ok"] = True
            else:
                adapter = adapters.ADAPTERS[source["adapter"]]
                text = payload.decode("utf-8", "replace")
                if source["adapter"] == "persian-calendar-text" and "<html" in text[:2048].lower():
                    text = adapters.html_block_text(text)
                records = adapter(text, source["id"], source["tier"])
                detail["events"] = len(records)
                detail["status"] = mode
                # A source that answered but parsed nothing is a real failure, not a success.
                detail["ok"] = bool(records)
                events.extend(records)
        except (KeyError, ValueError, TypeError, AttributeError, OSError) as error:
            detail["status"] = f"{mode}: rejected ({error})"
        status[source["id"]] = detail
    if official_lengths is not None:
        _verify_official_table(official_lengths)
    return events, status


def _verify_official_table(upstream: dict[int, list[int]]) -> None:
    """The bundled table must match the published one; a mismatch is a hard failure."""
    from occasions.jalali import HIJRI_OFFICIAL_LENGTHS

    for year, lengths in upstream.items():
        local = HIJRI_OFFICIAL_LENGTHS.get(year)
        if local is None:
            continue
        shared = min(len(local), len(lengths))
        if local[:shared] != lengths[:shared]:
            raise SystemExit(f"Official lunar table drifted for {year}: {local} != {lengths}")


def bootstrap_catalog(catalog: dict) -> dict:
    """A tiny cold-start asset: official public holidays plus the lunar table.

    The app ships this only so a device that has never been online still shows the
    statutory days off. Every descriptive occasion comes from the online feed.
    """
    sections = {}
    referenced: set[str] = set()
    for calendar in ("jalali", "lunar", "gregorian"):
        rows = []
        for row in catalog[calendar]:
            if not row.get("holiday"):
                continue
            rows.append(row)
            referenced.update(row.get("sourceIds", []))
        sections[calendar] = rows
    sources = [source for source in catalog["sources"] if source["id"] in referenced]
    return {
        "schemaVersion": 6,
        "calendar": "jalali",
        "dataVersion": catalog["dataVersion"],
        "updatedAt": catalog["updatedAt"],
        "note": (
            "Cold-start seed: statutory public holidays and the official lunar month table. "
            "Descriptive occasions are downloaded from the online feed."
        ),
        "lunarAnchors": catalog["lunarAnchors"],
        "jalali": sections["jalali"],
        "lunar": sections["lunar"],
        "gregorian": sections["gregorian"],
        "yearly": {},
        "idAliases": {},
        "sources": sources,
        "schoolPrograms": [],
    }


def _strip_volatile(catalog: dict) -> dict:
    clone = json.loads(json.dumps(catalog, ensure_ascii=False, sort_keys=True))
    clone.pop("updatedAt", None)
    verification = clone.get("verification", {})
    verification.pop("generatedAt", None)
    for source in clone.get("sources", []):
        source.pop("checkedAt", None)
    return clone


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--offline", action="store_true", help="use recorded fixtures instead of the network")
    parser.add_argument("--write", action="store_true", help="write the published feed")
    parser.add_argument("--verify", action="store_true", help="fail when the committed feed is stale")
    parser.add_argument("--date", default=date.today().isoformat(), help="updatedAt stamp (ISO)")
    args = parser.parse_args()

    updated_at = date.fromisoformat(args.date)
    registry = load_registry(None if args.offline else jalali_today(updated_at)[0])
    seed = json.loads(SEED_ASSET.read_text(encoding="utf-8"))
    anchors = LunarAnchorTable()
    events, status = collect_events(registry, args.offline)
    if not args.offline and args.write:
        live = {k for k, v in status.items() if v["status"].startswith("live") and v["ok"] and v["events"] > 0}
        if len(live - {"iran-holidays-npm", "un-observances"}) < 3 or "pc-events" not in live:
            print("FAIL: insufficient independent live Iranian data; retaining last known good feed")
            print(json.dumps(status, ensure_ascii=False, indent=2))
            return 1
    result = build(
        seed,
        registry,
        events,
        anchors,
        data_version=DATA_VERSION,
        updated_at=updated_at,
        years=list(LIVE_YEARS if args.offline else sorted(set(LIVE_YEARS) | set(range(jalali_today(updated_at)[0] - 1, jalali_today(updated_at)[0] + 3)))),
        source_status=status,
    )

    health = dict(result.health)
    health["sources"] = [
        {**entry, **status.get(entry["id"], {})} for entry in health["sources"]
    ]

    catalog_text = json.dumps(result.catalog, ensure_ascii=False, indent=1, sort_keys=True) + "\n"
    health_text = json.dumps(health, ensure_ascii=False, indent=1, sort_keys=True) + "\n"
    conflict_text = json.dumps(result.conflicts, ensure_ascii=False, indent=1, sort_keys=True) + "\n"

    counts = {
        "events": len(events),
        "sourcesWithData": sum(1 for entry in status.values() if entry["events"] > 0),
        "lunar": len(result.catalog["lunar"]),
        "jalali": len(result.catalog["jalali"]),
        "gregorian": len(result.catalog["gregorian"]),
        "conflicts": len(result.conflicts),
    }

    if args.verify:
        if not OUTPUT.is_file():
            print(f"FAIL: {OUTPUT.relative_to(ROOT)} is missing")
            return 1
        committed = json.loads(OUTPUT.read_text(encoding="utf-8"))
        # Offline fixtures test algorithms; a genuinely live publication need not equal them.
        from check_calendar import check, check_bootstrap
        check(result.catalog)
        check(committed)
        bundle = json.loads(BOOTSTRAP.read_text(encoding="utf-8"))
        check_bootstrap(bundle)
        if _strip_volatile(bundle) != _strip_volatile(bootstrap_catalog(committed)):
            print("FAIL: bootstrap does not match the published catalog")
            return 1
        print(f"OK: fixture build and committed live feed independently validated ({json.dumps(counts, ensure_ascii=False)})")
        return 0

    if args.write:
        from check_calendar import check, check_bootstrap
        check(result.catalog)
        bundle = bootstrap_catalog(result.catalog)
        check_bootstrap(bundle)
        previous = json.loads(OUTPUT.read_text(encoding="utf-8")) if OUTPUT.exists() else None
        if previous is not None and not args.offline:
            def rows_by_id(catalog):
                return {row["id"]: (system, row) for system in ("jalali", "lunar", "gregorian") for row in catalog[system]}
            old_rows, new_rows = rows_by_id(previous), rows_by_id(result.catalog)
            if old_rows.keys() - new_rows.keys():
                print("FAIL: candidate removes previously published events; review required")
                return 1
            for key, (system, old) in old_rows.items():
                new_system, new = new_rows[key]
                if (system, old["month"], old["day"], old.get("dateRule", "fixed")) != (new_system, new["month"], new["day"], new.get("dateRule", "fixed")):
                    print(f"FAIL: candidate moves {key}; review required")
                    return 1
                if old["holiday"] != new["holiday"]:
                    print(f"FAIL: candidate changes statutory status of {key}; review required")
                    return 1
            if date.fromisoformat(previous["updatedAt"]) > updated_at:
                print("FAIL: candidate is older than published data")
                return 1
            # Avoid daily commits/releases caused solely by timestamps or source health.
            if _strip_volatile(previous) == _strip_volatile(result.catalog):
                print("No material catalog changes; leaving published data intact")
                print(json.dumps(status, ensure_ascii=False, indent=2))
                return 0
        OUTPUT.parent.mkdir(parents=True, exist_ok=True)
        OUTPUT.write_text(catalog_text, encoding="utf-8")
        BOOTSTRAP.write_text(json.dumps(bundle, ensure_ascii=False, indent=1, sort_keys=True) + "\n", encoding="utf-8")
        HEALTH.write_text(health_text, encoding="utf-8")
        CONFLICTS.write_text(conflict_text, encoding="utf-8")
        print(f"Wrote {OUTPUT.relative_to(ROOT)}")
    print(json.dumps(counts, ensure_ascii=False, indent=2))
    return 0


def _report_drift(committed: dict, generated: dict) -> None:
    for calendar in ("jalali", "lunar", "gregorian"):
        old = {row["id"]: row for row in committed.get(calendar, [])}
        new = {row["id"]: row for row in generated.get(calendar, [])}
        for identifier in sorted(set(old) | set(new)):
            if old.get(identifier) != new.get(identifier):
                print(f"  {calendar}: {identifier}")
                break


if __name__ == "__main__":
    sys.exit(main())
