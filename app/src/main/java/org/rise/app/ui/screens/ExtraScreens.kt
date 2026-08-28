package org.rise.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import org.rise.app.AppContainer
import org.rise.app.domain.impact.Profession
import org.rise.app.domain.impact.ProfessionRates
import org.rise.app.domain.model.NeedCategory
import org.rise.app.ui.components.ChipTone
import org.rise.app.ui.components.RiseCard
import org.rise.app.ui.components.RiseChip
import org.rise.app.ui.components.RisePrimaryButton
import org.rise.app.ui.components.VSpace
import org.rise.app.ui.components.categoryIcon
import org.rise.app.ui.i18n.LocalStrings

/* ------------------------------- Professional verification ------------------------------- */

class VerificationViewModel(private val container: AppContainer) : ViewModel() {
    var isProfessional by mutableStateOf(true)
    var profession by mutableStateOf<Profession?>(null)
    var credentialType by mutableStateOf("")
    var credentialRef by mutableStateOf("")
    var submitted by mutableStateOf(false); private set

    val professions: List<Profession> = ProfessionRates.professions.filter { it.regulated }

    val canSubmit: Boolean get() = !isProfessional || (profession != null && credentialType.isNotBlank())

    fun submit() {
        viewModelScope.launch {
            if (isProfessional && profession != null) {
                container.volunteerRepository.submitVerification(
                    volunteerId = container.currentVolunteerId,
                    professionKey = profession!!.key,
                    credentialType = credentialType,
                    credentialRef = credentialRef.ifBlank { null },
                )
            }
            submitted = true
        }
    }
}

@Composable
fun VerificationScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues) {
    val s = LocalStrings.current
    val vm = org.rise.app.ui.riseViewModel { VerificationViewModel(container) }

    FormScaffold(
        title = s.verifTitle, onBack = { nav.popBackStack() }, outer = padding,
        footer = {
            if (!vm.submitted) {
                RisePrimaryButton(s.submitVerification, onClick = { vm.submit() },
                    Modifier.fillMaxWidth(), enabled = vm.canSubmit)
            }
        },
    ) {
        Text(s.verifBody, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        VSpace(12)
        if (vm.submitted) {
            SuccessCard(
                if (vm.isProfessional) Icons.Filled.Verified else Icons.Filled.Handshake,
                if (vm.isProfessional) s.verifPendingMsg else s.collaboratorNoCredential,
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChoicePill(s.iAmProfessional, vm.isProfessional) { vm.isProfessional = true }
                ChoicePill(s.iAmCollaborator, !vm.isProfessional) { vm.isProfessional = false }
            }
            if (vm.isProfessional) {
                VSpace(14)
                Text(s.profession, style = MaterialTheme.typography.titleMedium)
                VSpace(8)
                vm.professions.forEach { p ->
                    val selected = vm.profession?.key == p.key
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = androidx.compose.foundation.BorderStroke(1.dp,
                            if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant),
                        onClick = { vm.profession = p },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(s.profession(p.key), Modifier.padding(14.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                    VSpace(8)
                }
                VSpace(4)
                OutlinedTextField(vm.credentialType, { vm.credentialType = it },
                    label = { Text(s.credentialType) }, placeholder = { Text(s.credentialTypeHint) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
                VSpace(8)
                OutlinedTextField(vm.credentialRef, { vm.credentialRef = it },
                    label = { Text(s.credentialRef) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
        }
    }
}

@Composable
private fun SuccessCard(icon: ImageVector, message: String) {
    RiseCard(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = org.rise.app.ui.theme.RiseColors.extras.success, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@Composable
private fun ChoicePill(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small, onClick = onClick,
    ) {
        Text(label, Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge)
    }
}

/* ------------------------------- Offer resources ------------------------------- */

class OfferResourcesViewModel(private val container: AppContainer) : ViewModel() {
    var title by mutableStateOf("")
    var category by mutableStateOf(NeedCategory.MATERIALS)
    var quantity by mutableStateOf("1")
    var unit by mutableStateOf("")
    var added by mutableStateOf(false); private set

    val categories = listOf(
        NeedCategory.MATERIALS, NeedCategory.ELECTRICAL, NeedCategory.FOOD,
        NeedCategory.WATER, NeedCategory.LOGISTICS, NeedCategory.CLEANUP,
    )
    val canSubmit: Boolean get() = title.isNotBlank() && (quantity.toDoubleOrNull() ?: 0.0) > 0 && unit.isNotBlank()

    fun submit() {
        viewModelScope.launch {
            val me = container.volunteerRepository.getVolunteer(container.currentVolunteerId)
            container.resourceRepository.add(
                ownerDisplayName = me?.displayName ?: "Voluntario",
                category = category, title = title, quantity = quantity.toDoubleOrNull() ?: 1.0,
                unit = unit, approxLat = me?.approxLat, approxLng = me?.approxLng, city = me?.city, note = null,
            )
            added = true
        }
    }
}

@Composable
fun OfferResourcesScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues) {
    val s = LocalStrings.current
    val vm = org.rise.app.ui.riseViewModel { OfferResourcesViewModel(container) }

    FormScaffold(
        title = s.offerResources, onBack = { nav.popBackStack() }, outer = padding,
        footer = {
            if (!vm.added) {
                RisePrimaryButton(s.addResource, onClick = { vm.submit() },
                    Modifier.fillMaxWidth(), enabled = vm.canSubmit)
            }
        },
    ) {
        Text(s.offerResourcesBody, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        VSpace(12)
        if (vm.added) {
            SuccessCard(Icons.Filled.CheckCircle, s.resourceAdded)
        } else {
            OutlinedTextField(vm.title, { vm.title = it }, label = { Text(s.resourceTitle) },
                placeholder = { Text(s.resourceTitleHint) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            VSpace(10)
            Text(s.categoryLabel, style = MaterialTheme.typography.labelLarge)
            VSpace(6)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScrollRow()) {
                vm.categories.forEach { c ->
                    val sel = vm.category == c
                    val fg = if (sel) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    Surface(color = if (sel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small, onClick = { vm.category = c }) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(categoryIcon(c), null, tint = fg, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.category(c), style = MaterialTheme.typography.labelMedium, color = fg)
                        }
                    }
                }
            }
            VSpace(10)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(vm.quantity, { vm.quantity = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(s.quantity) }, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(vm.unit, { vm.unit = it }, label = { Text(s.unit) },
                    placeholder = { Text(s.unitHint) }, modifier = Modifier.weight(1f), singleLine = true)
            }
        }
    }
}

/** Small helper: horizontal scroll for a Row of chips. */
@Composable
private fun Modifier.horizontalScrollRow(): Modifier =
    this.then(Modifier.horizontalScroll(rememberScrollState()))
