package org.rise.app.data.local

import androidx.room.TypeConverter
import org.rise.app.domain.model.ActionStatus
import org.rise.app.domain.model.CaseStatus
import org.rise.app.domain.model.EvidenceType
import org.rise.app.domain.model.MeshPriority
import org.rise.app.domain.model.MissionStatus
import org.rise.app.domain.model.NeedCategory
import org.rise.app.domain.model.Priority
import org.rise.app.domain.model.Provenance
import org.rise.app.domain.model.ResourceStatus
import org.rise.app.domain.model.SyncState
import org.rise.app.domain.model.VerificationStatus
import org.rise.app.domain.model.VolunteerKind

/**
 * Enums are stored by name (stable), not ordinal, so reordering an enum never corrupts data.
 * Unknown names fall back to a safe default rather than crashing a disaster-time app.
 */
class Converters {
    @TypeConverter fun caseStatus(v: CaseStatus) = v.name
    @TypeConverter fun toCaseStatus(v: String) = enumOrDefault(v, CaseStatus.DRAFT)

    @TypeConverter fun needCategory(v: NeedCategory) = v.name
    @TypeConverter fun toNeedCategory(v: String) = enumOrDefault(v, NeedCategory.OTHER)

    @TypeConverter fun priority(v: Priority) = v.name
    @TypeConverter fun toPriority(v: String) = enumOrDefault(v, Priority.MEDIUM)

    @TypeConverter fun actionStatus(v: ActionStatus) = v.name
    @TypeConverter fun toActionStatus(v: String) = enumOrDefault(v, ActionStatus.BLOCKED)

    @TypeConverter fun missionStatus(v: MissionStatus) = v.name
    @TypeConverter fun toMissionStatus(v: String) = enumOrDefault(v, MissionStatus.RECOMMENDED)

    @TypeConverter fun resourceStatus(v: ResourceStatus) = v.name
    @TypeConverter fun toResourceStatus(v: String) = enumOrDefault(v, ResourceStatus.AVAILABLE)

    @TypeConverter fun evidenceType(v: EvidenceType) = v.name
    @TypeConverter fun toEvidenceType(v: String) = enumOrDefault(v, EvidenceType.NOTE)

    @TypeConverter fun provenance(v: Provenance) = v.name
    @TypeConverter fun toProvenance(v: String) = enumOrDefault(v, Provenance.OBSERVED)

    @TypeConverter fun verification(v: VerificationStatus) = v.name
    @TypeConverter fun toVerification(v: String) = enumOrDefault(v, VerificationStatus.UNVERIFIED)

    @TypeConverter fun volunteerKind(v: VolunteerKind) = v.name
    @TypeConverter fun toVolunteerKind(v: String) = enumOrDefault(v, VolunteerKind.COLLABORATOR)

    @TypeConverter fun syncState(v: SyncState) = v.name
    @TypeConverter fun toSyncState(v: String) = enumOrDefault(v, SyncState.LOCAL_ONLY)

    @TypeConverter fun meshPriority(v: MeshPriority) = v.name
    @TypeConverter fun toMeshPriority(v: String) = enumOrDefault(v, MeshPriority.NORMAL)
}

private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default
