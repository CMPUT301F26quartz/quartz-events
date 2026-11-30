/**
 * Shows all campsites, including the user's name and role, allows admin to remove a campsite
 *
 * Supported screens:
 *  - campsite details
 *  - confirm remove campsite option (future implementation)
 *
 *  * @param back to support ability to return to the admin dashboard
 *  * @return None
 */


package com.example.quartzevents.AdminFunctions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextDecoration
import com.example.quartzevents.Repositories.CampsiteRepoMain
import com.example.quartzevents.Repositories.UserRepoMain
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.example.quartzevents.Classes.Campsite
import com.example.quartzevents.EntrantFunctions.CampsiteDetailsScreen
import com.example.quartzevents.Repositories.CampsiteInfoRepository

@Composable
fun AdminBrowseCampsitesScreen(back: () -> Unit){
    val campsiteRepository = remember{ CampsiteRepoMain() }
    var campsites = campsiteRepository.getAllCamsites()

    val userRepository = remember{ UserRepoMain() }
    val owners = userRepository.getAllOwners()

    var confirmRemove by remember{ mutableStateOf(false) }
    var thisCampsite by remember { mutableStateOf<Campsite?>(null) }
    var showConfirmed by remember { mutableStateOf(false) }
    var seeDetails by remember { mutableStateOf(false) }

    val repo = remember { CampsiteInfoRepository() }
    if(seeDetails){
        CampsiteDetailsScreen(thisCampsite!!.id, onClick = {  }, onBack = {seeDetails=false}, repo)
    }
    else {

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
                        text = "Manage Campsites",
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
                text = "Registered Campsites",
                color = Color(0xFF244D3D),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            //deleting a campsite
            if (confirmRemove && thisCampsite != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VarifyRemoveCampsite(
                        thisCampsite,
                        confirm = {
                            deleteCampsiteReservations(thisCampsite!!.id)
                            campsiteRepository.deleteCampsite(thisCampsite!!.id)
                            confirmRemove = false
                            showConfirmed = true
                        },
                        cancel = {
                            confirmRemove = false
                        }
                    )
                }

            }
            if (showConfirmed) {
                DeleteCampsiteConfirmed(onOkay = { showConfirmed = false })
            }
            //end deleting a campsite

            Column(
                modifier = Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                for (campsite in campsites) {
                    //finding campsite owner
                    var ownerName: String? = null
                    for (owner in owners) {
                        if (owner.uid == campsite.ownerId) {
                            ownerName = owner.name
                        }
                    }

                    //drawing one box for the campsite's data to be written in
                    Box(
                        modifier = Modifier
                            .size(350.dp, 120.dp)
                            .background(
                                color = Color(0xFFD9D9D9),
                                shape = RoundedCornerShape(10.dp)
                            )
                    ) {
                        Column {
                            //Campsite name
                            Text(
                                text = campsite.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                modifier = Modifier.padding(start = 15.dp, top = 15.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            //campsite location
                            Text(
                                text = campsite.location,
                                fontSize = 15.sp,
                                modifier = Modifier.padding(start = 15.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Owner: $ownerName",
                                fontSize = 15.sp,
                                modifier = Modifier.padding(start = 15.dp)
                            )
                        }

                        //view details
                        Text(
                            text = "View Details >>",
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 15.dp, bottom = 5.dp)
                                .clickable {
                                    seeDetails = true
                                    thisCampsite = campsite
                                },
                            color = Color(0xFF324CA8)
                        )
                        //remove button
                        Button(
                            onClick = {
                                thisCampsite = campsite
                                confirmRemove = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF911A1A),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .padding(end = 10.dp, bottom = 5.dp)
                                .align(Alignment.BottomEnd)
                                .widthIn(min = 98.dp)
                                .height(35.dp)
                        ) {
                            Text(text = "Remove")
                        }
                    }//end box
                    Spacer(modifier = Modifier.height(10.dp))

                }//end loop

            }

        }//end screen column

    }

}
