package com.example.madproject

data class User(
    val uid: String? = null,
    val email: String,
    val role: String, // "Staff" or "Volunteer"
    val name: String,
    val mobile: String,
    var orphanageName: String? = null,
    var address: String? = null,
    var isVerified: Boolean = false
)

data class Wish(
    var wishId: String? = null,
    val description: String = "",
    val childName: String = "",
    val orphanageName: String = "",
    val category: String = "toys", // toys, books, stationery, clothes, sports
    val createdBy: String = "", // Staff userId
    val status: String = "available",
    val assignedVolunteerId: String? = null,
    val expiryDate: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class Contribution(
    var contributionId: String? = null,
    val wishId: String = "",
    val volunteerId: String = "",
    val staffId: String = "",
    val status: String = "assigned",
    val expiryDate: Long = 0,
    val acceptedAt: Long = System.currentTimeMillis()
)

object UserManager {
    var currentUser: User? = null
    
    fun logout() {
        currentUser = null
    }
}

object WishManager {
    fun getActiveWishesCount(orphanageName: String?, wishes: List<Wish>): Int {
        return wishes.count { 
            it.orphanageName == orphanageName && 
            (it.status == "assigned" || it.status == "in_progress") 
        }
    }

    fun getDeliveredCount(orphanageName: String?, wishes: List<Wish>): Int {
        return wishes.count { it.orphanageName == orphanageName && it.status == "delivered" }
    }
}