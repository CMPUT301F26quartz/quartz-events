package com.example.quartzevents.EntrantFunctions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quartzevents.Messaging.HomeMessages
import com.example.quartzevents.Classes.Lottery
import com.example.quartzevents.LotteryFunctions.LotteryResultsDisplay
import com.example.quartzevents.LotteryFunctions.LotteryStatusScreen
import com.example.quartzevents.model.UserProfile
import com.example.quartzevents.ui.HomeLogoutButton

/**
 * Shows the signed-in entrant's home page with campsite search and logout actions.
 *
 * @param profile The signed-in user's profile.
 * @param onSearch Opens the campsite search page.
 * @param onLogout Signs the user out.
 * @param onMakeReservation Opens the booking screen.
 * @param onReservations Opens the entrant's reservations.
 * @param onSettings Opens the profile and settings screen.
 * @param onMessages Opens the messages screen.
 */
@Composable
fun EntrantHomeScreen(
    profile: UserProfile, onSearch: () -> Unit, onLogout: () -> Unit, onMessages: () -> Unit,
    onMakeReservation: () -> Unit, onReservations: () -> Unit, onSettings: () -> Unit,
    lotteries: List<Lottery>, lotteriesLoading: Boolean, lotteryError: String?
) {
    val darkGreen = Color(0xFF244D3D)
    val backgroundCream = Color(0xFFF7F5ED)
    var expanded by rememberSaveable(profile.uid) { mutableStateOf(false) }
    var selectedId by rememberSaveable(profile.uid) { mutableStateOf<String?>(null) }
    val joined = lotteries.filter { !it.id.isNullOrBlank() && profile.uid in it.entrants }
    val lottery = joined.firstOrNull { it.id == selectedId }
    val lotteryId = lottery?.id
    if (lotteryId != null) {
        val back = { selectedId = null }
        if (lottery.drawComplete) {
            LotteryResultsDisplay(profile.uid, lotteryId, onAccept = {
                back()
                onMakeReservation()
            }, onDecline = back, onBack = back)
        } else {
            LotteryStatusScreen(lotteryId, profile.uid, onRemove = back, onBack = back)
        }
        return
    }

    Column(
        Modifier.fillMaxSize().background(backgroundCream)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(
                Modifier.fillMaxWidth().background(darkGreen)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                    .padding(horizontal = 28.dp, vertical = 28.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Quartz", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Role: Entrant", color = Color.White, fontSize = 12.sp)
                }
                Spacer(Modifier.height(28.dp))
                Text("Welcome back!", color = Color.White, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                Text(profile.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }

            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Find Your Next Campsite", Modifier.weight(1f), color = darkGreen,
                        fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    HomeMessages(profile.uid, profile.notificationsEnabled, onMessages)
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onSearch,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = darkGreen, contentColor = Color.White)
                ) {
                    Text("Explore Campsites →", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)) {
                    Text("My Lotteries", color = darkGreen, fontWeight = FontWeight.Bold)
                }
                if (expanded) {
                    when {
                        lotteriesLoading -> CircularProgressIndicator(color = darkGreen)
                        lotteryError != null -> Text(lotteryError)
                        joined.isEmpty() -> Text("You haven’t joined any lotteries yet.")
                        else -> joined.forEach { draw ->
                            TextButton(onClick = { selectedId = draw.id }) {
                                Text(draw.name, color = darkGreen)
                            }
                        }
                    }
                }
                // Opens the reservation booking screen
                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onMakeReservation,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = darkGreen,
                        contentColor = Color.White
                    )
                ) {
                    Text("Make Reservation", fontWeight = FontWeight.Bold)
                }
                //Opens the entrant's existing reservations.
                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onReservations,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = darkGreen,
                        contentColor = Color.White
                    )
                ) {
                    Text("My Reservations", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onSettings,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = darkGreen,
                        contentColor = Color.White
                    )
                ) {
                    Text("Profile & Settings", fontWeight = FontWeight.Bold)
                }
            }
        }

        HomeLogoutButton(onLogout)
    }
}
