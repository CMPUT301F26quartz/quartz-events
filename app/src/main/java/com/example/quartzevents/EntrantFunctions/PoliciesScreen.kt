package com.example.quartzevents.EntrantFunctions

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


/**
 * Displays the app policies and guidelines.
 *
 * @param onBack Returns to the settings screen.
 */
@Composable
fun PoliciesScreen(onBack: () -> Unit) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F5ED))
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("Back")
        }
        Text(
            "App Policies & Guidelines",
            fontSize = 24.sp,
            color = Color(0XFF244D3D)
        )

        Spacer(Modifier.height(20.dp))

        Text(
            """
                1. Provide accurate personal and reservation information.
                
                2. Join lotteries within their registration period.
                
                3. Respect campsite rules and maximum occupancy.
                
                4. Cancel reservations if you cannot attend.

                5. Respect other campers and keep campsites clean.

                6. Submit honest and respectful ratings and reviews.

                7. Do not send offensive or inappropriate messages.

                8. Administrators may remove content or profiles that violate app policies.
       
            """.trimIndent(),
            fontSize = 16.sp,
            color = Color.DarkGray
        )
    }
}