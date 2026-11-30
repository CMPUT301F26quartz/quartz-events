/**
 * Shows all notifications and direct messages between all users
 */

package com.example.quartzevents.AdminFunctions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quartzevents.Classes.Rating
import com.example.quartzevents.Classes.Review
import com.example.quartzevents.Repositories.CampsiteRepoMain
import com.example.quartzevents.Repositories.ReviewRepository
import com.example.quartzevents.Repositories.UserRepoMain

@Composable
fun AdminRatingsAndReviewsScreen(back: () -> Unit) {
    val reviewRepo = remember{ ReviewRepository() }
    var flaggedReviews by remember { mutableStateOf<List<Review>>(emptyList()) }
    reviewRepo.getFlaggedReviews { reviews, string -> if(reviews!=null)flaggedReviews = reviews }
    val campRepo = remember { CampsiteRepoMain() }
    val userRepo = remember { UserRepoMain() }

    var confirmRemove by remember{ mutableStateOf(false) }
    var thisReview by remember { mutableStateOf<Review?>(null) }
    var showConfirmed by remember { mutableStateOf(false) }
    var curRating: Rating? = null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F6ED))
            .safeDrawingPadding()
            .imePadding(),
    ) {
        //Banner Title
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(Color(0xFF254D3C)),
            contentAlignment = Alignment.CenterStart
        ) {
            Row() {
                //back button, leads back to AdminDashboard
                TextButton(onClick = back) {
                    Text(
                        text = "<",
                        color = Color(0xFFFFFFFF),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
                Text(
                    text = "Manage Ratings and Reviews",
                    color = Color(0xFFFFFFFF),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(vertical = 8.dp, horizontal = 5.dp)
                )
            }
        }//end Banner Box

        //Title 2
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Flagged Ratings and Reviews",
            color = Color(0xFF244D3D),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))

        //deleting a review +rating
        if (confirmRemove && thisReview != null) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                var userName = userRepo.getUser(thisReview!!.entrantId)!!.name
                var campsiteName = campRepo.getCampsite(thisReview!!.campsiteId)!!.name
                VarifyDeleteReview(
                    thisReview,
                    curRating,
                    userName,
                    campsiteName,
                    confirm = {
                        reviewRepo.deleteReview(thisReview!!.id)
                        if(curRating!=null){
                            reviewRepo.deleteRating(curRating!!.id)
                        }
                        confirmRemove = false
                        showConfirmed = true },
                    cancel = {
                        confirmRemove = false
                    }
                )
            }

        }
        if (showConfirmed) {
            DeleteReviewConfirmed(onOkay = { showConfirmed = false })
        }
        //end deleting a review + rating

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ){
            for(review in flaggedReviews){
                reviewRepo.getPairedRating(review.id){rating, string -> curRating = rating}
                val campsite = campRepo.getCampsite(review.campsiteId)
                val user = userRepo.getUser(review.entrantId)

                //drawing one box for the campsite's data to be written in
                Box(
                    modifier = Modifier
                        .size(350.dp, 150.dp)
                        .background(color = Color(0xFFD9D9D9), shape = RoundedCornerShape(10.dp))
                ) {
                    Column {
                        //Campsite name
                        Text(
                            text = "Campsite Name: ${campsite!!.name}",
                            fontSize = 18.sp,
                            modifier = Modifier.padding(start = 15.dp, top = 15.dp)
                        )
                        //user name
                        Text(
                            text = "Reviewer: ${user!!.name}",
                            fontSize = 18.sp,
                            modifier = Modifier.padding(start = 15.dp, top = 5.dp)
                        )

                        if(curRating!=null){
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Rating Given: ${curRating!!.rating}",
                                fontSize = 15.sp,
                                modifier = Modifier.padding(start = 15.dp, top = 5.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Review: ${review.review}",
                            fontSize = 15.sp,
                            modifier = Modifier.padding(start = 15.dp, top = 5.dp)
                        )

                        //remove button
                        Button(
                            onClick = {
                                thisReview = review
                                confirmRemove = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF911A1A),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .padding(horizontal = 5.dp, vertical = 5.dp)
                                .fillMaxWidth()
                        ) {
                            Text(text = "Delete")
                        }
                    }

                }//end box
                Spacer(modifier = Modifier.height(10.dp))


            }//end for loop
        }//end scrollable column


    }
}