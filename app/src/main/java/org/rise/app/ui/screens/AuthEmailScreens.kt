package org.rise.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import org.rise.app.AppContainer
import org.rise.app.data.auth.AuthResult
import org.rise.app.ui.components.PrivacyNote
import org.rise.app.ui.components.RiseCard
import org.rise.app.ui.components.RisePrimaryButton
import org.rise.app.ui.components.VSpace
import org.rise.app.ui.i18n.LocalStrings
import org.rise.app.ui.navigation.Routes

/** After sign-in: legal gate if terms not accepted, else the role home. */
internal fun postAuth(nav: NavHostController, container: AppContainer, role: String) {
    val accepted = container.preferences.termsAccepted.value
    val home = if (role == Routes.ROLE_SEEKER) Routes.SEEKER_HOME else Routes.VOL_FEED
    val dest = if (accepted) home else Routes.legal(role)
    nav.navigate(dest) { popUpTo(Routes.WELCOME) { inclusive = false } }
}

/* ------------------------------- Register ------------------------------- */

@Composable
fun RegisterScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues, role: String) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val canSubmit = name.isNotBlank() && email.isNotBlank() && password.length >= 6 && !loading

    FormScaffold(
        title = s.registerTitle, subtitle = s.registerSubtitle(role), onBack = { nav.popBackStack() }, outer = padding,
        footer = {
            error?.let { ErrorBanner(it); VSpace(10) }
            RisePrimaryButton(
                if (loading) s.signingIn else s.createAccountAction,
                onClick = {
                    loading = true; error = null
                    scope.launch {
                        when (val r = container.authRepository.signUpEmail(email, password)) {
                            is AuthResult.Success -> {
                                container.userRepository.saveProfile(role, name)
                                loading = false; postAuth(nav, container, role)
                            }
                            is AuthResult.Error -> { loading = false; error = r.message }
                        }
                    }
                },
                Modifier.fillMaxWidth(), enabled = canSubmit, loading = loading,
            )
            TextButton(onClick = { nav.navigate(Routes.login(role)) }, modifier = Modifier.fillMaxWidth()) {
                Text(s.haveAccountQ)
            }
        },
    ) {
        RiseCard(Modifier.fillMaxWidth()) {
            OutlinedTextField(name, { name = it }, label = { Text(s.nameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            VSpace(10)
            OutlinedTextField(email, { email = it }, label = { Text(s.emailLabel) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
            VSpace(10)
            OutlinedTextField(password, { password = it }, label = { Text(s.passwordLabel) }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(), supportingText = { Text(s.minPasswordHint) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
        }
        VSpace(14)
        PrivacyNote(s.authPrivacyNote)
    }
}

/* ------------------------------- Login ------------------------------- */

@Composable
fun LoginScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues, role: String) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val canSubmit = email.isNotBlank() && password.isNotBlank() && !loading

    FormScaffold(
        title = s.loginTitle, subtitle = s.loginSubtitle(role), onBack = { nav.popBackStack() }, outer = padding,
        footer = {
            message?.let { if (it == "reset") ResetBanner(s.resetSent) else ErrorBanner(it); VSpace(10) }
            RisePrimaryButton(
                if (loading) s.signingIn else s.signInAction,
                onClick = {
                    loading = true; message = null
                    scope.launch {
                        when (val r = container.authRepository.signInEmail(email, password)) {
                            is AuthResult.Success -> {
                                container.userRepository.setRole(role)
                                loading = false; postAuth(nav, container, role)
                            }
                            is AuthResult.Error -> { loading = false; message = r.message }
                        }
                    }
                },
                Modifier.fillMaxWidth(), enabled = canSubmit, loading = loading,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { nav.navigate(Routes.register(role)) }) { Text(s.noAccountQ) }
                TextButton(onClick = {
                    scope.launch { if (email.isNotBlank() && container.authRepository.sendPasswordReset(email)) message = "reset" }
                }) { Text(s.forgotPassword) }
            }
        },
    ) {
        RiseCard(Modifier.fillMaxWidth()) {
            OutlinedTextField(email, { email = it }, label = { Text(s.emailLabel) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
            VSpace(10)
            OutlinedTextField(password, { password = it }, label = { Text(s.passwordLabel) }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
        }
        VSpace(14)
        PrivacyNote(s.authPrivacyNote)
    }
}

@Composable
private fun ErrorBanner(text: String) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
        Text(text, Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onErrorContainer)
    }
}

@Composable
private fun ResetBanner(text: String) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
        Text(text, Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}
