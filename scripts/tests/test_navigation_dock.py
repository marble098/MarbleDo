"""Regression guards for the stable bottom dock and its shell integration."""
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


class NavigationDockTests(unittest.TestCase):
    def test_tab_dock_uses_real_layout_space_and_keyboard_policy(self):
        shell = (ROOT / 'app/src/main/kotlin/com/marbledo/MarbleDoApp.kt').read_text()
        compact = shell.split('// Reserve real layout space for navigation', 1)[1]
        self.assertIn('Box(Modifier.weight(1f).fillMaxWidth()', compact)
        self.assertIn('val showDock = imeBottom <= 0.dp', compact)
        self.assertIn('if (showDock) {', compact)
        self.assertIn('.navigationBarsPadding()', compact)
        self.assertNotIn('glassBackdropSource(', shell)
        self.assertNotIn('TabBarAutoHide()', shell)

    def test_the_rail_does_not_swallow_the_page(self):
        """The rail has a minimum width and no maximum, so a child that fills the width stretches it.

        On every screen of 600dp or more the logo column did exactly that and no page was visible.
        """
        shell = (ROOT / 'app/src/main/kotlin/com/marbledo/MarbleDoApp.kt').read_text()
        rail = shell.split('NavigationRail(\n', 1)[1].split('Box(Modifier.weight(1f)', 1)[0]
        self.assertNotIn('.fillMaxWidth()', rail)
        self.assertNotIn('.fillMaxSize()', rail)

    def test_tabs_have_local_indicators_and_full_cell_selection(self):
        bar = (ROOT / 'core/designsystem/src/main/kotlin/com/marbledo/core/designsystem/FloatingGlassTabBar.kt').read_text()
        self.assertIn('scheme.surfaceContainerHigh', bar)
        self.assertIn('scheme.onPrimaryContainer', bar)
        self.assertIn('role = Role.Tab', bar)
        self.assertIn('selectableGroup()', bar)
        self.assertIn('maxLines = 2', bar)
        self.assertIn('floatingTabBarHeight(fontScale:', bar)
        self.assertNotIn('absoluteOffset', bar)
        self.assertNotIn('GraphicsLayer', bar)
