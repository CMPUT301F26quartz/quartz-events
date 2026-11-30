package com.example.quartzevents.Classes

/** Shared Firestore fields for direct reservation messages and notifications.
 * [documentId] identifies the row in the inbox or sent folder.
 */
open class Message(
    var type: String = "",
    var senderId: String = "",
    var receiverId: String = "",
    var message: String = ""
) {
    var title: String = ""
    var senderName: String = ""
    var receiverName: String = ""
    var broadcastId: String = ""
    var reservationId: String = ""
    var kind: String = ""
    var sentAt: com.google.firebase.Timestamp? = null

    @get:com.google.firebase.firestore.DocumentId
    var documentId: String = ""
}