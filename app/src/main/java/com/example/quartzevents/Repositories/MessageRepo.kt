package com.example.quartzevents.Repositories

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.quartzevents.Classes.Reservation
import com.example.quartzevents.Messaging.confirmationNotice
import com.example.quartzevents.Messaging.drawNotices
import com.example.quartzevents.Classes.Notification
import com.example.quartzevents.Classes.DirectMessage
import com.example.quartzevents.Classes.Message
import com.google.firebase.Firebase
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Filter
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Transaction
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** A compose-menu target, with its campsite ID when the send requires an owner context. */
internal data class RecipientOption(val id: String, val site: String, val label: String)

/**
 * Observes Firestore messages and derives system notices from completed draws and reservations.
 * Use [mailboxFor] for a personal mailbox and [stopListening] when its screen closes.
 */
class MessageRepo private constructor(messagesRef: Query, inboxUid: String? = null, adminLogs: Boolean = false, private val notificationsEnabled: Boolean = true) {
    /** Observes messages and notification history for the admin log. */
    constructor() : this(Firebase.firestore.collection("messages"), adminLogs = true)

    companion object {
        /** Subscribe only to this user's sent or received messages. */
        fun mailboxFor(uid: String, sent: Boolean, notificationsEnabled: Boolean = true): MessageRepo {
            val field = if (sent) "senderId" else "receiverId"
            return MessageRepo(Firebase.firestore.collection("messages")
                .whereEqualTo(field, uid), inboxUid = if (sent) null else uid, notificationsEnabled = notificationsEnabled)
        }

        /** Reads only the open compose tab, using the signed-in user's scoped queries. */
        internal suspend fun recipientOptions(uid: String, owner: Boolean, kind: String): List<RecipientOption> {
            val db = Firebase.firestore
            val bookings = db.collection("Reservations")
            val sites = db.collection("campsites")
            val options = mutableListOf<RecipientOption>()
            if (!owner) {
                require(kind == "reservation")
                val mine = bookings.whereEqualTo("entrantId", uid).get(Source.SERVER).await()
                val bySite = mine.documents.groupBy { it.getString("campsiteId") }
                for ((siteId, stays) in bySite) {
                    if (siteId.isNullOrBlank() || '/' in siteId) continue
                    val site = sites.document(siteId).get(Source.SERVER).await()
                    val ownerId = site.getString("ownerId")
                    if (ownerId.isNullOrBlank() || ownerId == uid) continue
                    for (stay in stays) options += reservationOption(stay, site)
                }
            } else {
                val mine = sites.whereEqualTo("ownerId", uid).get(Source.SERVER).await()
                for (site in mine.documents) {
                    val name = site.getString("name").orEmpty().ifBlank { site.id }
                    when (kind) {
                        "campsite" -> options += RecipientOption(site.id, site.id, name)
                        "waitlist" -> {
                            val draws = withLotteryAccess(uid, site.id) { lotteriesFor(site) }
                            for (draw in draws) options += RecipientOption(draw.id, site.id,
                                "$name / ${draw.getString("name") ?: draw.id}")
                        }
                        "reservation" -> {
                            val stays = bookings.whereEqualTo("campsiteId", site.id).get(Source.SERVER).await()
                            for (stay in stays) {
                                val entrantId = stay.getString("entrantId")
                                if (entrantId.isNullOrBlank() || entrantId == uid) continue
                                val entrantName = stay.getString("entrantName").orEmpty().ifBlank { "Entrant" }
                                options += reservationOption(stay, site, entrantName)
                            }
                        }
                    }
                }
            }
            return options.sortedBy { it.label.lowercase() }
        }

        private fun reservationOption(stay: DocumentSnapshot, site: DocumentSnapshot, entrantName: String? = null): RecipientOption {
            val campsite = site.getString("name").orEmpty().ifBlank { "Campsite" }
            val start = stay.getString("startDate")?.takeIf { it.isNotBlank() }
            val parts = if (entrantName == null) {
                listOfNotNull(campsite, start, "Campsite owner")
            } else {
                listOfNotNull(entrantName, campsite, start)
            }
            return RecipientOption(stay.id, "", parts.joinToString(" · "))
        }

        private val lotteryAccess = Mutex()

        /** Selects the owned campsite used by Firestore rules for the duration of the query or send. */
        private suspend fun <T> withLotteryAccess(uid: String, siteId: String, action: suspend () -> T): T =
            lotteryAccess.withLock {
                val context = Firebase.firestore.collection("users").document(uid)
                    .collection("messagingContext").document("campsite")
                val selection = mapOf("siteId" to siteId)
                context.set(selection).await()
                try {
                    action()
                } catch (failure: FirebaseFirestoreException) {
                    // A second device using this account may have selected another campsite.
                    if (failure.code != FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                        context.get(Source.SERVER).await().getString("siteId") == siteId) throw failure
                    context.set(selection).await()
                    action()
                }
            }

        private suspend fun lotteriesFor(site: DocumentSnapshot): List<DocumentSnapshot> {
            val links = listOfNotNull(site.reference, site.id, mapOf("id" to site.id),
                site.data?.takeIf { it["id"] == site.id }).distinct()
            val draws = Firebase.firestore.collection("Lotteries")
            val linked = draws.whereArrayContainsAny("campsites", links).get(Source.SERVER).await()
            val indexed = draws.whereArrayContains("messagingCampsiteIds", site.id).get(Source.SERVER).await()
            return (linked.documents + indexed.documents).distinctBy { it.id }.filter { siteIndex(it, site.id) >= 0 }
        }

        private fun siteIndex(draw: DocumentSnapshot, campsiteId: String): Int =
            (draw.get("campsites") as? List<*>)?.indexOfFirst { memberId(it, "campsites", "id") == campsiteId } ?: -1

        private fun memberId(value: Any?, collection: String, key: String): String? = when (value) {
            is String -> value
            is DocumentReference -> value.id.takeIf { value.parent.path == collection }
            is Map<*, *> -> value[key] as? String
            else -> null
        }

        private fun userIds(value: Any?): Set<String> = (value as? List<*>).orEmpty()
            .mapNotNull { memberId(it, "users", "uid") }.toSet()

        /** Reads the original draw outcome, falling back to the live list for older lotteries. */
        internal fun resultWinnerIds(saved: Any?, current: Any?): Set<String> = userIds(saved ?: current)

        /** Records the send and its delivery count in one transaction so a retry cannot duplicate messages. */
        private suspend fun sendOnce(requestId: String, text: String, target: String,
                                     write: (Transaction, String, String) -> Int): Int {
            val uid = FirebaseAuth.getInstance().uid ?: error("Sign in to send messages.")
            val body = text.trim()
            require(body.isNotEmpty() && body.length <= 2000) { "Enter a message of up to 2000 characters." }
            val db = Firebase.firestore
            val receipt = db.collection("users").document(uid).collection("messageRequests").document(requestId)
            return db.runTransaction { tx ->
                val prior = tx.get(receipt)
                if (prior.exists()) {
                    check(prior.getString("target") == target && prior.getString("body") == body) {
                        "This request was already sent. Compose a new message."
                    }
                    return@runTransaction prior.getLong("count")!!.toInt()
                }
                val count = write(tx, uid, body)
                tx.set(receipt, mapOf("target" to target, "body" to body, "count" to count))
                count
            }.await()
        }

        /** Sends one direct message to the other party on the reservation, checking the contact on replies. */
        internal suspend fun sendReservationMessage(id: String, requestId: String, body: String, replyRecipient: String? = null): Int =
            sendOnce(requestId, body, "Reservations/$id") { tx, uid, text ->
                val db = Firebase.firestore
                val booking = tx.get(db.collection("Reservations").document(id))
                val siteId = booking.getString("campsiteId") ?: error("This reservation no longer has a campsite.")
                val site = tx.get(db.collection("campsites").document(siteId))
                val owner = site.getString("ownerId")
                val entrant = booking.getString("entrantId")
                val receiver = when (uid) {
                    owner -> entrant
                    entrant -> owner
                    else -> error("This reservation does not belong to your account.")
                }
                check(!receiver.isNullOrBlank() && receiver != uid) { "No linked reservation contact." }
                check(replyRecipient == null || receiver == replyRecipient) { "The contact for this reservation has changed. Start a new message." }
                val sender = tx.get(db.collection("users").document(uid)).getString("name") ?: uid
                tx.set(db.collection("messages").document(), mapOf(
                    "type" to "direct", "senderId" to uid, "senderName" to sender, "receiverId" to receiver,
                    "reservationId" to id, "title" to (site.getString("name") ?: siteId),
                    "message" to text, "sentAt" to FieldValue.serverTimestamp()))
                1
            }

        /** Notifies each entrant once across the selected lottery or all linked waitlists at the campsite. */
        internal suspend fun sendWaitlistNotice(campsiteId: String, lotteryId: String?, requestId: String, body: String): Int {
            val uid = FirebaseAuth.getInstance().uid ?: error("Sign in to send messages.")
            return withLotteryAccess(uid, campsiteId) {
                deliverWaitlistNotice(campsiteId, lotteryId, requestId, body)
            }
        }

        private suspend fun deliverWaitlistNotice(campsiteId: String, lotteryId: String?, requestId: String, body: String): Int {
            val db = Firebase.firestore
            val siteRef = db.collection("campsites").document(campsiteId)
            val drawRefs = if (lotteryId != null) listOf(db.collection("Lotteries").document(lotteryId))
                else {
                    lotteriesFor(siteRef.get(Source.SERVER).await()).map { it.reference }
                }
            return sendOnce(requestId, body, "campsites/$campsiteId/" + lotteryId.orEmpty()) { tx, uid, text ->
                val site = tx.get(siteRef)
                check(site.getString("ownerId") == uid) { "Choose a campsite you own." }
                val sender = tx.get(db.collection("users").document(uid)).getString("name") ?: uid
                val seen = mutableSetOf<String>()
                // Read every selected draw before starting any writes in this transaction.
                val draws = drawRefs.map { tx.get(it) }.mapNotNull { draw ->
                    siteIndex(draw, campsiteId).takeIf { it >= 0 }?.let { draw to it }
                }
                check(draws.isNotEmpty()) {
                    if (lotteryId == null) "No linked lottery was found for this campsite."
                    else "This lottery is no longer linked to this campsite."
                }
                for ((draw, siteIndex) in draws) {
                    val entrants = draw.get("entrants") as? List<*> ?: continue
                    for ((index, member) in entrants.withIndex()) {
                        val receiver = memberId(member, "users", "uid")
                        check(!receiver.isNullOrBlank() && '/' !in receiver) { "A waitlist entry has no linked user." }
                        if (!seen.add(receiver)) continue
                        val title = if (lotteryId != null) draw.getString("name") else site.getString("name")
                        tx.set(db.collection("messages").document(), mapOf(
                            "type" to "notification", "kind" to "waitlist_notice", "senderId" to uid, "senderName" to sender,
                            "receiverId" to receiver, "broadcastId" to "${uid}_$requestId", "title" to (title ?: "Campsite notice"),
                            "campsiteId" to campsiteId, "lotteryId" to draw.id, "siteIndex" to siteIndex, "entrantIndex" to index,
                            "message" to text, "sentAt" to FieldValue.serverTimestamp()))
                    }
                }
                check(seen.isNotEmpty()) {
                    if (lotteryId == null) "No entrants have joined this campsite’s lottery waitlists yet."
                    else "No entrants have joined this lottery’s waitlist yet."
                }
                seen.size
            }
        }

        /** Converts a send failure to the message displayed in the composer. */
        internal fun sendError(error: Exception): String = when ((error as? FirebaseFirestoreException)?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Firestore denied this send. Check your account and the messaging rules."
            FirebaseFirestoreException.Code.UNAVAILABLE -> "Firestore is unavailable. Check your connection and retry."
            else -> error.localizedMessage ?: "Could not send. Please retry."
        }
    }

