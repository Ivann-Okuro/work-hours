package com.example

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import com.example.data.model.AppSettings
import com.example.data.model.WorkDayRecord
import com.example.ui.components.EditDayDialog
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.StatsPeriod
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h800dp")
class ScreenBehaviorTest {
    @get:Rule val compose = createComposeRule()

    @Test fun editDraftSurvivesSavedStateRestoration() {
        val restoration = StateRestorationTester(compose)
        var savedNote = ""
        restoration.setContent {
            MyApplicationTheme(dynamicColor = false) {
                EditDayDialog("2026-12-12", null, AppSettings(), { _, _, _, note -> savedNote = note }, {}, {})
            }
        }
        compose.onNodeWithTag("note_input").performScrollTo().performTextInput("Репетиция и концерт")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("save_day_button").performClick()
        assertEquals("Репетиция и концерт", savedNote)
    }

    @Test fun calendarSelectionEditsTheChosenDay() {
        var edited = ""
        compose.setContent {
            MyApplicationTheme(dynamicColor = false) {
                CalendarScreen(MainUiState(currentMonth = YearMonth.of(2026, 12), today = LocalDate.of(2026, 12, 12),
                    allRecords = listOf(WorkDayRecord("2026-12-01", 12, 8))), {}, {}, {}, { edited = it })
            }
        }
        compose.onNodeWithText("12ч", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        fun dayColor(day: String) = mutableListOf<TextLayoutResult>().also { results ->
            compose.onNodeWithText(day, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        }.single().layoutInput.style.color
        assertEquals(dayColor("4"), dayColor("5"))
        assertEquals(dayColor("4"), dayColor("6"))
        compose.onNodeWithTag("calendar_day_2026-12-01").performClick()
        compose.onNodeWithTag("calendar_list").performScrollToNode(hasTestTag("edit_selected_day_btn"))
        compose.onNodeWithTag("edit_selected_day_btn").assertIsDisplayed().performClick()
        assertEquals("2026-12-01", edited)
    }

    @Test fun homeShowsOnlyConfiguredCountdowns() {
        val both = AppSettings(countdownEnabled = true, vacationDate = "2026-12-13", demobilizationDate = "2027-02-12")
        val settings = mutableStateOf(both.copy(vacationDate = null))
        compose.setContent {
            MyApplicationTheme {
                HomeScreen(MainUiState(settings = settings.value, today = LocalDate.of(2026, 12, 12)), {}, {})
            }
        }
        compose.onNodeWithTag("countdown_card").performScrollTo()
        compose.onNodeWithText("2 месяца").assertIsDisplayed()
        compose.onNodeWithText("До отпуска осталось").assertDoesNotExist()
        settings.value = both.copy(demobilizationDate = null)
        compose.onNodeWithText("1 день").assertIsDisplayed()
        compose.onNodeWithText("До дембеля осталось").assertDoesNotExist()
        settings.value = both
        compose.onNodeWithText("1 день").assertExists()
        compose.onNodeWithText("2 месяца").assertExists()
        settings.value = AppSettings(countdownEnabled = true)
        compose.onNodeWithTag("countdown_card").assertDoesNotExist()
        compose.onNodeWithText("Последние отметки").performScrollTo().assertIsDisplayed()
    }

    @Test fun statisticsPickerReturnsSelectedHistoricalMonth() {
        var selected: LocalDate? = null
        compose.setContent {
            MyApplicationTheme(dynamicColor = false) {
                StatisticsScreen(MainUiState(statsReferenceDate = LocalDate.of(2024, 12, 12), statsPeriod = StatsPeriod.MONTH), {}, { selected = it })
            }
        }
        compose.onNodeWithTag("stats_pick_period").performClick()
        compose.onNodeWithText("Февраль").performScrollTo().performClick()
        compose.onNodeWithText("Выбрать").performClick()
        assertEquals(LocalDate.of(2024, 2, 1), selected)
    }
}
