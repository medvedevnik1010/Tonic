package com.tonic.app.feature.tonic.presentation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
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
    fun `idle_state_renders_wordmark_idle_hint_chord_card_and_only_settings_action`() {
        val events = setTonicContent(TonicUiState(permission = PermissionStatusUi.UNKNOWN))

        compose.onNodeWithText(string(R.string.tonic_wordmark)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_status_idle)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_idle_hint)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_chord_title)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_chord_none)).assertIsDisplayed()
        compose.onNodeWithContentDescription(string(R.string.tonic_settings_open_description))
            .assertIsDisplayed()

        // No Listen/Stop button: the settings gear is the only clickable control in the normal state.
        compose.onAllNodes(hasClickAction()).assertCountEquals(1)

        compose.onNodeWithContentDescription(string(R.string.tonic_settings_open_description))
            .performClick()
        assertEvents(events, listOf(TonicUiEvent.SettingsMenuClicked))
    }

    @Test
    fun `idle_state_with_granted_permission_shows_no_permission_banner_or_retry_action`() {
        val events = setTonicContent(TonicUiState(permission = PermissionStatusUi.GRANTED))

        compose.onNodeWithText(string(R.string.tonic_idle_hint)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_permission_denied_title)).assertDoesNotExist()
        compose.onNodeWithText(string(R.string.tonic_retry_action)).assertDoesNotExist()
        compose.onNodeWithText(string(R.string.tonic_open_settings_action)).assertDoesNotExist()
        compose.onAllNodes(hasClickAction()).assertCountEquals(1)
        assertEvents(events, emptyList())
    }

    // --- Listening / waiting ------------------------------------------------

    @Test
    fun `waiting_state_shows_listener_hint_no_chord_gauge_input_level_and_only_settings_action`() {
        val events = setTonicContent(
            TonicUiState(
                isListening = true,
                permission = PermissionStatusUi.GRANTED,
                inputLevel = 0.08f,
            ),
        )

        compose.onNodeWithText(string(R.string.tonic_wordmark)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_status_waiting)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_waiting_hint)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_chord_title)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_chord_none)).assertIsDisplayed()
        compose.onNodeWithContentDescription(string(R.string.tonic_gauge_description_empty))
            .assertIsDisplayed()
        compose.onNodeWithContentDescription(string(R.string.tonic_input_level_description, 8))
            .assertIsDisplayed()

        // No Stop button in the waiting state.
        compose.onAllNodes(hasClickAction()).assertCountEquals(1)
        compose.onNodeWithContentDescription(string(R.string.tonic_settings_open_description))
            .assertIsDisplayed()
        assertEvents(events, emptyList())
    }

    // --- Detecting ----------------------------------------------------------

    @Test
    fun `detecting_state_renders_note_frequency_cents_gauge_and_chord_details_without_scrolling`() {
        val events = setTonicContent(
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

        // Normal detecting state fits on screen without scrolling on the reference device.
        compose.onNodeWithText(string(R.string.tonic_chord_title)).assertIsDisplayed()
        compose.onNodeWithText("Am").assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_chord_quality_minor)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_confidence_format, 84)).assertIsDisplayed()

        compose.onNodeWithContentDescription(
            string(
                R.string.tonic_gauge_description,
                "0",
                string(R.string.tonic_status_in_tune),
            ),
        ).assertIsDisplayed()
        compose.onNodeWithContentDescription(string(R.string.tonic_input_level_description, 42))
            .assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_input_level_label)).assertIsDisplayed()

        // No Stop button in the detecting state; only the settings gear is clickable.
        compose.onAllNodes(hasClickAction()).assertCountEquals(1)
        assertEvents(events, emptyList())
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
        compose.onNodeWithText("F#m").assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_confidence_format, 72)).assertIsDisplayed()
        compose.onNodeWithContentDescription(
            string(
                R.string.tonic_gauge_description,
                "-14",
                string(R.string.tonic_status_out_of_tune),
            ),
        ).assertIsDisplayed()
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

        compose.onNodeWithText("C").assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_chord_quality_major)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_confidence_format, 91)).assertIsDisplayed()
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
        // Only Retry and the settings gear are interactive in the error state.
        compose.onAllNodes(hasClickAction()).assertCountEquals(2)
        compose.onNodeWithText(string(R.string.tonic_chord_title)).performScrollTo().assertIsDisplayed()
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
        // Screen stays usable: header actions and chord content remain present.
        compose.onNodeWithContentDescription(string(R.string.tonic_settings_open_description))
            .assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_chord_title)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `denied_permission_with_can_ask_again_shows_explanation_and_Retry_forwards_RetryClicked`() {
        val events = setTonicContent(
            TonicUiState(
                isListening = false,
                permission = PermissionStatusUi.DENIED_CAN_ASK_AGAIN,
            ),
        )

        compose.onNodeWithText(string(R.string.tonic_permission_denied_title)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_permission_denied_message)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_open_settings_action)).assertDoesNotExist()
        compose.onNodeWithText(string(R.string.tonic_retry_action))
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEvents(events, listOf(TonicUiEvent.RetryClicked))
        compose.onNodeWithContentDescription(string(R.string.tonic_settings_open_description))
            .assertIsDisplayed()
    }

    // --- Header and settings entry point ------------------------------------

    @Test
    fun `main_screen_header_shows_lowercase_wordmark_subtitle_hides_A4_stepper_and_settings_icon_forwards_SettingsMenuClicked`() {
        val wordmark = string(R.string.tonic_wordmark)
        assertEquals("tonic", wordmark)
        assertEquals("tonic", wordmark.lowercase())

        val events = setTonicContent(
            TonicUiState(
                isListening = false,
                permission = PermissionStatusUi.GRANTED,
                referenceA4Hz = 442,
            ),
        )

        compose.onNodeWithText(wordmark).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_reference_title)).assertDoesNotExist()
        compose.onNodeWithText(string(R.string.tonic_reference_value_format, 442))
            .assertDoesNotExist()
        compose.onNodeWithText(string(R.string.tonic_reference_range)).assertDoesNotExist()
        compose.onNodeWithContentDescription(string(R.string.tonic_reference_increase_description))
            .assertDoesNotExist()
        compose.onNodeWithContentDescription(string(R.string.tonic_reference_decrease_description))
            .assertDoesNotExist()

        compose.onNodeWithContentDescription(string(R.string.tonic_settings_open_description))
            .assertIsDisplayed()
            .performClick()
        assertEvents(events, listOf(TonicUiEvent.SettingsMenuClicked))
    }

    @Test
    fun `main_screen_settings_icon_is_available_while_listening`() {
        val events = setTonicContent(
            TonicUiState(
                isListening = true,
                permission = PermissionStatusUi.GRANTED,
                note = inTuneNote(),
                inputLevel = 0.4f,
            ),
        )

        compose.onNodeWithContentDescription(string(R.string.tonic_settings_open_description))
            .assertIsDisplayed()
            .performClick()
        assertEvents(events, listOf(TonicUiEvent.SettingsMenuClicked))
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

        compose.onNodeWithText(string(R.string.tonic_wordmark)).assertIsDisplayed()
        compose.onNodeWithText("A").assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_status_in_tune)).assertIsDisplayed()
        compose.onNodeWithText("C").assertIsDisplayed()
        compose.onNodeWithText(string(R.string.tonic_chord_quality_major)).assertIsDisplayed()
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

        compose.onNodeWithText(string(R.string.tonic_wordmark)).assertIsDisplayed()
        compose.onNodeWithText("F#").assertIsDisplayed()
        compose.onNodeWithContentDescription(string(R.string.tonic_settings_open_description))
            .assertIsDisplayed()
        compose.onNodeWithText("F#m")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
