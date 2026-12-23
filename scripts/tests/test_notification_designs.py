"""Static guards for SystemUI layouts (which use the app language, not the host locale)."""
import re
import unittest
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
ANDROID = '{http://schemas.android.com/apk/res/android}'
APP = '{http://schemas.android.com/apk/res-auto}'

# The anatomy of each look. scripts/generate_notification_layouts.py writes the XML from the same
# table and NotificationLook.kt carries the same flags; the tests below hold all three together.
LOOKS = {
    'classic': dict(badge=True, chip_pill=True, numeral=False, band=False, header_divider=False),
    'minimal': dict(badge=False, chip_pill=False, numeral=False, band=False, header_divider=False),
    'editorial': dict(badge=False, chip_pill=False, numeral=True, band=False, header_divider=True),
    'banner': dict(badge=False, chip_pill=False, numeral=False, band=True, header_divider=False),
}
FLAG_NAMES = {'badge': 'badge', 'chip_pill': 'chipPill', 'numeral': 'numeral', 'band': 'band', 'header_divider': 'headerDivider'}
LAYOUTS = ROOT / 'app/src/main/res/layout'
NOTIFICATIONS = ROOT / 'app/src/main/kotlin/com/marbledo/app/notifications'
PREVIEW = ROOT / 'app/src/main/kotlin/com/marbledo/NotificationPreviewCard.kt'


def layout(design, direction):
    return LAYOUTS / f'notification_{design}_{direction}.xml'


