package com.example.madproject

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

class FirestoreRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val wishesCollection = db.collection("wishes")
    private val contributionsCollection = db.collection("contributions")

    fun addWish(wish: Wish, onResult: (Boolean, String?) -> Unit) {
        val docRef = wishesCollection.document()
        val wishWithId = wish.copy(
            wishId = docRef.id,
            status = "available"
        )

        docRef.set(wishWithId)
            .addOnSuccessListener {
                onResult(true, "Wish added successfully")
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage)
            }
    }

    /**
     * Fetches available wishes with real-time updates.
     * Optionally filters by category.
     */
    fun getAvailableWishes(category: String?, onUpdate: (List<Wish>) -> Unit): ListenerRegistration {
        var query = wishesCollection.whereEqualTo("status", "available")
        
        if (!category.isNullOrEmpty()) {
            query = query.whereEqualTo("category", category.lowercase())
        }

        return query.addSnapshotListener { snapshots, error ->
            if (error != null) {
                Log.e("FirestoreRepository", "Error fetching available wishes", error)
                return@addSnapshotListener
            }

            val wishes = snapshots?.mapNotNull { it.toObject(Wish::class.java) } ?: emptyList()
            onUpdate(wishes)
        }
    }

    /**
     * Volunteer accepts a wish.
     * Updates wish status and creates a contribution record using Batch Write.
     */
    fun acceptWish(wishId: String, onResult: (Boolean, String?) -> Unit) {
        val currentUserId = auth.currentUser?.uid ?: return onResult(false, "User not logged in")
        val wishRef = wishesCollection.document(wishId)

        wishRef.get().addOnSuccessListener { document ->
            if (!document.exists()) {
                onResult(false, "Wish not found")
                return@addOnSuccessListener
            }

            val wish = document.toObject(Wish::class.java)
            if (wish == null || wish.status != "available") {
                onResult(false, "Wish is no longer available")
                return@addOnSuccessListener
            }

            val staffId = wish.createdBy
            val currentTime = System.currentTimeMillis()
            val expiryDate = currentTime + (10L * 24 * 60 * 60 * 1000)

            val batch = db.batch()

            // Step 3: Update wish document
            batch.update(wishRef, mapOf(
                "status" to "assigned",
                "assignedVolunteerId" to currentUserId,
                "expiryDate" to expiryDate
            ))

            // Step 4: Create contribution document
            val contributionRef = contributionsCollection.document()
            val contribution = Contribution(
                contributionId = contributionRef.id,
                wishId = wishId,
                volunteerId = currentUserId,
                staffId = staffId,
                status = "assigned",
                expiryDate = expiryDate,
                acceptedAt = currentTime
            )
            batch.set(contributionRef, contribution)

            // Step 5: Commit Batch
            batch.commit()
                .addOnSuccessListener {
                    Log.d("FirestoreRepository", "Wish accepted successfully")
                    onResult(true, "Wish accepted successfully")
                }
                .addOnFailureListener { e ->
                    Log.e("FirestoreRepository", "Error accepting wish", e)
                    onResult(false, e.localizedMessage)
                }
        }.addOnFailureListener { e ->
            onResult(false, e.localizedMessage)
        }
    }

    /**
     * PART 2 & 3: Mark as Received logic for Staff
     */
    fun markAsReceived(wishId: String, onResult: (Boolean, String?) -> Unit) {
        val wishRef = wishesCollection.document(wishId)
        
        // Find the corresponding contribution
        contributionsCollection.whereEqualTo("wishId", wishId).get()
            .addOnSuccessListener { contributionSnapshots ->
                val batch = db.batch()
                
                // Update wish status to delivered
                batch.update(wishRef, "status", "delivered")
                
                // Update status in contributions as well (instead of deleting to keep history, 
                // but following "remove from both" implies either deleting or filtering)
                // The prompt says "Delete: from wishes from contributions where wishId matches"
                // but then says "Update wish: status = delivered". 
                // We'll update status to delivered and it will disappear from "Active" lists due to status filters.
                
                for (doc in contributionSnapshots) {
                    batch.update(doc.reference, "status", "delivered")
                }
                
                batch.commit()
                    .addOnSuccessListener {
                        onResult(true, "Successfully marked as done 🎉")
                    }
                    .addOnFailureListener { e ->
                        onResult(false, e.localizedMessage)
                    }
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage)
            }
    }

    /**
     * Real-time listener for Volunteer's contributions
     */
    fun getMyContributions(onUpdate: (List<Contribution>) -> Unit): ListenerRegistration {
        val currentUserId = auth.currentUser?.uid ?: ""
        return contributionsCollection
            .whereEqualTo("volunteerId", currentUserId)
            .whereIn("status", listOf("assigned", "in_progress"))
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.e("FirestoreRepository", "Error fetching contributions", error)
                    return@addSnapshotListener
                }
                val list = snapshots?.mapNotNull { it.toObject(Contribution::class.java) } ?: emptyList()
                onUpdate(list)
            }
    }

    /**
     * Real-time listener for Staff's active wishes
     */
    fun getStaffActiveWishes(onUpdate: (List<Wish>) -> Unit): ListenerRegistration {
        val currentUserId = auth.currentUser?.uid ?: ""
        return wishesCollection
            .whereEqualTo("createdBy", currentUserId)
            .whereIn("status", listOf("assigned", "in_progress"))
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.e("FirestoreRepository", "Error fetching active wishes", error)
                    return@addSnapshotListener
                }
                val list = snapshots?.mapNotNull { it.toObject(Wish::class.java) } ?: emptyList()
                onUpdate(list)
            }
    }
    
    fun getWishDetails(wishId: String, onResult: (Wish?) -> Unit) {
        wishesCollection.document(wishId).get()
            .addOnSuccessListener { document ->
                onResult(document.toObject(Wish::class.java))
            }
            .addOnFailureListener {
                onResult(null)
            }
    }
}