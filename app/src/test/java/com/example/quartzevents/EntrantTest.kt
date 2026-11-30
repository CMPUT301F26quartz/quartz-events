package com.example.quartzevents

import com.example.quartzevents.Classes.Date
import com.example.quartzevents.Classes.Entrant
import com.example.quartzevents.Classes.Lottery
import com.example.quartzevents.Classes.Reservation
import com.example.quartzevents.EntrantFunctions.CampsiteFilters
import com.example.quartzevents.EntrantFunctions.CampsiteInfo
import com.example.quartzevents.EntrantFunctions.filterCampsites
import com.example.quartzevents.EntrantFunctions.validStayDates
import com.example.quartzevents.EntrantFunctions.readCampsite
import com.example.quartzevents.EntrantFunctions.registrationIsOpen
import com.example.quartzevents.EntrantFunctions.toReceiptCsv
import com.example.quartzevents.Messaging.confirmationNotice
import com.example.quartzevents.Messaging.drawNotices
import com.example.quartzevents.Repositories.MessageRepo
import com.example.quartzevents.Repositories.stayNightsAreFree
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import com.example.quartzevents.Classes.Rating
import com.example.quartzevents.Repositories.ReviewRepository

/** Local tests for campsite search, stay dates, notifications, and reservation receipts. */
class EntrantTest {
    private lateinit var entrant: Entrant
    private lateinit var pine: CampsiteInfo
    private lateinit var cedar: CampsiteInfo
    private lateinit var campsites: List<CampsiteInfo>

    private lateinit var lottery: Lottery

    @Before
    fun setUp() {
        entrant = Entrant("alex@example.com", "Alex Chen", "camping123")
        pine = CampsiteInfo("pine", "Pine Ridge Campground", "Hinton, Alberta", maxOccupancy = 8)
        cedar = CampsiteInfo("cedar", "Cedar Creek Campsite", "Edmonton, Alberta", maxOccupancy = 3)
        campsites = listOf(pine, cedar)
        lottery = Lottery(mutableListOf(pine.id),"TestLot","2026-11-01","2026-12-25","2027-06-01","2027-07-31",30,"Test","camping123",mutableListOf<String>(entrant.uid),1,mutableListOf<String>(entrant.uid),false)
    }

    @Test
    fun reservationConfirmation_keepsOriginalReceiptAfterCancellation() {
        val stay = Reservation(entrantId = "entrant", startDate = "2027-07-01", endDate = "2027-07-03",
            guests = 2, createdAt = 123456)
        val confirmation = stay.confirmationNotice("R1")!!
        assertEquals("entrant", confirmation.receiverId)
        assertEquals(123L, confirmation.sentAt!!.seconds)
        assertEquals(456000000, confirmation.sentAt!!.nanoseconds)
        assertTrue(confirmation.message.contains("2 guests"))
        assertEquals(confirmation.documentId, stay.copy(status = "cancelled").confirmationNotice("R1")!!.documentId)
        assertNull(stay.copy(status = "pending").confirmationNotice("R1"))
    }

    @Test
    fun adminDrawLog_matchesEachPersonalInbox() {
        fun notices(uid: String?) = drawNotices("L1", "Pine", "owner", setOf("a", "b"), setOf("a"), null, uid)
        val log = notices(null)
        assertEquals(mapOf("a" to "lottery_won", "b" to "lottery_lost", "owner" to "draw_complete"),
            log.associate { it.receiverId to it.kind })
        for (entry in log) assertEquals(entry.message, notices(entry.receiverId).single().message)
        assertTrue(notices("unrelated").isEmpty())
    }

    @Test
    fun drawNotice_declinedWinner_keepsWinInInboxAndAdminLog() {
        val winners = MessageRepo.resultWinnerIds(listOf("alex"), emptyList<String>())
        val remainingEntrants = setOf("sam")
        val inbox = drawNotices("L1", "Pine", "owner", remainingEntrants, winners, null, "alex").single()
        val admin = drawNotices("L1", "Pine", "owner", remainingEntrants, winners, null, null)

        assertEquals("lottery_won", inbox.kind)
        assertEquals("draw/L1", inbox.documentId)
        assertEquals(inbox.message, admin.single { it.receiverId == "alex" }.message)
    }

