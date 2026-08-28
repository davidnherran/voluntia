@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.rise.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import org.rise.app.R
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Lock
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.core.content.FileProvider
import androidx.compose.runtime.rememberCoroutineScope
import org.rise.app.ui.share.ImpactShareCard
import org.rise.app.ui.share.ShareStats
import org.rise.app.AppContainer
import org.rise.app.core.AppLanguage
import org.rise.app.core.ThemeMode
import org.rise.app.core.i18n.Strings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import org.rise.app.data.local.MissionEntity
import org.rise.app.data.local.ReputationEntity
import org.rise.app.data.repository.MissionActionResult
import org.rise.app.domain.badges.BadgeCatalog
import org.rise.app.domain.badges.BadgeContext
import org.rise.app.domain.badges.BadgeDef
import org.rise.app.domain.badges.BadgeEngine
import org.rise.app.domain.matching.FeedItem
import org.rise.app.domain.model.MissionStatus
import org.rise.app.domain.model.VerificationStatus
import org.rise.app.domain.model.VolunteerProfileView
import org.rise.app.domain.model.asCop
import org.rise.app.domain.model.asHoursMinutes
import org.rise.app.domain.reputation.ReputationEngine
import org.rise.app.sync.SyncReport
import org.rise.app.ui.components.ChipTone
import org.rise.app.ui.components.EmptyState
import org.rise.app.ui.components.RiseCard
import org.rise.app.ui.components.RiseChip
import org.rise.app.ui.components.RisePrimaryButton
import org.rise.app.ui.components.RiseProgress
import org.rise.app.ui.components.RiseSecondaryButton
import org.rise.app.ui.components.CategoryBadge
import org.rise.app.ui.components.PrivacyNote
import org.rise.app.ui.components.StatTile
import org.rise.app.ui.components.VSpace
import org.rise.app.ui.components.badgeIcon
import org.rise.app.ui.i18n.LocalStrings
import org.rise.app.ui.navigation.Routes
import org.rise.app.ui.theme.RiseColors

/* ------------------------------- Volunteer Feed ------------------------------- */

class VolunteerFeedViewModel(private val container: AppContainer) : ViewModel() {
    private val _feed = MutableStateFlow<List<FeedItem>>(emptyList())
    val feed: StateFlow<List<FeedItem>> = _feed

