package com.tonic.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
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
}