    @Test
    fun resultWinnerIds_missingSnapshot_usesLegacyWinnersButHonorsEmptySnapshot() {
        val legacy = listOf("alex", mapOf("uid" to "sam"), "alex")

        assertEquals(setOf("alex", "sam"), MessageRepo.resultWinnerIds(null, legacy))
        assertTrue(MessageRepo.resultWinnerIds(emptyList<String>(), legacy).isEmpty())
    }

    @Test
    fun reservationConfirmation_linksToSourceReservationAndSkipsMissingRecipient() {
        val stay = Reservation(entrantId = "alex", guests = 1)
        val notice = stay.confirmationNotice("R2")!!

        assertEquals("R2", notice.reservationId)
        assertEquals("reservation/R2", notice.documentId)
        assertTrue(notice.message.contains("1 guest,"))
        assertNull(stay.copy(entrantId = "").confirmationNotice("R2"))
    }

    @Test
    fun stayNightsAreFree_blocksCheckInAndMiddleNightsButAllowsAdjacentBookings() {
        val start = "2027-07-10"
        val end = "2027-07-12"
        assertFalse(stayNightsAreFree(setOf(start), start, end))
        assertFalse(stayNightsAreFree(setOf("2027-07-11"), start, end))
        assertTrue(stayNightsAreFree(setOf("2027-07-09", end), start, end))
    }

    @Test
    fun reservationCsv_exportsOneBookingAndEscapesItsFields() {
        val stay = Reservation(id = "R1", campsiteId = "Lake, \"North\"", startDate = "2027-07-01",
            endDate = "2027-07-03", guests = 2, status = "confirmed")
        assertEquals("Reservation ID,Campsite ID,Check-in,Check-out,Guests,Status\r\n" +
            "\"R1\",\"Lake, \"\"North\"\"\",\"2027-07-01\",\"2027-07-03\",\"2\",\"confirmed\"\r\n", stay.toReceiptCsv())
    }

    @Test
    fun userType_newEntrant_returnsEntrant() {
        assertEquals("entrant", entrant.role)
    }

    @Test
    fun notificationsOn_newEntrant_isTrue() {
        assertTrue(entrant.notificationsOn)
    }

    @Test
    fun isValidDate_validLeapDay_returnsTrue() {
        val date = Date("2028-02-29")

        assertTrue(date.isValidDate())
    }

    @Test
    fun isValidDate_invalidLeapDay_returnsFalse() {
        val date = Date("2027-02-29")

        assertFalse(date.isValidDate())
    }

    @Test
    fun isBefore_earlierDate_returnsTrue() {
        val checkIn = Date("2027-07-10")
        val checkOut = Date("2027-07-12")

        assertTrue(checkIn.isBefore(checkOut))
    }

    @Test
    fun filterCampsites_nameHasCapitalLettersAndSpaces_returnsMatchingCampsite() {
        val results = filterCampsites(campsites, "  PINE  ", CampsiteFilters())

        assertEquals(listOf(pine), results)
    }

    @Test
    fun filterCampsites_matchingLocation_returnsMatchingCampsite() {
        val filters = CampsiteFilters(location = "edmonton")

        val results = filterCampsites(campsites, "", filters)

        assertEquals(listOf(cedar), results)
    }

    @Test
    fun filterCampsites_emptySearch_returnsAllCampsites() {
        val results = filterCampsites(campsites, "", CampsiteFilters())

        assertEquals(listOf(cedar, pine), results)
    }

    @Test
    fun filterCampsites_unknownName_returnsNoCampsites() {
        val results = filterCampsites(campsites, "Mountain Meadow", CampsiteFilters())

        assertTrue(results.isEmpty())
    }

    @Test
    fun filterCampsites_guestsEqualCapacity_returnsCampsite() {
        val filters = CampsiteFilters(guests = 8)

        val results = filterCampsites(campsites, "", filters)

        assertEquals(listOf(pine), results)
    }

