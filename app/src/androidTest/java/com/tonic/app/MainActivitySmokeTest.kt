package com.tonic.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app_starts_with_koin_navigation_and_tonic_screen_rendered`() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        compose.onNodeWithText(context.getString(R.string.app_name)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.tonic_subtitle)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.tonic_listen_action))
            .performScrollTo()
            .assertIsDisplayed()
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

        compose.onNodeWithText(context.getString(R.string.tonic_subtitle))
            .assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.tonic_settings_title))
            .assertDoesNotExist()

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
    }
}
