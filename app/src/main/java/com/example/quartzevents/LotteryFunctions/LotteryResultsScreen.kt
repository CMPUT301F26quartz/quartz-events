/**
 *  An alternate screen that is shown when the winners of the lottery have been drawn.
 *  It has separate cases for winners, losers, and users who did not join the lottery.
 *  Winners have two buttons, one redirecting them to the make reservation screen, and
 *  one that declines the reservation, removing them from the lottery's entrants and winners
 *  lists. They also see a confetti effect.
 *  Losers and users who did not sign up just see a different message each.
 */

package com.example.quartzevents.LotteryFunctions

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quartzevents.Classes.Lottery
import com.example.quartzevents.R
import com.example.quartzevents.Repositories.LotteryRepository
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import java.util.concurrent.TimeUnit

private val QuartzGreen = Color(0xFF254D3C)
private val QuartzWhite = Color(0xFFFFFFFF)
private val QuartzCream = Color(0xFFF7F5ED)

@Composable
fun LotteryResultsDisplay(
    userId: String,
    lotteryId: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onBack: () -> Unit
){
    val canon = remember { listOf(
        Party(
            speed = 30f,
            maxSpeed = 50f,
            angle = 295,
            spread = 50,
            colors = listOf(0xddcbb7, 0x7b4b36, 0x264025, 0x264025, 0x264025, 0x264025, 0x264025, 0x82896e, 0x82896e, 0x82896e, 0x82896e, 0x82896e, 0xad6b4b),
            position = Position.Relative(0.0, 0.5),
            emitter = Emitter(duration = 3000, TimeUnit.MILLISECONDS).perSecond(150)
        ),
        Party(
            speed = 30f,
            maxSpeed = 50f,
            angle = 245,
            spread = 50,
            colors = listOf(0xddcbb7, 0x7b4b36, 0x264025, 0x264025, 0x264025, 0x264025, 0x264025, 0x82896e, 0x82896e, 0x82896e, 0x82896e, 0x82896e, 0xad6b4b),
            position = Position.Relative(1.0, 0.5),
            emitter = Emitter(duration = 3000, TimeUnit.MILLISECONDS).perSecond(150)
        )
    )}

    val fromTop = remember { listOf(
        Party(
            angle = 90,
            spread = 50,
            speed = 15f,
            maxSpeed = 30f,
            colors = listOf(0xddcbb7, 0x7b4b36, 0x264025, 0x264025, 0x264025, 0x264025, 0x264025, 0x82896e, 0x82896e, 0x82896e, 0x82896e, 0x82896e, 0xad6b4b),
            position = Position.Relative(0.0,0.0).between(Position.Relative(1.0,0.0)),
            emitter = Emitter(duration = 3000, TimeUnit.MILLISECONDS).perSecond(150)
        )
    )}

    val fromMiddle = remember { listOf(
        Party(
            spread = 1000,
            speed = 0f,
            maxSpeed = 30f,
            colors = listOf(0xddcbb7, 0x7b4b36, 0x264025, 0x264025, 0x264025, 0x264025, 0x264025, 0x82896e, 0x82896e, 0x82896e, 0x82896e, 0x82896e, 0xad6b4b),
            position = Position.Relative(0.5,0.2),
            emitter = Emitter(duration = 3000, TimeUnit.MILLISECONDS).perSecond(150)
        )
    )}

    val partyOptions = listOf(canon,fromTop,fromMiddle).shuffled()
    var showEffect by remember { mutableStateOf(false) }
    val lotRepo = remember { LotteryRepository() }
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
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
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
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 50.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                lottery.name,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold,
                                color = QuartzGreen
                            )
                        }
                        if (userId in lottery.entrants) {
                            if (userId in lottery.winners) {
                                LaunchedEffect(lotteryId, userId) {
                                    showEffect = true
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Congrats! You won this Lottery!",
                                        fontSize = 25.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.Black
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 45.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onAccept()
                                        },
                                        border = BorderStroke(
                                            2.dp,
                                            QuartzGreen
                                        ),
                                        modifier = Modifier.testTag("GoToReservationButton")
                                    ) {
                                        Text(
                                            "Go to Reservations",
                                            fontSize = 20.sp,
                                            color = QuartzGreen,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 35.dp),
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Button(
                                        onClick = {
                                            lotRepo.removeWinner(
                                                lotteryId,
                                                userId,
                                                onSuccess = { onDecline() }
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = QuartzGreen
                                        ),
                                        modifier = Modifier.testTag("DeclineReservationButton")
                                    ) {
                                        Text(
                                            "Decline Reservation",
                                            fontSize = 20.sp,
                                            color = QuartzCream,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }


                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Unfortunately you did not win this Lottery.",
                                        fontSize = 25.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.Black
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "This Lottery is Closed.",
                                    fontSize = 25.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.Black,
                                    modifier = Modifier.testTag("NonEnteredLotText")
                                )
                            }
                        }
                    }
                    val selectedParty = partyOptions.take(1)
                    if (showEffect) {
                        KonfettiView(
                            modifier = Modifier.fillMaxSize(),
                            parties = selectedParty[0]
                        )
                    }
                }
            }
        }
    }
    BackHandler(onBack = onBack)
}