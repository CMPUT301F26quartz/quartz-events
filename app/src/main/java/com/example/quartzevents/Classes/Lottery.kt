package com.example.quartzevents.Classes

import kotlin.random.Random


/**
 * Represents a campsite reservation lottery
 *
 * A lottery has campsites, a name, registration and booking dates,
 * a maximum capacity of entrants into the lottery, entrants, a unique id,
 * a unique id of the user who created it, a number of winners, winners, and
 * a boolean variable to determine whether winners have been drawn for the
 * lottery yet.
 *
 * @property campsites - a list of campsite ids of campsites in the lottery
 * @property name - a string representing the name of the lottery
 * @property registrationStart - a string formatted yyyy-mm-dd representing the start date of registration
 * @property registrationEnd - a string formatted yyyy-mm-dd representing the end date of registration
 * @property bookingStart - a string formatted yyyy-mm-dd representing the start date of booking
 * @property bookingEnd - a string formatted yyyy-mm-dd representing the end date of booking
 * @property capacity - an int that determines the maximum number of entrants allowed to enter the lottery; default: 10.
 * @property id - the unique Firestore document id of the lottery used to identify it
 * @property creatorId - the unique Firestore document id of the user who created the lottery
 * @property entrants - a list of entrant user ids of users who joined the lottery
 * @property winNum - an int that determines how many winners are to be drawn; default: 1.
 * @property winners - a list of entrant user ids of users who won the lottery
 * @property drawComplete - a boolean which determines if the draw for winners has been completed or not
 */
class Lottery(
    var campsites: MutableList<String> = mutableListOf(),
    val name: String ="",
    var registrationStart: String = "",
    var registrationEnd: String = "",
    var bookingStart: String = "",
    var bookingEnd: String = "",
    var capacity: Int? = 10,
    val id: String? =null,
    val creatorId: String? =null,
    var entrants: MutableList<String> = mutableListOf(),
    var winNum: Int? = 1,
    var winners: MutableList<String> = mutableListOf(),
    var drawComplete: Boolean = false
) {


    fun getWinNotif(winnerId: String, ownerId: String): Notification {
        /**
         *  A function that builds and returns a Notification object with ownerId, winnerId, and a winning message
         *
         *      @param winnerId - a string representation of the Firestore id of the user who won the lottery
         *      @param ownerId - a string representation of the Firestore id of the user who created the lottery
         *      @return - returns a Notification object including both ids, and a message.
         */
        return Notification(ownerId,winnerId,"Congrats! You won the $name lottery!")
    }

    fun getLoseNotif(loserId: String, ownerId: String): Notification {
        /**
         *  A function that builds and returns a Notification object with ownerId, winnerId, and a losing message
         *
         *      @param winnerId - a string representation of the Firestore id of the user who won the lottery
         *      @param ownerId - a string representation of the Firestore id of the user who created the lottery
         *      @return - returns a Notification object including both ids, and a message.
         */
        return Notification(ownerId,loserId,"Unfortunately, you did not win the $name lottery. Better Luck next time.")
    }
}
