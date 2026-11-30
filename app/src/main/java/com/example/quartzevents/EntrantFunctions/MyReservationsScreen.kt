package com.example.quartzevents.EntrantFunctions

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.example.quartzevents.ui.QuartzPage
import com.example.quartzevents.ui.theme.Green1
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quartzevents.Classes.Reservation
import com.example.quartzevents.Repositories.ReservationRepository
import java.time.LocalDate

/**
 * Displays the entrant's active, past and cancelled reservations.
 * Allows entrants to cancel eligible reservations.
 */
@Composable
fun MyReservationsScreen(onBack: () -> Unit) {
    val repository = remember { ReservationRepository() }

    var reservations by remember {
        mutableStateOf<List<Reservation>>(emptyList())
    }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }
    val downloadCsv = rememberReservationCsvDownload { message = "Could not save the CSV. Please try again." }
    BackHandler(onBack = onBack)
    var showPast by remember { mutableStateOf(false) }
    var cancelling by remember { mutableStateOf(false) }

    var selectedReservation by remember {
        mutableStateOf<Reservation?>(null)
    }

    /** Loads and refreshes the entrant's reservations. */
    fun loadReservations() {
        loading = true

        repository.getMyReservations { result, error ->
            reservations = result ?: emptyList()
            message = error ?: ""
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        loadReservations()
    }

    val today = LocalDate.now().toString()

    val visibleReservations = reservations.filter { reservation ->
        val isPast = reservation.endDate <= today ||
                reservation.status == "cancelled"

        if (showPast) isPast else !isPast
    }

    QuartzPage("My Reservations", onBack, contentModifier = Modifier.padding(18.dp)) {
        PrimaryTabRow(selectedTabIndex = if (showPast) 1 else 0) {
            Tab(selected = !showPast, onClick = { showPast = false }, text = { Text("Active") })
            Tab(selected = showPast, onClick = { showPast = true }, text = { Text("Past / Cancelled") })
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (message.isNotBlank()) {
            Text(message)
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (loading) {
            CircularProgressIndicator()
        } else if (visibleReservations.isEmpty()) {
            Text("No reservations found.")
        } else {

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                items(
                    visibleReservations,
                    key = { it.id }
                ) { reservation ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFD9D9D9), contentColor = Color(0xFF303834))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text("Campsite ID: ${reservation.campsiteId}", style = MaterialTheme.typography.titleMedium,
                                color = Green1, fontWeight = FontWeight.SemiBold)
                            Text("Check-in: ${reservation.startDate}")
                            Text("Check-out: ${reservation.endDate}")
                            Text("Guests: ${reservation.guests}")
                            Text("Status: ${reservation.status}")
                            OutlinedButton(onClick = { downloadCsv(reservation) }) { Text("Download CSV") }

                            if (
                                !showPast &&
                                reservation.status == "confirmed" &&
                                reservation.startDate >= today
                            ) {
                                Spacer(
                                    modifier = Modifier.height(8.dp)
                                )
                                Button(
                                    onClick = {
                                        selectedReservation = reservation
                                    }
                                ) {
                                    Text("Cancel Reservation")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedReservation?.let { reservation ->

        AlertDialog(
            onDismissRequest = {
                if (!cancelling) {
                    selectedReservation = null
                }
            },

            title = {
                Text("Cancel Reservation?")
            },

            text = {
                Text(
                    "Are you sure you want to cancel this reservation?"
                )
            },

            confirmButton = {

                TextButton(
                    enabled = !cancelling,
                    onClick = {

                        cancelling = true

                        repository.cancelReservation(
                            reservation.id
                        ) { success, result ->

                            cancelling = false
                            selectedReservation = null

                            if (success) {
                                loadReservations()
                            } else {
                                message = result
                            }
                        }
                    }
                ) {
                    Text("Yes, Cancel")
                }
            },

            dismissButton = {

                TextButton(
                    enabled = !cancelling,
                    onClick = {
                        selectedReservation = null
                    }
                ) {
                    Text("Keep Reservation")
                }
            }
        )
    }
}
