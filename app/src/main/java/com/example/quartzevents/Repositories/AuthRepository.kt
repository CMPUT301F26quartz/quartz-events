package com.example.quartzevents.Repositories

import com.example.quartzevents.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.auth.EmailAuthProvider
import java.time.LocalDate
import com.google.firebase.firestore.Source

/**
 * Handles user authentication through Firebase Authentication
 * and stores user profiles in Firestore.
 *
 * Outstanding issues: None currently known.
 */
class AuthRepository {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    //Register a new user with email and passwor
    fun register(
        name: String,
        email: String,
        password: String,
        role: String,
        username: String,
        phoneNumber: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        // Only entrants and campsite owners can register
        if (role != "entrant" && role != "owner") {
            onResult(false, "Invalid registration role")
            return
        }
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) {
                    onResult(false, "Could not get user ID")
                    return@addOnSuccessListener
                }
                val profile = UserProfile(
                    uid = uid,
                    name = name,
                    email = email,
                    role = role,
                    username = username,
                    phoneNumber = phoneNumber
                )
                saveUserProfile(profile) { success, error ->
                    onResult(success, error)
                }
            }
            .addOnFailureListener { exception ->
                onResult(false, exception.message)
            }
    }

    //Log in an existing user
    fun login(
        email: String = "",
        password: String = "",
        onResult: (Boolean, String?) -> Unit
    ) {
        if (email != "") {
            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener {
                    onResult(true, null)
                }
                .addOnFailureListener { exception ->
                    onResult(false, exception.message)
                }

        }

    }

    //Get the currently logged-in user's UID
    fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }

    //Logout
    fun logout() {
        auth.signOut()
    }

    //Save a user's profile in Firestore
    fun saveUserProfile(
        profile: UserProfile,
        onResult: (Boolean, String?) -> Unit
    ) {
        db.collection("users")
            .document(profile.uid)
            .set(profile)
            .addOnSuccessListener {
                onResult(true, null)
            }
            .addOnFailureListener { exception ->
                onResult(false, exception.message)
            }
    }

    fun getUserProfile(
        uid: String,
        onResult: (UserProfile?, String?) -> Unit
    ) {
        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->
                val profile = document.toObject(UserProfile::class.java)
                val loginEmail = auth.currentUser?.email

                if (profile != null &&
                    profile.role == "entrant" &&
                    auth.currentUser?.uid == uid &&
                    loginEmail != null &&
                    profile.email != loginEmail
                ) {
                    syncEmail { success, error ->
                        if (success) {
                            getUserProfile(uid, onResult)
                        } else {
                            onResult(null, error)
                        }
                    }
                } else {
                    onResult(profile, null)
                }
            }
            .addOnFailureListener { exception ->
                onResult(null, exception.message)
            }
    }

    /**
     * Updates the entrant's personal information in Firestore.
     */
    fun updatePersonalInfo(
        name: String,
        phoneNumber: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onResult(false, "User not signed in")
            return
        }

        if (name.isBlank()) {
            onResult(false, "Name cannot be empty")
            return
        }

        db.collection("users").document(uid)
            .update(
                "name", name.trim(),
                "phoneNumber", phoneNumber.trim()
            )
            .addOnSuccessListener {
                onResult(true, null)
            }
            .addOnFailureListener {
                onResult(false, it.message)
            }
    }

    /**
     * Saves or removes the entrant's profile image,
     */
    fun updateProfileImage(
        imageUrl: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onResult(false, "User not signed in")
            return
        }

        db.collection("users").document(uid)
            .update("imageUrl", imageUrl)
            .addOnSuccessListener {
                onResult(true, null)
            }
            .addOnFailureListener {
                onResult(false, it.message)
            }
    }

    /**
     * Sends a verification link to the new email address.
     */
    fun changeEmail(
        newEmail: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val user = auth.currentUser
        val oldEmail = user?.email

        if (user == null || oldEmail == null) {
            onResult(false, "User not signed in")
            return
        }

        val credential = EmailAuthProvider.getCredential(
            oldEmail, password
        )

        user.reauthenticate(credential)
            .addOnSuccessListener {
                user.updateEmail(newEmail.trim())
                    .addOnSuccessListener {
                        syncEmail(onResult)
                    }
                    .addOnFailureListener {
                        onResult(false, it.message)
                    }
            }
            .addOnFailureListener {
                onResult(false, it.message)
            }
    }

    /**
     * Synchronizes the verified login email with Firestore.
     */
    fun syncEmail(
        onResult: (Boolean, String?) -> Unit
    ) {
        val user = auth.currentUser

        if (user == null) {
            onResult(false, "User not signed in")
            return
        }
        user.reload()
            .addOnSuccessListener {
                val email = user.email

                if (email == null) {
                    onResult(false, "Email not found")
                    return@addOnSuccessListener
                }

                user.getIdToken(true)
                    .addOnSuccessListener {
                        db.collection("users")
                            .document(user.uid)
                            .update("email", email)
                            .addOnSuccessListener {
                                onResult(true, null)
                            }
                            .addOnFailureListener {
                                onResult(false, it.message)
                            }
                    }
                    .addOnFailureListener {
                        onResult(false, it.message)
                    }
            }
            .addOnFailureListener {
                onResult(false, it.message)
            }
    }

    /**
     * Deletes the entrant's account if they have no active reservations.
     */
    fun deleteProfile(
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val user = auth.currentUser ?: return onResult(false, "Not logged in")
        val email = user.email ?: return onResult(false, "Email not found")

        val credential = EmailAuthProvider.getCredential(email, password)

        user.reauthenticate(credential).addOnSuccessListener {
            db.collection("Reservations")
                .whereEqualTo("entrantId", user.uid)
                .get(Source.SERVER)
                .addOnSuccessListener { result ->
                    val active = result.documents.any {
                        it.getString("status") == "confirmed" &&
                                (it.getString("endDate") ?: "") >
                                LocalDate.now().toString()
                    }
                    if (active) {
                        onResult(false, "Resolve active reservations first")
                    } else {
                        db.collection("users").document(user.uid)
                            .delete().addOnSuccessListener {
                                user.delete()
                                    .addOnSuccessListener { onResult(true, null) }
                                    .addOnFailureListener {
                                        onResult(
                                            false,
                                            "Profile removed but account deletion failed"
                                        )
                                    }
                            }.addOnFailureListener { onResult(false, it.message) }
                    }
                }.addOnFailureListener { onResult(false, it.message) }
        }.addOnFailureListener { onResult(false, it.message) }
    }
    /**
     * Saves the entrant's notification preference.
     */
    fun updateNotifications(
        enabled: Boolean,
        onResult: (Boolean, String?) -> Unit
    ) {
        val uid = auth.currentUser?.uid
            ?: return onResult(false, "Not logged in")

        db.collection("users").document(uid)
            .update("notificationsEnabled", enabled)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { onResult(false, it.message) }
    }
}


