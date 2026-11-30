/**
 * This screen shows the campsites, registration dates and booking dates of the selected lottery, with
 * a button to join the lottery.
 */

package com.example.quartzevents.LotteryFunctions

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quartzevents.Classes.Campsite
import com.example.quartzevents.Classes.Entrant
import com.example.quartzevents.Classes.Lottery
import com.example.quartzevents.R
import com.example.quartzevents.Repositories.CampsiteRepoMain
import com.example.quartzevents.Repositories.LotteryRepository
import com.example.quartzevents.Repositories.UserRepoMain

private val QuartzGreen = Color(0xFF254D3C)
private val QuartzWhite = Color(0xFFFFFFFF)
private val QuartzCream = Color(0xFFF7F5ED)

@Composable
fun LotteryDetailScreen (
    lotteryId: String,
    userId: String,
    onAddClick: () -> Unit,
    onBack: () -> Unit
) {
    val lotRepo = remember { LotteryRepository() }
    val userRepo = remember { UserRepoMain() }
    val entrant = userRepo.getUser(userId) as? Entrant
    val months: MutableMap<Int, String> = mutableMapOf(
        Pair(1, "Jan"),
        Pair(2, "Feb"),
        Pair(3, "Mar"),
        Pair(4, "Apr"),
        Pair(5, "May"),
        Pair(6, "Jun"),
        Pair(7, "Jul"),
        Pair(8, "Aug"),
        Pair(9, "Sep"),
        Pair(10, "Oct"),
        Pair(11, "Nov"),
        Pair(12, "Dec")
    )
    when {
        lotRepo.isLoading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        lotRepo.errorMessage != null -> {
            Text(
                text = lotRepo.errorMessage ?: "Unable to load lotteries"
            )
        }

        else -> {
            val lottery = lotRepo.getLottery(lotteryId)

            if (lottery == null) {
                Text("Lottery could not be found.")
            } else {
                Column(
                    modifier = Modifier.fillMaxSize()
                        .background(QuartzCream)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.fillMaxWidth()
                            .background(QuartzGreen)
                            .padding(vertical = 45.dp)
                    ) {
                        IconButton(
                            modifier = Modifier.padding(start = 15.dp).testTag("BackButton"),
                            onClick = onBack
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.arrow_back),
                                contentDescription = "Back Button",
                                tint = QuartzCream
                            )
                        }



                        Spacer(modifier = Modifier.padding(15.dp))
                        Text(
                            "Lottery Details",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = QuartzCream
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxHeight()
                                .padding(top = 25.dp, start = 25.dp),
                        ) {
                            Text(
                                lottery.name,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.Bold,
                                color = QuartzGreen
                            )
                            var status: String = ""
                            if (lottery.entrants.size == lottery.capacity) {
                                status = "Unavailable Currently"
                            } else {
                                status = "Open for Entry"
                            }
                            Spacer(modifier = Modifier.padding(top = 10.dp))
                            Text(
                                "Status: " + status,
                                fontSize = 20.sp,
                                color = QuartzGreen
                            )
                            Spacer(modifier = Modifier.padding(top = 20.dp))
                            Text(
                                "Included Campsites (" + lottery.campsites.size + ")",
                                fontSize = 23.sp,
                                color = QuartzGreen
                            )
                            val campRepo = remember { CampsiteRepoMain() }
                            val campsites = campRepo.getAllCamsites()
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().padding(top = 5.dp).weight(1f).testTag("LotDetailLazyColumn")
                            ) {
                                itemsIndexed(lottery.campsites) { index, campsiteId ->
                                    var campsite = Campsite()
                                    campsites.forEach { item ->
                                        if (item.id == campsiteId)
                                            campsite = item
                                    }
                                    CampDisplay(
                                        campsite = campsite
                                    )
                                    if (index < lottery.campsites.lastIndex) {
                                        HorizontalDivider()
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.padding(top = 20.dp))
                            Text(
                                "Registration Period",
                                fontSize = 20.sp,
                                color = QuartzGreen
                            )
                            Box(
                                modifier = Modifier
                                    .size(350.dp, 50.dp)
                                    .padding(start = 5.dp, top = 5.dp)
                                    .background(
                                        Color.LightGray,
                                        shape = RoundedCornerShape(5.dp)
                                    )
                            ) {
                                var regDates = ""
                                regDates += "Registration: " + months[
                                    lottery.registrationStart.slice(5..6).toInt()
                                ] + " " + lottery.registrationStart
                                    .slice(8..<lottery.registrationStart.length)
                                    .toInt().toString() + " - " + months[
                                    lottery.registrationEnd.slice(5..6).toInt()
                                ] + " " + lottery.registrationEnd
                                    .slice(8..<lottery.registrationEnd.length)
                                    .toInt().toString() + ", " + lottery.registrationEnd
                                    .slice(0..3)
                                Text(
                                    regDates,
                                    fontSize = 20.sp,
                                    color = Color.Gray,
                                    modifier = Modifier.padding(start = 5.dp, top = 5.dp)
                                )
                            }
                            Spacer(modifier = Modifier.padding(top = 15.dp))
                            Text(
                                "Booking Period",
                                fontSize = 20.sp,
                                color = QuartzGreen
                            )
                            Box(
                                modifier = Modifier
                                    .size(350.dp, 50.dp)
                                    .padding(start = 5.dp, top = 5.dp)
                                    .background(
                                        Color.LightGray,
                                        shape = RoundedCornerShape(5.dp)
                                    )
                            ) {
                                var bookDates = ""
                                bookDates += "Registration: " + months[
                                    lottery.bookingStart.slice(5..6).toInt()
                                ] + " " + lottery.bookingStart
                                    .slice(8..<lottery.bookingStart.length)
                                    .toInt().toString() + " - " + months[
                                    lottery.bookingEnd.slice(5..6).toInt()
                                ] + " " + lottery.bookingEnd
                                    .slice(8..<lottery.bookingEnd.length)
                                    .toInt().toString() + ", " + lottery.bookingEnd.slice(0..3)
                                Text(
                                    bookDates,
                                    fontSize = 20.sp,
                                    color = Color.Gray,
                                    modifier = Modifier.padding(start = 5.dp, top = 5.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Button(
                                    onClick = {
                                        if (entrant != null) {
                                            lotRepo.addEntrant(lottery, entrant)
                                            onAddClick()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = QuartzGreen
                                    ),
                                    modifier = Modifier.testTag("JoinWaitListButton")
                                ) {
                                    Text(
                                        "Join Waiting List",
                                        fontSize = 20.sp,
                                        color = QuartzCream,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    BackHandler(onBack = onBack)
}

@Composable
fun CampDisplay(
    campsite: Campsite
) {
    Box (
        modifier = Modifier
            .size(350.dp,65.dp)
            .background(color = Color.LightGray, shape = RoundedCornerShape(8.dp))
    ) {
        Row (
            modifier = Modifier.fillMaxWidth().padding(start = 5.dp, top = 5.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxHeight()
            ) {
                Text(
                    campsite.name,
                    fontSize = 23.sp,
                    color = Color.DarkGray
                )
                Spacer(modifier = Modifier.padding(top = 5.dp))
                Text(
                    campsite.location,
                    fontSize = 18.sp,
                    color = Color.Gray
                )
            }
            Icon(
                painter = painterResource(R.drawable.chevron_right),
                contentDescription = "arrow icon",
                modifier = Modifier.padding(start = 5.dp),
                tint = Color.Gray
            )
        }
    }
}

