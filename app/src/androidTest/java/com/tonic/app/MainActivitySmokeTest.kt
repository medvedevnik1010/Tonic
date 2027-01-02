package com.tonic.app

import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.tonic.app.feature.tonic.presentation.model.PermissionStatusUi
import com.tonic.app.feature.tonic.presentation.viewmodel.TonicViewModel
import org.junit.Assert.assertEquals
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    companion object {
        /**
         * The app now requests RECORD_AUDIO and starts listening automatically on first
         * foreground activation. Granting it up front keeps the system permission dialog from
         * interfering with the Compose smoke tests.
         */
        @JvmStatic
        @BeforeClass
        fun grantRecordAudioPermission() {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            val packageName = instrumentation.targetContext.packageName
            val descriptor = instrumentation.uiAutomation
                .executeShellCommand("pm grant $packageName android.permission.RECORD_AUDIO")
            ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { stream ->
                while (stream.read() != -1) {
                    // Block until the shell command finishes.
                }
            }
        }
    }

    @Test
    fun `app_starts_with_koin_navigation_and_tonic_header_rendered`() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val wordmark = context.getString(R.string.tonic_wordmark)
        assertEquals("tonic", wordmark)
        assertEquals("tonic", wordmark.lowercase())

        compose.onNodeWithText(wordmark).assertIsDisplayed()
        compose.onNodeWithContentDescription(
            context.getString(R.string.tonic_settings_open_description),
        ).assertIsDisplayed()
    }

    @Test
    fun `settings_icon_opens_settings_screen_and_back_returns_to_main_screen`() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        compose.onNodeWithContentDescription(
            context.getString(R.string.tonic_settings_open_description),
        )
            .assertIsDisplayed()
            .performClick()
        compose.waitForIdle()

        compose.onNodeWithText(context.getString(R.string.tonic_settings_title))
            .assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.tonic_reference_title))
            .assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.tonic_reference_value_format, 440))
            .assertIsDisplayed()

        compose.onNodeWithContentDescription(
            context.getString(R.string.tonic_settings_back_description),
        )
            .assertIsDisplayed()
            .performClick()
        compose.waitForIdle()

        compose.onNodeWithText(context.getString(R.string.tonic_settings_title))
            .assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.tonic_wordmark))
            .assertIsDisplayed()

        // Reopening settings after back proves SettingsScreenClosed cleared the navigation guard.
        compose.onNodeWithContentDescription(
            context.getString(R.string.tonic_settings_open_description),
        )
            .assertIsDisplayed()
            .performClick()
        compose.waitForIdle()

        compose.onNodeWithText(context.getString(R.string.tonic_settings_title))
            .assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.tonic_reference_value_format, 440))
            .assertIsDisplayed()

        // Changing the A4 reference must survive navigating back to the tuner and reopening
        // settings because both destinations share the activity-scoped ViewModel.
        compose.onNodeWithContentDescription(
            context.getString(R.string.tonic_reference_increase_description),
        )
            .assertIsDisplayed()
            .performClick()
        compose.waitForIdle()
        compose.onNodeWithText(context.getString(R.string.tonic_reference_value_format, 441))
            .assertIsDisplayed()

        compose.onNodeWithContentDescription(
            context.getString(R.string.tonic_settings_back_description),
        )
            .assertIsDisplayed()
            .performClick()
        compose.waitForIdle()
        compose.onNodeWithText(context.getString(R.string.tonic_wordmark))
            .assertIsDisplayed()

        compose.onNodeWithContentDescription(
            context.getString(R.string.tonic_settings_open_description),
        )
            .assertIsDisplayed()
            .performClick()
        compose.waitForIdle()
        compose.onNodeWithText(context.getString(R.string.tonic_reference_value_format, 441))
            .assertIsDisplayed()
    }

    @Test
    fun lifecycle_observer_stops_capture_on_stop_and_restarts_it_on_resume() {
        compose.waitForIdle()
        val viewModel = ViewModelProvider(compose.activity)[TonicViewModel::class.java]

        // The activity is resumed with RECORD_AUDIO granted, so AppNavGraph's lifecycle
        // observer has activated the shared ViewModel and capture is listening.
        compose.waitUntil(5_000) {
            viewModel.state.value.permission == PermissionStatusUi.GRANTED &&
                viewModel.state.value.isListening
        }

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.waitUntil(5_000) {
            !viewModel.state.value.isListening
        }

        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitUntil(5_000) {
            viewModel.state.value.isListening
        }
    }
}
