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
import com.tonic.app.core.ui.UiText
import com.tonic.app.core.ui.theme.AppTheme
import com.tonic.app.feature.tonic.presentation.model.ChordQualityUi
import com.tonic.app.feature.tonic.presentation.model.ChordUi
import com.tonic.app.feature.tonic.presentation.model.NoteUi
import com.tonic.app.feature.tonic.presentation.model.PermissionStatusUi
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEvent
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiState
import com.tonic.app.feature.tonic.presentation.ui.TonicView
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TonicViewTest {

    @get:Rule
    val compose = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun string(resId: Int, vararg args: Any): String = context.getString(resId, *args)

    private fun setTonicContent(
        state: TonicUiState,
        darkTheme: Boolean = false,
        fontScale: Float? = null,
    ): MutableList<TonicUiEvent> {
        val events = mutableListOf<TonicUiEvent>()
        compose.setContent {
            val density = LocalDensity.current
            if (fontScale != null) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale = fontScale),
                ) {
                    AppTheme(darkTheme = darkTheme) {
                        TonicView(state = state, onEvent = { events += it })
                    }
                }
            } else {
                AppTheme(darkTheme = darkTheme) {
                    TonicView(state = state, onEvent = { events += it })
                }
            }
        }
        return events
    }

    private fun inTuneNote(): NoteUi = NoteUi(
        noteName = "A",
        octave = 4,
        frequencyText = "440.0",
        cents = 0,
        centsText = "0",
        isInTune = true,
        confidencePercent = 96,
    )

    private fun outOfTuneNote(): NoteUi = NoteUi(
        noteName = "F#",
        octave = 3,
        frequencyText = "185.0",
        cents = -14,
        centsText = "-14",
        isInTune = false,
        confidencePercent = 88,
    )

    private fun assertEvents(events: List<TonicUiEvent>, expected: List<TonicUiEvent>) {
        compose.waitForIdle()
        assertEquals(expected, events)
    }

    // --- Idle ---------------------------------------------------------------

    @Test
    fun `idle_state_renders_Listen_button_idle_hint_and_permission_hint`() {
        val events = setTonicContent(TonicUiState(permission = PermissionStatusUi.UNKNOWN))

        compose.onNodeWithText(string(R.string.app_name)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_subtitle)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_status_idle)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_idle_hint)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_permission_required_hint))
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_chord_none)).assertExists()

        val listen = compose.onNodeWithText(string(R.string.tonic_listen_action))
        listen.performScrollTo().assertIsDisplayed().performClick()
        assertEvents(events, listOf(TonicUiEvent.StartClicked))
    }

    @Test
    fun `idle_state_with_granted_permission_hides_permission_hint`() {
        setTonicContent(TonicUiState(permission = PermissionStatusUi.GRANTED))

        compose.onNodeWithText(string(R.string.tonic_idle_hint)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_permission_required_hint)).assertDoesNotExist()
    }

    // --- Listening / waiting ------------------------------------------------

    @Test
    fun `waiting_state_shows_listener_hint_no_chord_and_Stop_forwards_StopClicked`() {
        val events = setTonicContent(
            TonicUiState(
                isListening = true,
                permission = PermissionStatusUi.GRANTED,
                inputLevel = 0.08f,
            ),
        )

        compose.onNodeWithText(string(R.string.tonic_status_waiting)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_waiting_hint)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_chord_none)).assertExists()
        compose.onNodeWithContentDescription(string(R.string.tonic_gauge_description_empty))
            .assertExists()
        compose.onNodeWithContentDescription(string(R.string.tonic_input_level_description, 8))
            .assertExists()

        val stop = compose.onNodeWithText(string(R.string.tonic_stop_action))
        stop.performScrollTo().assertIsDisplayed().performClick()
        assertEvents(events, listOf(TonicUiEvent.StopClicked))
    }

    // --- Detecting ----------------------------------------------------------

    @Test
    fun `detecting_state_renders_note_frequency_cents_gauge_and_chord_details`() {
        setTonicContent(
            TonicUiState(
                isListening = true,
                permission = PermissionStatusUi.GRANTED,
                note = inTuneNote(),
                chord = ChordUi(
                    symbol = "Am",
                    quality = ChordQualityUi.MINOR,
                    confidencePercent = 84,
                ),
                inputLevel = 0.42f,
            ),
        )

        compose.onNodeWithText("A").assertIsDisplayed()
        compose.onNodeWithText("4").assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_frequency_format, "440.0")).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_cents_format, "0")).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_status_in_tune)).assertIsDisplayed()

        compose.onNodeWithText("Am").assertExists()
        compose.onNodeWithText(string(R.string.tonic_chord_quality_minor)).assertExists()
        compose.onNodeWithText(string(R.string.tonic_confidence_format, 84)).assertExists()

        compose.onNodeWithContentDescription(
            string(
                R.string.tonic_gauge_description,
                "0",
                string(R.string.tonic_status_in_tune),
            ),
        ).assertExists()
        compose.onNodeWithContentDescription(string(R.string.tonic_input_level_description, 42))
            .assertExists()
        compose.onNodeWithText(string(R.string.tonic_input_level_label)).assertExists()

        compose.onNodeWithText(string(R.string.tonic_stop_action))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `detecting_state_renders_out_of_tune_sharp_note_negative_cents_and_minor_chord`() {
        setTonicContent(
            TonicUiState(
                isListening = true,
                permission = PermissionStatusUi.GRANTED,
                note = outOfTuneNote(),
                chord = ChordUi(
                    symbol = "F#m",
                    quality = ChordQualityUi.MINOR,
                    confidencePercent = 72,
                ),
                inputLevel = 0.64f,
            ),
        )

        compose.onNodeWithText("F#").assertIsDisplayed()
        compose.onNodeWithText("3").assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_frequency_format, "185.0")).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_cents_format, "-14")).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_status_out_of_tune)).assertIsDisplayed()
        compose.onNodeWithText("F#m").assertExists()
        compose.onNodeWithText(string(R.string.tonic_confidence_format, 72)).assertExists()
        compose.onNodeWithContentDescription(
            string(
                R.string.tonic_gauge_description,
                "-14",
                string(R.string.tonic_status_out_of_tune),
            ),
        ).assertExists()
    }

    @Test
    fun `detecting_state_with_major_chord_shows_major_quality`() {
        setTonicContent(
            TonicUiState(
                isListening = true,
                permission = PermissionStatusUi.GRANTED,
                note = inTuneNote(),
                chord = ChordUi(
                    symbol = "C",
                    quality = ChordQualityUi.MAJOR,
                    confidencePercent = 91,
                ),
                inputLevel = 0.35f,
            ),
        )

        compose.onNodeWithText("C").assertExists()
        compose.onNodeWithText(string(R.string.tonic_chord_quality_major)).assertExists()
        compose.onNodeWithText(string(R.string.tonic_confidence_format, 91)).assertExists()
    }

    // --- Error and permission states ----------------------------------------

    @Test
    fun `error_state_shows_message_and_Retry_forwards_RetryClicked`() {
        val events = setTonicContent(
            TonicUiState(
                isListening = false,
                permission = PermissionStatusUi.GRANTED,
                error = UiText.Resource(R.string.tonic_error_audio_unavailable),
            ),
        )

        compose.onNodeWithText(string(R.string.tonic_error_title)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_error_audio_unavailable)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_retry_action))
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEvents(events, listOf(TonicUiEvent.RetryClicked))
    }

    @Test
    fun `permanently_denied_permission_shows_Open_settings_action_and_forwards_OpenSettingsClicked`() {
        val events = setTonicContent(
            TonicUiState(
                isListening = false,
                permission = PermissionStatusUi.DENIED_PERMANENTLY,
            ),
        )

        compose.onNodeWithText(string(R.string.tonic_permission_permanently_denied_title))
            .assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_permission_permanently_denied_message))
            .assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_open_settings_action))
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEvents(events, listOf(TonicUiEvent.OpenSettingsClicked))
        // Screen stays usable: the primary Listen button is still present.
        compose.onNodeWithText(string(R.string.tonic_listen_action)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `denied_permission_with_can_ask_again_shows_explanation_without_settings_action`() {
        setTonicContent(
            TonicUiState(
                isListening = false,
                permission = PermissionStatusUi.DENIED_CAN_ASK_AGAIN,
            ),
        )

        compose.onNodeWithText(string(R.string.tonic_permission_denied_title)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_permission_denied_message)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_open_settings_action)).assertDoesNotExist()
        compose.onNodeWithText(string(R.string.tonic_listen_action)).performScrollTo().assertIsDisplayed()
    }

    // --- A4 reference stepper -----------------------------------------------

    @Test
    fun `A4_stepper_shows_reference_value_and_forwards_increase_and_decrease_events`() {
        val events = setTonicContent(
            TonicUiState(
                isListening = false,
                permission = PermissionStatusUi.GRANTED,
                referenceA4Hz = 440,
            ),
        )

        compose.onNodeWithText(string(R.string.tonic_reference_title)).assertExists()
        compose.onNodeWithText(string(R.string.tonic_reference_value_format, 440)).assertExists()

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
    fun `A4_stepper_disables_decrease_at_415_and_increase_remains_enabled`() {
        val events = setTonicContent(
            TonicUiState(
                isListening = false,
                permission = PermissionStatusUi.GRANTED,
                referenceA4Hz = 415,
            ),
        )

        compose.onNodeWithText(string(R.string.tonic_reference_value_format, 415)).assertExists()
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
    fun `A4_stepper_disables_increase_at_466_and_decrease_remains_enabled`() {
        val events = setTonicContent(
            TonicUiState(
                isListening = false,
                permission = PermissionStatusUi.GRANTED,
                referenceA4Hz = 466,
            ),
        )

        compose.onNodeWithText(string(R.string.tonic_reference_value_format, 466)).assertExists()
        compose.onNodeWithContentDescription(string(R.string.tonic_reference_increase_description))
            .performScrollTo()
            .assertIsNotEnabled()
        compose.onNodeWithContentDescription(string(R.string.tonic_reference_decrease_description))
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        assertEvents(events, listOf(TonicUiEvent.DecreaseReferenceClicked))
    }

    // --- Theme and font scale -----------------------------------------------

    @Test
    fun `dark_theme_renders_detecting_state`() {
        setTonicContent(
            state = TonicUiState(
                isListening = true,
                permission = PermissionStatusUi.GRANTED,
                note = inTuneNote(),
                chord = ChordUi("C", ChordQualityUi.MAJOR, 90),
                inputLevel = 0.5f,
            ),
            darkTheme = true,
        )

        compose.onNodeWithText("A").assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_status_in_tune)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_stop_action))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `view_remains_usable_at_1_3x_font_scale`() {
        setTonicContent(
            state = TonicUiState(
                isListening = true,
                permission = PermissionStatusUi.GRANTED,
                note = outOfTuneNote(),
                chord = ChordUi("F#m", ChordQualityUi.MINOR, 70),
                inputLevel = 0.5f,
            ),
            fontScale = 1.3f,
        )

        compose.onNodeWithText("F#").assertExists()
        compose.onNodeWithText(string(R.string.tonic_stop_action))
            .performScrollTo()
            .assertIsDisplayed()
    }
}