    @Test
    fun filterCampsites_guestsExceedCapacity_returnsNoCampsites() {
        val filters = CampsiteFilters(guests = 9)

        val results = filterCampsites(campsites, "", filters)

        assertTrue(results.isEmpty())
    }

    @Test
    fun filterCampsites_combinedFilters_returnsMatchingCampsite() {
        val filters = CampsiteFilters(location = "Alberta", guests = 4)

        val results = filterCampsites(campsites, "pine", filters)

        assertEquals(listOf(pine), results)
    }

    @Test
    fun filterCampsites_nameMatchesButLocationDoesNot_returnsNoCampsites() {
        val filters = CampsiteFilters(location = "Edmonton")

        val results = filterCampsites(campsites, "pine", filters)

        assertTrue(results.isEmpty())
    }

    @Test
    fun filterCampsites_emptyList_returnsNoCampsites() {
        val results = filterCampsites(emptyList(), "", CampsiteFilters())

        assertTrue(results.isEmpty())
    }

    @Test
    fun readCampsite_savedFields_returnsCampsiteInformation() {
        val fields = mapOf(
            "name" to "Pine Ridge",
            "location" to "Alberta",
            "capacity" to 8L,
            "rating" to 4.5,
            "price" to 25.0,
            "tags" to listOf("Lake", "Hiking"),
            "availableStart" to "2027-07-01",
            "availableEnd" to "2027-07-31",
            "imageUrl" to "https://example.com/pine.jpg"
        )

        val campsite = readCampsite("pine", fields)

        assertEquals("pine", campsite.id)
        assertEquals("Pine Ridge", campsite.name)
        assertEquals("Alberta", campsite.location)
        assertEquals(8, campsite.maxOccupancy)
        assertEquals(4.5, campsite.rating!!, 0.0)
        assertEquals(25.0, campsite.price!!, 0.0)
        assertEquals("Lake · Hiking", campsite.tags)
        assertEquals("2027-07-01", campsite.availableStart)
        assertEquals("2027-07-31", campsite.availableEnd)
        assertEquals("https://example.com/pine.jpg", campsite.imageUrl)
    }

    @Test
    fun readCampsite_capacity_takesPriorityOverOldField() {
        val campsite = readCampsite("pine", mapOf("capacity" to 8L, "maxOccupancy" to 4L))

        assertEquals(8, campsite.maxOccupancy)
    }

    @Test
    fun readCampsite_oldCapacityField_isSupported() {
        val campsite = readCampsite("pine", mapOf("maxOccupancy" to 4L))

        assertEquals(4, campsite.maxOccupancy)
    }

    @Test
    fun filterCampsites_stayWithinAvailableDates_returnsCampsite() {
        val site = pine.copy(availableStart = "2027-07-01", availableEnd = "2027-07-31")
        val filters = CampsiteFilters(location = "Alberta", guests = 4)

        val results = filterCampsites(listOf(site), "Pine", filters)

        assertEquals(listOf(site), results)
    }

    @Test
    fun filterCampsites_ignoresAvailabilityDates() {
        val datedSite = pine.copy(availableStart = "2020-01-01", availableEnd = "2020-01-03")
        val filters = CampsiteFilters(location = "Alberta", guests = 3)

        assertEquals(listOf(cedar, datedSite), filterCampsites(listOf(datedSite, cedar), "", filters))
    }

    @Test
    fun stayDates_canBeOmittedOrStartTodayButMustIncludeAtLeastOneNight() {
        val today = "2027-07-01"
        assertTrue(validStayDates("", "", today))
        assertTrue(validStayDates(today, "2027-07-02", today))
        assertFalse(validStayDates(today, today, today))
        assertFalse(validStayDates(today, "", today))
        assertFalse(validStayDates("2027-06-30", "2027-07-02", today))
        assertFalse(validStayDates(today, "2027-07-32", today))
    }

