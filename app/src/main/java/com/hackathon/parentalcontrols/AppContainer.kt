package com.hackathon.parentalcontrols

import android.content.Context
import android.os.SystemClock
import com.hackathon.parentalcontrols.data.db.RoomUsageStore
import com.hackathon.parentalcontrols.domain.enforcement.ClockWatcher
import com.hackathon.parentalcontrols.domain.enforcement.UsageAccountant
import com.hackathon.parentalcontrols.domain.profile.DeviceInspectionProvider
import com.hackathon.parentalcontrols.platform.inspection.PackageManagerInspector
import com.hackathon.parentalcontrols.platform.usage.UsageStatsReader
import com.hackathon.parentalcontrols.platform.notifications.Notifier
import java.time.LocalDate
import androidx.work.*
import com.hackathon.parentalcontrols.data.MetaStore
import com.hackathon.parentalcontrols.data.db.RoomAlertRepository
import com.hackathon.parentalcontrols.domain.alerts.AlertRepository
import com.hackathon.parentalcontrols.domain.alerts.AlertType
import com.hackathon.parentalcontrols.platform.inspection.EvidenceRefreshWorker
import com.hackathon.parentalcontrols.platform.inspection.EvidenceRefresher
import com.hackathon.parentalcontrols.platform.inspection.PackageAuditor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.util.concurrent.TimeUnit
import com.hackathon.parentalcontrols.data.ai.AiSettings
import com.hackathon.parentalcontrols.data.ai.FirebaseGeminiProvider
import com.hackathon.parentalcontrols.domain.ai.ExplanationService
import androidx.room.Room
import com.hackathon.parentalcontrols.data.auth.DataStorePinStorage
import com.hackathon.parentalcontrols.data.auth.PinAuthenticator
import com.hackathon.parentalcontrols.data.db.AppDatabase
import com.hackathon.parentalcontrols.data.evidence.AssetCuratedEvidenceProvider
import com.hackathon.parentalcontrols.domain.evidence.CuratedEvidenceProvider
import com.hackathon.parentalcontrols.domain.scoring.ScoreEngine
import com.hackathon.parentalcontrols.data.db.RoomProfileRepository
import com.hackathon.parentalcontrols.data.db.RoomRequestRepository
import com.hackathon.parentalcontrols.domain.requests.RequestRepository
import com.hackathon.parentalcontrols.domain.profile.ProfileRepository
import com.hackathon.parentalcontrols.ui.session.SessionManager

