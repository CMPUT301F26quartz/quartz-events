package com.example.quartzevents.OwnerFunctions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.quartzevents.Messaging.HomeMessages
import com.example.quartzevents.model.UserProfile
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.testTag
import com.example.quartzevents.Classes.Campsite
import com.example.quartzevents.ui.HomeLogoutButton


private val QuartzGreen = Color(0xFF254D3C)
private val QuartzWhite = Color(0xFFFFFFFF)
private val QuartzCream = Color(0xFFF7F5ED)


/**
 * Shows the owner's home screen with their registered campsites.
 * Allows the owner to add campsites, view details, and access lotteries.
 */
@Composable

fun OwnerHomeScreen (
    profile: UserProfile,
    onMessages: () -> Unit,
    onAddCampsiteClick: () -> Unit,
    onViewDetailsClick: (String) -> Unit,
    onViewLotteriesClick: () -> Unit,
    onViewReservationsClick: () -> Unit,
    onLogout: () -> Unit) {


    val campRepository = remember { CampsiteRepository() }
    var campsites by remember { mutableStateOf<List<Campsite>>(emptyList()) }


    // load campsites once when the screen opens
    LaunchedEffect(Unit) {
        campRepository.getOwnerCampsites(profile.uid) { result, _ ->
            if (result != null) {
                campsites = result
            }
        }
    }




    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QuartzCream)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(QuartzGreen),
        ) {
            Text(

                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 24.dp),
                text = "Owner Home",
                fontSize = 30.sp,
                color = QuartzWhite,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold


            )
        }



        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(24.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Your Campsites", Modifier.weight(1f), fontSize = 22.sp,
                    color = QuartzGreen, fontWeight = FontWeight.Bold)
                HomeMessages(profile.uid, onOpen = onMessages)
            }
            Spacer(Modifier.height(12.dp))
            // main content column, scrolls when there are lots of campsites
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (campsite in campsites) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .background(
                                    color = Color(0xFFD9D9D9),
                                    shape = RoundedCornerShape(10.dp)
                                ),
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(
                                    text = campsite.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    modifier = Modifier.padding(
                                        horizontal = 14.dp,
                                        vertical = 10.dp
                                    )
                                )
                                Text(
                                    text = campsite.location,
                                    fontSize = 15.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                                Text(
                                    text = "Max guests: ${campsite.maxOccupancy}",
                                    fontSize = 15.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                )

                                TextButton(
                                    onClick = { onViewDetailsClick(campsite.id) },
                                    modifier = Modifier.align(Alignment.End).padding(end = 4.dp)
                                ) {
                                    Text("View Details →", color = QuartzGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                // add campsite, lottery list, reservations buttons
                Button(
                    onClick = onAddCampsiteClick,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = QuartzGreen, contentColor = QuartzWhite)
                ) {
                    Text("Add Campsite", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onViewLotteriesClick,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Lottery List", color = QuartzGreen)
                }
                OutlinedButton(
                    onClick = onViewReservationsClick,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("View Reservations", color = QuartzGreen)
                }


            }
        }
        HomeLogoutButton(onLogout)
    }
}
