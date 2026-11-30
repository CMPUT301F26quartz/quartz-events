package com.example.quartzevents.Repositories

import com.example.quartzevents.Classes.Rating
import com.example.quartzevents.Classes.Review
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore


/**
 * Handles saving and retrieving campsite ratings and reviews
 * from Firebase Firestore.
 */
class ReviewRepository {

    private val db by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val ratingsRef by lazy { db.collection("ratings") }
    private val reviewsRef by lazy { db.collection("reviews") }

    private val prohibitedWords = listOf(
        "fuck", "shit", "bitch", "asshole", "bastard"
    )

    /**
     * Checks if a review contains any prohibited words,
     * regardless of capitalization.
     *
     * @param text The review entered by the user.
     * @return True if a prohibited word is found.
     */
    fun containsProhibitedWords(text: String): Boolean {
        for (word in prohibitedWords) {
            if (text.contains(word, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    /**
     * Saves or updates an entrant's rating for a campsite.
     * Only ratings between 1 and 5 are accepted.
     *
     * @param campsiteId ID of the campsite being rated.
     * @param stars Number of stars given by the entrant.
     * @param onResult Returns the success status and a message.
     */
    fun submitRating(
        campsiteId: String,
        stars: Int,
        onResult: (Boolean, String) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onResult(false, "Please sign in first.")
            return
        }

        if (campsiteId.isBlank() || stars < 1 || stars > 5) {
            onResult(false, "Please select a valid rating.")
            return
        }

        val id = "${campsiteId}_${uid}"

        val rating = Rating(
            id = id,
            campsiteId = campsiteId,
            entrantId = uid,
            rating = stars,
            flagged = false,
            createdAt = System.currentTimeMillis()
        )

        ratingsRef.document(id).set(rating)
            .addOnSuccessListener {
                onResult(true, "Rating submitted.")
            }
            .addOnFailureListener {
                onResult(false, "Failed to submit rating.")
            }
    }

    /**
     * Saves or updates an entrant's review for a campsite.
     * Flags reviews containing prohibited words.
     *
     * @param campsiteId ID of the campsite being reviewed.
     * @param text Review written by the entrant (up to 1000 characters).
     * @param onResult Returns the success status and a message.
     */
    fun submitReview(
        campsiteId: String,
        text: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onResult(false, "Please sign in first.")
            return
        }
        if (campsiteId.isBlank() || text.isBlank()) {
            onResult(false, "Please enter a review.")
            return
        }

        if (text.length > 1000) {
            onResult(false, "Review is too long")
            return
        }

        val id = "${campsiteId}_${uid}"

        val review = Review(
            id = id,
            campsiteId = campsiteId,
            entrantId = uid,
            review = text.trim(),
            flagged = containsProhibitedWords(text),
            createdAt = System.currentTimeMillis()
        )

        reviewsRef.document(id).set(review)
            .addOnSuccessListener {
                onResult(true, "Review submitted.")
            }
            .addOnFailureListener {
                onResult(false, "Failed to submit review.")
            }
    }

    /**
     * Gets all ratings for a campsite from Firestore.
     *
     * @param campsiteId ID of the selected campsite.
     * @param onResult Returns the ratings or an error message.
     */
    fun getRatings(
        campsiteId: String,
        onResult: (List<Rating>?, String?) -> Unit
    ) {
        ratingsRef.whereEqualTo("campsiteId", campsiteId)
            .get()
            .addOnSuccessListener { snapshot ->
                val ratings = snapshot.toObjects(Rating::class.java)
                onResult(ratings, null)
            }
            .addOnFailureListener {
                onResult(null, "Failed to load ratings.")
            }
    }

    /**
     * Gets all reviews for a campsite that have not been flagged.
     *
     * @param campsiteId ID of the selected campsite.
     * @param onResult Returns the reviews or an error message.
     */
    fun getReviews(
        campsiteId: String,
        onResult: (List<Review>?, String?) -> Unit
    ) {
        reviewsRef.whereEqualTo("campsiteId", campsiteId)
            .get()
            .addOnSuccessListener { snapshot ->
                val reviews = mutableListOf<Review>()

                for (document in snapshot.documents) {
                    val review = document.toObject(Review::class.java)

                    if (review != null && !review.flagged) {
                        reviews.add(review)
                    }
                }

                onResult(reviews, null)
            }
            .addOnFailureListener {
                onResult(null, "Failed to load reviews.")
            }
    }

    /**
     * Calculates the average rating using valid,
     * non-flagged ratings between 1 and 5.
     *
     * @param ratings List of campsite ratings.
     * @return The average rating, or null if no valid ratings exist.
     */
    fun calculateAverageRating(ratings: List<Rating>): Double? {
        var total = 0
        var count = 0

        for (rating in ratings) {
            if (!rating.flagged && rating.rating in 1..5) {
                total += rating.rating
                count++
            }
        }

        if (count == 0) {
            return null
        }

        return total.toDouble() / count
    }

    /**
     * Gets all reviews that have been flagged.
     */
    fun getFlaggedReviews(
        onResult: (List<Review>?, String?) -> Unit
    ) {
        reviewsRef
            .get()
            .addOnSuccessListener { snapshot ->
                val reviews = mutableListOf<Review>()

                for (document in snapshot.documents) {
                    val review = document.toObject(Review::class.java)

                    if (review != null && review.flagged) {
                        reviews.add(review)
                    }
                }

                onResult(reviews, null)
            }
            .addOnFailureListener {
                onResult(null, "Failed to load reviews.")
            }
    }

    /**
     * Gets a review's paired rating
     */
    fun getPairedRating(
        reviewId: String,
        onResult: (Rating?, String?) -> Unit
    ){
        ratingsRef.document(reviewId).get()
    }

    /**
     * deletes a review
     */
    fun deleteReview(id: String){
        reviewsRef.whereEqualTo("id", id)
            .get()
            .addOnSuccessListener { result ->
                result.documents.forEach { doc ->
                    doc.reference.delete()
                }

            }
    }

    /**
     * deletes a rating
     */
    fun deleteRating(id: String){
        ratingsRef.whereEqualTo("id", id)
            .get()
            .addOnSuccessListener { result ->
                result.documents.forEach { doc ->
                    doc.reference.delete()
                }

            }
    }

}