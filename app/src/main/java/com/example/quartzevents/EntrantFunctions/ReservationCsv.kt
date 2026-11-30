package com.example.quartzevents.EntrantFunctions

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.quartzevents.Classes.Reservation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Formats one reservation as a CSV header and quoted data row with CRLF line endings. */
internal fun Reservation.toReceiptCsv(): String {
    val header = "Reservation ID,Campsite ID,Check-in,Check-out,Guests,Status"
    val fields = listOf(id, campsiteId, startDate, endDate, guests.toString(), status)
    val row = fields.joinToString(",") { "\"" + it.replace("\"", "\"\"") + "\"" }
    return "$header\r\n$row\r\n"
}

/**
 * Opens Android's document picker and writes the selected reservation to the chosen file.
 *
 * @param onError Called if the selected file cannot be written. Cancelling the picker leaves it untouched.
 */
@Composable
internal fun rememberReservationCsvDownload(onError: () -> Unit): (Reservation) -> Unit {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    var pendingCsv by rememberSaveable { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(CreateDocument("text/csv")) { uri ->
        val csv = pendingCsv
        pendingCsv = ""
        if (uri != null && csv.isNotEmpty()) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        checkNotNull(resolver.openOutputStream(uri)).bufferedWriter().use { it.write(csv) }
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    onError()
                }
            }
        }
    }
    return { reservation ->
        pendingCsv = reservation.toReceiptCsv()
        picker.launch("reservation-${reservation.id}.csv")
    }
}
