package com.example.artfinder.viewmodel

import android.net.Uri
import com.example.artfinder.data.RetrofitClient
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.example.artfinder.data.Artwork

class ArtRepository {
    private val api     = RetrofitClient.apiService
    private val auth    = FirebaseAuth.getInstance()
    private val db      = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    // ── API ───────────────────────────────────────────────────────────────────
    suspend fun getArtworks(page: Int = 1) =
        try { Result.success(api.getArtworks(page = page)) }
        catch (e: Exception) { Result.failure(e) }

    suspend fun searchArtworks(query: String) =
        try { Result.success(api.searchArtworks(query)) }
        catch (e: Exception) { Result.failure(e) }

    // ── User Profile ──────────────────────────────────────────────────────────
    fun createUserProfile(email: String, onSuccess: () -> Unit) {
        val userId = auth.currentUser?.uid ?: return
        val userMap = hashMapOf(
            "email"       to email,
            "uid"         to userId,
            "totalPoints" to 0,
            "badge"       to "Explorer"
        )
        db.collection("users").document(userId)
            .set(userMap)
            .addOnSuccessListener { onSuccess() }
    }

    // ── Visited CRUD ──────────────────────────────────────────────────────────
    fun addToVisited(artwork: Artwork, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        val userId = auth.currentUser?.uid ?: return
        val visitedData = hashMapOf(
            "id"           to artwork.id,
            "title"        to artwork.title,
            "artist"       to artwork.artistDisplay,
            "type"         to artwork.type,
            "origin"       to artwork.origin,
            "visited_date" to System.currentTimeMillis(),
            "latitude"     to artwork.latitude,
            "longitude"    to artwork.longitude,
            "image_id"     to artwork.imageId,
            "photos"       to emptyList<String>(),
            "artworkPoints" to 0
        )
        db.collection("users").document(userId)
            .collection("visited").document(artwork.id.toString())
            .set(visitedData)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }

    fun removeFromVisited(artworkId: Int, onSuccess: () -> Unit) {
        val userId = auth.currentUser?.uid ?: return
        db.collection("users").document(userId)
            .collection("visited").document(artworkId.toString())
            .delete()
            .addOnSuccessListener { onSuccess() }
    }

    fun checkIfVisited(artworkId: Int, onResult: (Boolean) -> Unit) {
        val userId = auth.currentUser?.uid ?: return
        db.collection("users").document(userId)
            .collection("visited").document(artworkId.toString())
            .get()
            .addOnSuccessListener { doc -> onResult(doc.exists()) }
    }

    // ── Photo Upload (Milestone 3) ────────────────────────────────────────────

    /**
     * Upload a photo URI to Firebase Storage, then:
     * 1. Save download URL to visited/{artId}/photos array
     * 2. Recalculate artwork points (10 for 1-5 photos, 20 for 6-10)
     * 3. Recalculate and update user's total points + badge
     */
    fun uploadPhoto(
        artworkId: Int,
        imageUri: Uri,
        onSuccess: (downloadUrl: String) -> Unit,
        onFailure: (Exception) -> Unit,
        onProgress: (Int) -> Unit = {}
    ) {
        val userId = auth.currentUser?.uid ?: run {
            onFailure(Exception("Not logged in"))
            return
        }

        val fileName  = "photo_${System.currentTimeMillis()}.jpg"
        val storageRef = storage.reference
            .child("users/$userId/artworks/$artworkId/$fileName")

        storageRef.putFile(imageUri)
            .addOnProgressListener { snapshot ->
                val progress = (100.0 * snapshot.bytesTransferred / snapshot.totalByteCount).toInt()
                onProgress(progress)
            }
            .addOnSuccessListener {
                storageRef.downloadUrl.addOnSuccessListener { uri ->
                    val downloadUrl = uri.toString()
                    savePhotoUrlToFirestore(userId, artworkId, downloadUrl, onSuccess, onFailure)
                }.addOnFailureListener { onFailure(it) }
            }
            .addOnFailureListener { onFailure(it) }
    }

