/**
 * allows admin to switch into entrant or owner accounts
 */

package com.example.quartzevents.AdminFunctions

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.example.quartzevents.QuartzEventsApp
import com.example.quartzevents.Repositories.AuthRepository
import com.example.quartzevents.model.UserProfile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier


/**
 * logs admin out of admin account and logins them into the admin-entrant account
 */
@Composable
fun SwitchToEntrant() {
    val repo = remember { AuthRepository() }
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        repo.logout()
        repo.login(
            email = "admin_entrant@email.com",
            password = "adminE"
        ) { success, error ->
            if (!success) {
                errorMessage = error ?: "Login failed"
                return@login
            }
            val uid = repo.getCurrentUserId()
            if (uid == null) {
                errorMessage = "No user after login"
                return@login
            }
            repo.getUserProfile(uid) { p, e ->
                if (p != null) profile = p else errorMessage = e ?: "Could not load profile"
            }
        }
    }

    when {
        profile != null -> QuartzEventsApp(adminSwitch = profile)
        errorMessage != null -> Text(errorMessage!!)
        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}


/**
 * logs admin out of admin account and logins them into the admin-owner account
 */
@Composable
fun SwitchToOwner() {
    val repo = remember { AuthRepository() }
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        repo.logout()
        repo.login(
            email = "admin_owner@email.com",
            password = "adminO"
        ) { success, error ->
            if (!success) {
                errorMessage = error ?: "Login failed"
                return@login
            }
            val uid = repo.getCurrentUserId()
            if (uid == null) {
                errorMessage = "No user after login"
                return@login
            }
            repo.getUserProfile(uid) { p, e ->
                if (p != null) profile = p else errorMessage = e ?: "Could not load profile"
            }
        }
    }

    when {
        profile != null -> QuartzEventsApp(adminSwitch = profile)
        errorMessage != null -> Text(errorMessage!!)
        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}