    val myMissions: StateFlow<List<MissionEntity>> =
        container.missionRepository.observeForVolunteer(container.currentVolunteerId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun refresh() = viewModelScope.launch {
        _feed.value = container.feedBuilder.build(
            container.currentVolunteerId,
            org.rise.app.core.i18n.Strings(container.preferences.language.value),
        )
    }
}

@Composable
fun VolunteerFeedScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues) {
    val s = LocalStrings.current
    val vm = org.rise.app.ui.riseViewModel { VolunteerFeedViewModel(container) }
    val feed by vm.feed.collectAsState()
    val missions by vm.myMissions.collectAsState()
    LaunchedEffect(Unit) { vm.refresh() }

    val activeMissions = missions.filter { it.status.countsAsActive }

    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = contentPadding(padding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { RiseHeader(s.needsNearYou, subtitle = s.matchCount(feed.count { it.match.eligible })) }
        if (activeMissions.isNotEmpty()) {
            item {
                Text(s.myActiveMissions(activeMissions.size), style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 12.dp))
            }
            items(activeMissions, key = { it.id }) { m ->
                RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clickable { nav.navigate(Routes.mission(m.id)) }) {
                    Text(s.missionStatus(m.status), style = MaterialTheme.typography.labelMedium, color = RiseColors.extras.brand)
                    VSpace(4)
                    Text(s.continueMission, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        item {
            Text(s.recommendedForYou, style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
        }
        if (feed.isEmpty()) {
            item { EmptyState(Icons.Filled.Search, s.nothingNow, s.nothingNowBody) }
        }
        items(feed, key = { it.action.id }) { fi -> FeedCard(fi, s) { nav.navigate(Routes.need(fi.case.id, fi.action.id)) } }
    }
}

@Composable
private fun FeedCard(fi: FeedItem, s: Strings, onClick: () -> Unit) {
    val eligible = fi.match.eligible
    val shape = RoundedCornerShape(20.dp)
    val border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val outer = Modifier.fillMaxWidth().padding(horizontal = 12.dp)

    val body: @Composable () -> Unit = {
        Column {
            // Photo of the situation (collapsed wall, damaged roof, flood, injured pet…) with chips over a scrim.
            Box(Modifier.fillMaxWidth().height(150.dp)) {
                Image(
                    painter = painterResource(needImageRes(fi.action.category, fi.action.title)),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color(0x73000000), 0.45f to Color(0x00000000), 1f to Color(0x00000000),
                        ),
                    ),
                )
                if (!eligible) {
                    // Locked look: darken the photo + a padlock so it reads as "can't take this one".
                    Box(Modifier.fillMaxSize().background(Color(0x80000000)))
                    Box(
                        Modifier.align(Alignment.Center).size(56.dp)
                            .background(Color(0xE6FFFFFF), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Lock, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(28.dp)) }
                }
                Row(
                    Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    RiseChip(s.priority(fi.action.priority),
                        tone = if (fi.action.priority.weight >= 3) ChipTone.Danger else ChipTone.Neutral)
                    if (eligible) RiseChip(s.compatible, tone = ChipTone.Success)
                    else RiseChip(s.blocked, tone = ChipTone.Amber, leadingIcon = Icons.Filled.Lock)
                }
            }
            Column(Modifier.padding(14.dp).alpha(if (eligible) 1f else 0.65f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryBadge(fi.action.category)
                    Spacer(Modifier.width(10.dp))
                    Text(fi.action.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f))
                }
                VSpace(6)
                Text(fi.action.description, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                VSpace(10)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    fi.localityLabel?.let { RiseChip(it) }
                    fi.match.distanceKm?.let { RiseChip("${"%.1f".format(it)} km") }
                    RiseChip("~${fi.action.estimatedHours.asHoursMinutes()}")
                    if (fi.action.requiresProfessional) {
                        RiseChip(s.requiresProfessional, tone = ChipTone.Amber, leadingIcon = Icons.Filled.Warning)
                    }
                }
                if (!eligible) {
                    VSpace(6)
                    Text(fi.match.ineligibleReason ?: "", style = MaterialTheme.typography.bodySmall,
                        color = RiseColors.extras.warning)
                }
            }
        }
    }

    // Eligible cards are tappable (→ accept flow); locked ones are view-only, not selectable.
    if (eligible) {
        Surface(onClick = onClick, shape = shape, color = MaterialTheme.colorScheme.surface, border = border, modifier = outer) { body() }
    } else {
        Surface(shape = shape, color = MaterialTheme.colorScheme.surface, border = border, modifier = outer) { body() }
    }
}

/** Copies a picked image into the app's private storage and returns its path (kept on-device). */
private fun copyToInternal(context: android.content.Context, uri: android.net.Uri, name: String): String? =
    runCatching {
        val file = java.io.File(context.filesDir, name)
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        file.absolutePath
    }.getOrNull()

/** Picks a situation photo for a feed card: keyword override (pets/vet) first, then by category. */
private fun needImageRes(category: org.rise.app.domain.model.NeedCategory, title: String): Int {
    val t = title.lowercase()
    if (t.contains("perr") || t.contains("mascota") || t.contains("veterinar") || t.contains("gato")) {
        return R.drawable.need_vet
    }
    return when (category) {
        org.rise.app.domain.model.NeedCategory.ROOFING -> R.drawable.need_roof
        org.rise.app.domain.model.NeedCategory.WATER -> R.drawable.need_water
        else -> R.drawable.need_structural
    }
}

/* ------------------------------- Need Detail ------------------------------- */

class NeedDetailViewModel(private val container: AppContainer, val caseId: String, val actionId: String) : ViewModel() {
    var loading by mutableStateOf(true); private set
    var actionTitle by mutableStateOf(""); private set
    var actionDescription by mutableStateOf(""); private set
    var category by mutableStateOf<org.rise.app.domain.model.NeedCategory?>(null); private set
    var categoryLabel by mutableStateOf(""); private set
    var localityLabel by mutableStateOf<String?>(null); private set
    var requiresProfessional by mutableStateOf(false); private set
    var eligible by mutableStateOf(false); private set
    var ineligibleReason by mutableStateOf<String?>(null); private set
    var reasons by mutableStateOf<List<String>>(emptyList()); private set
    var resultMessage by mutableStateOf<String?>(null); private set
    var accepting by mutableStateOf(false); private set

