package com.example.quartzevents.qr

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.quartzevents.EntrantFunctions.campsiteIdFromLink
import com.example.quartzevents.ui.theme.Beige1
import com.example.quartzevents.ui.theme.Green1
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/** Encodes the campsite document ID as a Quartz link, including IDs with spaces or punctuation. */
private fun campsiteQrImage(id: String): Bitmap {
    val link = Uri.Builder().scheme("quartz").authority("campsite").appendPath(id).build()
    val code = QRCodeWriter().encode(link.toString(), BarcodeFormat.QR_CODE, 0, 0)
    val pixels = IntArray(code.width * code.height) { i ->
        if (code[i % code.width, i / code.width]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
    }
    return Bitmap.createBitmap(pixels, code.width, code.height, Bitmap.Config.ARGB_8888)
}

/** Opens a scannable code for [id] and displays [name] above it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShowCampsiteQrButton(id: String, name: String) {
    var open by rememberSaveable(id) { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
        Text("Show QR Code", color = Green1)
    }
    if (open) {
        Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.fillMaxSize().background(Beige1), horizontalAlignment = Alignment.CenterHorizontally) {
                TopAppBar(
                    title = { Text("Campsite QR Code") },
                    navigationIcon = {
                        IconButton(onClick = { open = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Green1,
                        titleContentColor = Color.White, navigationIconContentColor = Color.White)
                )
                Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(name, style = MaterialTheme.typography.titleLarge, color = Green1)
                    Spacer(Modifier.height(16.dp))
                    Image(remember(id) { campsiteQrImage(id).asImageBitmap() }, "QR code for $name",
                        modifier = Modifier.size(280.dp), filterQuality = FilterQuality.None)
                }
            }
        }
    }
}

/** Opens the scanner and passes a valid campsite document ID to [onCampsite]. */
@Composable
internal fun ScanCampsiteQrButton(onCampsite: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var scanning by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    OutlinedButton(enabled = !scanning, onClick = {
        scanning = true
        error = null
        scope.launch {
            try {
                val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
                val barcode = GmsBarcodeScanning.getClient(context, options).startScan().await()
                val id = barcode.rawValue?.let(::campsiteIdFromLink)
                if (id == null) error = "This QR code does not link to a campsite." else onCampsite(id)
            } catch (failure: MlKitException) {
                if (failure.errorCode != MlKitException.CODE_SCANNER_CANCELLED) {
                    error = "Scanner unavailable. Check Google Play services and try again."
                }
            } finally {
                scanning = false
            }
        }
    }) { Text("Scan QR Code", color = Green1) }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}
