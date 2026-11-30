package com.example.quartzevents

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.quartzevents.EntrantFunctions.CampsiteDetailsContent
import com.example.quartzevents.EntrantFunctions.CampsiteFilters
import com.example.quartzevents.EntrantFunctions.CampsiteInfo
import com.example.quartzevents.EntrantFunctions.EntrantFilterScreen
import com.example.quartzevents.EntrantFunctions.EntrantHomeScreen
import com.example.quartzevents.EntrantFunctions.EntrantSearchResultsScreen
import com.example.quartzevents.EntrantFunctions.EntrantSearchScreen
import com.example.quartzevents.EntrantFunctions.MakeReservationScreen
import com.example.quartzevents.EntrantFunctions.MyReservationsScreen
import com.example.quartzevents.EntrantFunctions.campsiteIdFromLink
import com.example.quartzevents.model.UserProfile
import com.example.quartzevents.Classes.Message
import com.example.quartzevents.Classes.Lottery
import com.example.quartzevents.Messaging.ComposeMail
import com.example.quartzevents.Messaging.InboxButton
import com.example.quartzevents.qr.ShowCampsiteQrButton
import com.example.quartzevents.ui.theme.QuartzEventsTheme
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.quartzevents.EntrantFunctions.PoliciesScreen
import com.example.quartzevents.EntrantFunctions.EntrantSettingsScreen
import com.example.quartzevents.EntrantFunctions.RatingReviewSection
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier

/** Entrant interactions for campsite search, promotional codes, and the mailbox. */
@RunWith(AndroidJUnit4::class)
class EntrantUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun my_lotteries_shows_only_current_memberships_and_updates_when_they_end() {
        val open = Lottery(id = "one", name = "Pine draw", entrants = mutableListOf("me"))
        val complete = Lottery(id = "two", name = "Lake draw", entrants = mutableListOf("me"), drawComplete = true)
        val other = Lottery(id = "three", name = "Other draw", entrants = mutableListOf("other"))
        val draws = mutableStateOf(listOf(open, complete, other))
        composeTestRule.setContent {
            QuartzEventsTheme {
                EntrantHomeScreen(UserProfile(uid = "me"), {}, {}, {}, {}, {}, {}, draws.value, false, null)
            }
        }
        composeTestRule.onNodeWithText("Pine draw").assertDoesNotExist()
        composeTestRule.onNodeWithText("My Lotteries").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Other draw").assertDoesNotExist()
        for (name in listOf("Pine draw", "Lake draw")) {
            composeTestRule.onNodeWithText(name).performScrollTo().performClick()
            composeTestRule.onNodeWithText("My Lotteries").assertDoesNotExist()
            androidx.test.espresso.Espresso.pressBack()
            composeTestRule.onNodeWithText(name).assertExists()
        }
        composeTestRule.runOnIdle { draws.value = listOf(other) }
        composeTestRule.onNodeWithText("You haven’t joined any lotteries yet.").assertExists()
    }

    @Test
    fun reservation_pages_support_back_navigation_and_history_tabs() {
        val showForm = mutableStateOf(true)
        var returned = false
        composeTestRule.setContent {
            QuartzEventsTheme {
                if (showForm.value) MakeReservationScreen(onBack = { showForm.value = false }, onReservationCreated = {})
                else MyReservationsScreen(onBack = { returned = true })
            }
        }
        composeTestRule.onNodeWithText("Make Reservation").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.onNodeWithText("My Reservations").assertIsDisplayed()
        composeTestRule.onNodeWithText("Active").assertIsSelected()
        composeTestRule.onNodeWithText("Past / Cancelled").performClick().assertIsSelected()
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.runOnIdle { assertTrue(returned) }
    }

    @Test
    fun mailbox_button_opens_inbox_and_only_marks_unread_messages() {
        val unread = mutableStateOf(true)
        var opened = false
        composeTestRule.setContent {
            QuartzEventsTheme { InboxButton(unread.value) { opened = true } }
        }
        val button = composeTestRule.onNodeWithContentDescription("Messages")
        val newMessages = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "New messages")
        button.assert(newMessages).performClick()
        composeTestRule.runOnIdle {
            assertTrue(opened)
            unread.value = false
        }
        button.assertIsDisplayed().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun reservation_reply_shows_contact_and_requires_a_nonblank_message() {
        val original = Message("direct", "owner", "entrant", "Which night works?").apply {
            senderName = "Pine Owner"
            reservationId = "R1"
        }
        composeTestRule.setContent {
            QuartzEventsTheme { ComposeMail("entrant", false, original, {}, {}, {}) }
        }
        composeTestRule.onNodeWithText("To Pine Owner").assertExists()
        composeTestRule.onNodeWithText(original.message).assertExists()
        val send = composeTestRule.onNodeWithText("Send")
        send.assertIsNotEnabled()
        composeTestRule.onNodeWithText("Message").performTextInput("   ")
        send.assertIsNotEnabled()
        composeTestRule.onNodeWithText("Message").performTextInput("Friday")
        send.assertIsEnabled()
    }

    @Test
    fun campsite_link_rejects_unrelated_links_and_nested_document_paths() {
        for (link in listOf("https://campsite/pine", "quartz://lottery/pine",
            "quartz://campsite/pine/extra", "quartz://campsite/pine%2Fextra")) {
            assertNull(link, campsiteIdFromLink(link))
        }
    }

    @Test
    fun navigate_to_filters_apply_and_return_to_search() {
        val profile = UserProfile("tester","TestEntrant","test@gmail.com","Entrant","Test","752-789-4168","",true)
        composeTestRule.setContent {
            QuartzEventsTheme { EntrantSearchScreen(profile = UserProfile(uid = "test-entrant"), onAcceptWin = {}, onBack = {}) }
        }

        composeTestRule.onNodeWithText("Scan QR Code").assertIsDisplayed()
        composeTestRule.onNodeWithTag("campsiteSearchInput").performTextInput("Pine")
        composeTestRule.onNodeWithText("Filters").performClick()
        composeTestRule.onNodeWithText("Filter Campsites").assertExists()
        composeTestRule.onNodeWithText("Select dates").assertExists()

        composeTestRule.onNodeWithTag("locationInput").performTextInput("Alberta")
        composeTestRule.onNodeWithTag("guestInput").performScrollTo().performTextInput("2")
        composeTestRule.onNodeWithText("Apply Filters").performClick()

        composeTestRule.onNodeWithText("Search Results").assertExists()
        composeTestRule.onNodeWithText("Alberta · Guests: 2").assertExists()
        composeTestRule.onNodeWithText("Back to Search").performSemanticsAction(SemanticsActions.OnClick)
        composeTestRule.onNodeWithText("Find a Campsite").assertExists()
        composeTestRule.onNodeWithTag("campsiteSearchInput").assertTextContains("Pine")
    }

    @Test
    fun reset_filters_clears_location_and_guests() {
        var appliedFilters: CampsiteFilters? = null
        composeTestRule.setContent {
            QuartzEventsTheme {
                EntrantFilterScreen(CampsiteFilters("Alberta", 2, "2099-07-01", "2099-07-03"), {}, { appliedFilters = it })
            }
        }

        composeTestRule.onNodeWithText("Reset").performClick()
        composeTestRule.onNodeWithText("Apply Filters").performClick()
        composeTestRule.runOnIdle { assertEquals(CampsiteFilters(), appliedFilters) }
    }

    @Test
    fun stay_dates_require_both_dates_and_apply_with_guest_count() {
        var applied: CampsiteFilters? = null
        composeTestRule.setContent {
            QuartzEventsTheme { EntrantFilterScreen(CampsiteFilters(guests = 2), {}, { applied = it }) }
        }
        composeTestRule.onNodeWithText("Select dates").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Check-in").performTextInput("2099-07-01")
        composeTestRule.onNodeWithText("Done").assertIsNotEnabled()
        composeTestRule.onNodeWithText("Check-out").performTextInput("2099-07-03")
        composeTestRule.onNodeWithText("Done").performClick()
        composeTestRule.onNodeWithText("Apply Filters").performClick()
        composeTestRule.runOnIdle { assertEquals(CampsiteFilters("", 2, "2099-07-01", "2099-07-03"), applied) }
    }

    @Test
    fun results_show_summary_and_select_campsite() {
        val campsite = CampsiteInfo("pine", "Pine Ridge Campground", "Hinton, Alberta", 8, 4.5)
        var selectedId = ""
        composeTestRule.setContent {
            QuartzEventsTheme {
                EntrantSearchResultsScreen("Pine", CampsiteFilters(), listOf(campsite), false, null,
                    onRetry = {}, onBack = {}, onCampsiteClick = { selectedId = it })
            }
        }

        composeTestRule.onNodeWithText("1 campsite found").assertExists()
        composeTestRule.onNodeWithText("Hinton, Alberta · Up to 8 guests").assertExists()
        composeTestRule.onNodeWithText("★ 4.5 / 5").assertExists()
        composeTestRule.onNodeWithText("Pine Ridge Campground").performClick()
        composeTestRule.runOnIdle { assertEquals("pine", selectedId) }
    }

    @Test
    fun results_without_matches_show_message() {
        val campsite = CampsiteInfo("pine", "Pine Ridge Campground", "Hinton, Alberta", 8)
        composeTestRule.setContent {
            QuartzEventsTheme {
                EntrantSearchResultsScreen("Cedar", CampsiteFilters(), listOf(campsite), false, null, {}, {}, {})
            }
        }

        composeTestRule.onNodeWithText("0 campsites found").assertExists()
        composeTestRule.onNodeWithText("No campsites match. Try another name, location or guest count.").assertExists()
    }

    @Test
    fun details_show_campsite_information() {
        val campsite = CampsiteInfo("pine", "Pine Ridge Campground", "Hinton, Alberta", 8,
            description = "Drinking water and picnic tables.", rules = "Quiet hours begin at 10 pm.")
        composeTestRule.setContent {
            QuartzEventsTheme { CampsiteDetailsContent(campsite, onClick = {}) }
        }

        composeTestRule.onNodeWithText("Pine Ridge Campground").assertExists()
        composeTestRule.onNodeWithText("Hinton, Alberta").assertExists()
        composeTestRule.onNodeWithText("Maximum occupancy: 8 guests").assertExists()
        composeTestRule.onNodeWithText("Drinking water and picnic tables.").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Quiet hours begin at 10 pm.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun displayed_qr_codes_open_their_respective_campsites() {
        val campsiteId = mutableStateOf("pine")
        composeTestRule.setContent {
            QuartzEventsTheme { ShowCampsiteQrButton(campsiteId.value, "Test Camp") }
        }

        for (id in listOf("pine", "Lake #2")) {
            composeTestRule.runOnIdle { campsiteId.value = id }
            composeTestRule.onNodeWithText("Show QR Code").performClick()
            val image = composeTestRule.onNodeWithContentDescription("QR code for Test Camp")
                .captureToImage().toPixelMap()
            val pixels = IntArray(image.width * image.height) { i ->
                image[i % image.width, i / image.width].toArgb()
            }
            val source = RGBLuminanceSource(image.width, image.height, pixels)
            val link = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source))).text
            assertEquals(id, campsiteIdFromLink(link))
            composeTestRule.onNodeWithContentDescription("Back").performClick()
        }
    }

    @Test
    fun campsite_link_returns_document_id() {
        val id = campsiteIdFromLink("quartz://campsite/pine")

        assertEquals("pine", id)
    }

    @Test
    fun campsite_link_without_id_returns_null() {
        val id = campsiteIdFromLink("quartz://campsite/")

        assertNull(id)
    }

    @Test
    fun policies_screen_displays_guidelines_and_returns_back() {
        var wentBack = false

        composeTestRule.setContent {
            QuartzEventsTheme {
                PoliciesScreen(onBack = { wentBack = true })
            }
        }

        composeTestRule.onNodeWithText("App Policies & Guidelines")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Respect campsite rules", substring = true
        ).assertExists()

        composeTestRule.onNodeWithText("Back").performClick()

        composeTestRule.runOnIdle {
            assertTrue(wentBack)
        }

    }

    @Test
    fun delete_profile_opens_confirmation_dailog() {
        composeTestRule.setContent {
            QuartzEventsTheme {
                EntrantSettingsScreen(
                    profile = UserProfile(name = "Alex"),
                    onBack = {},
                    onDeleted = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Delete Profile")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText("Permanently delete your account?")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").performClick()

        composeTestRule.onNodeWithText("Permanently delete your account?")
            .assertDoesNotExist()
    }

    @Test
    fun delete_profile_requires_password() {
        composeTestRule.setContent {
            QuartzEventsTheme {
                EntrantSettingsScreen(
                    profile = UserProfile(name = "Alex"),
                    onBack = {},
                    onDeleted = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Delete Profile")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText("Delete")
            .assertIsNotEnabled()
        composeTestRule.onNodeWithText("Password")
            .performTextInput("camping123")
        composeTestRule.onNodeWithText("Delete")
            .assertIsEnabled()
        composeTestRule.onNodeWithText("Cancel").performClick()
    }

    @Test
    fun submit_rating_requires_star_selection() {
        composeTestRule.setContent {
            QuartzEventsTheme {
                Column(
                    Modifier.verticalScroll(rememberScrollState())
                ) {
                    RatingReviewSection("test-campsite")
                }
            }
        }

        composeTestRule.onNodeWithText("Submit Rating")
            .assertIsNotEnabled()

        composeTestRule.onAllNodesWithText("☆")[3]
            .performScrollTo()
            .performClick()

        composeTestRule.onNodeWithText("Submit Rating")
            .assertIsEnabled()
    }

    @Test
    fun submit_review_requires_nonblank_text() {
        composeTestRule.setContent {
            QuartzEventsTheme {
                Column(
                    Modifier.verticalScroll(rememberScrollState())
                ) {
                    RatingReviewSection("test-campsite")
                }
            }
        }
        composeTestRule.onNodeWithText("Submit Review")
            .assertIsNotEnabled()
        composeTestRule.onNodeWithText("Your review")
            .performScrollTo()
            .performTextInput("   ")
        composeTestRule.onNodeWithText("Submit Review")
            .assertIsNotEnabled()
        composeTestRule.onNodeWithText("Your review")
            .performTextInput("Beautiful campsite")
        composeTestRule.onNodeWithText("Submit Review")
            .assertIsEnabled()
    }
}
