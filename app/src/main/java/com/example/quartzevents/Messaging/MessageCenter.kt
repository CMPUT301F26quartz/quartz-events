package com.example.quartzevents.Messaging

import android.content.Context
import android.icu.text.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.quartzevents.Repositories.MessageRepo
import com.example.quartzevents.EntrantFunctions.rememberReservationCsvDownload
import com.example.quartzevents.LotteryFunctions.LotteryResultsDisplay
import com.example.quartzevents.model.UserProfile
import com.example.quartzevents.ui.theme.Beige1
import com.example.quartzevents.ui.theme.Green1

private val mailColors = lightColorScheme(primary = Green1, surface = Beige1,
    secondaryContainer = Green1, onSecondaryContainer = Color.White)

/** Stores the inbox IDs already seen by each account on this device. */
private fun Context.inboxHistory() = getSharedPreferences("seen_inbox_messages", Context.MODE_PRIVATE)

/** Provides the shared toolbar and inset padding for mailbox screens. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MailPage(title: String, onBack: () -> Unit, action: @Composable RowScope.() -> Unit,
                      content: @Composable ColumnScope.() -> Unit) {
    MaterialTheme(colorScheme = mailColors, typography = MaterialTheme.typography) {
        Surface(Modifier.fillMaxSize()) {
            Column {
                TopAppBar(title = { Text(title, fontWeight = FontWeight.SemiBold) }, navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                }, actions = action, colors = TopAppBarDefaults.topAppBarColors(containerColor = Green1,
                    titleContentColor = Color.White, navigationIconContentColor = Color.White, actionIconContentColor = Color.White))
                Column(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 680.dp).fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .imePadding(), content = content)
            }
        }
    }
}

/**
 * Displays the signed-in user's inbox, sent messages, and reservation receipts.
 *
 * @param onAddCampsite Opens campsite creation from the owner composer.
 * @param onAcceptWin Opens booking from the selected lottery result.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageCenter(profile: UserProfile, onBack: () -> Unit, onAddCampsite: () -> Unit, onAcceptWin: () -> Unit) {
    var sent by rememberSaveable(profile.uid) { mutableStateOf(false) }
    var notificationsOnly by rememberSaveable(profile.uid) { mutableStateOf(false) }
    var newMessage by rememberSaveable(profile.uid) { mutableStateOf(false) }
    var replyId by rememberSaveable(profile.uid) { mutableStateOf<String?>(null) }
    var receipt by rememberSaveable(profile.uid) { mutableStateOf("") }
    var retry by remember { mutableIntStateOf(0) }
    var expanded by rememberSaveable(profile.uid) { mutableStateOf<String?>(null) }
    var selectedDraw by rememberSaveable(profile.uid) { mutableStateOf<String?>(null) }
    selectedDraw?.let { id ->
        val back = { selectedDraw = null }
        BackHandler(onBack = back)
        LotteryResultsDisplay(profile.uid, id, onAccept = onAcceptWin, onDecline = back, onBack = back)
        return
    }
    val downloadCsv = rememberReservationCsvDownload { receipt = "Could not save the CSV. Please try again." }
    val repo = remember(profile.uid, sent, retry, profile.notificationsEnabled) {
        MessageRepo.mailboxFor(profile.uid, sent, profile.notificationsEnabled)
    }
    DisposableEffect(repo) { onDispose { repo.stopListening() } }
    val reply = replyId?.let { id -> repo.getAllMessages().find { it.documentId == id } }
    val closeComposer = { newMessage = false; replyId = null }
    if (newMessage || reply != null) {
        ComposeMail(profile.uid, profile.role == "owner", reply, onAddCampsite, closeComposer) { count ->
            closeComposer()
            sent = true
            notificationsOnly = false
            receipt = if (count == 1) "Sent to 1 recipient." else "Sent to $count recipients."
        }
        return
    }
    val ownerSent = sent && profile.role == "owner"
    val messages = if (ownerSent && notificationsOnly) repo.getAllNotifications() else repo.getAllMessages()
    if (!sent && !repo.isLoading && repo.errorMessage == null && messages.isNotEmpty()) {
        val history = LocalContext.current.inboxHistory()
        val inboxIds = messages.map { it.documentId }.toSet()
        LaunchedEffect(profile.uid, inboxIds) {
            val seen = history.getStringSet(profile.uid, emptySet()).orEmpty()
            if (!seen.containsAll(inboxIds)) {
                history.edit().putStringSet(profile.uid, seen + inboxIds).apply()
            }
        }
    }
    val groups = messages.sortedByDescending { it.sentAt }.groupBy {
        if (sent && it.broadcastId.isNotBlank()) "broadcast/" + it.broadcastId else "message/" + it.documentId
    }
    BackHandler(onBack = onBack)
    MailPage("Messages", onBack, action = {
        IconButton(onClick = { replyId = null; newMessage = true }) { Icon(Icons.Default.Edit, "Compose new message") }
    }) {
        PrimaryTabRow(selectedTabIndex = if (sent) 1 else 0) {
            Tab(!sent, onClick = { sent = false; receipt = "" }, text = { Text("Inbox") })
            Tab(sent, onClick = { sent = true }, text = { Text("Sent") })
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
            if (ownerSent) FilterChip(notificationsOnly, onClick = { notificationsOnly = !notificationsOnly },
                label = { Text("Notifications only") })
            if (receipt.isNotBlank()) Text(receipt, color = Green1)
            repo.resultsError?.let { message ->
                Text(message)
                TextButton(onClick = { retry++ }) { Text("Retry") }
            }
            when {
                repo.isLoading -> CircularProgressIndicator()
                repo.errorMessage != null -> {
                    Text("Could not load messages.")
                    TextButton(onClick = { retry++ }) { Text("Retry") }
                }
                groups.isEmpty() -> Text(when {
                    ownerSent && notificationsOnly -> "No sent notifications yet."
                    sent -> "No sent messages yet."
                    else -> "Your inbox is empty."
                }, Modifier.padding(vertical = 24.dp))
                else -> LazyColumn {
                    items(groups.entries.toList(), key = { it.key }) { (key, deliveries) ->
                        val notice = deliveries.first()
                        val open = expanded == key
                        Column(Modifier.fillMaxWidth().clickable {
                            if (!sent && profile.role == "entrant" && notice.kind == "lottery_won" && notice.documentId.startsWith("draw/")) {
                                selectedDraw = notice.documentId.removePrefix("draw/")
                            } else {
                                expanded = if (open) null else key
                            }
                        }
                            .padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val contact = when {
                                    !sent -> notice.senderName.ifBlank { notice.senderId }
                                    deliveries.size == 1 -> "To " + notice.receiverName.ifBlank { notice.receiverId }
                                    else -> "To ${deliveries.size} recipients"
                                }
                                Text(contact, Modifier.weight(1f), fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                notice.sentAt?.let {
                                    Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(it.toDate()),
                                        Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Text(notice.title.ifBlank { if (notice.type == "direct") "Reservation message" else "Notification" },
                                color = Green1, style = MaterialTheme.typography.titleSmall)
                            Text(notice.message, maxLines = if (open) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis)
                            if (open && sent && deliveries.size > 1) Text(deliveries.joinToString { it.receiverName.ifBlank { it.receiverId } })
                            if (open && !sent && notice.type == "direct" && notice.reservationId.isNotBlank()) {
                                TextButton(onClick = { replyId = notice.documentId }) { Text("Reply") }
                            }
                            if (open && !sent && notice.kind == "reservation_confirmed") {
                                repo.reservationForReceipt(notice.reservationId)?.let { reservation ->
                                    OutlinedButton(onClick = { downloadCsv(reservation) }) { Text("Download CSV") }
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

/** Opens the inbox and shows a badge for unread messages. */
@Composable
internal fun HomeMessages(uid: String, notificationsEnabled: Boolean = true, onOpen: () -> Unit) {
    val repo = remember(uid, notificationsEnabled) { MessageRepo.mailboxFor(uid, false, notificationsEnabled) }
    DisposableEffect(repo) { onDispose { repo.stopListening() } }
    val history = LocalContext.current.inboxHistory()
    val seen = remember(uid, history) { history.getStringSet(uid, emptySet()).orEmpty() }
    InboxButton(hasUnread = repo.getAllMessages().any { it.documentId !in seen }, onOpen = onOpen)
}

/** Keeps the same mailbox action available in both read and unread states. */
@Composable
internal fun InboxButton(hasUnread: Boolean, onOpen: () -> Unit) {
    Box {
        OutlinedButton(onClick = onOpen, modifier = Modifier.semantics {
            if (hasUnread) stateDescription = "New messages"
        }) { Text("Messages") }
        if (hasUnread) {
            Badge(modifier = Modifier.align(Alignment.TopEnd).offset(x = (-2).dp, y = 5.dp),
                containerColor = Color(0xFFBA1A1A))
        }
    }
}
