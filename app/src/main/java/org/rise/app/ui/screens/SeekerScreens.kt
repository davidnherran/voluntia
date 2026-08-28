@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.rise.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.rise.app.AppContainer
import org.rise.app.core.i18n.Strings
import org.rise.app.data.local.CaseEntity
import org.rise.app.data.local.NeedEntity
import org.rise.app.data.local.RecoveryActionEntity
import org.rise.app.domain.model.ActionStatus
import org.rise.app.domain.model.CaseStatus
import org.rise.app.domain.model.CaseSummary
import org.rise.app.domain.model.PlanView
import org.rise.app.domain.model.asHoursMinutes
import org.rise.app.domain.recovery.NextBestAction
import org.rise.app.ui.components.ChipTone
import org.rise.app.ui.components.EmptyState
import org.rise.app.ui.components.RiseCard
import org.rise.app.ui.components.RiseChip
import org.rise.app.ui.components.RisePrimaryButton
import org.rise.app.ui.components.RiseProgress
import org.rise.app.ui.components.RiseSecondaryButton
import org.rise.app.ui.components.CategoryBadge
import org.rise.app.ui.components.PrivacyNote
import org.rise.app.ui.components.VSpace
import org.rise.app.ui.components.goalIcon
import org.rise.app.ui.i18n.LocalStrings
import org.rise.app.ui.navigation.Routes
import org.rise.app.ui.theme.RiseColors

private fun AppContainer.strings() = Strings(preferences.language.value)

/* ---------------------------------- Seeker Home ---------------------------------- */

