package com.example.quartzevents.EntrantFunctions

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quartzevents.Classes.Review
import com.example.quartzevents.Repositories.ReviewRepository

/**
 * Allows entrants to rate and review a campsite.
 *
 * @param campsiteId The ID of the selected campsite.
 */

@Composable
fun RatingReviewSection(campsiteId: String) {

    val repository = remember { ReviewRepository() }
    val darkGreen = Color(0xFF244D3D)

    var selectedRating by remember { mutableStateOf(0) }
    var reviewText by remember { mutableStateOf("") }
    var averageRating by remember { mutableStateOf<Double?>(null) }
    var reviews by remember { mutableStateOf<List<Review>>(emptyList()) }

    var ratingMessage by remember { mutableStateOf("") }
    var reviewMessage by remember { mutableStateOf("") }

    var savingRating by remember { mutableStateOf(false) }
    var savingReview by remember { mutableStateOf(false) }

    // Loads the campsite's average rating.
    fun loadRatings() {
        repository.getRatings(campsiteId) { results, error ->
            if (results != null) {
                averageRating = repository.calculateAverageRating(results)
            } else {
                ratingMessage = error ?: "Failed to load ratings."
            }
        }
    }

    // Loads the campsite's reviews.
    fun loadReviews() {
        repository.getReviews(campsiteId) { result, error ->
            if (result != null) {
                reviews = result
            } else {
                reviewMessage = error ?: "Failed to load reviews."
            }
        }
    }

    LaunchedEffect(campsiteId) {
        loadRatings()
        loadReviews()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        HorizontalDivider()

        Text(
            "Overall Rating",
            color = darkGreen,
            fontWeight = FontWeight.Bold
        )

        if (averageRating == null) {
            Text("No ratings yet.")
        } else {
            Text("★ ${String.format("%.1f", averageRating)} / 5")
        }

        Text("Rate this campsite")

        Row {
            for (star in 1..5) {
                TextButton(
                    onClick = { selectedRating = star },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (star <= selectedRating) "★" else "☆",
                        color = darkGreen,
                        fontSize = 26.sp
                    )
                }
            }
        }

        Button(
            onClick = {
                savingRating = true
                repository.submitRating(
                    campsiteId,
                    selectedRating
                ) { success, message ->
                    savingRating = false
                    ratingMessage = message

                    if (success) {
                        loadRatings()
                    }
                }
            },
            enabled = selectedRating > 0 && !savingRating,
            colors = ButtonDefaults.buttonColors(
                containerColor = darkGreen
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Submit Rating")
        }

        Text(ratingMessage)

        HorizontalDivider()

        Text(
            "Write a Review",
            color = darkGreen,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = reviewText,
            onValueChange = { reviewText = it },
            label = { Text("Your review") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )

        Button(
            onClick = {
                savingReview = true
                repository.submitReview(
                    campsiteId,
                    reviewText
                ) { success, message ->
                    savingReview = false
                    reviewMessage = message

                    if (success) {
                        reviewText = ""
                        loadReviews()
                    }
                }
            },
            enabled = reviewText.isNotBlank() && !savingReview,
            colors = ButtonDefaults.buttonColors(
                containerColor = darkGreen
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Submit Review")
        }

        Text(reviewMessage)

        HorizontalDivider()

        Text(
            "Campsite Reviews",
            color = darkGreen,
            fontWeight = FontWeight.Bold
        )

        if (reviews.isEmpty()) {
            Text("No reviews yet.")
        } else {
            for (review in reviews) {
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        review.review,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

