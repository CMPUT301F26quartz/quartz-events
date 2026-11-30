package com.example.quartzevents.Messaging

import com.example.quartzevents.Classes.Lottery
import com.example.quartzevents.Classes.Notification
import com.example.quartzevents.Classes.Reservation
import com.google.firebase.Timestamp

/** The reservation document is the receipt, including after a later cancellation. */
internal fun Reservation.confirmationNotice(id: String): Notification? {
    if (entrantId.isBlank() || (status != "confirmed" && status != "cancelled")) return null
    val party = if (guests == 1) "1 guest" else "$guests guests"
    return Notification("system", entrantId, "Reservation $id was confirmed for $party, $startDate to $endDate.").apply {
        documentId = "reservation/$id"
        reservationId = id
        kind = "reservation_confirmed"
        title = "Reservation confirmed"
        senderName = "Quartz Events"
        receiverName = entrantName
        if (createdAt > 0) sentAt = Timestamp(createdAt / 1000, (createdAt % 1000).toInt() * 1_000_000)
    }
}

/**
 * Builds winner, non-winner, and organizer notices from the saved draw outcome.
 *
 * @param inboxUid The account receiving a personal notice, or null for the complete admin log.
 */
internal fun drawNotices(id: String, name: String, owner: String?, entrants: Set<String>,
                         winners: Set<String>, drawnAt: Timestamp?, inboxUid: String?): List<Notification> {
    val draw = Lottery(name = name)
    val recipients = if (inboxUid == null) entrants + winners + listOfNotNull(owner) else setOf(inboxUid)
    return recipients.mapNotNull { uid ->
        val notice = when (uid) {
            owner -> Notification("system", uid, "The draw for $name is complete.").apply { kind = "draw_complete" }
            in winners -> draw.getWinNotif(uid, "system").apply { kind = "lottery_won" }
            in entrants -> draw.getLoseNotif(uid, "system").apply { kind = "lottery_lost" }
            else -> return@mapNotNull null
        }
        notice.apply {
            documentId = if (inboxUid == null) "draw/$id/$uid" else "draw/$id"
            title = name
            senderName = "Quartz Events"
            sentAt = drawnAt
        }
    }
}
