package com.example.quartzevents.EntrantFunctions

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import com.example.quartzevents.ui.QuartzPage
import com.example.quartzevents.ui.theme.Green1
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quartzevents.Classes.Date
import com.example.quartzevents.Classes.Lottery
import com.example.quartzevents.Repositories.ReservationRepository
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Displays the reservation form for lottery winners.
 * Allows campsite selection, booking details and reservation confirmation.
 */
@Composable
fun MakeReservationScreen(
    onBack: () -> Unit,
    onReservationCreated: () -> Unit
) {
    val repository = remember { ReservationRepository() }

    val db = remember { FirebaseFirestore.getInstance() }
    val campsiteNames = remember {
        mutableStateMapOf<String, String>()
    }

    var lotteries by remember {
        mutableStateOf<List<Pair<String, Lottery>>>(emptyList())
    }

    var selectedLotteryId by remember { mutableStateOf("") }
    var selectedCampsiteId by remember { mutableStateOf("") }

    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }
    var guests by remember { mutableStateOf("") }

    var loading by remember { mutableStateOf(true) }
    var submitting by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var showConfirmation by remember { mutableStateOf(false) }

    // Load lotteries won by the current entrant.
    LaunchedEffect(Unit) {
        repository.getWonLotteries { result, error ->
            lotteries = result ?: emptyList()
            message = error ?: ""
            loading = false
        }
    }

    val selectedLottery = lotteries.find {
        it.first == selectedLotteryId
    }?.second

    if (selectedLottery != null) {
        for (campsiteId in selectedLottery.campsites) {
            db.collection("campsites")
                .document(campsiteId)
                .get()
                .addOnSuccessListener { document ->
                    val name = document.getString("name")

                    campsiteNames[campsiteId] =
                        name ?: campsiteId
                }
        }
    }
    val bookingStart = selectedLottery?.bookingStart
    val bookingEnd = selectedLottery?.bookingEnd

    BackHandler(onBack = onBack)
    QuartzPage("Make Reservation", onBack,
        contentModifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp)
    ) {
        if (loading) {
            CircularProgressIndicator()
        } else if (lotteries.isEmpty()) {
            if (message.isBlank()) {
                Text("You have not won any lotteries yet.")
            }
        } else {

            Text("Select a lottery", style = MaterialTheme.typography.titleMedium,
                    color = Green1, fontWeight = FontWeight.Bold)

            lotteries.forEach { (id, lottery) ->

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = selectedLotteryId == id,
                        onClick = {
                            selectedLotteryId = id
                            selectedCampsiteId = ""
                        }
                    )

                    Text(
                        text = lottery.name
                    )
                }
            }

            selectedLottery?.let { lottery ->

                Spacer(modifier = Modifier.height(16.dp))

                Text("Select a campsite", style = MaterialTheme.typography.titleMedium,
                    color = Green1, fontWeight = FontWeight.Bold)

                for (campsiteId in lottery.campsites) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedCampsiteId == campsiteId,
                            onClick = {
                                selectedCampsiteId = campsiteId
                            }
                        )

                        Text(
                            text = campsiteNames[campsiteId] ?: campsiteId
                        )
                    }
                }


            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = startDate,
                onValueChange = { startDate = it },
                label = { Text("Check-in (yyyy-MM-dd)") },
                supportingText = bookingStart?.let { date -> { Text("Starting $date") } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = endDate,
                onValueChange = { endDate = it },
                label = { Text("Check-out (yyyy-MM-dd)") },
                supportingText = bookingEnd?.let { date -> { Text("Ending $date") } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = guests,
                onValueChange = { guests = it },
                label = { Text("Number of guests") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                enabled = !submitting &&
                        selectedLotteryId.isNotBlank() &&
                        selectedCampsiteId.isNotBlank(),

                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(8.dp),

                onClick = {

                    val guestCount = guests.toIntOrNull()

                    if (guestCount == null || guestCount < 1) {
                        message = "Please enter a valid guest count."
                    } else {

                        if (Date(startDate).isBefore(Date(bookingStart!!))) {
                            message = "Please enter a start date after the accepted date."
                        } else if (Date(endDate).isAfter(Date(bookingEnd!!))) {
                            message = "Please enter an end date before the accepted date."
                        } else {
                            submitting = true
                            message = ""

                            repository.makeReservation(
                                lotteryId = selectedLotteryId,
                                campsiteId = selectedCampsiteId,
                                guests = guestCount,
                                startDate = startDate,
                                endDate = endDate
                            ) { success, result ->

                                submitting = false

                                if (success) {
                                    showConfirmation = true
                                } else {
                                    message = result
                                }
                            }
                        }
                    }
                }
            ) {
                Text(
                    if (submitting) "Booking..."
                    else "Confirm Reservation"
                )
            }
        }

        if (message.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = message,
                color = MaterialTheme.colorScheme.error
            )
        }
    }

    // Display confirmation after a successful reservation.
    if (showConfirmation) {

        AlertDialog(
            onDismissRequest = {},

            title = {
                Text("Reservation Confirmed")
            },

            text = {
                Text(
                    "Your campsite reservation has been " +
                            "successfully created."
                )
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmation = false
                        onReservationCreated()
                    }
                ) {
                    Text("View Reservations")
                }
            }
        )
    }
}