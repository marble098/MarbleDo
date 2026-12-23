# MarbleDo

**Small steps. Meaningful moments.**

MarbleDo is an offline-first Android task and calendar app. The interface defaults to Persian/RTL and can be switched to English/LTR. Tasks, reminders, calendar dates, countdown themes, and preferences remain on-device unless the user explicitly exports a backup; only the occasion catalog uses the optional network access.

[فارسی](#ماربلدو--marbledo)

## What is implemented

- **Tasks:** Compose UI, smart Persian/English quick-add parsing, guided multi-step voice task creation (category, title, Persian date, time, and priority), search, filters, pinning, sorting, user-created categories, priorities, checklists, tags, archive/completion, recurring tasks, undo, and task reminders. Quick-add and the task editor share one date and time picker (any date, any time, or all-day; Persian, Gregorian, or Islamic calendar) with one-tap presets, including **فردا همین زمان** (tomorrow at the same clock time) and **ده روز بعد** (ten days from now). Typing does the same work without a tap: relative phrases (`ده روز بعد`, `دو هفتهٔ دیگر`, `سه ماه بعد`, `نیم ساعت بعد`, `فردا همین زمان`, `in 10 days`, `next month`), written dates and clock times are lifted out of the text, the rest becomes the title, and a hint under the field names the date that was read. The editor also adds a checklist, a validated link, a file attachment, focus minutes, and a colour. Overdue tasks stay on Today until they are done, and archived tasks can be restored.
- **Calendar:** Persian/Gregorian/Islamic date display, month/agenda/occasions/year views behind one segmented switch, a browsable occasion list that groups the year into months with jump chips, opens on “from today”, shows ten rows per month before offering the rest, and keeps every filter, the search and the ICS export in one toolbar, plus Saturday-first preference, a source-labelled catalog of 991 recurring national, official, Iranian, Islamic, personal and world occasions across all months (not an exhaustive official calendar), and a user-adjustable lunar offset. Lunar dates are resolved from the **official Iranian month table**, not from the arithmetic `islamic-civil` calendar, so 3 Jumada al-Thani 1448 is 22 Aban 1405 (a Friday) and 23 Aban is not a day off. Occasions are fetched online from official, unofficial and open-source sources, fail over across four delivery paths, are cross-checked against independent community lists, and the app ships only a small cold-start seed instead of an occasion database. Daily occasion alerts are separate from an optional quiet, ongoing notification (on by default) showing all three dates, today's occasions, and the next dated task, with a smart status-bar icon whose day number is fitted by the ink of the digits themselves and drawn at the exact pixel size the status bar renders, so the number fills the icon without being stretched out of shape. Six looks are available — a plain number, a frame, a rounded tile and a disc with the number punched out of them, the classic calendar page, or the plain vector icon — and in every one the day's mood (holiday, religious occasion, occasion, or tasks due) is a single small mark: a flag, a crescent, a sparkle or three dots. The notification box has four looks (card, line, poster and banner) that share one anatomy, because the earlier four described the same six facts and read as clutter: a date header, one word for the day's character, one progress reading, the next step as the only filled surface, and one occasion line whose overflow count rides at the end. The collapsed row states a single fact, the action row keeps two verbs instead of three, every text view declares its own light/night colour instead of inheriting SystemUI's, and all sixteen layouts are generated from one geometry table (`scripts/generate_notification_layouts.py`). Every one is built only from the widget classes `RemoteViews` documents, and the banner's mood rule is a pre-tinted drawable rather than a reflective colour call, because a single action SystemUI cannot run takes the whole row — and its status-bar icon — off the screen. If a custom view cannot be built at all, the date icon is still posted from plain title/text, and a notification that SystemUI dropped is re-sent within half an hour.
- **Today (dashboard):** greeting, the three dates, today's counters and one progress bar in a single header; one collapsed **today's-plan** card (three picks, the time budget, the next free gap, work that has waited too long), then the task list under a single control row (search, scope, category and sort open on demand), the live countdown, one occasions card that switches between today and the occasions ahead, and the seven-day workload card.
- **Finance:** an offline debt and cheque ledger with currency-separated outstanding totals, due-today/next-week and overdue monitoring, search and status filters, optional counterparty/bank/account details, shared calendar date picking, and add/edit/settle/delete actions. Account numbers are masked in the list; finance records join local and exported backups.
- **Habits:** a habit cabinet with a build drawer and a quit drawer, per-habit themes, emoji icons, tick or counted tracking, daily reminders, a heatmap, streaks, milestones and coaching insights, plus a Glance widget for ticking habits from the home screen. The cabinet shows today's ring and score in one headline card, keeps the look switcher and the widget shortcut there, and lists habits as flat rows inside their drawer.
- **Occasion planning:** star the occasions that matter and they stay pinned in the year list, appear as “my occasions” on the dashboard with a day counter, and can send a preparation reminder 1–7 days ahead. Every occasion also opens a one-tap plan sheet: a task on the occasion day, a preparation task a few days earlier, or a live countdown.
- **Catalog transparency:** settings reports how many occasions are bundled and which months and categories they cover, so a gap is visible instead of silent.
- **Countdowns and widget:** create countdowns with one-tap hour/**فردا همین زمان**/**ده روز بعد**/week/month/year presets or the same date and time picker (future dates only), type a name and let the smart parser fill the date ("سفر ده روز بعد"), choose a theme from the 12-theme gallery, use a focused full-screen view, and pin a redesigned daily-planner Glance widget that reads in three bands — the triple-calendar date, one countdown card (the day number large, hours and minutes beneath it), and two quiet lines for today's occasions and the next task, instead of the four stacked cards it used to draw. A countdown face now shows **one** line — the remaining time — because the title, the four unit words and the theme caption that used to surround the digits made twelve different shapes read as the same busy poster; the title belongs to the card above it (and to the screen reader). Quick-add is also available from a Quick Settings tile.
- **Preferences:** app language, RTL/LTR, Persian/Latin/Arabic-Indic numerals, the Vazirmatn variable font with all nine weights (100–900) each reserved for a dedicated role — Thin for countdown digits, ExtraLight for calendar year numerals, Light for date numerals, Normal for prose, Medium for chips and metadata, SemiBold for row titles, Bold for card titles and counters, ExtraBold for section headers, Black for screen heroes — plus light/dark/AMOLED/dynamic and the four named palettes (Ocean, Forest, Sunset, Rose) — one theme switch repaints the screens **and** the ongoing notification's accent **and** both home-screen widgets, because all three read the same colour table (`MarblePalettes`) instead of a private copy — font scaling, reduced motion, calendar-category visibility, a one-tap, account-free school calendar for students, occasion auto-update, and notification controls: a status-bar icon toggle with a diagnostic line, a previewed picker of the six status-bar icon looks, a status-bar calendar choice, an early-reminder lead time from 0 to 60 minutes, and quiet hours during which reminders wait until the quiet period ends.
- **Storage:** Room database with explicit v1→v2→v3 migrations, pinned/category task fields, and exported schema configuration; Proto DataStore preferences; WorkManager snapshots; local SAF export/import with optional AES-GCM passphrase encryption.
- **Privacy:** no Firebase, analytics, or advertising. Internet access is used only to refresh the occasion catalog; Android system speech recognition may use an external recognition provider according to the device's configuration.
- **Interface:** every screen is built like iPhone Settings, from one kit of grouped rows, sheets, alerts and controls. How it works and the rules for new screens: [docs/IOS_GROUPED_UI.md](docs/IOS_GROUPED_UI.md).
- **Launcher icon:** a glass marble with a tick inside an open orbit, on the app's own deep-indigo surface, generated from one geometry table in `scripts/generate_launcher_icons.py`. The mark is 27.4 dp in radius, which is small enough to survive a circle, a squircle, a rounded square, a square and the **oval** (72 × 60) that is tighter than the adaptive-icon safe square, and the build measures the clearance from every mask instead of trusting a bounding box. The themed icon is the same geometry as a silhouette — a solid marble with the tick punched out of it (`fillType="evenOdd"`) and the orbit around it. Rationale and the criticism of the previous calendar-page mark: [docs/ICONS.md](docs/ICONS.md).
- **Engineering:** Kotlin/Compose, modular feature/core structure, Koin DI, Navigation 3, R8 for release, StrictMode in debug, unit tests, a baseline-profile/Macrobenchmark test module, dependency-update automation, and signed GitHub Release automation.
- **Font license:** the bundled Vazirmatn variable TTF is from [rastikerdar/vazirmatn](https://github.com/rastikerdar/vazirmatn) and is distributed under SIL OFL 1.1; the license is included in `core/designsystem/licenses/`. The counter digits of the countdowns, the widget and the notification are cut from [aminabedi68/Estedad](https://github.com/aminabedi68/Estedad), also under SIL OFL 1.1, by `scripts/generate_counter_font.py`.

## Five new smart-planning capabilities

1. **Culture packs:** independently select Iranian/Islamic, international, Western, North American, European and Australian/New Zealand occasions. The published schema-6 feed has **1,131 recurring entries**, including yearly Easter/Advent/Thanksgiving rules, regional variants and corrected floating world days. Old feeds and stable favorites are preserved; foreign occasions are not Iranian public closures.
2. **Occasion radar:** explainable, offline recommendations for the next 7/30/90 days, favorites first, with preparation lead suggestions and recognition of already-planned occasions.
3. **Preparation timelines:** review and edit four independent stages, optionally move preparation around Iranian non-working days, skip past/duplicate stages, save the selected plan atomically and undo it together.
4. **Free-time finder:** inspect estimated focus-block overlaps, choose a duration and work window, and open a fitting slot as an editable draft. Saved deadlines are treated as the end of a focus block; nothing is automatically rescheduled.
5. **Weekly review:** seven complete days of due-date completion snapshots, comparison with the prior period, honest focus estimates, next-week load, an actionable next step and title-free summary sharing.

The **notification and widget redesign is real, not only a preview**: compact and expanded framework-decorated layouts built from one table, one idea per row (date, mood word, progress reading, next step, occasion line), the next step as the only filled surface, two actions instead of three, explicit light/night text colours, overdue-first task selection, a completion action, localized richer task reminders, redacted lock-screen alternatives, and both home-screen widgets rebuilt as a scoreboard and a three-band planner. The status-bar icon shapes and rendering were left unchanged. The critique, the new anatomy and the guards that keep the clutter from returning: [Notification and widget redesign](docs/NOTIFICATION_WIDGET_REDESIGN.md).

Open **Home → Find free time / Weekly review / Occasion radar**, **an occasion → Preparation timeline**, or **Settings → Occasions → Culture packs**. Details, assumptions, the notification critique and device-check limitations: [Smart planning guide](docs/SMART_PLANNING.md).

## Five everyday planning tools

All five are pure functions over the tasks the user already has (`core/domain/.../util/DailyPlanning.kt`), unit tested, and they never reschedule or create anything on their own:

1. **Today's three picks** — an explainable ranking (overdue → due today → urgent → pinned → waiting → quick win) with the reason printed next to each pick; one tap opens the existing focus view.
2. **Time budget** — the effort planned for today (a task without an estimate counts as 15 minutes, never zero) against the minutes actually left in the day, with an explicit verdict: it fits, it just fits, or it is more than the day has.
3. **Gap filler** — the free stretch from now to the next timed task (or the end of the day) and the most urgent task that really fits it; gaps under ten minutes are not offered.
4. **Waiting work** — how many open tasks have waited more than a week (and more than a month) and which one is the oldest, counted from the day it was written rather than from its due date.
5. **Week balance** — the heaviest and the calmest day of the coming week, with the one sentence that fixes it ("move one item from Saturday to Monday"), on the Week stop next to the workload it describes.

Open **Home → Today's plan** (one line until you open it) and **Home → Week → Week load**.

## Motion

`MarbleMotion` (`core/designsystem`) is the app's only motion vocabulary: it reads `MaterialTheme.motionScheme` so custom animations use the same expressive springs as every stock component — effects for colour and alpha, spatial for size, position and progress — and collapses to `snap()` when reduced motion is on. Header counters, group chevrons, the multi-select bar, list reordering, the progress ring, habit rings, calendar day cells and the month label all use it, and screen transitions ride the same scheme.

## New planning tools

- Bilingual occasion search with intersecting category, calendar, holiday, favorite and cultural filters.
- Export the filtered resolved dates to a local `.ics` file using Android's document picker.
- Editable preparation checklists and selectable lead times, saved only after reviewing the task editor.
- Next-working-day suggestions that respect all catalog public holidays and optional Thursday closure.
- A seven-day due-date workload view with completed/open counts, overdue and unscheduled backlogs.

References, the official lunar table, the aggregation pipeline, update delivery and limitations: [Occasion sources](docs/OCCASION_SOURCES.md). Per-occasion research notes from earlier releases: [Occasion data history](docs/OCCASION_DATA_HISTORY.md).

## Build and test

### Requirements

- JDK 17.
- Android SDK Platform **37.2** and Build Tools **37.0.0** (the current catalog selection); accept SDK licenses.
- Linux/macOS: `curl`, `unzip`, and `sha256sum` for the checked Gradle bootstrap script. Windows: `curl.exe` and PowerShell.

The repository's `gradlew` bootstraps the Gradle distribution named in `gradle/wrapper/gradle-wrapper.properties` from the official Gradle service, verifies its published SHA-256 checksum, then runs it. That required Wrapper URL is synchronized from the `gradle` version-catalog pin by `scripts/update_versions.py`. No binary Wrapper JAR is checked in.

```bash
./gradlew :app:assembleDebug
./gradlew \
  :core:domain:test \
  :core:data:testDebugUnitTest \
  :core:designsystem:testDebugUnitTest \
  :feature:tasks:testDebugUnitTest \
  :feature:calendar:testDebugUnitTest \
  :feature:countdown:testDebugUnitTest \
  :app:testDebugUnitTest \
  :app:lintDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`. Room schema exports are configured under `core/data/schemas/`.

### Occasion data

```bash
# Rebuild the published feed from the recorded fixtures (deterministic; no network).
python3 scripts/aggregate_occasions.py --offline --write

# Fail when the committed feed no longer matches what the sources produce (used by CI).
python3 scripts/aggregate_occasions.py --offline --verify

# Fetch the real sources and publish a new feed.
python3 scripts/aggregate_occasions.py --write

# Validate schema, the official lunar table and the date regressions.
python3 scripts/check_calendar.py
python3 -m unittest discover -s scripts/tests -v
```

`calendar_sources/registry.json` lists every source with its tier and adapter. See
[`docs/OCCASION_SOURCES.md`](docs/OCCASION_SOURCES.md) for the consensus rules, the official lunar
month table and the cross-check reported in Settings.

### Version catalog

All dependency, plugin, and Android SDK package pins live in `gradle/libs.versions.toml`. The Gradle Wrapper's required distribution URL is a synchronized mirror of its catalog pin. Official metadata sources are recorded in [`docs/DEPENDENCY_SOURCES.md`](docs/DEPENDENCY_SOURCES.md).

```bash
# Default includes newer alpha/beta/RC/preview/canary/milestone/EAP releases (not nightlies/snapshots).
python3 scripts/update_versions.py

# Explicitly restrict the refresh to stable releases.
python3 scripts/update_versions.py --stable-only

# Check without modifying the catalog.
python3 scripts/update_versions.py --check
```

The updater aborts without writing if it cannot verify every mapped version against official Gradle/Maven metadata. Renovate is configured not to ignore unstable releases.

### Local release signing

Create a release keystore outside the repository and set these environment variables before running `:app:assembleRelease` or `:app:bundleRelease`:

```bash
export MARBLE_SIGNING_STORE_FILE="/secure/path/marbledo-release.jks"
export MARBLE_SIGNING_STORE_PASSWORD="…"
export MARBLE_SIGNING_KEY_ALIAS="marbledo"
export MARBLE_SIGNING_KEY_PASSWORD="…"
./gradlew :app:assembleRelease :app:bundleRelease
```

Never commit the keystore or passwords. The `.gitignore` excludes common keystore and APK/AAB files.

### CI and GitHub releases

- `.github/workflows/build.yml` builds, lints, and tests on pushes and pull requests.
- `.github/workflows/weekly-dependency-update.yml` runs weekly or manually, refreshes catalog versions from official metadata, validates the result, and opens/updates a pull request on `automation/dependency-refresh`. `stable_only` is off by default. Creating that pull request automatically requires **Settings → Actions → General → Workflow permissions → Allow GitHub Actions to create and approve pull requests**; without it the run still publishes the verified branch and warns with a `compare` link. See `docs/DEPENDENCY_SOURCES.md`.
- `.github/workflows/release.yml` releases each push to `main` (including merges), or can be retried manually on `main`. `scripts/release_plan.py` decides **by itself** how far the version advances, using the merged first-parent commits, the diff volume, and the published release history: patch is the default even for features, a minor needs accumulated feature evidence plus a cool-down (5 patch releases or 14 days), and a major needs a declared breaking change plus a longer cool-down. Versions therefore advance slowly, even though every merge produces one release. Maintainers can still override deliberately with `Release-Minor: yes` / `Release-Major: yes` on their own line in a first-parent commit message. Every agent is bound by [`AGENTS.md`](AGENTS.md) to write the changelog **only** for that version, with emoji, in that version's own GitHub Release; `scripts/check_release_notes.py` fails the workflow on a copied older changelog or an out-of-range entry. The release ships signed APKs for all four Android ABIs plus a universal APK, an AAB, and SHA-256 checksums, is published with `--latest`, and is verified afterwards to be the latest release with every asset attached. The AAB and the split APKs are built in two separate Gradle invocations because AGP 9 cannot combine them ([issuetracker 402800800](https://issuetracker.google.com/402800800)). Runs are serialized; superseded pending changes are included in the next release. The full policy is in [`docs/RELEASE_POLICY.md`](docs/RELEASE_POLICY.md).

For release automation, configure these repository Actions secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`. The Base64 secret must contain the complete keystore bytes. A release intentionally fails when signing secrets are missing.

## Backups and optional Drive setup

Backups can be exported through Android's Storage Access Framework to a user-selected local destination. The export dialog offers either an unencrypted archive or an encrypted archive. Encrypted files use PBKDF2-HMAC-SHA256 to derive an AES-256-GCM key; keep the passphrase safe because it cannot be recovered. Imports can be merged with the current task list; newer task revisions win on ID conflicts. Automatic snapshots are kept in the app's private storage (up to seven recent snapshots) and are deleted if the app is uninstalled or its data is cleared.

**Google Drive is not wired into this build.** The app has no Google Sign-In, Drive scope, cloud token, or Firebase dependency, so creating a Cloud project alone will not enable Drive sync. A future Drive connector would require a Google Cloud project, the Drive API, an Android OAuth client registered for `com.marble098.marbledo` and the release signing certificate's SHA-1 fingerprint, an approved narrow scope such as `drive.file`, and an in-app consent/token flow. Until that connector exists, use local SAF export/import; the core app works without Google Play Services.

## Reminders and troubleshooting

1. **Android 13 and later:** allow notifications in Android's permission prompt and in system app settings. If the permission was denied, open Android Settings → Apps → MarbleDo → Notifications.
2. **Exact alarm access:** for more precise reminders, use MarbleDo's “Enable precise reminders” action or Android Settings → Apps → Special app access → Alarms & reminders. If access is unavailable, MarbleDo falls back to an inexact system alarm; delivery may be delayed.
3. **Battery restrictions:** set MarbleDo to unrestricted/allow background activity if your device aggressively stops apps. Vendor names vary; Xiaomi often uses Autostart, Samsung uses Background usage limits, and Huawei/Oppo use App launch or Battery management.
4. **Notification channels:** check that the “Task reminders” channel is enabled. The optional status-bar calendar uses its own silent channel at default importance, with no sound or vibration; Android lets users override either channel.
5. **Do Not Disturb:** DND, Focus modes, and manufacturer sound policies may silence reminders even when the app is functioning.
6. **After changing time, time zone, or rebooting:** the boot/time-change receiver recalculates task alarms. Open the app once if the manufacturer has prevented background startup.
7. **Speech input:** the microphone action uses an installed Android speech-recognition service. Availability, language support, and any network use are controlled by that provider; typed quick-add remains fully local.

## Known scope limits

- The app ships only a **cold-start seed** (33 statutory holidays plus the official lunar month table, 24 KB). The descriptive catalog is downloaded: CI merges 22 registered sources (7 official, 7 unofficial, 8 open-source) into `data/occasions/occasions-live.json`, and the app reads it through four failover delivery paths while also reading three independent community day lists directly for cross-checking. Those community lists are frequently one day off for lunar occasions and are never used to move a date.
- Lunar dates resolve against the official Iranian month table (`lunarAnchors`, 1423–1448 AH). The arithmetic calendar is only a fallback for months the official table does not cover yet, and those months are labelled as estimates. The ±2-day adjustment remains available for users who follow a different local announcement.
- Closures are published conservatively: an official-basis record, an official-tier source, or two independent sources that agree on the same calendar day. One community calendar never creates a holiday, and every disagreement is listed in `data/occasions/conflicts.json`.
- Calendar-category preferences control which catalog categories are shown and which may appear in alerts. The catalog is curated, not a real-time official government feed; Drive sync is not included.
- Exact delivery depends on Android permissions and vendor battery policy. Without exact-alarm access, Android may defer reminders.
- Snoozed reminders and reminders held by quiet hours are kept as alarms. If the device reboots before they fire, they are not restored.
- The repository was assembled in an environment without Java, Gradle, `adb`, or Android SDK. **A local Android build/test was not run here**, so compile/runtime verification must be completed by the included CI workflow or on a machine with the requirements above.

---

# ماربل‌دو | MarbleDo

**قدم‌های کوچک، لحظه‌های ارزشمند.**

ماربل‌دو یک برنامهٔ آفلاین‌محور برای مدیریت کارها و شمارش معکوس است. رابط کاربری به‌صورت پیش‌فرض فارسی و راست‌چین است و می‌توان آن را به انگلیسی و چپ‌چین تغییر داد. کارها، یادآورها، تقویم و ترجیحات روی دستگاه می‌مانند، مگر این‌که کاربر خودش پشتیبان صادر کند.

## امکانات پیاده‌سازی‌شده

- **کارها:** افزودن هوشمند فارسی/انگلیسی، راهنمای صوتی مرحله‌به‌مرحله برای دسته، عنوان، تاریخ شمسی، ساعت و اولویت، جست‌وجو، فیلتر، سنجاق، مرتب‌سازی، ساخت دسته‌بندی، اولویت، چک‌لیست، برچسب، بایگانی، تکرار و یادآوری. افزودن سریع و ویرایشگر کار از یک انتخاب‌گر مشترک برای تاریخ و ساعت استفاده می‌کنند (هر تاریخ، هر ساعت یا تمام‌روز؛ تقویم شمسی، میلادی یا قمری) همراه با میانبرهای یک‌ضرب‌ه، از جمله **فردا همین زمان** و **ده روز بعد**. نوشتن هم همین کار را بدون ضربه انجام می‌دهد: عبارت‌های نسبی (`ده روز بعد`، `دو هفتهٔ دیگر`، `سه ماه بعد`، `نیم ساعت بعد`، `فردا همین زمان`، `in 10 days`، `next month`)، تاریخ نوشته‌شده و ساعت از متن جدا می‌شوند، باقی متن عنوان می‌شود و زیر فیلد همان تاریخی که خوانده شد نوشته می‌شود. ویرایشگر کار، چک‌لیست، پیوند معتبر، فایل پیوست، دقایق تمرکز و رنگ را هم دارد. کارهای عقب‌افتاده تا انجام‌شدن در «امروز» می‌مانند و کار بایگانی‌شده قابل بازیابی است.
- **تقویم:** نمایش تاریخ شمسی/میلادی/قمری، نمای ماه/برنامه/مناسبت‌ها/سال پشت یک کلید بخش‌بندی‌شده، فهرست مناسبت‌ها که سال را ماه‌به‌ماه گروه‌بندی می‌کند و با چیپ‌های ماه می‌شود میانشان پرید، به‌صورت پیش‌فرض از امروز به بعد باز می‌شود، هر ماه ده ردیف نشان می‌دهد و بقیه را با یک ضربه می‌آورد، و همهٔ فیلترها، جست‌وجو و خروجی ICS در یک نوار ابزار جمع شده‌اند، اصلاح قمری قابل‌تنظیم و اعلان روزانه؛ فهرست همراه برنامه ۹۹۱ مناسبت تکرارشونده در هر سه تقویم دارد؛ هر ماه پوشش داده شده اما این به معنای جامعیت یا تأیید رسمی همهٔ رکوردها نیست. وضعیت استناد هر مورد مشخص است. دریافت فهرست مناسبت‌ها از چهار مسیر جایگزین GitHub/CDN انجام می‌شود؛ نسخهٔ همراه برنامه و نسخهٔ ذخیره‌شده حتی بدون اینترنت در دسترس می‌ماند. اعلان دائمی و بی‌صدا با تاریخ هر سه تقویم، خلاصهٔ مناسبت‌ها و کار بعدی نیز از تنظیمات فعال می‌شود؛ آیکون نوار وضعیت این اعلان هوشمند است و شمارهٔ روز را تا آخرین فضایی که نوار وضعیت می‌دهد بزرگ می‌کشد، درست در همان اندازه‌ای که اندروید می‌کشد تا رقم‌ها تیز بمانند؛ نشانهٔ کوچک و رنگش هم با حال و هوای روز (تعطیل، مناسبت مذهبی، مناسبت یا کارهای امروز) عوض می‌شود. اعلان دائمی به‌صورت پیش‌فرض روشن است.
- **خانه (امروز):** سلام و هر سه تاریخ، شمارنده‌های امروز و یک نوار پیشرفت در یک سرصفحه؛ یک کارت **برنامهٔ امروز** (جمع‌شده در یک خط) با سه پیشنهاد، بودجهٔ زمان، فاصلهٔ آزاد بعدی و کارهای منتظر؛ سپس فهرست کارها زیر یک ردیف کنترل (جست‌وجو، دامنه، دسته و مرتب‌سازی در صورت نیاز باز می‌شوند)، شمارش معکوس زنده، یک کارت مناسبت‌ها که بین امروز و پیش‌رو جابه‌جا می‌شود و در پایان کارت بار کاری هفته.
- **امور مالی:** دفتر آفلاین بدهی و چک با جمع‌های جدا بر پایهٔ ارز، پایش سررسید امروز/هفته و موارد عقب‌افتاده، جست‌وجو و فیلتر وضعیت، شخص/بانک/شماره حساب اختیاری، انتخاب‌گر تاریخ مشترک و امکان افزودن، ویرایش، تسویه و پاک‌کردن. شمارهٔ حساب در فهرست پوشانده می‌شود؛ اطلاعات مالی در پشتیبان محلی و فایل پشتیبان صادرشده قرار دارد.
- **عادت‌ها:** کشوی عادت‌ها با یک کشو برای ساختن و یک کشو برای ترک‌کردن، تم جدا برای هر عادت، نماد، ثبت تیکی یا شمارشی، یادآوری روزانه، نقشهٔ حرارتی، دوره‌های پیاپی، نقطه‌های راه و جمله‌های راهنما، به‌همراه ویجت گالنس برای تیک‌زدن از صفحهٔ خانه. سرصفحهٔ یکپارچه حلقه و امتیاز امروز را نشان می‌دهد، انتخاب ظاهر و میان‌بر ویجت همان‌جا هستند و عادت‌ها به‌صورت ردیف‌های ساده داخل کشو فهرست می‌شوند.
- **برنامه‌ریزی مناسبت‌ها:** مناسبت‌های مهم را ستاره‌دار کن؛ در فهرست سال بالا می‌مانند، در خانه به‌عنوان «مناسبت‌های من» با شمارش روز نمایش داده می‌شوند و می‌توانند ۱ تا ۷ روز قبل یادآوری آماده‌سازی بفرستند. هر مناسبت با یک ضربه به کارِ روز مناسبت، کار آماده‌سازی چند روز قبل یا شمارش معکوس زنده تبدیل می‌شود.
- **شفافیت فهرست مناسبت‌ها:** تنظیمات نشان می‌دهد چند مناسبت همراه برنامه است و کدام ماه‌ها و دسته‌ها پوشش دارند تا کمبودی پنهان نماند.
- **شمارش معکوس و ویجت:** ساخت سریع با زمان‌های آماده (**فردا همین زمان**، **ده روز بعد**، هفته، ماه، سال) یا تاریخ دقیق، خواندن خودکار تاریخ از نامِ تایپ‌شده («سفر ده روز بعد»)، گالری ۱۲ تم و نمای تمرکز. هر چهرهٔ شمارش معکوس فقط **یک** خط دارد — همان زمان باقی‌مانده — چون عنوان، چهار واژهٔ واحد و زیرنویس تم که دور رقم‌ها بودند هر ۱۲ ظاهر را شبیه هم می‌کردند؛ عنوان حالا مالِ کارت بالای آن است (و برای صفحه‌خوان). ویجت روزانهٔ بازطراحی‌شده تاریخ‌های سه‌گانه، مناسبت‌ها، کار بعدی و شمارش معکوس را نمایش می‌دهد.
- **تنظیمات:** فارسی/انگلیسی و RTL/LTR، رقم فارسی/لاتین/عربی، فونت متغیر وزیرمتن با هر ۹ وزن (۱۰۰ تا ۹۰۰) برای بخش مشخصی از برنامه (Thin برای ارقام شمارش معکوس، ExtraLight برای ارقام سال تقویم، Light برای ارقام تاریخ، Normal برای متن، Medium برای چیپ‌ها، SemiBold برای عنوان ردیف‌ها، Bold برای عنوان کارت‌ها، ExtraBold برای عنوان بخش‌ها و Black برای عنوان صفحه‌ها)، تم روشن/تیره/AMOLED/پویا و چهار پالت نام‌دار (اقیانوس، جنگل، غروب، رز) — یک تغییر تم هم صفحه‌ها، هم رنگ تأکید اعلان دائمی و هم هر دو ویجت صفحهٔ خانه را رنگ می‌کند، چون هر سه از یک جدول رنگ مشترک (`MarblePalettes`) می‌خوانند — اندازهٔ نوشته، کاهش حرکت، فعال‌سازی یک‌ضرب تقویم مدرسه برای دانش‌آموزان بدون ساخت حساب، به‌روزرسانی خودکار مناسبت‌ها و تنظیمات اعلان. کنترل‌های اعلان شامل نمایش آیکون نوار وضعیت همراه با وضعیت تشخیصی، انتخاب تقویم نوار وضعیت، زمان یادآوری پیش از موعد از ۰ تا ۶۰ دقیقه و ساعات سکوت است که در آن یادآوری‌ها تا پایان سکوت به تعویق می‌افتند.
- **ذخیره‌سازی:** Room با Migration نسخهٔ ۱ به ۲ و ۳، نگهداری سنجاق و دستهٔ کار، Proto DataStore، پشتیبان خودکار با WorkManager و وارد/خارج‌کردن پشتیبان محلی از SAF با رمزگذاری اختیاری AES-GCM.
- **حریم خصوصی:** بدون Firebase، تحلیل‌گر یا تبلیغ؛ اینترنت فقط برای به‌روزرسانی اختیاری فهرست مناسبت‌هاست. سرویس تشخیص گفتار اندروید ممکن است بر اساس تنظیمات دستگاه از ارائه‌دهندهٔ بیرونی استفاده کند.
- **ظاهر برنامه:** همهٔ صفحه‌ها مثل «تنظیمات» آیفون ساخته شده‌اند؛ از یک مجموعهٔ مشترک از ردیف‌های گروه‌بندی‌شده، برگه‌ها، هشدارها و کنترل‌ها. شیوهٔ کار و قاعده‌های صفحه‌های تازه: [docs/IOS_GROUPED_UI.md](docs/IOS_GROUPED_UI.md).
- **آیکون برنامه:** یک تیلهٔ شیشه‌ای با تیک داخل یک مدار باز، روی همان سطح سرمه‌ای خود اپ، که همه‌اش از یک جدول هندسی در `scripts/generate_launcher_icons.py` ساخته می‌شود. شعاع نشانه ۲۷٫۴ است تا زیر ماسک دایره، اسکوئرکل، مربع گردگوشه، مربع و **بیضی** (۷۲×۶۰) که از مربعِ امنِ آیکون تطبیقی تنگ‌تر است کامل بماند؛ ساخت فاصلهٔ نشانه تا لبهٔ هر ماسک را اندازه می‌گیرد، نه فقط کادر محدودکننده. آیکون تم‌دار همان هندسه به‌صورت سایه است: تیلهٔ توپر با تیکِ بریده‌شده در آن (`fillType="evenOdd"`) و مدار دورش. نقد آیکون قبلی و دلیل بازطراحی: [docs/ICONS.md](docs/ICONS.md).
- **معماری و کیفیت:** Kotlin/Compose، ماژول‌های feature/core، Koin، Navigation 3، R8 نسخهٔ انتشار، StrictMode در debug، تست واحد، ماژول Baseline Profile/Macrobenchmark و گردش‌کارهای CI، به‌روزرسانی وابستگی و انتشار امضاشده.

## پنج قابلیت تازهٔ برنامه‌ریزی هوشمند

۱. **بسته‌های فرهنگی:** انتخاب مستقل فرهنگ ایرانی/اسلامی، بین‌المللی، سنت‌های غربی، آمریکای شمالی، اروپا و استرالیا/نیوزیلند. فهرست جدید **۹۹۱ مناسبت** دارد، با ۱۳۱ مناسبت غربی/منطقه‌ای تازه، محاسبهٔ سالانهٔ عید پاک، ادونت و شکرگزاری، تفاوت‌های منطقه‌ای و اصلاح روزهای جهانیِ متغیر. شناسه‌ها، علاقه‌مندی‌ها و فایل‌های نسخه‌های قدیمی حفظ شده‌اند؛ مناسبت خارجی، تعطیلی عمومی ایران نمی‌شود.
۲. **رادار مناسبت‌ها:** پیشنهاد آفلاین برای ۷، ۳۰ یا ۹۰ روز آینده، با اولویت علاقه‌مندی، دلیل روشن، پیشنهاد زمان آماده‌سازی و تشخیص برنامه‌های موجود.
۳. **آماده‌سازی چندمرحله‌ای:** چهار مرحلهٔ مستقل با عنوان و تاریخ قابل‌ویرایش، پیشنهاد روز کاری ایران، کنارگذاشتن مرحلهٔ گذشته یا تکراری، ذخیرهٔ یک‌جای انتخاب‌ها و واگرد کل برنامه.
۴. **یافتن زمان آزاد:** تشخیص تداخل بازه‌های تخمینی تمرکز، انتخاب مدت و بازهٔ روز و ساخت پیش‌نویس در زمان آزاد؛ موعد، پایان بازهٔ تمرکز است و هیچ کار موجودی خودکار جابه‌جا نمی‌شود.
۵. **مرور هفتگی:** وضعیت فعلی کارهای موعددارِ هفت روز کامل گذشته، مقایسه با بازهٔ پیشین، تخمین صادقانهٔ تمرکز، بار هفتهٔ آینده، پیشنهاد عملی و اشتراک خلاصه بدون عنوان کارها.

**بازطراحی اعلان فقط پیش‌نمایش نیست:** چیدمان واقعیِ جمع‌شده و بازشده با قاب استاندارد اندروید، کار بعدی با ساعت، پیشرفت امروز، بخش مستقل مناسبت‌ها، اولویت رسیدگی به عقب‌افتاده‌ها، دکمهٔ انجام، یادآور کار با جزئیات و نسخهٔ خصوصی صفحهٔ قفل. شکل‌ها و رسم آیکون نوار وضعیت تغییر نکرده‌اند.

مسیرها: **خانه ← یافتن زمان آزاد / مرور هفتگی / رادار مناسبت‌ها**، **هر مناسبت ← برنامهٔ آماده‌سازی چندمرحله‌ای** و **تنظیمات ← مناسبت‌ها ← بسته‌های فرهنگی**. فرض‌ها، نقد طراحی و محدودیت آزمون دستگاه: [راهنمای برنامه‌ریزی هوشمند](docs/SMART_PLANNING.md).

## پنج ابزار روزمرهٔ تازه

هر پنج ابزار تابع خالص‌اند (`core/domain/.../util/DailyPlanning.kt`)، تست واحد دارند و هیچ کاری را خودکار جابه‌جا یا ایجاد نمی‌کنند:

۱. **سه پیشنهاد امروز:** رتبه‌بندی قابل توضیح (عقب‌افتاده ← امروز ← فوری ← سنجاق ← انتظار ← کار کوتاه) و همان دلیل کنار هر پیشنهاد نوشته می‌شود؛ یک ضربه نمای تمرکز را باز می‌کند.
۲. **بودجهٔ زمان:** زمان برنامه‌ریزی‌شدهٔ امروز (کار بدون برآورد ۱۵ دقیقه حساب می‌شود، نه صفر) در برابر دقیقه‌های باقی‌ماندهٔ روز، با حکم صریح: جا می‌شود / به‌زور جا می‌شود / بیشتر از روز است.
۳. **پُرکنندهٔ فاصله:** فاصلهٔ آزاد از الان تا کار زمان‌دار بعدی (یا پایان روز) و فوری‌ترین کاری که واقعاً در آن جا می‌شود؛ فاصلهٔ کمتر از ۱۰ دقیقه پیشنهاد نمی‌شود.
۴. **کارهای منتظر:** چند کار بیش از یک هفته (و چند تا بیش از یک ماه) منتظر مانده‌اند و قدیمی‌ترین‌شان کدام است؛ ملاک، روز نوشته‌شدن کار است نه سررسید.
۵. **تعادل هفته:** سنگین‌ترین و آرام‌ترین روز هفت روز آینده و یک جملهٔ مشخص («یک کار را از شنبه به دوشنبه منتقل کن») روی توقف «هفته».

مسیر: **خانه ← برنامهٔ امروز** و **خانه ← هفته ← بار هفته**.

## حرکت متریال در همه‌جای اپ

`MarbleMotion` (`core:designsystem`) تنها واژگان حرکت اپ است و مستقیم از `MaterialTheme.motionScheme` می‌خواند؛ یعنی همان فنرهای اکسپرسیو که اجزای آمادهٔ متریال دارند: effects برای رنگ و شفافیت، spatial برای اندازه و جای و پیشرفت. با «کاهش حرکت» همه به `snap()` تبدیل می‌شوند. شمارنده‌های سرصفحه، فلش گروه‌ها، نوار انتخاب، جابه‌جایی ردیف‌ها، حلقهٔ پیشرفت، حلقهٔ عادت، سلول‌های روز تقویم و برچسب ماه از همین طرح حرکت می‌گیرند و گذار صفحه‌ها هم روی همان است.

## ابزارهای تازهٔ برنامه‌ریزی

- جست‌وجوی دوزبانهٔ مناسبت‌ها با ترکیب فیلتر دسته، نوع تقویم، تعطیل، علاقه‌مندی و فرهنگ ایرانی.
- خروجی فایل ICS از تاریخ‌های محاسبه‌شده و فیلترشده، با انتخاب محل ذخیره توسط کاربر.
- چک‌لیست آماده‌سازیِ قابل‌ویرایش و فاصلهٔ زمانی دلخواه از گزینه‌ها؛ ذخیره فقط پس از تأیید در ویرایشگر.
- پیشنهاد روز کاری بعدی، با لحاظ همهٔ تعطیلات ثبت‌شده و انتخاب تعطیلی پنجشنبه.
- نمای بار کاری هفت‌روزه بر اساس موعد، با شمار کارهای باز/انجام‌شده و دسترسی به کارهای عقب‌افتاده و بدون تاریخ.

شرح منابع، مسیر واقعی به‌روزرسانی و محدودیت‌ها: [مستند منابع مناسبت‌ها](docs/OCCASION_SOURCES.md).

## ساخت و آزمون

### پیش‌نیازها

- JDK 17.
- Android SDK Platform **37.2** و Build Tools **37.0.0** (مقادیر فعلی کاتالوگ) و پذیرش مجوز SDK.
- لینوکس/مک: `curl`، `unzip` و `sha256sum`. ویندوز: `curl.exe` و PowerShell.

اسکریپت `gradlew` نسخهٔ درج‌شده در `gradle/wrapper/gradle-wrapper.properties` را از سرویس رسمی Gradle دریافت، SHA-256 رسمی را بررسی و سپس اجرا می‌کند. این URL آینهٔ نسخهٔ `gradle` در کاتالوگ است و updater آن را همگام می‌کند؛ فایل باینری Wrapper JAR در مخزن قرار نگرفته است.

```bash
./gradlew :app:assembleDebug
./gradlew :core:domain:test :core:data:testDebugUnitTest \
  :core:designsystem:testDebugUnitTest :feature:tasks:testDebugUnitTest \
  :feature:calendar:testDebugUnitTest :feature:countdown:testDebugUnitTest \
  :app:testDebugUnitTest :app:lintDebug
```

APK آزمایشی در `app/build/outputs/apk/debug/` ساخته می‌شود. مسیر خروجی schema روم `core/data/schemas/` است.

### کاتالوگ نسخه‌ها

نسخهٔ پلاگین‌ها، وابستگی‌ها و بسته‌های Android SDK در `gradle/libs.versions.toml` نگهداری می‌شود؛ URL لازم Gradle Wrapper آینهٔ همگام‌شدهٔ نسخهٔ کاتالوگ است. منابع رسمی در [`docs/DEPENDENCY_SOURCES.md`](docs/DEPENDENCY_SOURCES.md) آمده‌اند.

```bash
# حالت پیش‌فرض: نسخهٔ منتشرشدهٔ آلفا/بتا/RC/پیش‌نمایش/Canary/Milestone/EAP هم مجاز است؛ snapshot/nightly کنار گذاشته می‌شود.
python3 scripts/update_versions.py

# فقط نسخه‌های پایدار.
python3 scripts/update_versions.py --stable-only

# فقط بررسی؛ بدون تغییر فایل.
python3 scripts/update_versions.py --check
```

اگر metadata رسمی قابل دریافت یا تجزیه نباشد، اسکریپت هیچ به‌روزرسانی ناقصی نمی‌نویسد. Renovate نیز برای نادیده‌نگرفتن نسخه‌های ناپایدار تنظیم شده است.

### امضای نسخهٔ محلی

یک keystore بسازید و مسیر/مقادیر آن را پیش از اجرای release تنظیم کنید:

```bash
export MARBLE_SIGNING_STORE_FILE="/secure/path/marbledo-release.jks"
export MARBLE_SIGNING_STORE_PASSWORD="…"
export MARBLE_SIGNING_KEY_ALIAS="marbledo"
export MARBLE_SIGNING_KEY_PASSWORD="…"
./gradlew :app:assembleRelease :app:bundleRelease
```

keystore یا رمزها را commit نکنید؛ `.gitignore` فایل‌های keystore و APK/AAB را نادیده می‌گیرد.

### CI و انتشار گیت‌هاب

- `build.yml` روی push و pull request، همهٔ ماژول‌ها را build، lint و test می‌کند.
- `weekly-dependency-update.yml` هفتگی یا دستی نسخه‌ها را از metadata رسمی به‌روز می‌کند، Build/Test را می‌گذراند و pull request را روی شاخهٔ `automation/dependency-refresh` می‌سازد یا به‌روز می‌کند. ورودی `stable_only` پیش‌فرض خاموش است. برای ساخت خودکار pull request باید در **Settings → Actions → General → Workflow permissions** گزینهٔ «Allow GitHub Actions to create and approve pull requests» روشن باشد؛ بدون آن، اجرا شاخهٔ تأییدشده را منتشر می‌کند و با لینک `compare` هشدار می‌دهد. جزئیات در `docs/DEPENDENCY_SOURCES.md`.
- `release.yml` با هر push به `main` (از جمله merge) اجرا می‌شود و امکان اجرای دستی روی `main` دارد. `scripts/release_plan.py` **خودش** تصمیم میگیرد نسخه چقدر پیش برود: بر اساس commitهای ادغامشده، حجم تغییرات و تاریخچهٔ نسخههای منتشرشده. پیشفرض همیشه patch است (حتی برای قابلیت تازه)؛ minor فقط با شواهد کافی و فاصلهٔ پنج نسخهٔ patch یا ۱۴ روز، و major فقط با اعلام صریح تغییر ناسازگار و فاصلهای طولانیتر. پس با اینکه هر merge یک نسخه میسازد، شمارهها بهآرامی جلو میروند. در موارد استثنایی میتوان با خط `Release-Minor: yes` یا `Release-Major: yes` در پیام commit تصمیم را تغییر داد. طبق [`AGENTS.md`](AGENTS.md) **تمام ایجنتها موظفاند** changelog را فقط همان نسخه، با ایموجی، در همان GitHub Release بنویسند؛ `scripts/check_release_notes.py` جلوی کپی شدن changelog نسخههای قبل یا ورود تغییرات نسخههای دیگر را میگیرد. هر نسخه APK امضاشده برای چهار معماری بهعلاوهٔ universal، فایل AAB و checksum دارد، با `--latest` منتشر و بعد از انتشار بررسی میشود که latest و کامل باشد. بهدلیل محدودیت AGP 9، ساخت AAB و APKهای تفکیکشده در دو اجرای جداگانهٔ Gradle انجام میشود ([issuetracker 402800800](https://issuetracker.google.com/402800800)). جزئیات کامل در [`docs/RELEASE_POLICY.md`](docs/RELEASE_POLICY.md).

برای انتشار خودکار این Secrets را در GitHub Actions ثبت کنید: `ANDROID_KEYSTORE_BASE64`، `ANDROID_KEYSTORE_PASSWORD`، `ANDROID_KEY_ALIAS` و `ANDROID_KEY_PASSWORD`. secret اول باید کل فایل keystore را به Base64 داشته باشد. بدون این secrets انتشار عمداً fail می‌شود.

## پشتیبان و راه‌اندازی اختیاری Drive

پشتیبان را می‌توان از طریق Storage Access Framework به مقصد محلی انتخاب‌شده صادر کرد. پنجرهٔ خروجی دو حالتِ بدون رمز و رمزگذاری‌شده دارد. نسخهٔ رمزگذاری‌شده از PBKDF2-HMAC-SHA256 برای ساخت کلید AES-256-GCM استفاده می‌کند؛ گذرواژه را نگه دارید، چون بازیابی نمی‌شود. فایل‌های واردشده با کارهای فعلی ادغام می‌شوند و در تداخل شناسه، نسخهٔ جدیدتر اولویت دارد. حداکثر هفت پشتیبان خودکار در حافظهٔ خصوصی برنامه نگهداری می‌شود و با حذف برنامه یا پاک‌کردن داده‌هایش از بین می‌رود.

**اتصال Google Drive در این نسخه پیاده‌سازی/فعال نشده است.** برنامه ورود Google، scope درایو، token ابری یا Firebase ندارد؛ ساخت پروژهٔ Cloud به‌تنهایی همگام‌سازی را فعال نمی‌کند. اتصال آینده به پروژهٔ Google Cloud، فعال‌کردن Drive API، OAuth Client اندروید برای `com.marble098.marbledo` و SHA-1 گواهی انتشار، scope محدود مانند `drive.file` و جریان رضایت/توکن در خود برنامه نیاز دارد. تا آن زمان از پشتیبان محلی SAF استفاده کنید؛ هستهٔ برنامه بدون Google Play Services کار می‌کند.

## عیب‌یابی اعلان‌ها

۱. **Android 13 به بعد:** مجوز اعلان را هنگام درخواست برنامه و در تنظیمات سیستم روشن کنید: تنظیمات ← برنامه‌ها ← MarbleDo ← اعلان‌ها.
۲. **آلارم دقیق:** برای یادآوری دقیق‌تر، از دکمهٔ «فعال‌سازی یادآوری دقیق» یا دسترسی ویژهٔ «Alarms & reminders» استفاده کنید. در نبود مجوز، آلارم جایگزین غیردقیق است و ممکن است دیر برسد.
۳. **محدودیت باتری:** اجرای پس‌زمینه/شروع خودکار را برای ماربل‌دو مجاز کنید. نام منوها بسته به سازنده فرق دارد؛ شیائومی معمولاً Autostart، سامسونگ Background usage limits و هواوی/اوپو App launch یا Battery management دارد.
۴. **کانال اعلان:** کانال «یادآوری کارها» را روشن و اهمیت آن را بررسی کنید؛ اندروید اجازه می‌دهد کاربر کانال‌ها را جداگانه تغییر دهد.
۵. **مزاحم نشوید:** DND، Focus Mode و تنظیمات صوتی سازنده ممکن است اعلان را بی‌صدا کنند.
۶. **پس از تغییر ساعت، منطقهٔ زمانی یا راه‌اندازی مجدد:** گیرندهٔ بوت/تغییر ساعت آلارم کارها را دوباره زمان‌بندی می‌کند. اگر سازنده اجرای پس‌زمینه را بسته، برنامه را یک بار باز کنید.
۷. **ورودی صوتی:** دکمهٔ میکروفون به سرویس تشخیص گفتار نصب‌شده متکی است. دسترس‌پذیری، زبان و احتمال استفاده از شبکه را همان ارائه‌دهنده تعیین می‌کند؛ افزودن سریع متنی محلی است.

## محدودیت‌های شناخته‌شده

- فهرست همراه برنامه مرجع آفلاین با ۹۹۱ مناسبت تکرارشونده است؛ رکوردهای مستند، روایی، راهنما و قدیمیِ نیازمند بازبینی جدا شده‌اند. فهرست، جامع یا خوراک زندهٔ رسمی دولتی نیست. ترجیحات دستهٔ تقویم مشخص می‌کنند کدام مناسبت‌های موجود نمایش داده شوند و اجازهٔ اعلان روزانه داشته باشند. تاریخ‌های مذهبی/قمری با ICU اندروید محاسبه می‌شوند و ممکن است با اعلام مرجع محلی یک روز اختلاف داشته باشند؛ به همین دلیل اصلاح ±۲ روز وجود دارد.
- به‌روزرسانی آنلاین مناسبت‌ها از طریق چهار مسیر جایگزین انجام می‌شود؛ اتصال Google Drive پیاده‌سازی نشده است.
- دقت اعلان به مجوز اندروید و سیاست باتری سازنده بستگی دارد؛ در نبود مجوز آلارم دقیق، اندروید ممکن است اعلان را عقب بیندازد.
- یادآوری‌های به‌تعویق‌افتاده (اسنوز یا ساعات سکوت) در صورت راه‌اندازی مجدد دستگاه پیش از اجرا، بازیابی نمی‌شوند.
- محیط این مخزن JDK، Gradle، `adb` و Android SDK قابل‌استفاده نداشت؛ **Build/Test محلی در این نوبت اجرا نشد**. تأیید کامپایل و اجرا باید در CI یا محیط دارای پیش‌نیازها انجام شود.