    // Read the same source records for the recipient's inbox and the admin log.
    private val results = mutableStateListOf<Notification>()
    private val reservations = mutableStateListOf<Reservation>()
    private val confirmations get() = reservations.mapNotNull { it.confirmationNotice(it.id) }

    /** Returns the source reservation for a downloadable confirmation in this mailbox. */
    internal fun reservationForReceipt(id: String): Reservation? = reservations.find { it.id == id }
    private var drawError by mutableStateOf<String?>(null)
    private var reservationError by mutableStateOf<String?>(null)
    val resultsError: String? get() = drawError ?: reservationError

    private val draws = Firebase.firestore.collection("Lotteries")
    private val resultQuery = when {
        adminLogs -> draws
        inboxUid != null -> draws.where(Filter.or(
            Filter.equalTo("creatorId", inboxUid),
            Filter.arrayContains("entrants", inboxUid),
            Filter.arrayContains("winners", inboxUid),
            Filter.arrayContains("resultRecipients", inboxUid)
        ))
        else -> null
    }
    private val resultListener = resultQuery?.addSnapshotListener { snapshot, error ->
        drawError = if (error == null) null else "Couldn't load lottery results."
        results.clear()
        for (doc in snapshot?.documents.orEmpty()) {
            val winners = resultWinnerIds(doc.get("resultWinners"), doc.get("winners"))
            val drawnAt = doc.getTimestamp("drawnAt")
            val complete = doc.getBoolean("drawComplete") ?: (winners.isNotEmpty() || drawnAt != null)
            if (complete) {
                val entrants = userIds(doc.get(if (doc.contains("resultRecipients")) "resultRecipients" else "entrants"))
                results += drawNotices(doc.id, doc.getString("name") ?: doc.id, doc.getString("creatorId"),
                    entrants, winners, drawnAt, inboxUid)
            }
        }
    }

