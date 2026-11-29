package com.example.quartzevents.Classes

/**
 * Represents a review written by an entrant.
 *
 * @property id The unique review ID.
 * @property campsiteId The campsite being reviewed.
 * @property entrantId The user who wrote the review.
 * @property review The written feedback.
 * @property flagged Whether the review contains prohibited words.
 * @property createdAt The time the review was submitted.
 */
data class Review(
    val id: String = "",
    val campsiteId: String = "",
    val entrantId: String = "",
    val review: String = "",
    val flagged: Boolean = false,
    val createdAt: Long = 0L
)