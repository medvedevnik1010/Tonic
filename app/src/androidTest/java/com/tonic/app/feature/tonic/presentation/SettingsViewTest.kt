package com.tonic.app.feature.tonic.presentation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import com.tonic.app.R
import com.tonic.app.core.ui.theme.AppTheme
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEvent
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiState
import com.tonic.app.feature.tonic.presentation.ui.SettingsView
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsViewTest {

    @get:Rule
    val compose = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun string(resId: Int, vararg args: Any): String = context.getString(resId, *args)

    private fun setSettingsContent(
        state: TonicUiState,
        darkTheme: Boolean = false,
        fontScale: Float? = null,
        onBack: () -> Unit = {},
    ): MutableList<TonicUiEvent> {
        val events = mutableListOf<TonicUiEvent>()
        compose.setContent {
            val density = LocalDensity.current
            if (fontScale != null) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale = fontScale),
                ) {
                    AppTheme(darkTheme = darkTheme) {
                        SettingsView(
                            state = state,
                            onEvent = { events += it },
                            onBack = onBack,
                        )
                    }
                }
            } else {
                AppTheme(darkTheme = darkTheme) {
                    SettingsView(
                        state = state,
                        onEvent = { events += it },
                        onBack = onBack,
                    )
                }
            }
        }
        return events
    }

    private fun assertEvents(events: List<TonicUiEvent>, expected: List<TonicUiEvent>) {
        compose.waitForIdle()
        assertEquals(expected, events)
    }

    @Test
    fun `settings_view_renders_title_subtitle_reference_value_range_and_description`() {
        setSettingsContent(TonicUiState(referenceA4Hz = 440))

        compose.onNodeWithText(string(R.string.tonic_settings_title)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_settings_subtitle)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_reference_title)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_reference_value_format, 440))
            .assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_reference_range)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_settings_reference_description))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `increase_and_decrease_buttons_forward_reference_events`() {
        val events = setSettingsContent(TonicUiState(referenceA4Hz = 440))

        compose.onNodeWithContentDescription(string(R.string.tonic_reference_increase_description))
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        compose.onNodeWithContentDescription(string(R.string.tonic_reference_decrease_description))
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        assertEvents(
            events,
            listOf(
                TonicUiEvent.IncreaseReferenceClicked,
                TonicUiEvent.DecreaseReferenceClicked,
            ),
        )
    }

    @Test
    fun `decrease_is_disabled_at_415_while_increase_is_enabled_and_forwards_event`() {
        val events = setSettingsContent(TonicUiState(referenceA4Hz = 415))

        compose.onNodeWithText(string(R.string.tonic_reference_value_format, 415))
            .assertIsDisplayed()
        compose.onNodeWithContentDescription(string(R.string.tonic_reference_decrease_description))
            .performScrollTo()
            .assertIsNotEnabled()
        compose.onNodeWithContentDescription(string(R.string.tonic_reference_increase_description))
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        assertEvents(events, listOf(TonicUiEvent.IncreaseReferenceClicked))
    }

    @Test
    fun `increase_is_disabled_at_466_while_decrease_is_enabled_and_forwards_event`() {
        val events = setSettingsContent(TonicUiState(referenceA4Hz = 466))

        compose.onNodeWithText(string(R.string.tonic_reference_value_format, 466))
            .assertIsDisplayed()
        compose.onNodeWithContentDescription(string(R.string.tonic_reference_increase_description))
            .performScrollTo()
            .assertIsNotEnabled()
        compose.onNodeWithContentDescription(string(R.string.tonic_reference_decrease_description))
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        assertEvents(events, listOf(TonicUiEvent.DecreaseReferenceClicked))
    }

    @Test
    fun `back_icon_forwards_onBack`() {
        var backCalls = 0
        setSettingsContent(TonicUiState(), onBack = { backCalls++ })

        compose.onNodeWithContentDescription(string(R.string.tonic_settings_back_description))
            .assertIsDisplayed()
            .performClick()
        compose.waitForIdle()

        assertEquals(1, backCalls)
    }

    @Test
    fun `dark_theme_renders_settings_view`() {
        setSettingsContent(
            state = TonicUiState(referenceA4Hz = 442),
            darkTheme = true,
        )

        compose.onNodeWithText(string(R.string.tonic_settings_title)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_settings_subtitle)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_reference_title)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_reference_value_format, 442))
            .assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_settings_reference_description))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `settings_view_remains_usable_at_1_3x_font_scale`() {
        setSettingsContent(
            state = TonicUiState(referenceA4Hz = 440),
            fontScale = 1.3f,
        )

        compose.onNodeWithContentDescription(string(R.string.tonic_settings_back_description))
            .assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_settings_title)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_reference_value_format, 440))
            .assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_settings_reference_description))
            .performScrollTo()
            .assertIsDisplayed()
    }
}
