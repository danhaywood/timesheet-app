package com.danhaywood.timesheetapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun displaysSampleDay() {
        compose.onNodeWithText("Sample day").assertIsDisplayed()
        compose.onNodeWithText("Friday 18 December 2026").assertIsDisplayed()
        compose.onNodeWithContentDescription("Alpha, 09:00–10:00, Architecture meeting")
            .assertIsDisplayed()
    }
}
