/**
 * Shows all notifications and direct messages between users
 *
 *  * @param back to support ability to return to the admin dashboard
 *  * @return None
 */

package com.example.quartzevents.AdminFunctions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import android.icu.text.DateFormat
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quartzevents.Repositories.MessageRepo
import com.example.quartzevents.Repositories.UserRepoMain

@Composable
fun AdminActivityLogsScreen(back: () -> Unit){
    val messagesRepository = remember{ MessageRepo() }
    var viewNotifications by remember { mutableStateOf(true) }

    val usersRepository = remember { UserRepoMain() }
    val users = usersRepository.getAllUsers()

    DisposableEffect(messagesRepository, usersRepository) {
        onDispose {
            messagesRepository.stopListening()
            usersRepository.stopListening()
        }
    }
    val messages = if (viewNotifications) {
        messagesRepository.getAllNotifications().sortedByDescending { it.sentAt }
    } else {
        messagesRepository.getAllDirectMessages()
    }
    val dateFormat = remember { DateFormat.getDateTimeInstance() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F6ED))
            .safeDrawingPadding()
            .imePadding(),
    ) {
        //Banner Title
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(Color(0xFF254D3C)),
            contentAlignment = Alignment.CenterStart
        ) {
            Row() {
                //back button, leads back to AdminDashboard
                TextButton(onClick = back) {
                    Text(
                        text = "<",
                        color = Color(0xFFFFFFFF),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
                Text(
                    text = "Activity Logs",
                    color = Color(0xFFFFFFFF),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(vertical = 8.dp, horizontal = 5.dp)
                )
            }
        }//end Banner Box

        //Acivities Log Choices
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ){
            //Notifications selection
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if(viewNotifications) Color(0xFFF7F5EC) else Color(0xFFD9D9D9))
                    .clickable { viewNotifications = true },
                contentAlignment = Alignment.Center
            ){
                Text(
                    text = "Notifications",
                    fontSize = 15.sp
                )
            }//end Notifications

            //Direct Messages Selection
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if(!viewNotifications) Color(0xFFF7F5EC) else Color(0xFFD9D9D9))
                    .clickable { viewNotifications = false },
                contentAlignment = Alignment.Center
            ){
                Text(
                    text = "Direct Messages",
                    fontSize = 15.sp
                )
            }//end direct
        }//end menu row

        //Title 2
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (viewNotifications) "All Notifications" else "All Direct Messages",
            color = Color(0xFF244D3D),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                messagesRepository.isLoading -> Text("Loading…")
                messagesRepository.errorMessage != null -> Text("Could not load activity logs.")
                viewNotifications && messagesRepository.resultsError != null -> Text(messagesRepository.resultsError.orEmpty())
                messages.isEmpty() && viewNotifications -> Text("No notifications yet.")
            }
            for (message in messages) {
                //Finding the email of the sender and of the receiver
                var senderEmail = message.senderName.ifBlank { message.senderId }
                var receiverEmail = message.receiverName.ifBlank { message.receiverId }
                for(user in users){
                    if(user.uid == message.senderId) senderEmail = user.email
                    else if(user.uid == message.receiverId) receiverEmail = user.email
                }

                //drawing one box for the message's data to be written in
                Box(
                    modifier = Modifier
                        .width(350.dp)
                        .background(color = Color(0xFFD9D9D9), shape = RoundedCornerShape(10.dp)),
                ){
                    Column(Modifier.padding(bottom = 12.dp)) {
                        //sender email
                        Text(
                            text = "Sender: $senderEmail",
                            fontSize = 15.sp,
                            modifier = Modifier.padding(start = 15.dp, top = 15.dp)
                        )
                        //receiver email
                        Text(
                            text = "Receiver: $receiverEmail",
                            fontSize = 15.sp,
                            modifier = Modifier.padding(start = 15.dp, top = 5.dp)
                        )
                        //message
                        Text(
                            text = "Message: ${message.message}",
                            fontSize = 15.sp,
                            modifier = Modifier.padding(start = 15.dp, top = 5.dp),
                        )
                        if (viewNotifications) {
                            val sentAt = message.sentAt?.let { dateFormat.format(it.toDate()) } ?: "Unavailable"
                            Text("Sent: $sentAt", fontSize = 13.sp, modifier = Modifier.padding(start = 15.dp))
                        }
                    }
                }//end message box
                Spacer(modifier = Modifier.height(10.dp))
            }//end loop
        }//end all messages

    }
}
