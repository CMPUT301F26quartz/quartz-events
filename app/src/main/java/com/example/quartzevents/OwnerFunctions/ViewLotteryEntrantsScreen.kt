/**
 * This page displays the entrants who have signed up for the selected lottery owned by the user.
 */

package com.example.quartzevents.OwnerFunctions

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.quartzevents.Classes.Entrant
import com.example.quartzevents.Classes.Lottery
import com.example.quartzevents.R
import com.example.quartzevents.Repositories.CampsiteRepoMain
import com.example.quartzevents.Repositories.LotteryRepository
import com.example.quartzevents.Repositories.UserRepoMain
import com.example.quartzevents.model.UserProfile

private val QuartzGreen = Color(0xFF254D3C)
private val QuartzWhite = Color(0xFFFFFFFF)
private val QuartzCream = Color(0xFFF7F5ED)

@Composable
fun ViewLotteryEntrantsScreen(
    lotteryId: String,
    onBack: () -> Unit,
    ) {
    val userRepo = remember { UserRepoMain() }
    val entrants = userRepo.getAllEntrants()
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
                val lotEntrants = remember { mutableListOf<Entrant>() }
                entrants.forEach { item ->
                    if (item.uid in lottery.entrants)
                        lotEntrants.add(item)
                }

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
                        IconButton( // back button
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
                            "Entrant List",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = QuartzCream
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxHeight().padding(top = 25.dp, start = 25.dp),
                        ) {
                            Text(
                                "Entrants for ${lottery.name}",
                                fontSize = 25.sp,
                                fontWeight = FontWeight.Bold,
                                color = QuartzGreen
                            )

                            Spacer(modifier = Modifier.padding(top = 20.dp))


                            LazyColumn( // List of available Lottery displays
                                modifier = Modifier.fillMaxSize().weight(1f).padding(end = 25.dp).testTag("LotViewEntrantsLazyColumn")
                            ) {
                                itemsIndexed(lotEntrants) { index, entrant ->
                                    EntrantListing(entrant)
                                    if (index < lotEntrants.lastIndex) {
                                        HorizontalDivider()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EntrantListing (
    entrant: Entrant
) {

    Box(
        modifier = Modifier
            .size(400.dp, 100.dp)
            .padding( 10.dp)
            .background(color = Color.LightGray, shape = RoundedCornerShape(10.dp))
    ) {
        Column(
            modifier = Modifier.fillMaxHeight()
        ) {
            Text(
                entrant.name,
                fontSize = 18.sp,
                color = QuartzGreen,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(7.dp)
            )
            Text(
                entrant.email,
                fontSize = 16.sp,
                color = Color.DarkGray,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(5.dp)
            )
        }
    }
}

