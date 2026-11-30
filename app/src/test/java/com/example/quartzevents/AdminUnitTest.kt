package com.example.quartzevents

import com.example.quartzevents.Classes.Admin
import com.example.quartzevents.Messaging.drawNotices
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Test

class AdminUnitTest {
    @Test
    fun adminProfile_keepsIdentityAndAssignsAdminRole() {
        val admin = Admin(email = "admin@example.com", name = "Sam", uid = "admin-1")

        assertEquals("admin-1", admin.uid)
        assertEquals("Sam", admin.name)
        assertEquals("admin@example.com", admin.email)
        assertEquals("admin", admin.role)
    }

    @Test
    fun drawLog_hasOneDatedEntryPerRecipient() {
        val drawnAt = Timestamp(100L, 0)
        val log = drawNotices("L1", "Pine", "owner", setOf("alex", "sam"), setOf("alex"),
            drawnAt, inboxUid = null)

        assertEquals(3, log.size)
        assertEquals(setOf("draw/L1/alex", "draw/L1/sam", "draw/L1/owner"),
            log.map { it.documentId }.toSet())
        log.forEach { assertEquals(drawnAt, it.sentAt) }
    }

    @Test
    fun drawLog_withoutEntrants_recordsOnlyTheOwnerNotice() {
        val entry = drawNotices("L2", "Lake", "owner", emptySet(), emptySet(),
            drawnAt = null, inboxUid = null).single()

        assertEquals("owner", entry.receiverId)
        assertEquals("draw_complete", entry.kind)
    }

    @Test
    fun drawLog_sameRecipientInTwoDrawsKeepsBothEntries() {
        val entries = listOf("L1", "L2").map { drawId ->
            drawNotices(drawId, "Pine", "owner", setOf("alex"), setOf("alex"),
                drawnAt = null, inboxUid = null).single { it.receiverId == "alex" }
        }

        assertEquals(setOf("draw/L1/alex", "draw/L2/alex"), entries.map { it.documentId }.toSet())
    }
}