@Composable
fun SeekerHomeScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues) {
    val s = LocalStrings.current
    val allCases by container.caseRepository.observeAllCases().collectAsState(initial = emptyList())
    // Only the device owner's own cases (seed/community cases carry a seekerDisplayName).
    val cases = allCases.filter { it.seekerDisplayName == null }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = contentPadding(padding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { RiseHeader(s.yourRecovery, subtitle = s.seekerHomeSubtitle, onBack = { nav.popBackStack() }) }
        item {
            RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Text(s.needSupport, style = MaterialTheme.typography.titleLarge)
                VSpace(6)
                Text(s.needSupportBody, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                VSpace(14)
                RisePrimaryButton(s.needHelp, onClick = { nav.navigate(Routes.INTAKE) },
                    Modifier.fillMaxWidth(), leadingIcon = Icons.Filled.Add)
            }
        }
        if (cases.isNotEmpty()) {
            item {
                Text(s.myCases, style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
            }
            items(cases, key = { it.id }) { case -> CaseRow(case, s) { nav.navigate(Routes.case(case.id)) } }
        } else {
            item { EmptyState(Icons.Filled.Inbox, s.noCasesTitle, s.noCasesBody) }
        }
    }
}

@Composable
private fun CaseRow(case: CaseEntity, s: Strings, onClick: () -> Unit) {
    RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(case.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                VSpace(6)
                RiseChip(s.caseStatus(case.status), tone = statusTone(case.status))
            }
            Text(case.publicCode, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun statusTone(status: CaseStatus): ChipTone = when (status) {
    CaseStatus.RESOLVED -> ChipTone.Success
    CaseStatus.PARTIALLY_RESOLVED -> ChipTone.Amber
    CaseStatus.ACTIVE -> ChipTone.Brand
    CaseStatus.ANALYZING -> ChipTone.Primary
    else -> ChipTone.Neutral
}

/* ------------------------------------ Intake ------------------------------------ */

class IntakeViewModel(private val container: AppContainer) : ViewModel() {
    var text by mutableStateOf("")
    var people by mutableStateOf("1")
    var vulnerable by mutableStateOf(false)
    var photoAttached by mutableStateOf(false)
    var audioAttached by mutableStateOf(false)
    // Third-party request: someone asking on behalf of another person, + relationship (removes barriers).
    var forOther by mutableStateOf(false)
    var relationship by mutableStateOf<String?>(null)
    var submitting by mutableStateOf(false); private set

    // Path of the LIVE camera photo (anti-fraud: taken in the moment, never picked from the gallery).
    var photoPath by mutableStateOf<String?>(null); private set

    fun onPhotoTaken(path: String) { photoPath = path; photoAttached = true }

    val canSubmit: Boolean get() = text.trim().length >= 12 && !submitting

    fun submit(onDone: (String) -> Unit) {
        if (!canSubmit) return
        submitting = true
        viewModelScope.launch {
            val caseId = container.caseRepository.createCase(
                situationText = text.trim(), seekerDisplayName = null,
                peopleInHousehold = people.toIntOrNull() ?: 1, hasVulnerableMembers = vulnerable,
                approxLat = 4.7110, approxLng = -74.0721, approxLabel = container.strings().areaCentral,
                requestedForOther = forOther,
                relationship = if (forOther) (relationship ?: "other") else null,
            )
            photoPath?.let {
                container.missionRepository.addEvidence(
                    caseId, null, org.rise.app.domain.model.EvidenceType.PHOTO, it, null, "seeker",
                )
            }
            container.orchestrator.analyzeCase(caseId, container.strings(), photoAttached, audioAttached)
            submitting = false
            onDone(caseId)
        }
    }
}

@Composable
fun IntakeScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues) {
    val s = LocalStrings.current
    val vm = org.rise.app.ui.riseViewModel { IntakeViewModel(container) }
    val context = LocalContext.current
    var capturePath by remember { mutableStateOf<String?>(null) }
    // Camera-only capture (no gallery): anti-fraud so the affected person documents the real situation now.
    val cameraLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.TakePicture(),
    ) { success -> if (success) capturePath?.let { vm.onPhotoTaken(it) } }
    fun takePhoto() {
        val (path, uri) = newCaptureUri(context)
        capturePath = path
        cameraLauncher.launch(uri)
    }
    FormScaffold(
        title = s.intakeTitle, onBack = { nav.popBackStack() }, outer = padding,
        footer = {
            RisePrimaryButton(
                if (vm.submitting) s.analyzingSituation else s.continueLabel,
                onClick = { vm.submit { caseId -> nav.navigate(Routes.understanding(caseId)) } },
                Modifier.fillMaxWidth(),
                enabled = vm.canSubmit, loading = vm.submitting,
            )
        },
    ) {
        Text(s.intakeBody, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        VSpace(14)
        OutlinedTextField(
            value = vm.text, onValueChange = { vm.text = it },
            modifier = Modifier.fillMaxWidth().height(160.dp),
            placeholder = { Text(s.intakePlaceholder) }, shape = MaterialTheme.shapes.medium,
        )
        VSpace(14)
        val photoPath = vm.photoPath
        if (photoPath == null) {
            RiseSecondaryButton(s.takePhoto, onClick = { takePhoto() },
                Modifier.fillMaxWidth(), leadingIcon = Icons.Filled.PhotoCamera)
            VSpace(6)
            Text(s.cameraOnlyNote, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val preview = remember(photoPath) {
                runCatching { android.graphics.BitmapFactory.decodeFile(photoPath)?.asImageBitmap() }.getOrNull()
            }
            if (preview != null) {
                Image(
                    bitmap = preview, contentDescription = s.photoTaken,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(18.dp)),
                )
            }
            VSpace(8)
            RiseSecondaryButton(s.retakePhoto, onClick = { takePhoto() },
                Modifier.fillMaxWidth(), leadingIcon = Icons.Filled.PhotoCamera)
        }
        VSpace(14)
        RiseCard(Modifier.fillMaxWidth()) {
            Text(s.forWhomTitle, style = MaterialTheme.typography.titleMedium)
            VSpace(10)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SegToggle(s.forMyself, !vm.forOther) { vm.forOther = false; vm.relationship = null }
                SegToggle(s.forOther, vm.forOther) { vm.forOther = true }
            }
            if (vm.forOther) {
                VSpace(12)
                Text(s.relationshipLabel, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                VSpace(8)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    s.relationshipOptions.forEach { key ->
                        SegToggle(s.relationshipName(key), vm.relationship == key) { vm.relationship = key }
                    }
                }
                VSpace(10)
                PrivacyNote(s.onBehalfNote)
            }
        }
        VSpace(14)
        RiseCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(s.howManyPeople, style = MaterialTheme.typography.bodyLarge) }
                OutlinedTextField(
                    value = vm.people, onValueChange = { vm.people = it.filter(Char::isDigit).take(2) },
                    modifier = Modifier.width(76.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    singleLine = true,
                )
            }
            VSpace(8)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.vulnerablePeople, style = MaterialTheme.typography.bodyLarge)
                    Text(s.vulnerableSub, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.Switch(checked = vm.vulnerable, onCheckedChange = { vm.vulnerable = it })
            }
        }
        VSpace(14)
        PrivacyNote(s.intakePrivacy)
    }
}

