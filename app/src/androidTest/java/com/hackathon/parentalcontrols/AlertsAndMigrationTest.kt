package com.hackathon.parentalcontrols

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hackathon.parentalcontrols.data.db.AppDatabase
import com.hackathon.parentalcontrols.data.db.RoomAlertRepository
import com.hackathon.parentalcontrols.data.db.RoomUsageStore
import com.hackathon.parentalcontrols.domain.alerts.AlertType
import com.hackathon.parentalcontrols.domain.profile.DeviceInspectionProvider
import com.hackathon.parentalcontrols.domain.profile.InstalledApp
import com.hackathon.parentalcontrols.domain.profile.PermissionSnapshot
import com.hackathon.parentalcontrols.platform.inspection.PackageAuditor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlertsAndMigrationTest {
    @get:Rule val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)
    private lateinit var db: AppDatabase
    private var t = 100L

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).build()
    }
    @After fun tearDown() = db.close()

    @Test fun alertsAreDeduplicatedByPackageRevisionAndType() = runBlocking {
        val repo = RoomAlertRepository(db.alertDao()) { t++ }
        assertNotNull(repo.raise("a.b", "r1", AlertType.DEMO_ADVISORY, "m"))
        assertNull(repo.raise("a.b", "r1", AlertType.DEMO_ADVISORY, "m again"))
        assertNotNull(repo.raise("a.b", "r2", AlertType.DEMO_ADVISORY, "m"))
        assertNotNull(repo.raise("a.b", "r1", AlertType.EVIDENCE_UPDATED, "m"))
        assertEquals(3, repo.observeAll().first().size)
    }

    @Test fun acknowledgementIsSeparateFromResolution() = runBlocking {
        val repo = RoomAlertRepository(db.alertDao()) { t++ }
        val id = repo.raise("a.b", "r1", AlertType.PERMISSION_CHANGED, "m")!!
        assertEquals("New", repo.observeAll().first().single().statusLabel)
        repo.acknowledge(id)
        assertEquals("Acknowledged, not resolved", repo.observeAll().first().single().statusLabel)
        assertNull(repo.observeAll().first().single().resolvedAt)
        repo.resolve(id)
        assertEquals("Resolved", repo.observeAll().first().single().statusLabel)
    }

    private class FakeInspector(var snap: PermissionSnapshot) : DeviceInspectionProvider {
        override suspend fun launchableApps() = listOf(InstalledApp(snap.packageName, "Test App", "1", false))
        override suspend fun inspect(packageName: String) = snap
        override fun isRuntimeSensitive(permission: String) = false
    }

    @Test fun auditorBaselinesSilentlyThenFlagsNewAppsAndPermissionChanges() = runBlocking {
        val alerts = RoomAlertRepository(db.alertDao()) { t++ }
        var baseline = false
        val insp = FakeInspector(PermissionSnapshot("x.y", 1, setOf("android.permission.CAMERA"), emptySet(), 1))
        val auditor = PackageAuditor(insp, db.usageDao(), alerts, { baseline }, { baseline = true })

        assertTrue("first run is a silent baseline", auditor.recheck().isEmpty())
        assertTrue("no change, no alert", auditor.recheck().isEmpty())

        insp.snap = PermissionSnapshot("x.y", 2, setOf("android.permission.CAMERA", "android.permission.RECORD_AUDIO"), setOf("android.permission.RECORD_AUDIO"), 2)
        assertEquals(1, auditor.recheck().size)
        assertTrue("same change is not alerted twice", auditor.recheck().isEmpty())
        val a = alerts.observeAll().first().single()
        assertEquals(AlertType.PERMISSION_CHANGED, a.type)
        assertTrue(a.message.contains("New permission declared: RECORD_AUDIO"))
        assertFalse(a.message.contains("stolen", ignoreCase = true))
    }

    @Test fun usageCheckpointsPersist() = runBlocking {
        val store = RoomUsageStore(db.usageDao())
        store.save("2026-11-14", "a.b", 5_000, 1); store.save("2026-11-14", "a.b", 9_000, 2)
        assertEquals(9_000, store.load("2026-11-14", "a.b")); assertEquals(0, store.load("2026-11-15", "a.b"))
    }

    @Test fun migratesFromVersion1ThroughLatestKeepingData() {
        helper.createDatabase("migration-test", 1).apply {
            execSQL("INSERT INTO child_profile (id, nickname, ageBand) VALUES (1, 'Sam', 'AGE_13_15')")
            close()
        }
        val migrated = helper.runMigrationsAndValidate("migration-test", 4, true)
        migrated.query("SELECT nickname FROM child_profile WHERE id = 1").use { assertTrue(it.moveToFirst()); assertEquals("Sam", it.getString(0)) }
        migrated.close()
    }
}