    @Test
    fun registrationIsOpen_boundaryDates_areIncluded() {
        assertTrue(registrationIsOpen("2027-07-01", "2027-07-03", "2027-07-01"))
        assertTrue(registrationIsOpen("2027-07-01", "2027-07-03", "2027-07-03"))
        assertFalse(registrationIsOpen("2027-07-01", "2027-07-03", "2027-07-04"))
    }

    @Test
    fun lotteryDoesNotContainCedar() {
        assertTrue(cedar.id !in lottery.campsites)
    }

    @Test
    fun addSiteToLottery() {
        lottery.campsites.add(cedar.id)
        assertTrue(cedar.id in lottery.campsites)
    }

    @Test
    fun lotteryRegistrationAndBookingIsValid() {
        val rStart = Date(lottery.registrationStart)
        val rEnd = Date(lottery.registrationEnd)
        val bStart = Date(lottery.bookingStart)
        val bEnd = Date(lottery.bookingEnd)

        assertTrue(rStart.isValidDate())
        assertTrue(rEnd.isValidDate())
        assertTrue(bStart.isValidDate())
        assertTrue(bEnd.isValidDate())
    }

    @Test
    fun lotteryRegistrationAndBookingStartsAreBeforeEnd() {
        val rStart = Date(lottery.registrationStart)
        val rEnd = Date(lottery.registrationEnd)
        val bStart = Date(lottery.bookingStart)
        val bEnd = Date(lottery.bookingEnd)

        assertTrue(rStart.isBefore(rEnd))
        assertTrue(bStart.isBefore(bEnd))
    }

    @Test
    fun entrantIsInLottery() {
        assertTrue(entrant.uid in lottery.entrants)
    }

    @Test
    fun getWinNotif() {
        val winner = lottery.winners[0]
        val creator = lottery.creatorId

        assertEquals("Congrats! You won the ${lottery.name} lottery!",lottery.getWinNotif(winner,creator!!).message)
    }

    @Test
    fun getLoseNotif() {
        val loser = lottery.entrants[0]
        val creator = lottery.creatorId

        assertEquals("Unfortunately, you did not win the ${lottery.name} lottery. Better Luck next time.",lottery.getLoseNotif(loser,creator!!).message)
    }

    @Test
    fun calculateAverageRating_validRatings_returnsAverage() {
        val repository = ReviewRepository()
        val ratings = listOf(
            Rating(rating = 5),
            Rating(rating = 3),
            Rating(rating = 4)
        )
        assertEquals(4.0, repository.calculateAverageRating(ratings)!!, 0.001)
    }

    @Test
    fun calculateAverageRating_flaggedRating_isIgnored() {
        val repository = ReviewRepository()
        val ratings = listOf(
            Rating(rating = 5),
            Rating(rating = 1, flagged = true),
            Rating(rating = 3)
        )
        assertEquals(4.0, repository.calculateAverageRating(ratings)!!, 0.001)
    }

    @Test
    fun calculateAverageRating_invalidRatings_areIgnored() {
        val repository = ReviewRepository()
        val ratings = listOf(
            Rating(rating = 0),
            Rating(rating = 6),
            Rating(rating = 4)
        )
        assertEquals(4.0, repository.calculateAverageRating(ratings)!!, 0.001)
    }

    @Test
    fun calculateAverageRating_noValidRatings_returnsNull() {
        val repository = ReviewRepository()

        assertNull(repository.calculateAverageRating(emptyList()))

        val ratings = listOf(
            Rating(rating = 5, flagged = true),
            Rating(rating = 0)
        )
        assertNull(repository.calculateAverageRating(ratings))
    }

    @Test
    fun containsProhibitedWords_offensiveReview_returnsTrue() {
        val repository = ReviewRepository()

        assertTrue(repository.containsProhibitedWords("This campsite is shit"))
        assertTrue(repository.containsProhibitedWords("This campsite is SHIT"))
    }

    @Test
    fun containsProhibitedWords_normalReview_returnsFalse() {
        val repository = ReviewRepository()

        assertFalse(repository.containsProhibitedWords("Beautiful and clean campsite"))
    }
}