/** A selectable segmented pill (for "for me / for someone else" and the relationship options). */
@Composable
private fun SegToggle(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small, onClick = onClick,
    ) {
        Text(
            label, Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** Creates a private-storage file for a live camera capture and its FileProvider content URI. */
private fun newCaptureUri(context: android.content.Context): Pair<String, android.net.Uri> {
    val dir = java.io.File(context.filesDir, "captures").apply { mkdirs() }
    val file = java.io.File(dir, "case_${System.currentTimeMillis()}.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return file.absolutePath to uri
}

@Composable
private fun AttachChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, active: Boolean, onClick: () -> Unit) {
    val bg = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(color = bg, shape = MaterialTheme.shapes.small, onClick = onClick) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (active) "$label ✓" else label, color = fg, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/* --------------------------------- Understanding --------------------------------- */

class UnderstandingViewModel(private val container: AppContainer, val caseId: String) : ViewModel() {
    val needs: StateFlow<List<NeedEntity>> = container.caseRepository.observeNeeds(caseId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    var generating by mutableStateOf(false); private set

    fun toggleConfirm(need: NeedEntity) = viewModelScope.launch {
        container.caseRepository.setNeedConfirmed(need, !need.confirmedBySeeker)
    }

    fun remove(need: NeedEntity) = viewModelScope.launch { container.caseRepository.deleteNeed(need.id) }

    fun generatePlan(onDone: () -> Unit) {
        generating = true
        viewModelScope.launch {
            container.caseRepository.getNeeds(caseId).forEach {
                if (!it.confirmedBySeeker) container.caseRepository.setNeedConfirmed(it, true)
            }
            container.orchestrator.generatePlan(caseId, container.strings())
            container.signalPublisher.publishCaseSignal(caseId)
            generating = false
            onDone()
        }
    }
}

@Composable
fun UnderstandingScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues, caseId: String) {
    val s = LocalStrings.current
    val vm = org.rise.app.ui.riseViewModel(key = "understanding-$caseId") { UnderstandingViewModel(container, caseId) }
    val needs by vm.needs.collectAsState()

    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = contentPadding(padding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { RiseHeader(s.understoodTitle, subtitle = s.understoodSubtitle, onBack = { nav.popBackStack() }) }
        item {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.medium,
                modifier = Modifier.padding(horizontal = 12.dp)) {
                Text(s.understoodBanner, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(14.dp))
            }
        }
        items(needs, key = { it.id }) { need ->
            NeedCard(need, s, onToggle = { vm.toggleConfirm(need) }, onRemove = { vm.remove(need) })
        }
        if (needs.isEmpty()) {
            item { EmptyState(Icons.Filled.HelpOutline, s.stillAnalyzing, s.stillAnalyzingBody) }
        }
        item {
            RisePrimaryButton(
                if (vm.generating) s.creatingPlan else s.createPlan,
                onClick = { vm.generatePlan { nav.navigate(Routes.plan(caseId)) } },
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                enabled = needs.isNotEmpty() && !vm.generating, loading = vm.generating,
            )
        }
    }
}

@Composable
private fun NeedCard(need: NeedEntity, s: Strings, onToggle: () -> Unit, onRemove: () -> Unit) {
    val confirmed = need.confirmedBySeeker
    RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryBadge(need.category)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(need.title, style = MaterialTheme.typography.titleMedium)
                Text(need.description, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
            }
            IconButton(onClick = onRemove) { Icon(Icons.Filled.Close, s.cancel) }
        }
        VSpace(10)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RiseChip(s.priority(need.priority), tone = if (need.priority.weight >= 3) ChipTone.Danger else ChipTone.Neutral)
            if (need.requiresHumanReview) RiseChip(s.requiresProfessional, tone = ChipTone.Amber, leadingIcon = Icons.Filled.Warning)
        }
        VSpace(10)
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
            Surface(
                color = if (confirmed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = CircleShape, onClick = onToggle,
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Check, null, modifier = Modifier.size(16.dp),
                        tint = if (confirmed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(6.dp))
                    Text(if (confirmed) s.confirmed else s.confirm,
                        color = if (confirmed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

/* -------------------------------------- Plan ------------------------------------- */

class PlanViewModel(private val container: AppContainer, val caseId: String) : ViewModel() {
    val plan: StateFlow<PlanView?> = container.caseRepository.observePlanView(caseId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _nba = MutableStateFlow<NextBestAction?>(null)
    val nba: StateFlow<NextBestAction?> = _nba

    var recommendation by mutableStateOf<String?>(null); private set
    var loadingRec by mutableStateOf(false); private set

    fun refreshNba() = viewModelScope.launch { _nba.value = container.orchestrator.computeNextBestAction(caseId, container.strings()) }

    fun findHelp(actionId: String) {
        loadingRec = true
        viewModelScope.launch {
            val s = container.strings()
            val run = container.orchestrator.recommendForAction(caseId, actionId, s)
            recommendation = run.value.reason + "\n\n(${run.agentLabel}" +
                (if (run.usedFallback) " · ${s.offlineTag}" else "") +
                " · ${s.confidencePct((run.value.confidence * 100).toInt())})"
            loadingRec = false
        }
    }
}

@Composable
fun PlanScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues, caseId: String) {
    val s = LocalStrings.current
    val vm = org.rise.app.ui.riseViewModel(key = "plan-$caseId") { PlanViewModel(container, caseId) }
    val plan by vm.plan.collectAsState()
    val nba by vm.nba.collectAsState()
    LaunchedEffect(plan?.plan?.id) { if (plan != null) vm.refreshNba() }

    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = contentPadding(padding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { RiseHeader(s.planTitle, onBack = { nav.popBackStack() }) }
        plan?.let { p ->
            item {
                RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    Text(p.plan.summary, style = MaterialTheme.typography.bodyLarge)
                    VSpace(12)
                    RiseProgress(p.progress, Modifier.fillMaxWidth())
                    VSpace(6)
                    Text(s.percentComplete((p.progress * 100).toInt()), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            nba?.let { n ->
                item {
                    NextBestActionCard(n, s, vm.loadingRec, vm.recommendation) { vm.findHelp(n.action.id) }
                }
            }
            p.goals.forEach { goal ->
                item {
                    Row(Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(goalIcon(goal.goal.icon), null, tint = RiseColors.extras.brand)
                        Spacer(Modifier.width(10.dp))
                        Text(goal.goal.title, style = MaterialTheme.typography.titleLarge)
                    }
                }
                items(goal.actions, key = { it.action.id }) { av ->
                    ActionCard(av.action, s, av.blockedByTitles)
                }
            }
            item {
                RiseSecondaryButton(s.viewMyCase, onClick = { nav.navigate(Routes.case(caseId)) },
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp))
            }
        } ?: item { EmptyState(Icons.Filled.Explore, s.preparingPlan, s.loadingShort) }
    }
}

@Composable
private fun NextBestActionCard(nba: NextBestAction, s: Strings, loading: Boolean, recommendation: String?, onFindHelp: () -> Unit) {
    val extras = RiseColors.extras
    RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Bolt, null, tint = extras.onBrandContainer)
            Spacer(Modifier.width(8.dp))
            Text(s.nextBestAction, style = MaterialTheme.typography.labelLarge, color = extras.onBrandContainer)
        }
        VSpace(8)
        Text(nba.action.title, style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer)
        VSpace(6)
        nba.reasons.take(3).forEach {
            org.rise.app.ui.components.BulletLine(it, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        VSpace(12)
        if (recommendation == null) {
            RisePrimaryButton(if (loading) s.searching else s.findHelp, onClick = onFindHelp,
                Modifier.fillMaxWidth(), loading = loading)
        } else {
            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.small) {
                Text(recommendation, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ActionCard(action: RecoveryActionEntity, s: Strings, blockedBy: List<String>) {
    RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Text(action.title, style = MaterialTheme.typography.titleMedium)
        VSpace(4)
        Text(action.description, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
        VSpace(10)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val tone = when (action.status) {
                ActionStatus.DONE -> ChipTone.Success
                ActionStatus.READY -> ChipTone.Brand
                ActionStatus.IN_PROGRESS -> ChipTone.Primary
                else -> ChipTone.Neutral
            }
            RiseChip(s.actionStatus(action.status), tone = tone)
            RiseChip("~${action.estimatedHours.asHoursMinutes()}")
            if (action.requiresProfessional) RiseChip(s.requiresProfessional, tone = ChipTone.Amber, leadingIcon = Icons.Filled.Warning)
        }
        if (blockedBy.isNotEmpty()) {
            VSpace(6)
            Text(s.waitsFor(blockedBy.joinToString(", ")),
                style = MaterialTheme.typography.bodySmall, color = RiseColors.extras.warning)
        }
        action.unlocksNote?.let {
            VSpace(6)
            Text(s.onComplete(it), style = MaterialTheme.typography.bodySmall, color = RiseColors.extras.success)
        }
    }
}

/* -------------------------------------- Case ------------------------------------- */

class CaseViewModel(container: AppContainer, val caseId: String) : ViewModel() {
    val summary: StateFlow<CaseSummary?> = container.caseRepository.observeCaseSummary(caseId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}

@Composable
fun CaseScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues, caseId: String) {
    val s = LocalStrings.current
    val vm = org.rise.app.ui.riseViewModel(key = "case-$caseId") { CaseViewModel(container, caseId) }
    val summary by vm.summary.collectAsState()

    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = contentPadding(padding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { RiseHeader(s.myCase, onBack = { nav.popBackStack() }) }
        summary?.let { sm ->
            item {
                RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(sm.case.title, style = MaterialTheme.typography.titleLarge, maxLines = 3)
                            VSpace(6)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                RiseChip(s.caseStatus(sm.case.status), tone = statusTone(sm.case.status))
                                if (sm.case.requestedForOther) {
                                    RiseChip(
                                        "${s.onBehalfBadge} · ${s.relationshipName(sm.case.relationship)}",
                                        tone = ChipTone.Brand, leadingIcon = Icons.Filled.VolunteerActivism,
                                    )
                                }
                            }
                        }
                        Text(sm.case.publicCode, style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    sm.plan?.let { p ->
                        VSpace(12)
                        RiseProgress(p.progress, Modifier.fillMaxWidth())
                        VSpace(4)
                        Text(s.percentComplete((p.progress * 100).toInt()), style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                RiseSecondaryButton(s.viewRecoveryPass, onClick = { nav.navigate(Routes.pass(caseId)) },
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp), leadingIcon = Icons.Filled.QrCode2)
            }
            sm.plan?.let { p ->
                val pending = p.actions.filter { it.action.status != ActionStatus.DONE }
                val done = p.actions.filter { it.action.status == ActionStatus.DONE }
                if (done.isNotEmpty()) {
                    item { Text(s.achieved, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 12.dp)) }
                    items(done, key = { it.action.id }) { av -> LineItem(Icons.Filled.CheckCircle, av.action.title, RiseColors.extras.success) }
                }
                if (pending.isNotEmpty()) {
                    item { Text(s.pending, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 12.dp)) }
                    items(pending, key = { it.action.id }) { av -> LineItem(Icons.Outlined.RadioButtonUnchecked, av.action.title, MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            if (sm.missions.isNotEmpty()) {
                item { Text(s.peopleHelping, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 12.dp)) }
                items(sm.missions, key = { it.id }) { m -> LineItem(Icons.Filled.VolunteerActivism, s.missionStatus(m.status), MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        } ?: item { EmptyState(Icons.Filled.Description, s.loadingCase, s.loadingShort) }
    }
}

@Composable
private fun LineItem(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: androidx.compose.ui.graphics.Color) {
    Row(Modifier.padding(horizontal = 16.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

/* --------------------------------- Recovery Pass --------------------------------- */

class PassViewModel(container: AppContainer, val caseId: String) : ViewModel() {
    val summary: StateFlow<CaseSummary?> = container.caseRepository.observeCaseSummary(caseId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}

@Composable
fun RecoveryPassScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues, caseId: String) {
    val s = LocalStrings.current
    val vm = org.rise.app.ui.riseViewModel(key = "pass-$caseId") { PassViewModel(container, caseId) }
    val summary by vm.summary.collectAsState()

    Column(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 16.dp)) {
        RiseHeader(s.recoveryPass, onBack = { nav.popBackStack() })
        summary?.let { sm ->
            val publicUrl = "https://voluntia.app/pass/${sm.case.publicCode}"
            val qr = remember(publicUrl) { org.rise.app.ui.util.Qr.bitmap(publicUrl) }
            LazyColumn(
                Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    RiseCard(Modifier.fillMaxWidth()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text(s.passBrand, style = MaterialTheme.typography.labelLarge,
                                color = RiseColors.extras.brand, fontWeight = FontWeight.Bold)
                            Text(sm.case.publicCode, style = MaterialTheme.typography.displaySmall)
                            VSpace(12)
                            androidx.compose.foundation.Image(bitmap = qr.asImageBitmap(),
                                contentDescription = "QR", modifier = Modifier.size(220.dp))
                            VSpace(8)
                            Text(s.qrDesc, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                sm.plan?.let { p ->
                    val done = p.actions.filter { it.action.status == ActionStatus.DONE }
                    val pending = p.actions.filter { it.action.status != ActionStatus.DONE }
                    item {
                        RiseCard(Modifier.fillMaxWidth()) {
                            Text(s.statePrefix(s.caseStatus(sm.case.status)), style = MaterialTheme.typography.titleMedium)
                            VSpace(8)
                            done.forEach { LineItem(Icons.Filled.CheckCircle, it.action.title, RiseColors.extras.success) }
                            if (pending.isNotEmpty()) {
                                VSpace(6)
                                Text(s.pending, style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                pending.forEach { LineItem(Icons.Outlined.RadioButtonUnchecked, it.action.title, MaterialTheme.colorScheme.onSurfaceVariant) }
                            }
                        }
                    }
                    item {
                        Text(s.ngoNote, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                    }
                }
            }
        }
    }
}