    private val bookings = Firebase.firestore.collection("Reservations")
    private val bookingQuery = when {
        adminLogs -> bookings
        inboxUid != null -> bookings.whereEqualTo("entrantId", inboxUid)
        else -> null
    }
    private val confirmationListener = bookingQuery?.addSnapshotListener { snapshot, error ->
        reservationError = if (error == null) null else "Couldn't load reservation confirmations."
        reservations.clear()
        for (doc in snapshot?.documents.orEmpty()) {
            doc.toObject(Reservation::class.java)?.let { reservations.add(it.copy(id = doc.id)) }
        }
    }

    private val _messages = mutableStateListOf<Message>()

    var isLoading by mutableStateOf(true)
        private set
    /** The most recent list-loading error, or null when the listener succeeds. */
    var errorMessage by mutableStateOf<String?>(null)
        private set

    private val listener: ListenerRegistration = messagesRef.addSnapshotListener { snapshot, error ->
        isLoading = false
        _messages.clear()
        if (error != null) {
            errorMessage = "Couldn't load messages. Please retry."
            return@addSnapshotListener
        }

        errorMessage = null
        snapshot?.documents?.forEach { document ->
            val message: Message? = when (document.getString("type")) {
                "notification"   -> document.toObject(Notification::class.java)
                "direct"   -> document.toObject(DirectMessage::class.java)
                else      -> null
            }
            if (message != null) _messages.add(message)
        }
    }

    /** Removes the live list listener when its owning page leaves the composition. */
    fun stopListening() {
        listener.remove()
        resultListener?.remove()
        confirmationListener?.remove()
    }

    /** Returns this mailbox's visible messages, including system notices when enabled. */
    fun getAllMessages():List<Message>{
        if (!notificationsEnabled) return getAllDirectMessages()
        return _messages + results + confirmations
    }

    /** Returns broadcast, draw, and reservation notices when notifications are enabled. */
    fun getAllNotifications():List<Notification>{
        if (!notificationsEnabled) return emptyList()
        return _messages.filterIsInstance<Notification>() + results + confirmations
    }

    /** Returns direct messages from the current Firestore query. */
    fun getAllDirectMessages():List<DirectMessage>{
        return _messages.filterIsInstance<DirectMessage>()
    }

    /** Returns direct messages exchanged by the two users within the current query. */
    fun getAllMessagesBetween(user1: String, user2: String): List<DirectMessage>{
        return getAllDirectMessages().filter {
            (it.senderId == user1 && it.receiverId == user2) ||
                (it.senderId == user2 && it.receiverId == user1)
        }
    }
}
