package org.rise.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        CaseEntity::class,
        NeedEntity::class,
        RecoveryPlanEntity::class,
        RecoveryGoalEntity::class,
        RecoveryActionEntity::class,
        RecoveryDependencyEntity::class,
        VolunteerEntity::class,
        ProfessionalVerificationEntity::class,
        MissionEntity::class,
        EvidenceEntity::class,
        ResourceEntity::class,
        RecommendationEntity::class,
        BadgeEntity::class,
        ReputationEntity::class,
        ValidationEntity::class,
        SyncQueueEntity::class,
        DeliveryReceiptEntity::class,
        AuditLogEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class RiseDatabase : RoomDatabase() {
    abstract fun caseDao(): CaseDao
    abstract fun needDao(): NeedDao
    abstract fun recoveryDao(): RecoveryDao
    abstract fun volunteerDao(): VolunteerDao
    abstract fun missionDao(): MissionDao
    abstract fun evidenceDao(): EvidenceDao
    abstract fun resourceDao(): ResourceDao
    abstract fun recommendationDao(): RecommendationDao
    abstract fun badgeDao(): BadgeDao
    abstract fun reputationDao(): ReputationDao
    abstract fun validationDao(): ValidationDao
    abstract fun syncDao(): SyncDao
    abstract fun auditDao(): AuditDao

    companion object {
        fun build(context: Context): RiseDatabase =
            Room.databaseBuilder(context, RiseDatabase::class.java, "rise.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
