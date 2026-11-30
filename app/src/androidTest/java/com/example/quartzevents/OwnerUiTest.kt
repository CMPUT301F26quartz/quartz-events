package com.example.quartzevents

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.quartzevents.Classes.Campsite
import com.example.quartzevents.Classes.Lottery
import com.example.quartzevents.OwnerFunctions.OwnerHomeScreen
import com.example.quartzevents.model.UserProfile
import com.example.quartzevents.ui.theme.QuartzEventsTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith


// basic UI tests for the owner home screen
@RunWith(AndroidJUnit4::class)
class OwnerUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun ownerHome_displaysTitleAndButtons() {
        val fakeOwner = UserProfile(uid = "123", name = "Owner", role = "owner")
        var logoutClicked = false

        composeTestRule.setContent {
            QuartzEventsTheme {
                OwnerHomeScreen(
                    profile = fakeOwner,
                    onMessages = {},
                    onAddCampsiteClick = {},
                    onViewDetailsClick = {},
                    onViewLotteriesClick = {},
                    onViewReservationsClick = {},
                    onLogout = { logoutClicked = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Owner Home").assertExists()
        composeTestRule.onNodeWithText("Your Campsites").assertExists()
        composeTestRule.onNodeWithText("Add Campsite").assertHasClickAction()
        composeTestRule.onNodeWithText("Lottery List").assertExists()
        composeTestRule.onNodeWithText("View Reservations").assertExists()
        composeTestRule.onNodeWithText("Log Out").assertIsDisplayed().performClick()
        composeTestRule.runOnIdle { assertTrue(logoutClicked) }
    }
}
