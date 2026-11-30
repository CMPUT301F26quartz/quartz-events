/**
 * Showcases the admin's dashboard and acts as a gateway to allow the user to view and perform other tasks
 *
 * The dashboard screen has a logout button that signs the admin user out and takes them
 * back to the login page. It has buttons for the admin to manage all campsites, manage all
 * profiles, manage all images, and view the activity log
 *
 * Supported screens:
 *  - manage campsites
 *  - manage profiles
 *  - manage images
 *  - view activity log
 *  - manage ratings and reviews
 *  - switch roles (entrant or owner)
 *  - logout and return to sign in page
 *
 *  * @param onLogout to support logging out of the user's account
 *  * @return None
 */


package com.example.quartzevents.AdminFunctions

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HouseSiding
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import com.example.quartzevents.AdminFunctions.AdminBrowseImagesScreen

@Composable
fun AdminDashboardScreen(onLogout: () -> Unit){
    var openCampsites by remember { mutableStateOf(false) }
    var openProfiles by remember { mutableStateOf(false) }
    var openImages by remember { mutableStateOf(false) }
    var openActivityLog by remember { mutableStateOf(false) }
    var openRatingsAndReviews by remember { mutableStateOf(false) }
    var openSettings by remember { mutableStateOf(false) }


    //TODO: add redirections to other screens
    if(openCampsites){AdminBrowseCampsitesScreen({openCampsites=false})}
    else if(openProfiles){AdminBrowseProfilesScreen({openProfiles=false})}
    else if(openActivityLog){AdminActivityLogsScreen({openActivityLog=false})}
    else if(openSettings){AdminSettingsScreen({openSettings=false})}
    else if(openImages){ AdminBrowseImagesScreen({ openImages = false }) }
    else if(openRatingsAndReviews){AdminRatingsAndReviewsScreen{openRatingsAndReviews = false}}

    else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8F6ED))
                .verticalScroll(rememberScrollState())
                .safeDrawingPadding()
                .imePadding(),
        ) {
            //Title Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(Color(0xFF254D3C)),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    text = "Admin Dashboard",
                    color = Color(0xFFFFFFFF),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Log Out",
                    modifier = Modifier
                        .padding(end = 15.dp, top = 15.dp)
                        .align(Alignment.TopEnd)
                        .clickable(onClick = onLogout)
                        .testTag("AdminLogOut"),
                    fontSize = 15.sp,
                    color = Color.White
                )
            }
            //Title 2
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Platform Management",
                color = Color(0xFF244D3D),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            )

            //Box Buttons
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
//                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                //***** Manage Campsites Box *****
                Box(
                    modifier = Modifier
                        .size(350.dp, 80.dp)
                        .background(color = Color(0xFFD9D9D9), shape = RoundedCornerShape(10.dp))
                        .clickable { openCampsites = true }
                        .testTag("Manage Campsites Box")
                ) {
                    //Campsites Icon
                    Image(
                        Icons.Default.HouseSiding,
                        "Campsites Icon",
                        modifier = Modifier
                            .padding(horizontal = 5.dp, vertical = 20.dp)
                            .size(50.dp)
                    )
                    //Texts
                    Column {
                        Text(
                            text = "Manage Campsites",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .padding(start = 60.dp, top = 17.dp)
                        )
                        Text(
                            text = "Browse and Remove Campsites",
                            fontSize = 15.sp,
                            modifier = Modifier.padding(start = 60.dp, top = 5.dp)
                        )
                    }
                }//End Manage Campsites

                //***** Manage Profiles Box *****
                Spacer(modifier = Modifier.height(15.dp))
                Box(
                    modifier = Modifier
                        .size(350.dp, 80.dp)
                        .background(color = Color(0xFFD9D9D9), shape = RoundedCornerShape(10.dp))
                        .clickable { openProfiles = true }
                        .testTag("Manage Profiles Box")
                ) {
                    //Profile Icons
                    Image(
                        Icons.Default.Person,
                        "Profiles Icon",
                        modifier = Modifier
                            .padding(horizontal = 5.dp, vertical = 20.dp)
                            .size(50.dp)
                    )
                    //Texts
                    Column {
                        Text(
                            text = "Manage Profiles",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .padding(start = 60.dp, top = 17.dp)
                        )
                        Text(
                            text = "Browse and Remove Accounts",
                            fontSize = 15.sp,
                            modifier = Modifier.padding(start = 60.dp, top = 5.dp)
                        )
                    }
                }//End Manage Profiles

                //***** Manage Images Box *****
                Spacer(modifier = Modifier.height(15.dp))
                Box(
                    modifier = Modifier
                        .size(350.dp, 80.dp)
                        .background(color = Color(0xFFD9D9D9), shape = RoundedCornerShape(10.dp))
                        //TODO: make clickable lead to manage images
                        .clickable { openImages = true }
                ) {
                    //Image Icon
                    Image(
                        Icons.Default.Image,
                        "Image Icon",
                        modifier = Modifier
                            .padding(horizontal = 5.dp, vertical = 20.dp)
                            .size(50.dp)
                    )
                    //Texts
                    Column {
                        Text(
                            text = "Manage Images",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .padding(start = 60.dp, top = 17.dp)
                        )
                        Text(
                            text = "Review Uploaded Images",
                            fontSize = 15.sp,
                            modifier = Modifier.padding(start = 60.dp, top = 5.dp)
                        )
                    }
                }//End Manage Images

                //***** Activity Logs Box *****
                Spacer(modifier = Modifier.height(15.dp))
                Box(
                    modifier = Modifier
                        .size(350.dp, 80.dp)
                        .background(color = Color(0xFFD9D9D9), shape = RoundedCornerShape(10.dp))
                        .clickable { openActivityLog = true }
                ) {
                    //List Icon
                    Image(
                        Icons.Default.List,
                        "List Icon",
                        modifier = Modifier
                            .padding(horizontal = 5.dp, vertical = 20.dp)
                            .size(50.dp)
                    )
                    //Texts
                    Column {
                        Text(
                            text = "Activity Logs",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .padding(start = 60.dp, top = 17.dp)
                        )
                        Text(
                            text = "Notifications and Messages",
                            fontSize = 15.sp,
                            modifier = Modifier.padding(start = 60.dp, top = 5.dp)
                        )
                    }
                }//End Activity Logs

                //***** Flagged Ratings and Reviews Box *****
                Spacer(modifier = Modifier.height(15.dp))
                Box(
                    modifier = Modifier
                        .size(350.dp, 80.dp)
                        .background(color = Color(0xFFD9D9D9), shape = RoundedCornerShape(10.dp))
                        //TODO: make cickable lead to ratings and reviews
                        .clickable { openRatingsAndReviews = true }
                ) {
                    //List Icon
                    Image(
                        Icons.Default.Flag,
                        "Flag Icon",
                        modifier = Modifier
                            .padding(horizontal = 5.dp, vertical = 20.dp)
                            .size(50.dp)
                    )
                    //Texts
                    Column {
                        Text(
                            text = "Flagged Ratings and Reviews",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .padding(start = 60.dp, top = 17.dp)
                        )
                        Text(
                            text = "Review Flagged Ratings and Reviews",
                            fontSize = 15.sp,
                            modifier = Modifier.padding(start = 60.dp, top = 5.dp)
                        )
                    }
                }//End Ratings and Reviews

                //***** Settings Box *****
                Spacer(modifier = Modifier.height(15.dp))
                Box(
                    modifier = Modifier
                        .size(350.dp, 80.dp)
                        .background(color = Color(0xFFD9D9D9), shape = RoundedCornerShape(10.dp))
                        //TODO: make cickable lead to ratings and reviews
                        .clickable { openSettings = true }
                ) {
                    //List Icon
                    Image(
                        Icons.Default.Settings,
                        "Settings Icon",
                        modifier = Modifier
                            .padding(horizontal = 5.dp, vertical = 20.dp)
                            .size(50.dp)
                    )
                    //Texts
                    Column {
                        Text(
                            text = "Settings",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .padding(start = 60.dp, top = 17.dp)
                        )
                        Text(
                            text = "Edit Account Settings and Role View",
                            fontSize = 15.sp,
                            modifier = Modifier.padding(start = 60.dp, top = 5.dp)
                        )
                    }
                }//End Settings

            }//End Boxes

        }
    }

}