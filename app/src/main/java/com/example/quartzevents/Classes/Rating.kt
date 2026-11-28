package com.example.quartzevents.Classes

/**
 * Represents a rating given by an entrant to a campsite.
 *
 * @property id The unique rating ID.
 * @property campsiteId The campsite being rated.
 * @property entrantId The user who submitted the rating.
 * @property rating The number of stars from 1 to 5.
 * @property flagged Whether the rating is flagged.
 * @property createdAt The time the rating was submitted.
 */
data class Rating(
    val id : String = "",
    val campsiteId: String = "",
    val entrantId: String = "",
    val rating: Int = 0,
    val flagged: Boolean = false,
    val createdAt: Long = 0L
)
