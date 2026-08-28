package org.rise.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CaseDao {
    @Upsert suspend fun upsert(entity: CaseEntity)
    @Query("SELECT * FROM cases WHERE id = :id") fun observe(id: String): Flow<CaseEntity?>
    @Query("SELECT * FROM cases WHERE id = :id") suspend fun get(id: String): CaseEntity?
    @Query("SELECT * FROM cases WHERE publicCode = :code") suspend fun getByPublicCode(code: String): CaseEntity?
    @Query("SELECT * FROM cases ORDER BY updatedAt DESC") fun observeAll(): Flow<List<CaseEntity>>
    @Query("SELECT * FROM cases WHERE status IN ('ACTIVE','PARTIALLY_RESOLVED') ORDER BY updatedAt DESC")
    fun observeOpen(): Flow<List<CaseEntity>>
    @Query("SELECT * FROM cases WHERE status IN ('ACTIVE','PARTIALLY_RESOLVED') ORDER BY updatedAt DESC")
    suspend fun getOpen(): List<CaseEntity>
}

@Dao
interface NeedDao {
    @Upsert suspend fun upsert(need: NeedEntity)
    @Upsert suspend fun upsertAll(needs: List<NeedEntity>)
    @Query("DELETE FROM needs WHERE caseId = :caseId") suspend fun deleteForCase(caseId: String)
    @Query("DELETE FROM needs WHERE id = :id") suspend fun deleteById(id: String)
    @Query("SELECT * FROM needs WHERE caseId = :caseId ORDER BY priority DESC, createdAt ASC")
    fun observeForCase(caseId: String): Flow<List<NeedEntity>>
    @Query("SELECT * FROM needs WHERE caseId = :caseId") suspend fun getForCase(caseId: String): List<NeedEntity>
}

@Dao
interface RecoveryDao {
    @Upsert suspend fun upsertPlan(plan: RecoveryPlanEntity)
    @Upsert suspend fun upsertGoals(goals: List<RecoveryGoalEntity>)
    @Upsert suspend fun upsertActions(actions: List<RecoveryActionEntity>)
    @Upsert suspend fun upsertAction(action: RecoveryActionEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDependencies(deps: List<RecoveryDependencyEntity>)

    @Query("SELECT * FROM recovery_plans WHERE caseId = :caseId") fun observePlan(caseId: String): Flow<RecoveryPlanEntity?>
    @Query("SELECT * FROM recovery_plans WHERE caseId = :caseId") suspend fun getPlan(caseId: String): RecoveryPlanEntity?
    @Query("SELECT * FROM recovery_plans WHERE id = :planId") suspend fun getPlanById(planId: String): RecoveryPlanEntity?
    @Query("SELECT * FROM recovery_goals WHERE planId = :planId ORDER BY orderIndex")
    fun observeGoals(planId: String): Flow<List<RecoveryGoalEntity>>
    @Query("SELECT * FROM recovery_actions WHERE planId = :planId ORDER BY orderIndex")
    fun observeActions(planId: String): Flow<List<RecoveryActionEntity>>
    @Query("SELECT * FROM recovery_actions WHERE planId = :planId") suspend fun getActions(planId: String): List<RecoveryActionEntity>
    @Query("SELECT * FROM recovery_actions WHERE id = :id") suspend fun getAction(id: String): RecoveryActionEntity?
    @Query("SELECT * FROM recovery_dependencies WHERE actionId IN (:actionIds)")
    suspend fun getDependenciesFor(actionIds: List<String>): List<RecoveryDependencyEntity>
    @Query("SELECT * FROM recovery_dependencies") suspend fun allDependencies(): List<RecoveryDependencyEntity>
}

@Dao
interface VolunteerDao {
    @Upsert suspend fun upsert(v: VolunteerEntity)
    @Query("SELECT * FROM volunteers WHERE id = :id") fun observe(id: String): Flow<VolunteerEntity?>
    @Query("SELECT * FROM volunteers WHERE id = :id") suspend fun get(id: String): VolunteerEntity?
    @Query("SELECT * FROM volunteers") suspend fun all(): List<VolunteerEntity>
    @Query("SELECT * FROM volunteers WHERE active = 1") suspend fun allActive(): List<VolunteerEntity>

