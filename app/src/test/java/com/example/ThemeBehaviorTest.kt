package com.example

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import com.example.data.model.AppSettings
import com.example.data.model.ThemeMode
import com.example.ui.components.SettingsDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.OnBackgroundDark
import com.example.ui.theme.PrimaryDark
import com.example.ui.theme.PrimaryLight
import com.example.ui.viewmodel.MainUiState
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h800dp")
class ThemeBehaviorTest {
    @get:Rule val compose = createComposeRule()

    @Test fun explicitThemesOverrideSystemAndSystemModeFollowsIt() {
        assertTrue(ThemeMode.DARK.isDark(false))
        assertTrue(ThemeMode.DARK.isDark(true))
        assertFalse(ThemeMode.LIGHT.isDark(true))
        assertFalse(ThemeMode.LIGHT.isDark(false))
        assertTrue(ThemeMode.SYSTEM.isDark(true))
        assertFalse(ThemeMode.SYSTEM.isDark(false))
    }

    @Test fun darkHomeInheritsLightTextAndUsesOriginalPalette() {
        var inherited = Color.Unspecified
        var primary = Color.Unspecified
        compose.setContent {
            MyApplicationTheme(darkTheme = true) {
                val content = LocalContentColor.current
                val accent = MaterialTheme.colorScheme.primary
                SideEffect { inherited = content; primary = accent }
                HomeScreen(MainUiState(), {}, {})
            }
        }
        compose.waitForIdle()
        assertEquals(OnBackgroundDark, inherited)
        assertEquals(PrimaryDark, primary)
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("Последние отметки").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        assertEquals(OnBackgroundDark, results.single().layoutInput.style.color)
    }

    @Test fun lightThemeUsesOriginalPaletteAndDarkText() {
        var text = Color.Unspecified
        var background = Color.Unspecified
        var primary = Color.Unspecified
        compose.setContent {
            MyApplicationTheme(darkTheme = false) {
                val inherited = LocalContentColor.current
                val colors = MaterialTheme.colorScheme
                SideEffect { text = inherited; background = colors.background; primary = colors.primary }
            }
        }
        compose.waitForIdle()
        assertEquals(PrimaryLight, primary)
        assertTrue((background.luminance() + 0.05f) / (text.luminance() + 0.05f) >= 4.5f)
    }

    @Test fun selectedThemeSavesWithoutChangingOtherSettings() {
        val original = AppSettings(initialBalanceHours = 17, snowEnabled = true, countdownEnabled = true,
            vacationDate = "2027-01-10", demobilizationDate = "2028-12-12")
        var saved: AppSettings? = null
        compose.setContent {
            MyApplicationTheme(darkTheme = true) { SettingsDialog(original, { saved = it }, {}) }
        }
        compose.onNodeWithTag("theme_SYSTEM").assertIsSelected()
        compose.onNodeWithTag("theme_LIGHT").performClick().assertIsSelected()
        compose.onNodeWithTag("theme_DARK").performClick().assertIsSelected()
        compose.onNodeWithTag("save_settings_button").performClick()
        assertEquals(original.copy(themeMode = ThemeMode.DARK), saved)
    }
}