class NotificationDesignTests(unittest.TestCase):
    def test_every_design_has_explicit_direction_and_bounded_text(self):
        mixed = {'notification_task_title', 'notification_task_second_title', 'notification_task_meta',
                 'notification_task_second_meta', 'notification_occasions_text', 'notification_payment_text'}
        for design in LOOKS:
            for direction in ('rtl', 'ltr'):
                with self.subTest(design=design, direction=direction):
                    tree = ET.parse(layout(design, direction))
                    self.assertEqual(direction, tree.getroot().get(ANDROID + 'layoutDirection'))
                    for text in tree.iter('TextView'):
                        view_id = text.get(ANDROID + 'id', '').split('/')[-1]
                        self.assertEqual('firstStrong' if view_id in mixed else direction, text.get(ANDROID + 'textDirection'))
                        # A day of the strip is centred over its disc; every sentence starts at its edge.
                        in_strip = view_id.startswith('notification_day_')
                        self.assertEqual('center' if in_strip else 'viewStart', text.get(ANDROID + 'textAlignment'))
                        self.assertIsNotNone(text.get(ANDROID + 'maxLines'))
                        self.assertGreaterEqual(int(text.get(ANDROID + 'textSize').removesuffix('sp')), 11, view_id)

    def test_every_selectable_design_is_wired_to_a_layout_pair_and_strings(self):
        views = (ROOT / 'app/src/main/kotlin/com/marbledo/app/notifications/CalendarNotificationViews.kt').read_text()
        look = (ROOT / 'app/src/main/kotlin/com/marbledo/app/notifications/NotificationLook.kt').read_text()
        settings = (ROOT / 'app/src/main/kotlin/com/marbledo/SettingsScreen.kt').read_text()
        for design in LOOKS:
            with self.subTest(design=design):
                self.assertIn(f'{design.upper()}("{design}"', look)
                self.assertIn(f'NotificationLook.{design.upper()} ->', views)
                self.assertIn(f'"{design}" to R.string.notification_design_{design}', settings)
                self.assertIn(f'R.layout.notification_{design}_ltr', views)
                self.assertIn(f'R.layout.notification_{design}_rtl', views)
                for values in ('values', 'values-fa'):
                    strings = (ROOT / f'app/src/main/res/{values}/strings.xml').read_text()
                    self.assertIn(f'name="notification_design_{design}"', strings)
        # Unknown values fall back to classic instead of crashing the builder.
        self.assertIn('?: CLASSIC', look)

    def test_shadowed_headers_have_opaque_backing(self):
        for path in (
            'feature/calendar/src/main/kotlin/com/marbledo/feature/calendar/CalendarScreen.kt',
            'app/src/main/kotlin/com/marbledo/DashboardScreen.kt',
        ):
            self.assertNotIn('color = Color.Transparent,\n        shadowElevation', (ROOT / path).read_text())

    def test_the_collapsed_row_is_the_platforms_own(self):
        """No custom collapsed layout: Android 12 gives one 48 dp and clips the rest on some phones."""
        self.assertEqual(8, len(list(LAYOUTS.glob('notification_*.xml'))))
        source = (NOTIFICATIONS / 'PersistentCalendarNotification.kt').read_text()
        self.assertNotIn('setCustomContentView', source)
        self.assertIn('.setContentTitle(today.collapsedTitle)', source)

    def test_cards_fill_the_system_width_and_keep_one_side_padding(self):
        for path in sorted(LAYOUTS.glob('notification_*.xml')):
            root = ET.parse(path).getroot()
            with self.subTest(layout=path.name):
                self.assertEqual('match_parent', root.get(ANDROID + 'layout_width'))
                content = list(root)[1]  # the plate is the first child, the card content is the second
                blocks = [content]
                if '_banner_' in path.name:
                    header, body = list(content)
                    blocks = [body, next(v for v in header.iter() if v.get(ANDROID + 'id', '').endswith('/notification_header'))]
                for block in blocks:
                    self.assertEqual('12dp', block.get(ANDROID + 'paddingStart'))
                    self.assertEqual('12dp', block.get(ANDROID + 'paddingEnd'))
                self.assertEqual('10dp', blocks[0].get(ANDROID + 'paddingBottom'))

    def test_the_card_paints_its_own_plate(self):
        """A custom row sits inside SystemUI's shade, so it has to own its background.

        The root used to have no background at all: the text then sat on whatever the shade showed,
        which is why the same card was readable in one theme and washed out in the other. Every
        layout now starts with an ImageView plate painted by ``setImageViewResource`` — a
        first-class RemoteViews action, unlike the reflective ``setInt(…, "setBackgroundColor")``.
        """
        for path in sorted((ROOT / 'app/src/main/res/layout').glob('notification_*.xml')):
            root = ET.parse(path).getroot()
            plate = next(
                (child for parent in root.iter() for child in parent
                 if child.get(ANDROID + 'id', '').endswith('/notification_card_plate')),
                None,
            )
            self.assertIsNotNone(plate, f'{path.name}: no card plate')
            self.assertEqual('ImageView', plate.tag, str(path))
            self.assertEqual('fitXY', plate.get(ANDROID + 'scaleType'), str(path))
            self.assertIn(plate.get(ANDROID + 'src'), (
                '@drawable/notification_card_plate_light',
                '@drawable/notification_card_plate_dark',
            ), str(path))
            # One plate per card, and it is the first thing drawn.
            count = sum(
                1 for parent in root.iter() for child in parent
                if child.get(ANDROID + 'id', '').endswith('/notification_card_plate')
            )
            self.assertEqual(1, count, str(path))
            self.assertIs(next(iter(root)), plate, f'{path.name}: the content is drawn under the plate')

    def test_notification_layouts_only_use_widgets_remoteviews_can_inflate(self):
        """A class outside RemoteViews' allowlist takes the whole notification off the screen.

        This is the banner bug in its second form: every banner layout was built from bare
        `<View>` elements (the accent rule and the two hairlines). RemoteViews documents a fixed
        widget list that does not include `View`; a SystemUI build that enforces it fails to
        expand the custom view, the row is dropped, and the notification leaves the shade and
        the status bar together. The layouts therefore stick to ImageView/FrameLayout.
        """
        allowlist = {
            'LinearLayout', 'FrameLayout', 'RelativeLayout', 'GridLayout', 'AbsoluteLayout',
            'TextView', 'Button', 'ImageButton', 'ImageView', 'ProgressBar', 'Chronometer',
            'AnalogClock', 'TextClock', 'ViewFlipper', 'AdapterViewFlipper', 'ListView',
            'GridView', 'StackView', 'Space',
        }
        layouts = sorted((ROOT / 'app/src/main/res/layout').glob('notification_*.xml'))
        self.assertEqual(8, len(layouts))
        for path in layouts:
            for element in ET.parse(path).getroot().iter():
                self.assertIn(
                    element.tag,
                    allowlist,
                    f'{path.name}: <{element.tag}> is not a RemoteViews-inflatable widget, so '
                    'SystemUI drops the notification instead of drawing it',
                )

    def test_every_look_declares_exactly_the_anatomy_its_flags_promise(self):
        """The layouts, the Kotlin `NotificationLook` flags and this table must agree.

        A `RemoteViews` action on an id the layout does not declare aborts the whole apply, so the
        builder only touches the ids the look's flags allow; conversely an element the layout has
        but the builder never paints would keep its fallback colour. The flags are therefore the
        single source of truth, and the generated XML is checked against them here.
        """
        look_kt = (ROOT / 'app/src/main/kotlin/com/marbledo/app/notifications/NotificationLook.kt').read_text()
        for design, look in LOOKS.items():
            line = re.search(rf'{design.upper()}\("{design}"(.*?)\),\n', look_kt).group(1)
            kotlin = {key: f'{camel} = true' in line for key, camel in FLAG_NAMES.items()}
            self.assertEqual(look, kotlin, f'NotificationLook.{design.upper()} disagrees with the layouts table')
            for direction in ('rtl', 'ltr'):
                ids = {v.get(ANDROID + 'id', '').split('/')[-1] for v in ET.parse(layout(design, direction)).getroot().iter()}
                with self.subTest(design=design, direction=direction):
                    self.assertEqual(look['badge'], 'notification_badge' in ids)
                    self.assertEqual(look['chip_pill'], 'notification_state_chip_plate' in ids)
                    self.assertEqual(look['numeral'], 'notification_numeral' in ids)
                    self.assertEqual(look['band'], {'notification_band_start', 'notification_band_fill', 'notification_band_end'} <= ids)
                    self.assertEqual(look['header_divider'], 'notification_header_divider' in ids)
                    # One surface only: no look paints a fill or a rule at the tasks any more.
                    self.assertNotIn('notification_task_panel', ids)
                    self.assertNotIn('notification_accent_rule', ids)

    def test_nothing_with_a_corner_is_a_stretched_bitmap(self):
        """A rounded bitmap under `fitXY` turns its corners into ellipses; shapes carry the corners.

        The plate, the state pill and the hairlines are shape drawables, which scale exactly. The
        banner caps are bitmaps drawn with `scaleType="matrix"`, so they are never scaled at all, and
        every other picture is drawn at the size of its view, which the constants below hold in step.
        """
        for path in sorted((ROOT / 'app/src/main/res/layout').glob('notification_*.xml')):
            for view in ET.parse(path).getroot().iter('ImageView'):
                view_id = view.get(ANDROID + 'id', '').split('/')[-1]
                scale = view.get(ANDROID + 'scaleType')
                with self.subTest(layout=path.name, view=view_id):
                    if view_id in ('notification_band_start', 'notification_band_end'):
                        self.assertEqual('matrix', scale)
                        self.assertEqual('20dp', view.get(ANDROID + 'layout_width'))
                    else:
                        self.assertEqual('fitXY', scale)
                    src = view.get(ANDROID + 'src', '')
                    if view_id in ('notification_card_plate', 'notification_state_chip_plate',
                                   'notification_digest_divider', 'notification_header_divider'):
                        self.assertTrue(src.startswith('@drawable/notification_'), f'{view_id} must be a shape drawable')
                        drawable = (ROOT / 'app/src/main/res/drawable' / (src.split('/')[-1] + '.xml')).read_text()
                        self.assertIn('<shape', drawable)
        # No layout paints a background drawable: every surface is an ImageView the builder picks.
        for path in sorted((ROOT / 'app/src/main/res/layout').glob('notification_*.xml')):
            for view in ET.parse(path).getroot().iter():
                self.assertIsNone(view.get(ANDROID + 'background'), f'{path.name}: {view.tag} paints a background')
        views = (ROOT / 'app/src/main/kotlin/com/marbledo/app/notifications/CalendarNotificationViews.kt').read_text()
        artwork = (NOTIFICATIONS / 'NotificationCardArtwork.kt').read_text()
        for gone in ('chipPill(', 'focusPlate(', 'accentRule(', 'verticalRule('):
            self.assertNotIn(gone, views)
            self.assertNotIn(f'fun {gone}', artwork)
        self.assertIn('fun bandCap(', artwork)
        for constant, view_id in (('BAND_CAP_DP', 'notification_band_start'), ('TILE_DP', 'notification_badge'), ('DOT_DP', 'notification_day_0_dot'),
                                  ('MARK_DP', 'notification_occasions_icon'), ('NUMERAL_HEIGHT_DP', 'notification_numeral'), ('PROGRESS_DP', 'notification_progress')):
            size = re.search(rf'const val {constant} = (\d+)f', artwork).group(1)
            axis = 'layout_width' if constant == 'BAND_CAP_DP' else 'layout_height'
            for path in LAYOUTS.glob('notification_*.xml'):
                for view in ET.parse(path).iter('ImageView'):
                    if view.get(ANDROID + 'id').endswith('/' + view_id):
                        self.assertEqual(f'{size}dp', view.get(ANDROID + axis), f'{path.name}: {view_id}')

    def test_the_card_follows_the_app_theme_not_the_device_night_mode(self):
        """Every drawable the builder picks by lightness is a literal colour with a light/dark twin."""
        drawables = ROOT / 'app/src/main/res/drawable'
        for stem in ('notification_card_plate', 'notification_hairline',
                     'notification_chip_overdue', 'notification_chip_occasion', 'notification_chip_neutral'):
            for half in ('light', 'dark'):
                path = drawables / f'{stem}_{half}.xml'
                with self.subTest(drawable=path.name):
                    self.assertTrue(path.exists(), f'missing {path.name}')
                    body = re.sub(r'<!--.*?-->', '', path.read_text(), flags=re.S)
                    self.assertNotIn('@color/', body, f'{path.name} re-resolves against night mode')
        theme = (ROOT / 'app/src/main/kotlin/com/marbledo/app/notifications/NotificationTheme.kt').read_text()
        look = (ROOT / 'app/src/main/kotlin/com/marbledo/app/notifications/NotificationLook.kt').read_text()
        pairs = {
            'notification_chip_overdue_light': ('OVERDUE_LIGHT', look),
            'notification_chip_overdue_dark': ('OVERDUE_DARK', look),
            'notification_chip_occasion_light': ('OCCASION_LIGHT', look),
            'notification_chip_occasion_dark': ('OCCASION_DARK', look),
            'notification_chip_neutral_light': ('NEUTRAL_LIGHT', look),
            'notification_chip_neutral_dark': ('NEUTRAL_DARK', look),
        }
        for drawable, (constant, source) in pairs.items():
            with self.subTest(constant=constant):
                value = re.search(constant + r'\s*=\s*0xFF([0-9A-Fa-f]{6})L', source).group(1).upper()
                self.assertIn(f'#{value}', (drawables / f'{drawable}.xml').read_text().upper())
        for half, constant in (('light', 'NOTIFICATION_HAIRLINE_LIGHT'), ('dark', 'NOTIFICATION_HAIRLINE_DARK')):
            value = re.search(constant + r'\s*=\s*0x([0-9A-Fa-f]{8})L', theme).group(1).upper()
            self.assertIn(f'#{value}', (drawables / f'notification_hairline_{half}.xml').read_text().upper())

    def test_notification_tint_is_not_reflective(self):
        """Every colour on the card is a first-class RemoteViews call, never a setInt method lookup."""
        views = (ROOT / 'app/src/main/kotlin/com/marbledo/app/notifications/CalendarNotificationViews.kt').read_text()
        code = re.sub(r'/\*.*?\*/', '', views, flags=re.S)
        code = '\n'.join(line.split('//')[0] for line in code.splitlines())
        self.assertNotIn('setInt(', code, 'the reflective RemoteViews action came back')
        self.assertNotIn('setBackgroundColor', code)
        self.assertNotIn('setColorFilter', code)
        self.assertIn('setImageViewResource(R.id.notification_state_chip_plate', code)
        # Each look-specific action is guarded by the look's flag.
        for flag, needle in (('badge', 'R.id.notification_badge'), ('numeral', 'R.id.notification_numeral'), ('chipPill', 'R.id.notification_state_chip_plate'),
                             ('band', 'R.id.notification_band_fill'), ('headerDivider', 'R.id.notification_header_divider')):
            with self.subTest(flag=flag):
                guarded = re.search(rf'if \(look\.{flag}\) \{{(.*?)\n            \}}', code, flags=re.S)
                self.assertIsNotNone(guarded, f'no `if (look.{flag})` block')
                self.assertIn(needle, guarded.group(1))
                self.assertEqual(code.count(needle), guarded.group(1).count(needle), f'{needle} is used outside its guard')

    def test_settings_preview_uses_compose_without_android_view_interop(self):
        """The preview is Compose, and it branches on the same look flags as the layouts."""
        settings = (ROOT / 'app/src/main/kotlin/com/marbledo/SettingsScreen.kt').read_text()
        preview = PREVIEW.read_text()
        self.assertNotIn('AndroidView', settings + preview)
        self.assertIn('val look = NotificationLook.from(settings.notificationDesign)', preview)
        self.assertIn('NotificationLivePreviewCard(', settings)
        self.assertIn('settings_notification_preview', settings)
        self.assertIn('DesignSchematic(NotificationLook.from(design)', settings)
        for flag in ('look.badge', 'look.chipPill', 'look.numeral', 'look.band', 'look.headerDivider'):
            with self.subTest(flag=flag):
                self.assertIn(flag, preview)
        # One object feeds both, so a word can never read differently in the preview.
        self.assertIn('PersistentCalendarNotification.buildCard(', preview)
        # No string comparisons against design names remain outside the option table.
        self.assertNotIn('design == "minimal"', settings)
        self.assertNotIn('design == "editorial"', settings)
        self.assertNotIn('design == "banner"', settings)

    def test_occasion_notification_keeps_its_semantic_extras(self):
        worker = (ROOT / 'app/src/main/kotlin/com/marbledo/app/notifications/CalendarOccurrenceWorker.kt').read_text()
        self.assertIn('.addExtras(Bundle().apply {', worker)
        self.assertIn('EXTRA_EDUCATIONAL_CONTENT', worker)
        self.assertIn('EXTRA_CULTURES', worker)
        self.assertIn('.setStyle(inbox)', worker)
        self.assertIn('.setColor(accentColor)', worker)
        self.assertNotIn('.setExtras(', worker, 'setExtras replaces the classification bundle needed to clear stale notifications')

    def test_occasion_bloom_lazy_row_uses_day_and_occasion_id_key(self):
        bloom = (ROOT / 'feature/calendar/src/main/kotlin/com/marbledo/feature/calendar/OccasionBloomView.kt').read_text()
        self.assertIn('key = { "${it.first}-${it.second.id}" }', bloom)

    def test_database_singleton_does_not_gate_on_is_open(self):
        db = (ROOT / 'core/data/src/main/kotlin/com/marbledo/core/data/db/MarbleDatabase.kt').read_text()
        self.assertNotIn('takeIf { it.isOpen }', db)

    def test_every_card_has_the_four_blocks(self):
        """The date with its state, the strip of days, the tasks, and the rest of the day."""
        for design in LOOKS:
            for direction in ('rtl', 'ltr'):
                markup = layout(design, direction).read_text()
                with self.subTest(design=design, direction=direction):
                    for view in ('title', 'dates', 'state_container', 'state_label', 'state_icon', 'days', 'progress',
                                 'tasks_container', 'task_row', 'task_second_row', 'digest_container', 'digest_divider',
                                 'occasions_row', 'payment_row', 'habits_row'):
                        self.assertEqual(1, markup.count(f'"@+id/notification_{view}"'), view)
                    self.assertNotIn('notification_mood_pill', markup)

    def test_the_strip_has_seven_equal_days_that_can_be_tapped(self):
        views = (NOTIFICATIONS / 'CalendarNotificationViews.kt').read_text()
        days = (ROOT / 'core/domain/src/main/kotlin/com/marbledo/domain/util/NotificationDays.kt').read_text()
        self.assertIn('const val COUNT = 7', days)
        self.assertIn('setOnClickPendingIntent(ids.cell, taps.day(day.date))', views)
        self.assertIn('setContentDescription(ids.cell, day.spoken)', views)
        for design in LOOKS:
            for direction in ('rtl', 'ltr'):
                ids = {v.get(ANDROID + 'id', '').split('/')[-1]: v for v in ET.parse(layout(design, direction)).iter()}
                with self.subTest(design=design, direction=direction):
                    cells = list(ids['notification_days'])
                    self.assertEqual([f'notification_day_{i}' for i in range(7)],
                                     [c.get(ANDROID + 'id').split('/')[-1] for c in cells])
                    for index, cell in enumerate(cells):
                        self.assertEqual(('0dp', '1'), (cell.get(ANDROID + 'layout_width'), cell.get(ANDROID + 'layout_weight')))
                        for part in ('name', 'mark', 'number', 'dot'):
                            self.assertIn(ids[f'notification_day_{index}_{part}'], cell.iter())

    def test_a_tapped_day_goes_back_to_today(self):
        """The strip turns the card in place, and a card left on Thursday would lie an hour later."""
        receiver = (NOTIFICATIONS / 'NotificationDayReceiver.kt').read_text()
        worker = (NOTIFICATIONS / 'PersistentCalendarNotificationWorker.kt').read_text()
        manifest = (ROOT / 'app/src/main/AndroidManifest.xml').read_text()
        self.assertIn('PersistentCalendarNotificationWorker.scheduleReturn(', receiver)
        self.assertIn('const val RETURN_SECONDS = ', worker)
        self.assertRegex(manifest, r'NotificationDayReceiver"\s+android:enabled="true"\s+android:exported="false"')

    def test_the_first_task_may_wrap_and_the_second_may_not(self):
        for design in LOOKS:
            for direction in ('rtl', 'ltr'):
                ids = {v.get(ANDROID + 'id', '').split('/')[-1]: v for v in ET.parse(layout(design, direction)).iter('TextView')}
                with self.subTest(design=design, direction=direction):
                    self.assertEqual('2', ids['notification_task_title'].get(ANDROID + 'maxLines'))
                    self.assertEqual('1', ids['notification_task_second_title'].get(ANDROID + 'maxLines'))
                    self.assertEqual('end', ids['notification_task_title'].get(ANDROID + 'ellipsize'))

    def test_the_state_ink_is_chosen_against_the_surface_it_sits_on(self):
        """On a pill the word reads on the pill; on the band it is the band's ink; else the plate's.

        The state hue is checked against the *card* (it clears 4.5:1 there), which says nothing
        about how it reads on its own soft pill or on the accent band. The three cases are decided
        once in the builder and mirrored by the preview, so neither can paint a word the other won't.
        """
        views = (NOTIFICATIONS / 'CalendarNotificationViews.kt').read_text()
        look = (NOTIFICATIONS / 'NotificationLook.kt').read_text()
        preview = PREVIEW.read_text()
        self.assertIn('look.chipPill -> NotificationChipFills.ink(colors, state)', views)
        self.assertIn('look.band -> onAccent', views)
        self.assertIn('words(R.id.notification_state_label, card.stateLabel, stateInk)', views)
        self.assertIn('MarbleContrast.readable(palette.stateHue(state), fill(state, palette.isDark), MarbleContrast.TEXT_MINIMUM)', look)
        self.assertIn('look.chipPill -> Color(NotificationChipFills.ink(shade, card.state))', preview)
        self.assertIn('look.band -> Color(shade.onAccent)', preview)

    def test_no_image_carries_a_static_tint(self):
        """A tint in the layout wins over the colour of the picture the builder sets.

        The dot of three looks was red on a free day too wherever the tint was honoured.
        """
        for path in sorted(LAYOUTS.glob('notification_*.xml')):
            for view in ET.parse(path).iter('ImageView'):
                self.assertIsNone(view.get(APP + 'tint'), path.name)
                self.assertIsNone(view.get(ANDROID + 'tint'), path.name)

    def test_the_layouts_are_generated_from_one_table(self):
        """Hand-written files drifted; one table cannot. Regenerate with --check."""
        import subprocess
        import sys
        result = subprocess.run(
            [sys.executable, str(ROOT / 'scripts/generate_notification_layouts.py'), '--check'],
            capture_output=True,
            text=True,
        )
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)

    def test_direction_pairs_are_identical_apart_from_the_direction(self):
        for design in LOOKS:
            with self.subTest(design=design):
                rtl, ltr = (layout(design, direction).read_text(encoding='utf-8') for direction in ('rtl', 'ltr'))
                self.assertEqual(rtl.replace('"rtl"', '"ltr"'), ltr)

    def test_every_text_states_its_colour(self):
        """A custom card inherits SystemUI's text colour; in one of the two themes it vanishes."""
        for path in sorted((ROOT / 'app/src/main/res/layout').glob('notification_*_rtl.xml')):
            for text in ET.parse(path).iter('TextView'):
                with self.subTest(layout=path.name, view=text.get(ANDROID + 'id')):
                    self.assertIsNotNone(text.get(ANDROID + 'textColor'), path.name)

    def test_the_card_has_exactly_one_fill_and_it_is_the_plate(self):
        """No look paints a second surface under the tasks, and none draws a rule beside them.

        A tonal panel under the task block once read as a box stuck onto the card, and a vertical
        accent rule landed on the first letter of the title in RTL. The plate is the only surface; what
        else fills its parent is a pill, a disc of the strip or the band of the header.
        """
        allowed = {'notification_card_plate', 'notification_state_chip_plate', 'notification_band_fill'}
        allowed |= {f'notification_day_{index}_mark' for index in range(7)}
        for path in sorted(LAYOUTS.glob('notification_*.xml')):
            root = ET.parse(path).getroot()
            with self.subTest(layout=path.name):
                fills = {
                    v.get(ANDROID + 'id', '').split('/')[-1] for v in root.iter('ImageView')
                    if v.get(ANDROID + 'layout_height') == 'match_parent' and v.get(ANDROID + 'scaleType') == 'fitXY'
                }
                self.assertIn('notification_card_plate', fills)
                self.assertLessEqual(fills, allowed)

    def test_the_other_calendars_have_a_line_of_their_own(self):
        """The Jalali date leads; the Gregorian and the lunar date stand under it, never beside it.

        In one line with the Jalali date they were cut to "قمری ۹ ج…" on every narrow phone. They were
        then dropped, and are back in a line as wide as the card, where the longest pair fits.
        """
        source = (NOTIFICATIONS / 'PersistentCalendarNotification.kt').read_text()
        self.assertIn('PersianDateUtils.lunarDate(', source)
        self.assertIn('PersianDateUtils.gregorianMonthNames(language)', source)
        self.assertIn('${shown.year}', source)
        self.assertIn('card.otherDates', (NOTIFICATIONS / 'CalendarNotificationViews.kt').read_text())
        self.assertIn('card.otherDates', PREVIEW.read_text())
        for design in LOOKS:
            for direction in ('rtl', 'ltr'):
                root = ET.parse(layout(design, direction)).getroot()
                parents = {child: parent for parent in root.iter() for child in parent}
                ids = {v.get(ANDROID + 'id', '').split('/')[-1]: v for v in root.iter()}
                dates = ids['notification_dates']
                with self.subTest(design=design, direction=direction):
                    self.assertEqual('match_parent', dates.get(ANDROID + 'layout_width'))
                    column = parents[dates]
                    self.assertEqual('vertical', column.get(ANDROID + 'orientation'))
                    self.assertIs(column, parents[parents[ids['notification_title']]])

    def test_a_task_row_says_when_and_nothing_else(self):
        """A row is "title … ۱۳:۰۰". The priority and the category are not in the card.

        The old metadata was "۲۷ آبان · ۱۳:۰۰ · فوری · بین‌الملل", four facts in a column narrower
        than the title. A clock alone was wrong as well: a task from two days ago read "۱۰:۰۰", as
        if it were due this morning, so another day than today is always said in words.
        """
        source = (ROOT / 'app/src/main/kotlin/com/marbledo/app/notifications/PersistentCalendarNotification.kt').read_text()
        self.assertNotIn('TaskPriority', source)
        self.assertNotIn('tasks_priority_', source)
        self.assertNotIn('task.category', source)
        for name in ('today', 'yesterday', 'days_ago', 'tomorrow', 'in_days'):
            self.assertIn(f'R.string.notification_when_{name}', source)
            for values in ('values', 'values-fa'):
                strings = (ROOT / f'app/src/main/res/{values}/strings.xml').read_text()
                self.assertIn(f'name="notification_when_{name}"', strings)

    def test_the_state_pill_gets_a_size(self):
        """A wrap_content FrameLayout re-measures match_parent children only when there are two or more.

        With the plate as the only one it stayed 0x0, so the pill of the classic look was never drawn.
        """
        for direction in ('rtl', 'ltr'):
            root = ET.parse(layout('classic', direction)).getroot()
            chip = next(v for v in root.iter('FrameLayout') if (v.get(ANDROID + 'id') or '').endswith('/notification_state_container'))
            stretched = [child for child in chip if child.get(ANDROID + 'layout_width') == 'match_parent']
            self.assertGreaterEqual(len(stretched), 2, direction)

    def test_the_plate_outline_is_a_faint_line(self):
        """Android reads eight digits as ARGB. Written the CSS way round, #EFECF61A was a solid yellow ring."""
        for half in ('light', 'dark'):
            drawable = (ROOT / f'app/src/main/res/drawable/notification_card_plate_{half}.xml').read_text()
            stroke = re.search(r'<stroke[^>]*android:color="#([0-9A-Fa-f]{8})"', drawable).group(1)
            self.assertLessEqual(int(stroke[:2], 16), 0x33, half)

    def test_calendar_screen_uses_unified_command_card_and_adaptive_month_rows(self):
        cal_kt = (ROOT / 'feature/calendar/src/main/kotlin/com/marbledo/feature/calendar/CalendarScreen.kt').read_text()
        self.assertIn('CalendarCommandCard', cal_kt)
        self.assertIn('val cells = if (allCells.subList(35, 42).none { it.inDisplayedMonth }) allCells.take(35) else allCells', cal_kt)




