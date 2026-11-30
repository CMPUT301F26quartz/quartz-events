package com.example.quartzevents.Repositories

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import com.example.quartzevents.EntrantFunctions.CampsiteInfo
import com.example.quartzevents.EntrantFunctions.readCampsite
import com.example.quartzevents.Classes.Rating
import com.example.quartzevents.Classes.Date
import com.google.firebase.firestore.DocumentReference
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import com.google.firebase.Firebase
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.firestore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/**
 * Provides shared Firestore access to campsite lists and individual campsite details.
 * The owning page calls [stopListening] when it leaves the composition.
 */
class CampsiteInfoRepository {
    private val db = Firebase.firestore
    private val campsitesRef = db.collection("campsites")
    private val _campsites = mutableStateListOf<CampsiteInfo>()

    private var averageRatings by mutableStateOf<Map<String, Double?>>(emptyMap())
    /** The live campsite list, sorted by name and observed by Compose. */
    val campsites: List<CampsiteInfo> by derivedStateOf {
        _campsites.map { site ->
            if (site.id in averageRatings) site.copy(rating = averageRatings[site.id]) else site
        }
    }

    private val reviews = ReviewRepository()
    private val ratingsListener = db.collection("ratings").addSnapshotListener { snapshot, _ ->
        averageRatings = snapshot?.toObjects(Rating::class.java).orEmpty()
            .groupBy { it.campsiteId }
            .mapValues { (_, ratings) -> reviews.calculateAverageRating(ratings) }
    }

    /** Whether the initial campsite list is still loading. */
    var isLoading by mutableStateOf(true)
        private set
    /** The most recent list-loading error, or null when the listener succeeds. */
    var errorMessage by mutableStateOf<String?>(null)
        private set

    private val listener: ListenerRegistration

    init {
        listener = campsitesRef.addSnapshotListener { snapshot, error ->
            isLoading = false
            if (error != null) {
                errorMessage = "Couldn't load campsites. Please retry."
                return@addSnapshotListener
            }

            errorMessage = null
            _campsites.clear()
            snapshot?.documents?.forEach { document ->
                _campsites.add(readCampsite(document.id, document.data.orEmpty()))
            }
            _campsites.sortBy { it.name.lowercase() }
        }
    }

    /**
     * Reads a single campsite from the Firestore server.
     *
     * @param id The campsite's Firestore document ID.
     * @param onResult Receives the campsite and an optional error message. Both are null if the document is missing.
     */
    fun getCampsite(id: String, onResult: (CampsiteInfo?, String?) -> Unit) {
        campsitesRef.document(id).get(Source.SERVER)
            .addOnSuccessListener { document ->
                val fields = document.data
                val campsite = if (fields == null) null else readCampsite(document.id, fields)
                onResult(campsite, null)
            }
            .addOnFailureListener {
                onResult(null, "Couldn't load this campsite. Please retry.")
            }
    }

    /**
     * Returns sites whose lottery booking window covers every requested night for [uid].
     * A booking lock on check-in blocks the stay. A lock on check-out belongs to the next stay.
     */
    internal suspend fun availableForStay(checkIn: String, checkOut: String, uid: String): Set<String> {
        val lastNight = LocalDate.parse(checkOut).minusDays(1).toString()
        val today = LocalDate.now().toString()
        val draws = db.collection("Lotteries").whereGreaterThanOrEqualTo("bookingEnd", lastNight)
            .get(Source.SERVER).await()
        val candidates = mutableSetOf<String>()
        for (draw in draws) {
            val start = draw.get("bookingStart") as? String ?: continue
            val end = draw.get("bookingEnd") as? String ?: continue
            if (!Date(start).isValidDate() || !Date(end).isValidDate() || start > checkIn) continue
            val winners = draw.get("winners") as? List<*> ?: emptyList<Any>()
            val entrants = draw.get("entrants") as? List<*> ?: emptyList<Any>()
            val drawn = draw.getBoolean("drawComplete") == true || winners.isNotEmpty()
            val registrationEnd = draw.get("registrationEnd") as? String
            val canStillEnter = registrationEnd != null && registrationEnd >= today
            if (uid !in winners && (drawn || (!canStillEnter && uid !in entrants))) continue
            for (link in draw.get("campsites") as? List<*> ?: emptyList<Any>()) {
                val id = when (link) {
                    is String -> link
                    is DocumentReference -> link.id.takeIf { link.parent.path == "campsites" }
                    is Map<*, *> -> link["id"] as? String
                    else -> null
                }
                if (!id.isNullOrBlank() && '/' !in id) candidates.add(id)
            }
        }
        val locks = db.collection("CampsiteBookingLocks")
        return candidates.filterTo(mutableSetOf()) { id ->
            val record = locks.document(id).get(Source.SERVER).await()
            val booked = (record.get("bookedDates") as? Map<*, *>).orEmpty()
            stayNightsAreFree(booked.keys, checkIn, checkOut)
        }
    }

    /** Removes the live list listener when its owning page leaves the composition. */
    fun stopListening() {
        listener.remove()
        ratingsListener.remove()
    }
}

/** Checks the half-open stay interval against the date keys from a campsite's booking lock. */
internal fun stayNightsAreFree(bookedDates: Set<*>, checkIn: String, checkOut: String): Boolean =
    bookedDates.none { it is String && it >= checkIn && it < checkOut }
