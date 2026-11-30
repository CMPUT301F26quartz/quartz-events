package com.example.quartzevents

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.quartzevents.AdminFunctions.AdminDashboardScreen
import com.example.quartzevents.AdminFunctions.VarifyRemoveCampsite
import com.example.quartzevents.Classes.Campsite
import com.example.quartzevents.ui.theme.QuartzEventsTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises dashboard actions independently of the Firebase sign-in flow. */
@RunWith(AndroidJUnit4::class)
class AdminTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun openDashboard(onLogout: () -> Unit = {}) {
        compose.setContent { QuartzEventsTheme { AdminDashboardScreen(onLogout) } }
    }

    @Test
    fun manageCampsites_opensListAndReturnsToDashboard() {
        openDashboard()
        compose.onNodeWithTag("Manage Campsites Box").performScrollTo().performClick()
        compose.onNodeWithText("Registered Campsites").assertIsDisplayed()
        compose.onNodeWithText("<").performClick()
        compose.onNodeWithText("Admin Dashboard").assertIsDisplayed()
    }

    @Test
    fun manageProfiles_opensRegisteredProfiles() {
        openDashboard()
        compose.onNodeWithTag("Manage Profiles Box").performScrollTo().performClick()
        compose.onNodeWithText("Registered Profiles").assertIsDisplayed()
    }

    @Test
    fun activityLogs_switchesBetweenNotificationsAndDirectMessages() {
        openDashboard()
        compose.onNodeWithText("Activity Logs").performScrollTo().performClick()
        compose.onNodeWithText("All Notifications").assertIsDisplayed()
        compose.onNodeWithText("Direct Messages").performClick()
        compose.onNodeWithText("All Direct Messages").assertIsDisplayed()
        compose.onNodeWithText("Notifications").performClick()
        compose.onNodeWithText("All Notifications").assertIsDisplayed()
    }

    @Test
    fun cancelCampsiteRemoval_doesNotRequestDeletion() {
        var confirmed = false
        var cancelled = false
        compose.setContent {
            QuartzEventsTheme {
                VarifyRemoveCampsite(Campsite(name = "Pine Lake"),
                    confirm = { confirmed = true }, cancel = { cancelled = true })
            }
        }
        compose.onNodeWithText("Pine Lake", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle {
            assertTrue(cancelled)
            assertFalse(confirmed)
        }
    }

    @Test
    fun logOut_invokesDashboardCallback() {
        var logoutRequested = false
        openDashboard { logoutRequested = true }
        compose.onNodeWithTag("AdminLogOut").assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(logoutRequested) }
    }
}