    @Upsert suspend fun upsertVerification(v: ProfessionalVerificationEntity)
    @Query("SELECT * FROM professional_verifications WHERE volunteerId = :vid")
    suspend fun verificationsFor(vid: String): List<ProfessionalVerificationEntity>
}

@Dao
interface MissionDao {
    @Upsert suspend fun upsert(m: MissionEntity)
    @Query("SELECT * FROM missions WHERE id = :id") fun observe(id: String): Flow<MissionEntity?>
    @Query("SELECT * FROM missions WHERE id = :id") suspend fun get(id: String): MissionEntity?
    @Query("SELECT * FROM missions WHERE volunteerId = :vid ORDER BY offeredAt DESC")
    fun observeForVolunteer(vid: String): Flow<List<MissionEntity>>
    @Query("SELECT * FROM missions WHERE volunteerId = :vid") suspend fun getForVolunteer(vid: String): List<MissionEntity>
    @Query("SELECT * FROM missions WHERE caseId = :caseId") fun observeForCase(caseId: String): Flow<List<MissionEntity>>
    @Query("SELECT * FROM missions WHERE caseId = :caseId") suspend fun getForCase(caseId: String): List<MissionEntity>
    @Query("SELECT COUNT(*) FROM missions WHERE volunteerId = :vid AND status IN ('ACCEPTED','IN_PROGRESS','EVIDENCE_SUBMITTED')")
    suspend fun activeCountForVolunteer(vid: String): Int
    @Query("SELECT * FROM missions WHERE actionId = :actionId") suspend fun getForAction(actionId: String): List<MissionEntity>
}

@Dao
interface EvidenceDao {
    @Upsert suspend fun upsert(e: EvidenceEntity)
    @Query("SELECT * FROM evidence WHERE caseId = :caseId ORDER BY createdAt DESC")
    fun observeForCase(caseId: String): Flow<List<EvidenceEntity>>
    @Query("SELECT * FROM evidence WHERE missionId = :missionId ORDER BY createdAt DESC")
    fun observeForMission(missionId: String): Flow<List<EvidenceEntity>>
}

@Dao
interface ResourceDao {
    @Upsert suspend fun upsert(r: ResourceEntity)
    @Query("SELECT * FROM resources WHERE status = 'AVAILABLE'") suspend fun allAvailable(): List<ResourceEntity>
    @Query("SELECT * FROM resources ORDER BY createdAt DESC") fun observeAll(): Flow<List<ResourceEntity>>
    @Query("SELECT * FROM resources WHERE id = :id") suspend fun get(id: String): ResourceEntity?
}

@Dao
interface RecommendationDao {
    @Upsert suspend fun upsert(r: RecommendationEntity)
    @Query("SELECT * FROM recommendations WHERE caseId = :caseId ORDER BY generatedAt DESC")
    fun observeForCase(caseId: String): Flow<List<RecommendationEntity>>
    @Query("SELECT * FROM recommendations WHERE recommendationId = :id") suspend fun get(id: String): RecommendationEntity?
    @Query("UPDATE recommendations SET accepted = :accepted WHERE recommendationId = :id")
    suspend fun setAccepted(id: String, accepted: Boolean)
}

@Dao
interface BadgeDao {
    @Upsert suspend fun upsertAll(badges: List<BadgeEntity>)
    @Query("SELECT * FROM badges WHERE volunteerId = :vid ORDER BY awardedAt DESC")
    fun observeForVolunteer(vid: String): Flow<List<BadgeEntity>>
    @Query("SELECT * FROM badges WHERE volunteerId = :vid") suspend fun getForVolunteer(vid: String): List<BadgeEntity>
}

@Dao
interface ReputationDao {
    @Upsert suspend fun upsert(r: ReputationEntity)
    @Query("SELECT * FROM reputation WHERE volunteerId = :vid") fun observe(vid: String): Flow<ReputationEntity?>
    @Query("SELECT * FROM reputation WHERE volunteerId = :vid") suspend fun get(vid: String): ReputationEntity?
}

@Dao
interface ValidationDao {
    @Upsert suspend fun upsert(v: ValidationEntity)
    @Query("SELECT * FROM validations WHERE caseId = :caseId") suspend fun getForCase(caseId: String): List<ValidationEntity>
}

@Dao
interface SyncDao {
    @Upsert suspend fun upsert(entry: SyncQueueEntity)
    @Query("SELECT * FROM sync_queue WHERE delivered = 0 ORDER BY priority ASC, createdAt ASC")
    suspend fun pending(): List<SyncQueueEntity>
    @Query("SELECT * FROM sync_queue ORDER BY createdAt DESC") fun observeAll(): Flow<List<SyncQueueEntity>>
    @Query("SELECT * FROM sync_queue WHERE messageId = :id") suspend fun get(id: String): SyncQueueEntity?
    @Query("SELECT COUNT(*) FROM sync_queue WHERE messageId = :id") suspend fun exists(id: String): Int
    @Query("UPDATE sync_queue SET delivered = 1 WHERE messageId = :id") suspend fun markDelivered(id: String)
    @Query("DELETE FROM sync_queue WHERE expiresAt < :now AND delivered = 0") suspend fun purgeExpired(now: Long): Int
    @Query("SELECT COUNT(*) FROM sync_queue WHERE delivered = 0") fun observePendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun recordReceipt(receipt: DeliveryReceiptEntity)
    @Query("SELECT COUNT(*) FROM delivery_receipts WHERE messageId = :messageId AND deviceId = :deviceId")
    suspend fun hasReceipt(messageId: String, deviceId: String): Int
}

@Dao
interface AuditDao {
    @Insert suspend fun insert(entry: AuditLogEntity)
    @Query("SELECT * FROM audit_log ORDER BY timestamp DESC LIMIT :limit") fun observeRecent(limit: Int): Flow<List<AuditLogEntity>>
    @Query("SELECT * FROM audit_log WHERE entityId = :entityId ORDER BY timestamp DESC")
    suspend fun forEntity(entityId: String): List<AuditLogEntity>
}