/** Hand-rolled service locator; deliberately small until the graph justifies a DI framework. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: AppDatabase by lazy {
        Room.databaseBuilder(appContext, AppDatabase::class.java, "family-app-check.db").build()
    }

    val requestRepository: RequestRepository by lazy { RoomRequestRepository(database) }
    val activeChild by lazy { com.hackathon.parentalcontrols.data.settings.ActiveChildStore(appContext) }
    val profileRepository: ProfileRepository by lazy { RoomProfileRepository(database.childProfileDao(), activeChild) }
    val pinAuthenticator: PinAuthenticator by lazy { PinAuthenticator(DataStorePinStorage(appContext), com.hackathon.parentalcontrols.data.auth.AndroidTimeSource(appContext)) }
    val evidenceProvider: CuratedEvidenceProvider by lazy { AssetCuratedEvidenceProvider(appContext) }
    val scoreEngine = ScoreEngine()
    val usageStore by lazy { RoomUsageStore(database.usageDao()) }
    val usageDao get() = database.usageDao()
    val usageStatsReader by lazy { UsageStatsReader(appContext) }
    val inspector: DeviceInspectionProvider by lazy { PackageManagerInspector(appContext) }
    val notifier by lazy { Notifier(appContext) }
    val clockWatcher = ClockWatcher()

    /** Local calendar day in the device's current zone is the budget day; zone changes are flagged, not hidden. */
    fun todayKey(): String = LocalDate.now().toString()

    val usageAccountant: UsageAccountant by lazy {
        UsageAccountant(SystemClock::elapsedRealtime, System::currentTimeMillis, ::todayKey, usageStore)
    }
    val aiSettings by lazy { AiSettings(appContext) }
    val aiProvider by lazy { FirebaseGeminiProvider(appContext) }
    val aiGuard by lazy { com.hackathon.parentalcontrols.domain.ai.AiGuard(com.hackathon.parentalcontrols.data.ai.DailyAiBudget(appContext)) }
    /** Separate, smaller allowance for checks a CHILD starts, so a child cannot use up the parent's AI budget. */
    val childAiBudget by lazy { com.hackathon.parentalcontrols.data.ai.DailyAiBudget(appContext, limit = 30, prefix = "child_") }
    val explanationService by lazy { ExplanationService(aiProvider, guard = aiGuard) }
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val metaStore by lazy { MetaStore(appContext) }
    val alertRepository: AlertRepository by lazy { RoomAlertRepository(database.alertDao()) }

    /** Rechecks installed packages and evidence revisions; notifies (generically) for each new alert. */
    suspend fun checkForAlerts(): Int {
        runWatchdog()   // also notices switched-off protection whenever apps change or a parent taps "Check"
        val auditor = PackageAuditor(inspector, database.usageDao(), alertRepository, metaStore::baselineDone, metaStore::markBaselineDone)
        val refresher = EvidenceRefresher(evidenceProvider, alertRepository, metaStore::evidenceSeen, metaStore::saveEvidenceSeen)
        val created = auditor.recheck() + refresher.refresh()
        if (created.isNotEmpty()) notifier.notify(Notifier.ID_REVIEW, "Review needed", "Family App Check has ${created.size} new item(s) for a parent to review.")
        return created.size
    }

    /** Explicitly labeled demo: injects a fictional advisory so the alert flow can be shown offline. */
    suspend fun simulateDemoAdvisory(): Boolean {
        val id = alertRepository.raise("demo.fictional.chatterbox", "demo-advisory-1", AlertType.DEMO_ADVISORY,
            "DEMO (fictional): a new advisory was published for ChatterBox (FICTIONAL DEMO). Your earlier decision has not been changed. Please review.", isDemo = true)
        if (id != null) notifier.notify(Notifier.ID_REVIEW, "Review needed", "Family App Check has a new item for a parent to review.")
        return id != null
    }

    /** Records a heartbeat and raises a parent alert when accessibility protection is off or this app went quiet for a long time. */
    suspend fun runWatchdog() {
        val wd = com.hackathon.parentalcontrols.domain.enforcement.ProtectionWatchdog
        val setting = android.provider.Settings.Secure.getString(appContext.contentResolver, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        val guardClass = com.hackathon.parentalcontrols.platform.enforcement.GuardAccessibilityService::class.java.name
        val now = System.currentTimeMillis()
        val cr = appContext.contentResolver
        val adminComponent = android.content.ComponentName(appContext, com.hackathon.parentalcontrols.platform.enforcement.ParentalAdminReceiver::class.java)
        val adminActive = appContext.getSystemService(android.app.admin.DevicePolicyManager::class.java).isAdminActive(adminComponent)
        val adminWasActive = metaStore.adminWasActive()
        val findings = wd.evaluate(
            metaStore.lastHeartbeat(), now, wd.isServiceEnabled(setting, appContext.packageName, guardClass),
            usbDebuggingOn = android.provider.Settings.Global.getInt(cr, android.provider.Settings.Global.ADB_ENABLED, 0) == 1,
            autoTimeOn = android.provider.Settings.Global.getInt(cr, android.provider.Settings.Global.AUTO_TIME, 1) == 1,
            adminWasActive = adminWasActive, adminActive = adminActive,
        )
        metaStore.saveHeartbeat(now)
        metaStore.saveAdminWasActive(adminActive)   // remembers it was on, so switching it off later is noticed
        val fmt = java.time.format.DateTimeFormatter.ofLocalizedDateTime(java.time.format.FormatStyle.SHORT)
        fun at(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).format(fmt)
        var raised = false
        findings.forEach { f ->
            val (revision, message) = when (f) {
                com.hackathon.parentalcontrols.domain.enforcement.ProtectionWatchdog.Finding.ServiceOff -> "service-off-${java.time.LocalDate.now()}" to
                    "App blocking is off: Family App Check's accessibility access is switched off, so blocks and limits are not being enforced. Turn it back on in Settings > Accessibility."
                is com.hackathon.parentalcontrols.domain.enforcement.ProtectionWatchdog.Finding.Gap -> "gap-${f.toMillis / 3_600_000}" to
                    "Protection may not have been running between ${at(f.fromMillis)} and ${at(f.toMillis)} (phone off, safe mode, or this app was stopped)."
                com.hackathon.parentalcontrols.domain.enforcement.ProtectionWatchdog.Finding.UsbDebuggingOn -> "adb-on-${java.time.LocalDate.now()}" to
                    "USB debugging is on. Someone with a cable and a computer can bypass app blocking. A parent should turn it off in Developer options."
                com.hackathon.parentalcontrols.domain.enforcement.ProtectionWatchdog.Finding.AutoTimeOff -> "auto-time-off-${java.time.LocalDate.now()}" to
                    "Automatic date and time is off, so the clock can be changed to reset daily limits. Turn it back on in Settings > Date and time."
                com.hackathon.parentalcontrols.domain.enforcement.ProtectionWatchdog.Finding.UninstallProtectionOff -> "admin-off-${java.time.LocalDate.now()}" to
                    "Uninstall protection was switched off, so this app can now be uninstalled. Turn it back on in the app (Family tab)."
            }
            if (alertRepository.raise(appContext.packageName, revision, AlertType.PROTECTION_OFF, message, isDemo = false) != null) raised = true
        }
        if (raised) notifier.notify(Notifier.ID_PROTECTION_LOST, "Protection check", "Family App Check found a protection problem. Open the app (Home tab) to see it.")
    }

    fun scheduleBackgroundChecks() {
        // Periodic work is delayed and batched by Android; it cannot give instant breach notifications.
        WorkManager.getInstance(appContext).enqueueUniquePeriodicWork("alert-checks", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<EvidenceRefreshWorker>(6, TimeUnit.HOURS).build())
        // Notices when protection was switched off or this app went quiet (see ProtectionWatchdog).
        WorkManager.getInstance(appContext).enqueueUniquePeriodicWork("protection-watchdog", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<com.hackathon.parentalcontrols.platform.enforcement.ProtectionWatchdogWorker>(15, TimeUnit.MINUTES).build())
    }

    fun checkSoon() {
        WorkManager.getInstance(appContext).enqueueUniqueWork("alert-checks-now", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<EvidenceRefreshWorker>().build())
    }

    val autoResearchRepository by lazy { com.hackathon.parentalcontrols.data.db.AutoResearchRepository(database.autoResearchDao()) }
    val researchService by lazy { com.hackathon.parentalcontrols.domain.research.ResearchService(aiProvider, com.hackathon.parentalcontrols.data.research.HttpPageFetcher(), aiGuard) }
    val strictMode by lazy { com.hackathon.parentalcontrols.data.settings.StrictModeSettings(appContext) }
    val appSearch: com.hackathon.parentalcontrols.domain.research.AppSearch by lazy { com.hackathon.parentalcontrols.data.research.PlayStoreSearchClient() }
    val session: SessionManager by lazy { SessionManager(SystemClock::elapsedRealtime) }
}
