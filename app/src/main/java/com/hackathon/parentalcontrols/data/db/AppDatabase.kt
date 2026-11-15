package com.hackathon.parentalcontrols.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.hackathon.parentalcontrols.domain.alerts.AlertType
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import com.hackathon.parentalcontrols.domain.profile.AgeBand
import com.hackathon.parentalcontrols.domain.requests.RequestStatus

// Usage, alert and snapshot tables are added in later build steps with real migrations.
@Database(
    entities = [ChildProfileEntity::class, AppRequestEntity::class, AppPolicyEntity::class, DecisionAuditEntity::class,
        UsageCheckpointEntity::class, PermissionSnapshotEntity::class, SecurityAlertEntity::class, AutoResearchEntity::class],
    version = 5,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5)],
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun childProfileDao(): ChildProfileDao
    abstract fun requestDao(): RequestDao
    abstract fun usageDao(): UsageDao
    abstract fun alertDao(): AlertDao
    abstract fun autoResearchDao(): AutoResearchDao
}

class Converters {
    @TypeConverter fun ageBand(v: AgeBand): String = v.name
    @TypeConverter fun ageBand(v: String): AgeBand = AgeBand.valueOf(v)
    @TypeConverter fun status(v: RequestStatus): String = v.name
    @TypeConverter fun status(v: String): RequestStatus = RequestStatus.valueOf(v)
    @TypeConverter fun decision(v: PolicyDecision): String = v.name
    @TypeConverter fun alertType(v: AlertType): String = v.name
    @TypeConverter fun alertType(v: String): AlertType = AlertType.valueOf(v)
    @TypeConverter fun decision(v: String): PolicyDecision = PolicyDecision.valueOf(v)
}
