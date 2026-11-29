package com.example.quartzevents.OwnerFunctions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quartzevents.Classes.Campsite
import com.example.quartzevents.Classes.Reservation
import com.example.quartzevents.Classes.User
import com.example.quartzevents.Repositories.ReservationRepository
import com.example.quartzevents.Repositories.UserRepoMain
import com.google.firebase.firestore.FirebaseFirestore
import java.time.LocalDate

/**
 * Shows reservations for an owner's campsites.
 * Lets the owner reject active reservations.
 * issues:
 *  calendar only shows current month
 */
@Composable
fun OwnerReservationsScreen(ownerId: String, back: () -> Unit) {
    // repos used to load campsites, reservations, and user stuff
    val campRepo = remember { CampsiteRepository() }
    val resRepo = remember { ReservationRepository() }
    val userRepo = remember { UserRepoMain() }

    var campsites by remember { mutableStateOf<List<Campsite>>(emptyList()) }
    var allReservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
    var allUsers by remember { mutableStateOf<List<User>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showConfirmDialog by remember { mutableStateOf<Reservation?>(null) }

    // gets campsites for owner first then reservations after..
    LaunchedEffect(ownerId) {
        allUsers = userRepo.getAllUsers()

        campRepo.getOwnerCampsites(ownerId) { campsiteList, _ ->
            if (campsiteList != null) {
                campsites = campsiteList
                val fetchedReservations = mutableListOf<Reservation>()
                var fetched = 0

                if (campsiteList.isEmpty()) {
                    isLoading = false
                } else {
                    for (camp in campsiteList) {
                        resRepo.getCampsiteReservations(camp.id) { resList, _ ->
                            if (resList != null) {
                                for (res in resList) {
                                    fetchedReservations.add(res)
                                }
                            }
                            fetched++
                            if (fetched == campsiteList.size) {
                                allReservations = fetchedReservations.sortedBy { it.startDate }
                                isLoading = false
                            }
                        }
                    }
                }
            } else {
                isLoading = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF7F5ED))) {
        Box(modifier = Modifier.fillMaxWidth().height(150.dp).background(Color(0xFF254D3C)), contentAlignment = Alignment.CenterStart) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = back) {
                    Text(text = "<", color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp))
                }
                Text(text = "Reservations", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
        }

        TabRow(selectedTabIndex = selectedTab, containerColor = Color(0xFF254D3C), contentColor = Color.White) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Active") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Past") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Cancelled") })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Rejected") })
            Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text("Calendar") })
        }

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Loading...", color = Color(0xFF244D3D)) }
        } else {
            val today = LocalDate.now().toString()

            if (selectedTab == 4) {
                val bookedDates = mutableSetOf<String>()
                for (res in allReservations) {
                    if (res.status == "confirmed") {
                        try {
                            var current = LocalDate.parse(res.startDate)
                            val end = LocalDate.parse(res.endDate)
                            while (current.isBefore(end)) {
                                bookedDates.add(current.toString())
                                current = current.plusDays(1)
                            }
                        } catch (_: Exception) { }
                    }
                }

                val todayDate = LocalDate.now()
                val currentMonth = todayDate.month
                val currentYear = todayDate.year
                val daysInMonth = todayDate.lengthOfMonth()
                val firstDayOfMonth = todayDate.withDayOfMonth(1).dayOfWeek.value

                Column(modifier = Modifier.padding(14.dp)) {
                    Text("$currentMonth $currentYear", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Spacer(modifier = Modifier.height(10.dp))

                    LazyVerticalGrid(columns = GridCells.Fixed(7), modifier = Modifier.fillMaxWidth()) {
                        val days = listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
                        items(days) { day ->
                            Text(day, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        var emptyDays = firstDayOfMonth - 1
                        if (emptyDays < 0) emptyDays = 6
                        if (emptyDays > 0) {
                            items(emptyDays) {
                                Box(modifier = Modifier.padding(2.dp).size(40.dp))
                            }
                        }

                        items(daysInMonth) { index ->
                            val dayNum = index + 1
                            val dateString = "${currentYear}-${currentMonth.value.toString().padStart(2, '0')}-${dayNum.toString().padStart(2, '0')}"

                            var isBooked = false
                            if (bookedDates.contains(dateString)) {
                                isBooked = true
                            }

                            var boxColor = Color(0xFFD9D9D9)
                            if (isBooked) {
                                boxColor = Color(0xFF911A1A)
                            }

                            var textColor = Color.Black
                            if (isBooked) {
                                textColor = Color.White
                            }

                            Box(
                                modifier = Modifier.padding(2.dp).size(40.dp).background(boxColor, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(dayNum.toString(), color = textColor, fontSize = 14.sp)
                            }
                        }
                    }
                }
            } else {
                // tab filtering
                val filteredList = mutableListOf<Reservation>()
                for (res in allReservations) {
                    if (selectedTab == 0) {
                        if (res.status == "confirmed" && res.endDate >= today) {
                            filteredList.add(res)
                        }
                    } else if (selectedTab == 1) {
                        if (res.status == "confirmed" && res.endDate < today) {
                            filteredList.add(res)
                        }
                    } else if (selectedTab == 2) {
                        if (res.status == "cancelled") {
                            filteredList.add(res)
                        }
                    } else if (selectedTab == 3) {
                        if (res.status == "rejected") {
                            filteredList.add(res)
                        }
                    }
                }

                if (filteredList.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No reservations found here.", color = Color.Gray)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filteredList) { res ->
                            var campName = "Unknown Campsite"
                            for (camp in campsites) {
                                if (camp.id == res.campsiteId) {
                                    campName = camp.name
                                }
                            }

                            var guestName = res.entrantName
                            if (guestName == "") {
                                for (user in allUsers) {
                                    if (user.uid == res.entrantId) {
                                        guestName = user.name
                                    }
                                }
                            }
                            if (guestName == "") {
                                guestName = "Unknown Guest"
                            }

                            Box(modifier = Modifier.fillMaxWidth().background(Color(0xFFD9D9D9), shape = RoundedCornerShape(10.dp))) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(text = campName, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = "Guest: $guestName", fontSize = 15.sp)
                                    Text(text = "Dates: ${res.startDate} to ${res.endDate}", fontSize = 15.sp)
                                    Text(text = "Guests: ${res.guests}", fontSize = 15.sp)
                                    Text(text = "Status: ${res.status}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF254D3C))

                                    if (selectedTab == 0) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = { showConfirmDialog = res },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text("Reject", color = Color.White)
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

    //  confirm rejecting a reservation
    if (showConfirmDialog != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = null },
            title = { Text("Reject Reservation") },
            text = { Text("Are you sure you want to reject this reservation?") },
            confirmButton = {
                TextButton(onClick = {
                    val resToReject = showConfirmDialog!!
                    FirebaseFirestore.getInstance().collection("Reservations")
                        .document(resToReject.id)
                        .update("status", "rejected")
                        .addOnSuccessListener {
                            val updatedList = mutableListOf<Reservation>()
                            for (r in allReservations) {
                                if (r.id == resToReject.id) {
                                    updatedList.add(r.copy(status = "rejected"))
                                } else {
                                    updatedList.add(r)
                                }
                            }
                            allReservations = updatedList
                            showConfirmDialog = null
                        }
                }) { Text("Yes", color = Color.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = null }) { Text("No") }
            }
        )
    }
}