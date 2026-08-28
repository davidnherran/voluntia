package org.rise.app.data.remote

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import org.rise.app.core.Clock
import org.rise.app.data.auth.AuthRepository

/**
 * Uploads evidence photos to Firebase Storage under `evidence/{uid}/…` (governed by storage.rules:
 * only the uploader can read/write, image-only, size-limited). Media never touches the mesh; only a
 * storage path reference is kept locally. Returns the storage path, or null if not signed in / failed.
 */
class EvidenceUploader(
    private val storage: FirebaseStorage,
    private val auth: AuthRepository,
    private val clock: Clock,
) {
    suspend fun upload(uri: Uri, missionId: String): String? {
        val uid = auth.currentUser()?.uid ?: return null
        val path = "evidence/$uid/${missionId}_${clock.nowMillis()}.jpg"
        return runCatching {
            storage.reference.child(path).putFile(uri).await()
            path
        }.getOrNull()
    }
}