    private fun savePhotoUrlToFirestore(
        userId: String,
        artworkId: Int,
        downloadUrl: String,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val visitedRef = db.collection("users").document(userId)
            .collection("visited").document(artworkId.toString())

        // 1. Add URL to photos array
        visitedRef.update("photos", FieldValue.arrayUnion(downloadUrl))
            .addOnSuccessListener {
                // 2. Read updated photo count to calculate points
                visitedRef.get().addOnSuccessListener { doc ->
                    @Suppress("UNCHECKED_CAST")
                    val photos = doc.get("photos") as? List<String> ?: emptyList()
                    val newArtworkPoints = calculateArtworkPoints(photos.size)
                    val oldArtworkPoints = (doc.getLong("artworkPoints") ?: 0L).toInt()
                    val pointsDiff = newArtworkPoints - oldArtworkPoints

                    // 3. Update artwork's point record
                    visitedRef.update("artworkPoints", newArtworkPoints)

                    // 4. Update user total points if changed
                    if (pointsDiff != 0) {
                        updateUserPoints(userId, pointsDiff)
                    }

                    onSuccess(downloadUrl)
                }.addOnFailureListener { onFailure(it) }
            }
            .addOnFailureListener { onFailure(it) }
    }

    /** 1-5 photos = 10 pts, 6-10 photos = 20 pts, max 20 per artwork */
    fun calculateArtworkPoints(photoCount: Int): Int = when {
        photoCount <= 0  -> 0
        photoCount <= 5  -> 10
        else             -> 20
    }

    private fun updateUserPoints(userId: String, pointsDiff: Int) {
        val userRef = db.collection("users").document(userId)
        userRef.get().addOnSuccessListener { doc ->
            val currentPoints = (doc.getLong("totalPoints") ?: 0L).toInt()
            val newTotal      = (currentPoints + pointsDiff).coerceAtLeast(0)
            val newBadge      = calculateBadge(newTotal)
            userRef.update(
                mapOf(
                    "totalPoints" to newTotal,
                    "badge"       to newBadge
                )
            )
        }
    }

    /** Explorer: 0-100, Curator: 101-250, Archivist: 251-500 */
    fun calculateBadge(totalPoints: Int): String = when {
        totalPoints <= 100 -> "Explorer"
        totalPoints <= 250 -> "Curator"
        else               -> "Archivist"
    }

    /** Fetch all photos for a visited artwork */
    fun getPhotosForArtwork(
        artworkId: Int,
        onResult: (List<String>) -> Unit
    ) {
        val userId = auth.currentUser?.uid ?: run { onResult(emptyList()); return }
        db.collection("users").document(userId)
            .collection("visited").document(artworkId.toString())
            .get()
            .addOnSuccessListener { doc ->
                @Suppress("UNCHECKED_CAST")
                val photos = doc.get("photos") as? List<String> ?: emptyList()
                onResult(photos)
            }
            .addOnFailureListener { onResult(emptyList()) }
    }

    /** Delete a photo from Storage + Firestore */
    fun deletePhoto(
        artworkId: Int,
        photoUrl: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val userId = auth.currentUser?.uid ?: return

        // Remove from Storage
        try {
            storage.getReferenceFromUrl(photoUrl).delete()
        } catch (e: Exception) { /* ignore if already gone */ }

        // Remove from Firestore array
        val visitedRef = db.collection("users").document(userId)
            .collection("visited").document(artworkId.toString())

        visitedRef.update("photos", FieldValue.arrayRemove(photoUrl))
            .addOnSuccessListener {
                // Recalculate points after deletion
                visitedRef.get().addOnSuccessListener { doc ->
                    @Suppress("UNCHECKED_CAST")
                    val photos = doc.get("photos") as? List<String> ?: emptyList()
                    val newArtworkPoints = calculateArtworkPoints(photos.size)
                    val oldArtworkPoints = (doc.getLong("artworkPoints") ?: 0L).toInt()
                    val pointsDiff = newArtworkPoints - oldArtworkPoints

                    visitedRef.update("artworkPoints", newArtworkPoints)
                    if (pointsDiff != 0) updateUserPoints(userId, pointsDiff)

                    onSuccess()
                }
            }
            .addOnFailureListener { onFailure(it) }
    }

    /** Fetch user profile data (points, badge, email) */
    fun getUserProfile(onResult: (email: String, points: Int, badge: String) -> Unit) {
        val userId = auth.currentUser?.uid ?: return
        db.collection("users").document(userId).get()
            .addOnSuccessListener { doc ->
                val email  = doc.getString("email")  ?: auth.currentUser?.email ?: ""
                val points = (doc.getLong("totalPoints") ?: 0L).toInt()
                val badge  = doc.getString("badge")  ?: "Explorer"
                onResult(email, points, badge)
            }
    }
}