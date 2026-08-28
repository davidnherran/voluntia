package org.rise.app.data.auth

import android.app.Activity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/** Minimal, non-identifying view of the signed-in user for the UI. */
data class AuthUser(val uid: String, val label: String?, val isAnonymous: Boolean)

sealed interface AuthResult {
    data class Success(val user: AuthUser) : AuthResult
    data class Error(val message: String) : AuthResult
}

/**
 * Wraps Firebase Auth. VOLUNTIA offers several low-friction sign-in options for people in crisis —
 * email, Google, and phone — without forcing a confusing account setup. Identity is separate from
 * the case data; the AI agent and the mesh never receive account PII.
 */
class AuthRepository(private val auth: FirebaseAuth) {

    fun currentUser(): AuthUser? = auth.currentUser?.toAuthUser()
    val isSignedIn: Boolean get() = auth.currentUser != null

    /** Emits the current user (or null) and updates on every auth state change. */
    fun observe(): Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toAuthUser()) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun signInEmail(email: String, password: String): AuthResult = runCatching {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
        AuthResult.Success(requireNotNull(auth.currentUser).toAuthUser())
    }.getOrElse { AuthResult.Error(it.friendly()) }

    suspend fun signUpEmail(email: String, password: String): AuthResult = runCatching {
        auth.createUserWithEmailAndPassword(email.trim(), password).await()
        AuthResult.Success(requireNotNull(auth.currentUser).toAuthUser())
    }.getOrElse { AuthResult.Error(it.friendly()) }

    suspend fun sendPasswordReset(email: String): Boolean =
        runCatching { auth.sendPasswordResetEmail(email.trim()).await(); true }.getOrDefault(false)

    /** Lowest-friction option for people in crisis: an anonymous session, linkable to an account later. */
    suspend fun signInAnonymously(): AuthResult = runCatching {
        auth.signInAnonymously().await()
        AuthResult.Success(requireNotNull(auth.currentUser).toAuthUser())
    }.getOrElse { AuthResult.Error(it.friendly()) }

    /** Completes Google sign-in given the Google ID token obtained via Credential Manager. */
    suspend fun signInWithGoogleIdToken(idToken: String): AuthResult = runCatching {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential).await()
        AuthResult.Success(requireNotNull(auth.currentUser).toAuthUser())
    }.getOrElse { AuthResult.Error(it.friendly()) }

    suspend fun signInWithPhoneCredential(credential: PhoneAuthCredential): AuthResult = runCatching {
        auth.signInWithCredential(credential).await()
        AuthResult.Success(requireNotNull(auth.currentUser).toAuthUser())
    }.getOrElse { AuthResult.Error(it.friendly()) }

    /** Result of starting phone verification. */
    sealed interface PhoneStart {
        /** Verification id to combine with the SMS code the user types. */
        data class CodeSent(val verificationId: String) : PhoneStart
        /** Instant/auto verification completed — sign in directly. */
        data class AutoVerified(val credential: PhoneAuthCredential) : PhoneStart
        data class Error(val message: String) : PhoneStart
    }

    /** Starts phone verification. Requires an Activity for reCAPTCHA/Play Integrity. */
    fun startPhoneVerification(
        activity: Activity,
        phoneE164: String,
        onResult: (PhoneStart) -> Unit,
    ) {
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) =
                onResult(PhoneStart.AutoVerified(credential))
            override fun onVerificationFailed(e: com.google.firebase.FirebaseException) =
                onResult(PhoneStart.Error(e.friendly()))
            override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) =
                onResult(PhoneStart.CodeSent(verificationId))
        }
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneE164)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    fun credentialFromSmsCode(verificationId: String, code: String): PhoneAuthCredential =
        PhoneAuthProvider.getCredential(verificationId, code.trim())

    fun signOut() = auth.signOut()

    private fun com.google.firebase.auth.FirebaseUser.toAuthUser() =
        AuthUser(uid = uid, label = displayName ?: email ?: phoneNumber, isAnonymous = isAnonymous)
}

private fun Throwable.friendly(): String = message?.take(180) ?: "Authentication error"