    fun load(s: Strings) = viewModelScope.launch {
        val action = container.caseRepository.getAction(actionId)
        val case = container.caseRepository.getCase(caseId)
        if (action != null && case != null) {
            actionTitle = action.title
            actionDescription = action.description
            category = action.category
            categoryLabel = s.category(action.category)
            localityLabel = case.approxLabel
            requiresProfessional = action.requiresProfessional
            val inputs = container.volunteerRepository.matchInputs()
            val me = inputs.firstOrNull { it.volunteer.id == container.currentVolunteerId }
            val candidate = me?.let {
                org.rise.app.domain.matching.MatchingEngine.evaluate(it, action, case.approxLat, case.approxLng, s)
            }
            eligible = candidate?.eligible ?: false
            ineligibleReason = candidate?.ineligibleReason
            reasons = candidate?.reasons ?: emptyList()
        }
        loading = false
    }

    fun accept(onGoToMission: (String) -> Unit) {
        accepting = true
        viewModelScope.launch {
            when (val r = container.missionRepository.acceptForAction(caseId, actionId, container.currentVolunteerId)) {
                is MissionActionResult.Success -> { accepting = false; onGoToMission(r.mission.id) }
                is MissionActionResult.Rejected -> { resultMessage = r.reason; accepting = false }
            }
        }
    }
}

@Composable
fun NeedDetailScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues, caseId: String, actionId: String) {
    val s = LocalStrings.current
    val vm = org.rise.app.ui.riseViewModel(key = "need-$actionId") { NeedDetailViewModel(container, caseId, actionId) }
    LaunchedEffect(Unit) { vm.load(s) }

    FormScaffold(
        title = s.needLabel, onBack = { nav.popBackStack() }, outer = padding,
        footer = {
            if (!vm.loading) {
                vm.resultMessage?.let { msg ->
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()) {
                        Text(msg, Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                    VSpace(10)
                }
                RisePrimaryButton(
                    if (vm.eligible) s.iWantToHelp else s.notAvailableForYou,
                    onClick = { vm.accept { missionId -> nav.navigate(Routes.mission(missionId)) } },
                    Modifier.fillMaxWidth(), enabled = vm.eligible && !vm.accepting, loading = vm.accepting,
                )
                if (!vm.eligible) {
                    VSpace(6)
                    Text(vm.ineligibleReason ?: "", style = MaterialTheme.typography.bodySmall, color = RiseColors.extras.warning)
                }
                VSpace(8)
                RiseSecondaryButton(s.notNow, onClick = { nav.popBackStack() }, Modifier.fillMaxWidth())
            }
        },
    ) {
        if (vm.loading) {
            EmptyState(Icons.Filled.HourglassEmpty, s.loadingShort, "")
        } else {
            RiseCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    vm.category?.let { CategoryBadge(it); Spacer(Modifier.width(12.dp)) }
                    Text(vm.actionTitle, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                }
                VSpace(8)
                Text(vm.actionDescription, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                VSpace(10)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RiseChip(vm.categoryLabel, tone = ChipTone.Brand)
                    vm.localityLabel?.let { RiseChip(it) }
                    if (vm.requiresProfessional) RiseChip(s.requiresProfessional, tone = ChipTone.Amber, leadingIcon = Icons.Filled.Warning)
                }
            }
            if (vm.reasons.isNotEmpty()) {
                VSpace(12)
                RiseCard(Modifier.fillMaxWidth()) {
                    Text(s.whyShown, style = MaterialTheme.typography.titleMedium)
                    VSpace(6)
                    vm.reasons.forEach { org.rise.app.ui.components.BulletLine(it) }
                }
            }
            VSpace(12)
            PrivacyNote(s.needPrivacyNote)
        }
    }
}

/* ------------------------------- Mission Execution ------------------------------- */

