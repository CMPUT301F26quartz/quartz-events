package com.example.quartzevents.EntrantFunctions

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Displays the entrant's profile and settings.
 *
 * @param onBack Returns to the home screen.
 */
@Composable
fun EntrantSettingsScreen(onBack: () -> Unit) {
    var showPolicies by rememberSaveable {
        mutableStateOf(false)
    }

    if (showPolicies) {
        PoliciesScreen(onBack = { showPolicies = false })
    } else {
        BackHandler { onBack() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF7F5ED))
                .safeDrawingPadding()
                .padding(18.dp)
        ) {
            TextButton(onClick = onBack) {
                Text("Back")
            }




            Text("Profile & Settings", fontSize = 24.sp)

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = { showPolicies = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF244D3D)
                )
            ) {
                Text("App Policies & Guidelines")
            }

        }
    }
}
