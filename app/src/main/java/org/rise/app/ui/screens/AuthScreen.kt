package org.rise.app.ui.screens

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Phone
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import org.rise.app.AppContainer
import org.rise.app.data.auth.AuthRepository
import org.rise.app.data.auth.AuthResult
import org.rise.app.ui.components.PrivacyNote
import org.rise.app.ui.components.RiseCard
import org.rise.app.ui.components.RisePrimaryButton
import org.rise.app.ui.components.RiseSecondaryButton
import org.rise.app.ui.components.VSpace
import org.rise.app.ui.i18n.LocalStrings
import org.rise.app.ui.navigation.Routes

private const val WEB_CLIENT_ID = "997450282444-3ea8jd03i0na29aaje1v211qjqrat0g6.apps.googleusercontent.com"

private enum class Method { NONE, EMAIL, PHONE }

class AuthViewModel(private val container: AppContainer) : ViewModel() {
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var isSignUp by mutableStateOf(false)
    var phone by mutableStateOf("")
    var smsCode by mutableStateOf("")
    var verificationId by mutableStateOf<String?>(null); private set
    var loading by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null)

    private fun done(onSignedIn: () -> Unit, r: AuthResult) {
        loading = false
        when (r) {
            is AuthResult.Success -> onSignedIn()
            is AuthResult.Error -> message = r.message
        }
    }

    fun submitEmail(onSignedIn: () -> Unit) {
        if (email.isBlank() || password.length < 6) { message = null; return }
        loading = true; message = null
        viewModelScope.launch {
            val r = if (isSignUp) container.authRepository.signUpEmail(email, password)
            else container.authRepository.signInEmail(email, password)
            done(onSignedIn, r)
        }
    }

    fun reset() = viewModelScope.launch {
        if (email.isNotBlank() && container.authRepository.sendPasswordReset(email)) message = "reset"
    }

    fun guest(onSignedIn: () -> Unit) {
        loading = true; message = null
        viewModelScope.launch { done(onSignedIn, container.authRepository.signInAnonymously()) }
    }

    fun google(context: Context, onSignedIn: () -> Unit) {
        loading = true; message = null
        viewModelScope.launch {
            try {
                val option = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(WEB_CLIENT_ID)
                    .setAutoSelectEnabled(false)
                    .build()
                val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val result = CredentialManager.create(context).getCredential(context, request)
                val cred = result.credential
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                done(onSignedIn, container.authRepository.signInWithGoogleIdToken(token))
            } catch (e: Exception) {
                loading = false
                message = e.message?.take(160) ?: "Google sign-in failed"
            }
        }
    }

    fun startPhone(activity: Activity) {
        if (phone.isBlank()) return
        loading = true; message = null
        container.authRepository.startPhoneVerification(activity, phone.trim()) { r ->
            when (r) {
                is AuthRepository.PhoneStart.CodeSent -> { loading = false; verificationId = r.verificationId }
                is AuthRepository.PhoneStart.AutoVerified -> viewModelScope.launch {
                    val res = container.authRepository.signInWithPhoneCredential(r.credential)
                    loading = false; if (res is AuthResult.Error) message = res.message
                }
                is AuthRepository.PhoneStart.Error -> { loading = false; message = r.message }
            }
        }
    }

    fun verifyPhone(onSignedIn: () -> Unit) {
        val vid = verificationId ?: return
        if (smsCode.length < 4) return
        loading = true; message = null
        viewModelScope.launch {
            val cred = container.authRepository.credentialFromSmsCode(vid, smsCode)
            done(onSignedIn, container.authRepository.signInWithPhoneCredential(cred))
        }
    }
}

@Composable
fun AuthScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues, role: String) {
    val s = LocalStrings.current
    val vm = org.rise.app.ui.riseViewModel { AuthViewModel(container) }
    val context = LocalContext.current
    var method by remember { mutableStateOf(Method.NONE) }

    fun onSignedIn() {
        // After sign-in: legal gate if not accepted yet, else straight to the role home.
        val accepted = container.preferences.termsAccepted.value
        val home = if (role == Routes.ROLE_SEEKER) Routes.SEEKER_HOME else Routes.VOL_FEED
        val dest = if (accepted) home else Routes.legal(role)
        nav.navigate(dest) { popUpTo(Routes.WELCOME) { inclusive = false } }
    }

    FormScaffold(
        title = s.authTitle, subtitle = s.authSubtitle, onBack = { nav.popBackStack() }, outer = padding,
        footer = {
            // Primary account paths, pinned at the bottom.
            RisePrimaryButton(s.createAccountAction, onClick = { nav.navigate(Routes.register(role)) },
                Modifier.fillMaxWidth(), leadingIcon = Icons.Filled.Email)
            VSpace(8)
            RiseSecondaryButton(s.signInAction, onClick = { nav.navigate(Routes.login(role)) },
                Modifier.fillMaxWidth(), leadingIcon = Icons.Filled.Login)
        },
    ) {
        // Quick alternatives near the top.
        RiseSecondaryButton(s.continueWithGoogle, onClick = { vm.google(context) { onSignedIn() } },
            Modifier.fillMaxWidth(), leadingIcon = Icons.Filled.Login)
        VSpace(10)
        RiseSecondaryButton(s.continueWithPhone, onClick = { method = Method.PHONE },
            Modifier.fillMaxWidth(), leadingIcon = Icons.Filled.Phone)
        VSpace(10)
        // Lowest-friction path for people in crisis: an anonymous guest session.
        RiseSecondaryButton(s.continueAsGuest, onClick = { vm.guest { onSignedIn() } }, Modifier.fillMaxWidth())
        VSpace(4)
        Text(s.guestNote, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (method == Method.PHONE) {
            VSpace(16)
            RiseCard(Modifier.fillMaxWidth()) {
                if (vm.verificationId == null) {
                    OutlinedTextField(vm.phone, { vm.phone = it }, label = { Text(s.phoneNumberLabel) },
                        placeholder = { Text(s.phoneHint) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                    VSpace(14)
                    RisePrimaryButton(if (vm.loading) s.signingIn else s.sendCode,
                        onClick = { (context as? Activity)?.let { vm.startPhone(it) } },
                        Modifier.fillMaxWidth(), enabled = !vm.loading, loading = vm.loading)
                } else {
                    OutlinedTextField(vm.smsCode, { vm.smsCode = it.filter(Char::isDigit).take(6) },
                        label = { Text(s.smsCodeLabel) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                    VSpace(14)
                    RisePrimaryButton(if (vm.loading) s.signingIn else s.verifyCode,
                        onClick = { vm.verifyPhone { onSignedIn() } }, Modifier.fillMaxWidth(),
                        enabled = !vm.loading, loading = vm.loading)
                }
            }
        }

        vm.message?.let { msg ->
            VSpace(12)
            Surface(color = if (msg == "reset") MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                Text(if (msg == "reset") s.resetSent else msg,
                    Modifier.padding(14.dp),
                    color = if (msg == "reset") MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer)
            }
        }

        VSpace(16)
        PrivacyNote(s.authPrivacyNote)
    }
}

@Composable
private fun DividerLabel(text: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f))
        Text(text, Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider(Modifier.weight(1f))
    }
}
