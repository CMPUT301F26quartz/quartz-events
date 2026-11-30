package com.example.quartzevents

import com.example.quartzevents.Classes.Campsite
import com.example.quartzevents.Classes.Reservation
import org.junit.Assert.*
import org.junit.Test

// simple local tests for owner data and reservation logic
class OwnerTest {

    @Test
    fun campsite_hasCorrectName() {
        val campsite = Campsite(
            id = "1",
            name = "Banff Springs",
            location = "Banff",
            maxOccupancy = "4"
        )

        assertEquals("Banff Springs", campsite.name)
        assertEquals("Banff", campsite.location)
    }

    @Test
    fun reservation_isRejectedSuccessfully() {
        val reservation = Reservation(
            id = "r1",
            campsiteId = "1",
            entrantId = "u1",
            entrantName = "Alex",
            startDate = "2027-01-01",
            endDate = "2027-01-03",
            guests = 2,
            status = "confirmed"
        )

        val updatedReservation = reservation.copy(status = "rejected")

        assertEquals("rejected", updatedReservation.status)
    }
}