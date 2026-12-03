package com.featureback.app.presentation.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.featureback.app.MainActivity
import org.junit.Rule
import org.junit.Test

class FeatureBackNavigationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun dashboard_displaysWelcomeDeviceInfoAndFeatureCategories() {
        composeTestRule.onNodeWithText("Welcome to FeatureBack").assertIsDisplayed()
        composeTestRule.onNodeWithText("Your OS. Your preferred features.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Device Environment").assertIsDisplayed()
        composeTestRule.onNodeWithText("Manufacturer").assertIsDisplayed()
        composeTestRule.onNodeWithText("Device Model").assertIsDisplayed()
        composeTestRule.onNodeWithText("Android Version").assertIsDisplayed()
        composeTestRule.onNodeWithText("API Level").assertIsDisplayed()

        composeTestRule.onNodeWithText("Camera Restoration").assertExists()
        composeTestRule.onNodeWithText("Launcher Restoration").assertExists()
        composeTestRule.onNodeWithText("Gallery Restoration").assertExists()
        composeTestRule.onNodeWithText("Battery Experience").assertExists()
    }

    @Test
    fun bottomNavigation_switchesBetweenAllTabs() {
        composeTestRule.onNodeWithText("Features").performClick()
        composeTestRule.onNodeWithText("Feature Catalogue").assertIsDisplayed()

        composeTestRule.onNodeWithText("Compat").performClick()
        composeTestRule.onNodeWithText("Device Diagnostics").assertIsDisplayed()

        composeTestRule.onNodeWithText("Device").performClick()
        composeTestRule.onNodeWithText("Device Profile").assertIsDisplayed()

        composeTestRule.onNodeWithText("Settings").performClick()
        composeTestRule.onNodeWithText("Architecture Principles").assertIsDisplayed()

        composeTestRule.onNodeWithText("Home").performClick()
        composeTestRule.onNodeWithText("Welcome to FeatureBack").assertIsDisplayed()
    }

    @Test
    fun diagnosticsTab_completesScanAndOpensDetailSheet() {
        composeTestRule.onNodeWithText("Compat").performClick()
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule
                .onAllNodesWithText("Compatibility Overview")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithText("Compatibility Overview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Scan Device").assertIsDisplayed()

        composeTestRule.onAllNodesWithText("Camera Restoration").onFirst().performClick()
        composeTestRule.onNodeWithText("Why It Has This Status").assertIsDisplayed()
        composeTestRule.onNodeWithText("Known Limitations").assertIsDisplayed()
    }
}