class NotificationThemeTests(unittest.TestCase):
    """The shade follows the app theme, not a hard-coded indigo."""

    def test_the_builder_states_the_colour_of_every_text(self):
        """A text the builder never recolours would keep the night resource, the colour of the phone's
        theme and not of the app's."""
        views = (NOTIFICATIONS / 'CalendarNotificationViews.kt').read_text()
        helper = views.split('fun words(id: Int', 1)[1].split('}', 1)[0]
        self.assertIn('setTextColor(id, color)', helper)
        # Every `setTextViewText` goes through the helper, so no text can be set without a colour.
        self.assertEqual(1, views.count('setTextViewText('))
        named = set(re.findall(r'words\(R\.id\.(\w+)', views)) | set(re.findall(r'R\.id\.(notification_\w+_(?:name|number|title|text|meta))\b', views))
        for design in LOOKS:
            for direction in ('rtl', 'ltr'):
                texts = {v.get(ANDROID + 'id').split('/')[-1] for v in ET.parse(layout(design, direction)).iter('TextView')}
                with self.subTest(design=design, direction=direction):
                    self.assertLessEqual(texts, named)

    def test_the_palette_plates_match_the_drawables(self):
        """The palette checks text against a plate, so the plate constants must be the real fills.

        The card's contrasts are computed in `notificationPalette` against
        `NOTIFICATION_PLATE_LIGHT`/`_DARK`; if those drift from the two drawables, every number the
        palette promises describes a colour the shade never paints.
        """
        theme = (ROOT / 'app/src/main/kotlin/com/marbledo/app/notifications/NotificationTheme.kt').read_text()
        for half, constant in (('light', 'NOTIFICATION_PLATE_LIGHT'), ('dark', 'NOTIFICATION_PLATE_DARK')):
            with self.subTest(half=half):
                match = re.search(constant + r'\s*=\s*0xFF([0-9A-Fa-f]{6})L', theme)
                self.assertIsNotNone(match, f'{constant} is not a 0xAARRGGBB literal')
                drawable = (ROOT / f'app/src/main/res/drawable/notification_card_plate_{half}.xml').read_text()
                self.assertIn(f'#{match.group(1).upper()}', drawable.upper(),
                              f'{constant} no longer matches the plate drawable')

    def test_the_ongoing_notification_is_tinted_from_the_app_palette(self):
        """The card, its plate and its text all come from one palette resolved from the app theme.

        The palette lives in NotificationTheme.kt now, so the assertion is that the *builder* asks
        for it — reading the resolved palette from the app theme is what the old `@color/...` table
        could not do.
        """
        source = (ROOT / 'app/src/main/kotlin/com/marbledo/app/notifications/PersistentCalendarNotification.kt').read_text()
        theme = (ROOT / 'app/src/main/kotlin/com/marbledo/app/notifications/NotificationTheme.kt').read_text()
        self.assertIn('notificationPalette(localized, settings.themeMode)', source)
        self.assertIn('MarblePalettes.resolve(', theme)
        self.assertIn('settings.themeMode', source)
        # A theme switch has to change the signature, otherwise the posted row is never updated.
        signature = source.split('val signature = listOf(')[1].split(')\n')[0]
        self.assertIn('settings.themeMode', signature)
        self.assertIn('NotificationLook.from(settings.notificationDesign), shade,', source, 'the card is built without the palette')

    def test_every_plain_notification_uses_the_theme_accent(self):
        for name in ('ReminderReceiver.kt', 'CalendarOccurrenceWorker.kt'):
            with self.subTest(name=name):
                source = (ROOT / 'app/src/main/kotlin/com/marbledo/app/notifications' / name).read_text()
                self.assertNotIn('R.color.marble_accent', source)
                self.assertIn('notificationAccent(', source)

    def test_both_widgets_paint_themselves_from_the_app_theme(self):
        widgets = {
            'countdown': ROOT / 'feature/countdown/src/main/kotlin/com/marbledo/feature/countdown/MarbleCountdownWidget.kt',
            'habits': ROOT / 'feature/habits/src/main/kotlin/com/marbledo/feature/habits/MarbleHabitWidget.kt',
        }
        for name, path in widgets.items():
            with self.subTest(widget=name):
                source = path.read_text(encoding='utf-8')
                self.assertIn('MarblePalettes.resolve(', source)
                self.assertIn('settings.themeMode', source)
        app = (ROOT / 'app/src/main/kotlin/com/marbledo/MarbleDoApp.kt').read_text()
        habit_effect = app.split('updateMarbleHabitWidgets(context)')[0].rsplit('LaunchedEffect(', 1)[1]
        self.assertIn('settings.themeMode', habit_effect)
