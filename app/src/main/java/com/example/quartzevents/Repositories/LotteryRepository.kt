package com.example.quartzevents.Repositories

import android.util.Log
import androidx.collection.emptyLongSet
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.quartzevents.Classes.Entrant
import com.example.quartzevents.Classes.Lottery
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore
import kotlin.random.Random

/**
 * Repository class for Lottery objects and their associated collection in the database
 *
 * Connects to the database to create and maintain a list of Lottery objects from the Lotteries collection.
 */
class LotteryRepository {

    private val db = Firebase.firestore

    private val lotteryRef = db.collection("Lotteries")
    private val _lotteries = mutableStateListOf<Lottery>()

    /** Whether the initial Lottery list is still loading. */
    var isLoading by mutableStateOf(true)
        private set

    /** The most recent list-loading error, or null when the listener succeeds. */
    var errorMessage by mutableStateOf<String?>(null)
        private set

    private val listener: ListenerRegistration = lotteryRef.addSnapshotListener { snapshot, error ->
        isLoading = false
        if (error != null) {
            errorMessage = "Couldn't load lotteries. Please retry."
            return@addSnapshotListener
        }

        errorMessage = null
        _lotteries.clear()

        snapshot?.documents?.forEach { document ->
            _lotteries.add(document.toObject(Lottery::class.java)!!)
        }
        _lotteries.sortBy { it.name.lowercase() }
    }


    fun stopListening() {
        /** Removes the live list listener when its owning page leaves the composition. */
        listener.remove()
    }


    fun getAllLotteries(): List<Lottery> {
        /**
         * A function that returns a mutable list of Lottery Objects built from all documents present
         * in the Lotteries collection in the firebase database.
         *
         * On successful execution, the function returns a mutable list of Lottery objects.
         * On unsuccessful execution, the function throws an exception.
         *
         *      @param onResult a lambda function that creates a mutable list of Lottery objects on success, and
         * an exception message on failure
         */
        return _lotteries
    }


    fun getLottery(id: String): Lottery? {
        /**
         * Returns a specific lottery using the lottery id
         *
         *      @param id the Firestore id of the lottery to be returned
         * */
        for (lottery in _lotteries) {
            if (lottery.id == id) return lottery
        }
        errorMessage = "Could not fine campsite."
        return null
    }



    fun addLottery(lottery: Lottery) {
        /**
         * Creates a new document in the Lotteries collection from a lottery object.
         *
         *      @param lottery a Lottery Object to be added to database
         */
        val lotteryId = lotteryRef.document().id
        saveLottery(lotteryId, lottery)
    }


    fun deleteLottery(lottery: Lottery) {
        /**
         * Removes a document from the Lotteries collection from the unique id of the lottery to be removed.
         *
         *      @param lottery a Lottery object to be removed from the database
         */
        lotteryRef.document(lottery.id.toString()).delete()
            .addOnSuccessListener { Log.d("LotteryDeletion","Lottery Deleted Successfully") }
            .addOnFailureListener { error -> Log.d("LotteryDeletion","Failure to Delete Lottery", error) }
    }


    fun updateLottery(fields: MutableMap<String,Any>,lotteryId: String){
        /**
         * Replaces the stored lottery with its updated information.
         *
         *      @param fields a map of field names and corresponding data for updating
         *      @param lottery a Lottery object to be used to update the document
         */
        lotteryRef.document(lotteryId).update(fields)
            .addOnSuccessListener { Log.d("LotteryUpdate","Lottery Updated Successfully") }
            .addOnFailureListener { error -> Log.d("LotteryUpdate","Failure to Update Lottery",error) }

    }

    private fun saveLottery(id: String, lottery: Lottery) {
        /**
         * saves new lottery to Firebase
         *
         *      @param id the Firestore id of the lottery to be added
         *      @param lottery the lottery object to be added to Firestore
         */
        lotteryRef.document(id).set(lottery)
            .addOnSuccessListener { Log.d("LotteryCreation","Lottery Created Successfully") }
            .addOnFailureListener { error -> Log.d("LotteryCreation","Failure to Create Lottery", error) }
        lotteryRef.document(id).update("id",id)
            .addOnSuccessListener { Log.d("LotteryCreation","Lottery Id Inserted Successfully") }
            .addOnFailureListener { error -> Log.d("LotteryCreation","Failure to insert Lottery Id", error) }
    }


    fun addEntrant(lottery: Lottery, entrant: Entrant) {
        /**
         * Calls updateLottery in order to insert a new entrant into the lottery's waiting list.
         *
         *      @param lottery a lottery object to pull info from for use in updating the document
         *      @param entrant the Entrant object to be added to the waiting list
         */
        val ents = lottery.entrants
        ents.add(entrant.uid)
        updateLottery(mutableMapOf<String,Any>("entrants" to ents),lottery.id!!)
    }


    fun deleteEntrant(lottery: Lottery, entrant: Entrant) {
        /**
         * Calls updateLottery in order to remove an existing entrant from the lottery's waiting list.
         *
         *      @param lottery a lottery object to pull info from for use in updating the document
         *      @param entrant the Entrant object to be removed from the waiting list
         */
        val ents = lottery.entrants
        ents.remove(entrant.uid)
        updateLottery(mutableMapOf<String,Any>("entrants" to ents),lottery.id!!)
    }


    // Accessed ChatGPT to figure out how to stop the function from drawing too many winners
    // It suggested using a shuffled, filtered list instead of a for loop and rnadom number generator,
    // and taking random elements, then provided the following code
    // Accessed 2026/11/28
    fun selectWinner(lottery: Lottery) {
        /**
         *  shuffles the list of entrants and checks them against entrants in winners then picks one
         *  randomly up to the number of winners specified, or until there are no more entrants, whichever
         *  is lower and adds them to the winners list before updating the Firebase.
         *
         *          @param lottery the lottery winners are being drawn for
         */
        val fields = mutableMapOf<String, Any>()

        val targetWinners = minOf(
            lottery.winNum ?: 0,
            lottery.entrants.size
        )

        val size = targetWinners - lottery.winners.size

        if (size <= 0) return

        val availableEntrants = lottery.entrants
            .filterNot { it in lottery.winners }
            .shuffled()

        val newWinners = availableEntrants.take(size)

        lottery.winners.addAll(newWinners)

        fields["winners"] = lottery.winners
        fields["resultWinners"] = lottery.winners.toList()
        fields["drawComplete"] = true
        fields["drawnAt"] = com.google.firebase.firestore.FieldValue.serverTimestamp()
        fields["resultRecipients"] = lottery.entrants.toList()
        updateLottery(fields, lottery.id!!)
    }

    fun removeWinner(lotteryId: String, userId: String, onSuccess: () -> Unit) {
        /**
         * removes the winner from the winners and entrants lists of the lottery.
         *
         *      @param lotteryId the Firestore id of the lottery
         *      @param userId the Firestore id of the user being removed
         *      @param onSuccess a lambda function which does something in the calling class
         *      when the Firebase is successfully updated after removal.
         */
        lotteryRef.document(lotteryId).update(mapOf("entrants" to FieldValue.arrayRemove(userId),"winners" to FieldValue.arrayRemove(userId)))
            .addOnSuccessListener {
                Log.d("LotteryUpdate","Entrant Removed Successfully from Lottery")
                onSuccess()
            }
            .addOnFailureListener { error ->
                Log.e("LotteryUpdate","Failed to to remove Entrant from Lottery",error)
                throw error
            }
    }
}
