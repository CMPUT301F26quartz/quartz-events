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
import com.example.quartzevents.model.UserProfile
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.quartzevents.Repositories.AuthRepository
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.example.quartzevents.uploadToImgBB
import androidx.compose.ui.text.input.PasswordVisualTransformation

/**
 * Displays the entrant's profile and settings.
 * Allows users to edit personal information, manage their
 * profile image, change notification settings and delete their account.
 * @param onBack Returns to the home screen.
 * @param profile The signed-in entrant's profile.
 * @param onDeleted Returns to log in after profile deletion.
 */
@Composable
fun EntrantSettingsScreen(profile: UserProfile, onBack: () -> Unit, onDeleted: () -> Unit) {
    val repository = remember { AuthRepository() }
    var message by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(profile.name) }
    var email by remember { mutableStateOf(profile.email) }
    var phoneNumber by remember { mutableStateOf(profile.phoneNumber) }
    var imageUrl by remember { mutableStateOf(profile.imageUrl) }
    var uploading by remember { mutableStateOf(false) }
    var showEmailDialog by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var showDeleteDailog by remember { mutableStateOf(false) }
    var deletePassword by remember { mutableStateOf("") }
    var notificationsEnabled by remember { mutableStateOf(profile.notificationsEnabled) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            uploading = true
            scope.launch {
                val url = uploadToImgBB(context, uri)

                if (url != null ) {
                    repository.updateProfileImage(url) { success, error ->
                        uploading = false
                        if (success) {
                            imageUrl = url
                            message = "Profile image updated"
                        } else {
                            message = error ?: "Update failed"
                        }
                    }
                } else {
                    uploading = false
                    message = "Image upload failed"
                }
            }
        }
    }


    var showPolicies by rememberSaveable {
        mutableStateOf(false)
    }

    if (showEmailDialog) {
        AlertDialog(
            onDismissRequest = {
                showEmailDialog = false
                password = ""
            },
            title = { Text("Change Email") },
            text = {
                Column {
                    Text("Enter your current password to change your login email.")

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = password.isNotBlank(),
                    onClick = {
                        showEmailDialog = false
                        saving = true

                        repository.changeEmail(email, password) { success, error ->
                            saving = false
                            password = ""

                            if (success) {
                                message = "Email updated successfully"
                            } else {
                                message = error ?: "Email change failed"
                            }
                        }
                    }
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showEmailDialog = false
                    password = ""
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteDailog) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDailog = false
                deletePassword = ""
            },
            title = { Text("Delete Profile") },
            text = {
                Column {
                    Text("Permanently delete your account?")

                    OutlinedTextField(
                        value = deletePassword,
                        onValueChange = { deletePassword = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = deletePassword.isNotBlank(),
                    onClick = {
                        saving = true
                        showDeleteDailog = false
                        repository.deleteProfile(deletePassword) { success, error ->
                            saving = false
                            deletePassword = ""
                            if (success) onDeleted()
                            else message = error ?: "Deletion failed"
                        }
                    }
                ) {
                    Text("Delete", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteDailog = false
                    deletePassword = ""
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showPolicies) {
        PoliciesScreen(onBack = { showPolicies = false })
    } else {
        BackHandler {
            if ( !saving && !uploading) {
                onBack()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF7F5ED))
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(18.dp)
        ) {
            TextButton(
                onClick = onBack,
                enabled = !saving && !uploading
            ) {
                Text("Back")
            }

            Text("Profile & Settings", fontSize = 24.sp)

            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .size(110.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(CircleShape)
                    .background(Color(0xFFD9D9D9)),
                contentAlignment = Alignment.Center
            ) {
                if (imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = "Profile image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text("No Image")
                }
            }

            Button(
                onClick = { imagePicker.launch("image/*") },
                enabled = !uploading && !saving,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF244D3D)
                )
            ) {
                Text(
                    if (uploading) "Processing..."
                    else if (imageUrl.isBlank()) "Add Profile Image"
                    else "Change Profile Image"
                )
            }
            if (imageUrl.isNotBlank()) {
                TextButton(
                    enabled = !uploading && !saving,
                    onClick = {
                        uploading = true
                        repository.updateProfileImage("") { success, error ->
                            uploading = false
                            if (success) {
                                imageUrl = ""
                                message = "Profile image removed"
                            } else {
                                message = error ?: "Removal failed"
                            }
                        }
                    }
                ) {
                    Text("Remove Image", color = Color.Red)
                }
            }

            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name")},
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it},
                label = { Text("Email")},
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it },
                label = { Text("Phone Number") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    saving = true
                    repository.updatePersonalInfo(name, phoneNumber) { success, error ->
                        saving = false
                        if (success) {
                            if (email.trim() != profile.email) {
                                if (email.isBlank()) {
                                    message = "Name and phone saved. Email cannot be empty."
                                } else {
                                    showEmailDialog = true
                                    message = "Name and phone saved"
                                }
                            } else {
                                message = " Profile updated successfully"
                            }
                        } else {
                            message = error ?: "Update failed"
                        }
                    }
                },
                enabled = !saving && !uploading,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF244D3D)
                )
            ) {
                Text("Save Changes")
            }

            Text(message)

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Receive Notifications", Modifier.weight(1f))

                Switch(
                    checked = notificationsEnabled,
                    enabled = !saving && !uploading,
                    onCheckedChange = { enabled ->
                        saving = true
                        repository.updateNotifications(enabled) { success, error ->
                            saving = false
                            if (success) notificationsEnabled = enabled
                            else message = error ?: "Update failed"
                        }
                    }
                )
            }

            Button(
                onClick = { showPolicies = true },
                enabled = !saving && !uploading,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF244D3D)
                )
            ) {
                Text("App Policies & Guidelines")
            }
            Spacer(Modifier.height(10.dp))

            TextButton(
                onClick = { showDeleteDailog = true},
                enabled = !saving && !uploading
            ) {
                Text("Delete Profile", color = Color.Red)
            }

        }

    }
}
