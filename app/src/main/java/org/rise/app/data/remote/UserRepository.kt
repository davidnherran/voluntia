package org.rise.app.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

/**
 * Persists the signed-in user's profile: sets the Firebase display name and writes a non-PII-minimal
 * `users/{uid}` document with role + display name (governed by rules: only the owner can read/write).
 * The display name is account metadata — it is NOT case data and never reaches the agent or the mesh.
 */
class UserRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) {
    suspend fun saveProfile(role: String, displayName: String) {
        val user = auth.currentUser ?: return
        runCatching {
            if (displayName.isNotBlank()) {
                user.updateProfile(userProfileChangeRequest { this.displayName = displayName.trim() }).await()
            }
            firestore.collection("users").document(user.uid).set(
                mapOf(
                    "role" to role,
                    "displayName" to displayName.trim(),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
                SetOptions.merge(),
            ).await()
        }
    }

    /** Records the chosen role for an existing account (e.g. after Google/Phone/Guest sign-in). */
    suspend fun setRole(role: String) {
        val uid = auth.currentUser?.uid ?: return
        runCatching {
            firestore.collection("users").document(uid).set(
                mapOf("role" to role, "updatedAt" to FieldValue.serverTimestamp()),
                SetOptions.merge(),
            ).await()
        }
    }
}