class MissionExecViewModel(private val container: AppContainer, val missionId: String) : ViewModel() {
    val mission: StateFlow<MissionEntity?> = container.missionRepository.observeMission(missionId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    var hours by mutableStateOf("2")
    var people by mutableStateOf("1")
    var note by mutableStateOf("")
    var photoUri by mutableStateOf<android.net.Uri?>(null)
    var celebrating by mutableStateOf<List<BadgeDef>>(emptyList()); private set
    var working by mutableStateOf(false); private set

    fun start() = viewModelScope.launch { container.missionRepository.start(missionId) }

    fun complete() {
        working = true
        viewModelScope.launch {
            val m = mission.value
            // Upload the evidence photo to Firebase Storage (evidence/{uid}/…) if one was attached.
            val photoPath = photoUri?.let { container.evidenceUploader.upload(it, missionId) }
            val result = container.missionRepository.completeWithEvidence(
                missionId = missionId, hoursLogged = hours.toDoubleOrNull() ?: 1.0,
                peopleImpacted = people.toIntOrNull() ?: 1, evidenceCaption = note.ifBlank { null },
            )
            if (photoPath != null && m != null) {
                container.missionRepository.addEvidence(
                    m.caseId, missionId, org.rise.app.domain.model.EvidenceType.PHOTO, photoPath, null, "volunteer",
                )
            }
            working = false
            celebrating = result?.newlyEarnedBadges ?: emptyList()
        }
    }
}

@Composable
fun MissionExecScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues, missionId: String) {
    val s = LocalStrings.current
    val vm = org.rise.app.ui.riseViewModel(key = "mission-$missionId") { MissionExecViewModel(container, missionId) }
    val mission by vm.mission.collectAsState()

    FormScaffold(
        title = s.missionLabel, onBack = { nav.popBackStack() }, outer = padding,
        footer = {
            val m = mission
            when {
                m == null -> {}
                m.status == MissionStatus.COMPLETED || m.status == MissionStatus.VALIDATED ->
                    RisePrimaryButton(s.seeMyImpact, onClick = { nav.navigate(Routes.VOL_PROFILE) }, Modifier.fillMaxWidth())
                m.status == MissionStatus.ACCEPTED ->
                    RisePrimaryButton(s.start, onClick = { vm.start() }, Modifier.fillMaxWidth())
                m.status == MissionStatus.IN_PROGRESS ->
                    RisePrimaryButton(if (vm.working) s.closing else s.completeMission, onClick = { vm.complete() },
                        Modifier.fillMaxWidth(), loading = vm.working, leadingIcon = Icons.Filled.CheckCircle)
                else -> {}
            }
        },
    ) {
        val m = mission
        when {
            m == null -> EmptyState(Icons.Filled.HourglassEmpty, s.loadingShort, "")
            m.status == MissionStatus.COMPLETED || m.status == MissionStatus.VALIDATED ->
                CompletedCard(m, s, vm.celebrating)
            else -> {
                RiseCard(Modifier.fillMaxWidth()) {
                    Text(s.statePrefix(s.missionStatus(m.status)), style = MaterialTheme.typography.titleMedium)
                    if (m.status == MissionStatus.IN_PROGRESS) {
                        VSpace(8)
                        Text(s.registerToClose, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (m.status == MissionStatus.IN_PROGRESS) {
                    VSpace(12)
                    RiseCard(Modifier.fillMaxWidth()) {
                        Text(s.registerWork, style = MaterialTheme.typography.titleMedium)
                        VSpace(10)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(vm.hours, { vm.hours = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text(s.hoursLabel) }, modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                            OutlinedTextField(vm.people, { vm.people = it.filter(Char::isDigit).take(3) },
                                label = { Text(s.peopleLabel) }, modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                        }
                        VSpace(10)
                        OutlinedTextField(vm.note, { vm.note = it }, label = { Text(s.noteEvidence) }, modifier = Modifier.fillMaxWidth())
                        VSpace(10)
                        val picker = androidx.activity.compose.rememberLauncherForActivityResult(
                            androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
                        ) { uri -> vm.photoUri = uri }
                        RiseSecondaryButton(
                            if (vm.photoUri != null) s.photoAttachedLabel else s.attachPhotoEvidence,
                            onClick = {
                                picker.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly,
                                    ),
                                )
                            },
                            Modifier.fillMaxWidth(), leadingIcon = Icons.Filled.PhotoCamera,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedCard(m: MissionEntity, s: Strings, newBadges: List<BadgeDef>) {
    Column {
        RiseCard(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.secondaryContainer) {
            Icon(Icons.Filled.CheckCircle, null, tint = RiseColors.extras.success, modifier = Modifier.size(40.dp))
            VSpace(8)
            Text(s.missionCompleted, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            VSpace(6)
            Text(s.youRegistered(m.hoursLogged.asHoursMinutes(), m.peopleImpactedSnapshot),
                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
            VSpace(6)
            Text(s.estimatedValueLine((m.hoursLogged * m.ratePerHourCopSnapshot).toLong().asCop()),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        if (newBadges.isNotEmpty()) {
            VSpace(12)
            RiseCard(Modifier.fillMaxWidth()) {
                Text(s.badgesUnlocked, style = MaterialTheme.typography.titleMedium)
                VSpace(8)
                newBadges.forEach { badge ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                        Box(Modifier.size(40.dp).background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f), CircleShape),
                            contentAlignment = Alignment.Center) {
                            Icon(badgeIcon(badge.key), null, tint = RiseColors.extras.warning, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(s.badgeTitle(badge.key), style = MaterialTheme.typography.titleSmall)
                            Text(s.badgeDescription(badge.key), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/* ------------------------------- Impact Profile ------------------------------- */

class ProfileViewModel(container: AppContainer) : ViewModel() {
    val profile: StateFlow<VolunteerProfileView?> =
        container.volunteerRepository.observeProfileView(container.currentVolunteerId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}

@Composable
fun ProfileScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues) {
    val s = LocalStrings.current
    val vm = org.rise.app.ui.riseViewModel { ProfileViewModel(container) }
    val profile by vm.profile.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = contentPadding(padding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { RiseHeader(s.myImpact) }
        val p = profile
        if (p == null) {
            item { EmptyState(Icons.Filled.AutoAwesome, s.noImpactTitle, s.noImpactBody) }
        } else {
            item {
                val name = if (p.volunteer.id == container.currentVolunteerId) s.you else p.volunteer.displayName
                ImpactHero(
                    name = name,
                    profession = p.volunteer.professionKey?.let { s.profession(it) },
                    verified = p.volunteer.verification == VerificationStatus.VERIFIED,
                    photoPath = p.volunteer.photoRef,
                )
            }
            item { ValueBanner(p.stats.estimatedValueCop.asCop(), s.estimatedTimeValue) }
            item {
                RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        MiniStat(Icons.Filled.Schedule, hoursCompact(p.stats.hoursDonated), s.hoursDonated, MaterialTheme.colorScheme.primary)
                        StatDivider()
                        MiniStat(Icons.Filled.Groups, "${p.stats.peopleImpacted}", s.peopleImpacted, RiseColors.extras.success)
                        StatDivider()
                        MiniStat(Icons.Filled.TaskAlt, "${p.stats.missionsCompleted}", s.interventions, MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            p.reputation?.let { rep -> item { ReliabilityCard(rep, s) } }
            item {
                val earned = p.badges.map { it.badgeKey }.toSet()
                Text(
                    "${s.badges}  ·  ${earned.size}/${BadgeCatalog.all.size}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
            item {
                val earned = p.badges.map { it.badgeKey }.toSet()
                val ctx = BadgeContext(p.stats, p.volunteer.verification)
                BadgeGrid(earned, BadgeEngine.nextUp(ctx, 3), s)
            }
            item {
                RisePrimaryButton(s.shareMyImpact, onClick = {
                    scope.launch {
                        val hoursTxt = hoursCompact(p.stats.hoursDonated)
                        val stats = ShareStats(
                            name = if (p.volunteer.id == container.currentVolunteerId) s.you else p.volunteer.displayName,
                            profession = p.volunteer.professionKey?.let { s.profession(it) },
                            photoPath = p.volunteer.photoRef,
                            valueText = p.stats.estimatedValueCop.asCop(),
                            valueLabel = s.estimatedTimeValue,
                            hours = hoursTxt, hoursLabel = s.hoursDonated,
                            people = "${p.stats.peopleImpacted}", peopleLabel = s.peopleImpacted,
                            interventions = "${p.stats.missionsCompleted}", interventionsLabel = s.interventions,
                            score = p.reputation?.score ?: 0, reliabilityLabel = s.reliability,
                            tier = s.reliabilityTier(p.reputation?.score ?: 0),
                            badgesEarned = p.badges.size, badgesTotal = BadgeCatalog.all.size, badgesLabel = s.badges,
                            tagline = s.shareTagline,
                        )
                        val file = withContext(Dispatchers.IO) { ImpactShareCard.render(context, stats) }
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_TEXT, s.shareCaption(hoursTxt, p.stats.peopleImpacted))
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(send, s.shareChooser))
                    }
                }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), leadingIcon = Icons.Filled.Share)
            }
        }
    }
}

private fun hoursCompact(hours: Double): String =
    if (hours % 1.0 == 0.0) "${hours.toInt()} h" else String.format("%.1f h", hours).replace('.', ',')

/** Centered profile header: big avatar, name, profession, verified badge. */
@Composable
private fun ImpactHero(name: String, profession: String?, verified: Boolean, photoPath: String? = null) {
    val s = LocalStrings.current
    RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            org.rise.app.ui.components.RiseAvatar(name, size = 84, background = MaterialTheme.colorScheme.primaryContainer, photoPath = photoPath)
            VSpace(12)
            Text(name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            profession?.let {
                VSpace(2)
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (verified) {
                VSpace(12)
                RiseChip(s.verified, tone = ChipTone.Success, leadingIcon = Icons.Filled.Verified)
            }
        }
    }
}

/** The hero "meritorious" number: total value of donated time, on a tinted banner. */
@Composable
private fun ValueBanner(valueText: String, label: String) {
    RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Savings, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp)) }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    valueText, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Text(label, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f))
            }
        }
    }
}

/** One compact stat inside the stat strip: accent icon chip + big number + small label. */
@Composable
private fun RowScope.MiniStat(icon: ImageVector, value: String, label: String, accent: Color) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(44.dp).background(accent.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp)) }
        VSpace(8)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
        VSpace(2)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2, textAlign = TextAlign.Center)
    }
}

@Composable
private fun StatDivider() {
    Box(Modifier.width(1.dp).height(56.dp).background(MaterialTheme.colorScheme.outlineVariant))
}

/** Reliability as a rank: medal, big score, tier badge, progress. */
@Composable
private fun ReliabilityCard(rep: ReputationEntity, s: Strings) {
    RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).background(RiseColors.extras.warning.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.MilitaryTech, null, tint = RiseColors.extras.warning, modifier = Modifier.size(26.dp)) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(s.reliability, style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${rep.score}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                        color = RiseColors.extras.brand)
                    Text(s.outOf100, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
                }
            }
            RiseChip(s.reliabilityTier(rep.score), tone = ChipTone.Success)
        }
        VSpace(10)
        RiseProgress(rep.score / 100f, Modifier.fillMaxWidth())
        VSpace(8)
        Text(s.repuStats(rep.missionsCompleted, rep.cancellations, rep.avgResponseMinutes),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BadgeGrid(earnedKeys: Set<String>, nextUp: List<Pair<BadgeDef, Float>>, s: Strings) {
    Column(Modifier.padding(horizontal = 12.dp)) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxWidth().height(((BadgeCatalog.all.size / 4 + 1) * 92).dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            userScrollEnabled = false,
        ) {
            gridItems(BadgeCatalog.all, key = { it.key }) { badge ->
                val earned = badge.key in earnedKeys
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CircleShape,
                        color = if (earned) RiseColors.extras.warning.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(60.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(badgeIcon(badge.key), null, modifier = Modifier.size(28.dp),
                                tint = if (earned) RiseColors.extras.warning
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                        }
                    }
                    VSpace(4)
                    Text(s.badgeTitle(badge.key), style = MaterialTheme.typography.labelSmall,
                        color = if (earned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
        if (nextUp.isNotEmpty()) {
            VSpace(8)
            Text(s.closeToUnlock, style = MaterialTheme.typography.labelLarge)
            nextUp.forEach { (badge, progress) ->
                VSpace(6)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(badgeIcon(badge.key), null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text(s.badgeTitle(badge.key), style = MaterialTheme.typography.bodyMedium)
                }
                VSpace(4)
                RiseProgress(progress, Modifier.fillMaxWidth())
            }
        }
    }
}

/* ------------------------------- Settings ------------------------------- */

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val volunteer = container.volunteerRepository.observeVolunteer(container.currentVolunteerId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val pendingCount = container.syncEngine.observePendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val lastReport: StateFlow<SyncReport> = container.syncEngine.lastReport
    val themeMode = container.preferences.themeMode
    val language = container.preferences.language

    var peerHasInternet by mutableStateOf(container.loopbackMesh.peerHasInternet)
    val nearbyRadio get() = container.nearbyMesh.radioState()

    fun setAutoAssign(v: Boolean) = viewModelScope.launch { container.volunteerRepository.setAutoAssign(container.currentVolunteerId, v) }
    fun setProfilePhoto(path: String?) = viewModelScope.launch { container.volunteerRepository.setPhoto(container.currentVolunteerId, path) }
    fun setActive(v: Boolean) = viewModelScope.launch { container.volunteerRepository.setActive(container.currentVolunteerId, v) }
    fun setPeerInternet(v: Boolean) { peerHasInternet = v; container.loopbackMesh.peerHasInternet = v }
    fun setTheme(mode: ThemeMode) = container.preferences.setThemeMode(mode)
    fun setLanguage(lang: AppLanguage) = container.preferences.setLanguage(lang)
    fun syncNow() = viewModelScope.launch { container.syncEngine.runOnce() }

    val accountLabel: String? get() = container.authRepository.currentUser()?.label
    fun signOut() = container.authRepository.signOut()

    fun simulateIncomingSignal() = viewModelScope.launch {
        val now = container.clock.nowMillis()
        val payload = org.rise.app.sync.CaseSignalPayload("VOL-742", "WATER", "HIGH", "ACTIVE", "Zona norte", 3)
        val env = org.rise.app.sync.SyncEnvelope(
            messageId = "seed-incoming-${now % 100000}", originDeviceId = "peer-far",
            type = org.rise.app.sync.SyncTypes.CASE_SIGNAL, entityId = "VOL-742",
            priority = org.rise.app.domain.model.MeshPriority.HIGH, createdAt = now, expiresAt = now + 3_600_000,
            hopCount = 1, maxHops = 6,
            payloadJson = container.json.encodeToString(org.rise.app.sync.CaseSignalPayload.serializer(), payload),
        )
        container.loopbackMesh.injectFromPeer(env)
        container.syncEngine.runOnce()
    }
}

@Composable
fun SettingsScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues) {
    val s = LocalStrings.current
    val vm = org.rise.app.ui.riseViewModel { SettingsViewModel(container) }
    val volunteer by vm.volunteer.collectAsState()
    val pending by vm.pendingCount.collectAsState()
    val report by vm.lastReport.collectAsState()
    val themeMode by vm.themeMode.collectAsState()
    val language by vm.language.collectAsState()
    val context = LocalContext.current
    val photoPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val path = copyToInternal(context, uri, "profile_${container.currentVolunteerId}_${container.clock.nowMillis()}.jpg")
            if (path != null) vm.setProfilePhoto(path)
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = contentPadding(padding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { RiseHeader(s.settings) }

        // Profile photo (stored locally, never leaves the device).
        item {
            RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    org.rise.app.ui.components.RiseAvatar(
                        volunteer?.displayName ?: s.you, size = 64,
                        background = MaterialTheme.colorScheme.primaryContainer,
                        photoPath = volunteer?.photoRef,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.profilePhoto, style = MaterialTheme.typography.titleMedium)
                        Text(volunteer?.displayName ?: s.you, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                VSpace(12)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RiseSecondaryButton(
                        s.changePhoto,
                        onClick = {
                            photoPicker.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly,
                                ),
                            )
                        },
                        Modifier.weight(1f), leadingIcon = Icons.Filled.PhotoCamera,
                    )
                    if (volunteer?.photoRef != null) {
                        RiseSecondaryButton(s.removePhoto, onClick = { vm.setProfilePhoto(null) })
                    }
                }
            }
        }

        // Preferences: language + theme
        item {
            RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Text(s.preferences, style = MaterialTheme.typography.titleMedium)
                VSpace(10)
                Text(s.language, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                VSpace(6)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SegPill(s.spanish, language == AppLanguage.SPANISH) { vm.setLanguage(AppLanguage.SPANISH) }
                    SegPill(s.english, language == AppLanguage.ENGLISH) { vm.setLanguage(AppLanguage.ENGLISH) }
                }
                VSpace(12)
                Text(s.theme, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                VSpace(6)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SegPill(s.themeSystem, themeMode == ThemeMode.SYSTEM) { vm.setTheme(ThemeMode.SYSTEM) }
                    SegPill(s.themeLight, themeMode == ThemeMode.LIGHT) { vm.setTheme(ThemeMode.LIGHT) }
                    SegPill(s.themeDark, themeMode == ThemeMode.DARK) { vm.setTheme(ThemeMode.DARK) }
                }
            }
        }

        // Availability
        item {
            RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                ToggleRow(s.availableToggle, s.availableSub, volunteer?.active ?: true) { vm.setActive(it) }
                VSpace(8)
                ToggleRow(s.autoAssign, s.autoAssignSub, volunteer?.autoAssign ?: false) { vm.setAutoAssign(it) }
            }
        }

        // Account: verification + offer resources
        item {
            RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Text(s.account, style = MaterialTheme.typography.titleMedium)
                vm.accountLabel?.let {
                    VSpace(4)
                    Text(s.signedInAs(it), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                VSpace(8)
                NavRow(s.verifTitle) { nav.navigate(Routes.VERIFICATION) }
                VSpace(4)
                NavRow(s.offerResources) { nav.navigate(Routes.OFFER_RESOURCES) }
                VSpace(8)
                RiseSecondaryButton(s.signOut, onClick = {
                    vm.signOut()
                    nav.navigate(Routes.WELCOME) { popUpTo(Routes.WELCOME) { inclusive = true } }
                }, Modifier.fillMaxWidth())
            }
        }

        // Connectivity
        item {
            RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Text(s.connAndSync, style = MaterialTheme.typography.titleMedium)
                VSpace(8)
                Text(if (report.online) s.onlineSync else s.offlineMesh, style = MaterialTheme.typography.bodyMedium,
                    color = if (report.online) RiseColors.extras.success else RiseColors.extras.warning)
                VSpace(4)
                Text(s.queuedRadio(pending, vm.nearbyRadio.name), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                VSpace(4)
                Text(s.lastRound(report.uploaded, report.forwarded, report.received, report.duplicates, report.expiredPurged),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                VSpace(12)
                RisePrimaryButton(s.syncNow, onClick = { vm.syncNow() }, Modifier.fillMaxWidth())
            }
        }

        // Mesh demo
        item {
            RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Text(s.meshDemo, style = MaterialTheme.typography.titleMedium)
                VSpace(4)
                Text(s.meshDemoSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                VSpace(8)
                ToggleRow(s.peerHasInternet, null, vm.peerHasInternet) { vm.setPeerInternet(it) }
                VSpace(8)
                RiseSecondaryButton(s.simulateIncoming, onClick = { vm.simulateIncomingSignal() }, Modifier.fillMaxWidth())
            }
        }

        // AI assistant
        item {
            RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Text(s.aiAssistant, style = MaterialTheme.typography.titleMedium)
                VSpace(4)
                Text(s.aiAssistantMode(s.agentDisplayLabel(container.agentLabel, container.agentIsRemote), container.agentIsRemote),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                VSpace(4)
                Text(s.aiPrivacyNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Legal
        item {
            RiseCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Text(s.legalSection, style = MaterialTheme.typography.titleMedium)
                VSpace(8)
                NavRow(s.termsTitle) { nav.navigate(Routes.TERMS) }
                VSpace(4)
                NavRow(s.privacyTitle) { nav.navigate(Routes.PRIVACY) }
            }
        }

        item {
            RiseSecondaryButton(s.changeRole, onClick = {
                nav.navigate(Routes.WELCOME) { popUpTo(Routes.WELCOME) { inclusive = true } }
            }, Modifier.fillMaxWidth().padding(horizontal = 12.dp))
        }
    }
}

@Composable
private fun SegPill(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small, onClick = onClick,
    ) {
        Text(label, Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun NavRow(label: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
