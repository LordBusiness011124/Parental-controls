package com.hackathon.parentalcontrols.platform.enforcement

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import com.hackathon.parentalcontrols.ParentalApp
import com.hackathon.parentalcontrols.domain.enforcement.BlockReason
import com.hackathon.parentalcontrols.domain.enforcement.EnforcementRules
import com.hackathon.parentalcontrols.domain.enforcement.SettingsGuard
import com.hackathon.parentalcontrols.domain.enforcement.Verdict
import com.hackathon.parentalcontrols.ui.session.Mode
import com.hackathon.parentalcontrols.domain.policies.AppPolicy
import com.hackathon.parentalcontrols.domain.requests.SubmitResult
import com.hackathon.parentalcontrols.platform.notifications.Notifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZoneId

/**
 * Best-effort enforcement. Observes only window-state changes (which package is in front); never
 * window content. It can be disabled, killed, bypassed by reboot/safe mode or uninstall, so the
 * UI never calls it tamper-proof. Time is accounted by [com.hackathon.parentalcontrols.domain.enforcement.UsageAccountant].
 */
class GuardAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val lock = Mutex()
    private val container get() = (application as ParentalApp).container
    private lateinit var overlay: BlockOverlay
    private lateinit var allowlist: Allowlist
    private var policies: Map<String, AppPolicy> = emptyMap()
    private var childId: Long? = null
    private var lastForeground: String? = null
    private var screenInteractive = true
    private var strict = false   // strict mode: block apps the child installed until a parent decides

    /** True for an app the child installed (not a system app). Fails open: an app that cannot be inspected is not treated as new. */
    private fun isUserInstalled(pkg: String) =
        runCatching { packageManager.getApplicationInfo(pkg, 0).flags and ApplicationInfo.FLAG_SYSTEM == 0 }.getOrDefault(false)

    // Package changes: only enqueue background work; never inspect inside a receiver.
    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            container.checkSoon()
            // Tell the parent when the child installs something new (not on updates).
            if (intent.action == Intent.ACTION_PACKAGE_ADDED && !intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) {
                val pkg = intent.data?.schemeSpecificPart ?: return
                if (pkg != packageName && isUserInstalled(pkg)) {
                    val label = runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
                    Notifier(context).notify(Notifier.ID_NEW_APP, "New app installed", "$label was installed on this phone. A parent can review it in Family App Check.")
                }
            }
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            scope.launch {
                lock.withLock {
                    when (intent.action) {
                        Intent.ACTION_SCREEN_OFF -> { screenInteractive = false; container.usageAccountant.onForeground(null) }
                        // Resume counting only once the user unlocks, so lock-screen time is not credited.
                        Intent.ACTION_USER_PRESENT -> { screenInteractive = true; lastForeground?.let { evaluate(it) } }
                    }
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlay = BlockOverlay(this)
        allowlist = Allowlist(this)
        EnforcementState.setConnected(true)
        registerReceiver(screenReceiver, IntentFilter().apply { addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_USER_PRESENT) })
        registerReceiver(packageReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REPLACED); addAction(Intent.ACTION_PACKAGE_CHANGED); addDataScheme("package")
        })
        scope.launch {
            // Follows the child the parent made active, so switching children applies that child's decisions right away.
            launch { container.profileRepository.observeProfile().filterNotNull().map { it.id }.distinctUntilChanged().collectLatest { id ->
                lock.withLock { childId = id; policies = emptyMap() }
                reconcileUsage()
                container.requestRepository.observePolicies(id).collect { list ->
                    lock.withLock { policies = list.associateBy { it.packageName } }
                    // A parent revoking/relaxing a decision should take effect without waiting for the next window event.
                    lock.withLock { lastForeground?.takeIf { screenInteractive }?.let { evaluate(it) } }
                }
            } }
            launch { container.strictMode.enabled.collect { on ->
                lock.withLock { strict = on }
                // Turning strict mode on or off applies to the app in front right away.
                lock.withLock { lastForeground?.takeIf { screenInteractive }?.let { evaluate(it) } }
            } }
            launch { tickLoop() }
        }
    }

    /** After process death or reboot, raise today's totals to what UsageStatsManager recorded (if usage access is granted). */
    private suspend fun reconcileUsage() {
        val zone = ZoneId.systemDefault()
        val start = java.time.LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val pkgs = container.requestRepository.observePolicies(childId ?: return).first()
            .filter { it.decision == com.hackathon.parentalcontrols.domain.policies.PolicyDecision.APPROVED_WITH_LIMIT }.map { it.packageName }.toSet()
        container.usageStatsReader.foregroundMillis(pkgs, start, System.currentTimeMillis())
            .forEach { (pkg, ms) -> container.usageAccountant.reconcileTo(pkg, ms) }
    }

    private suspend fun tickLoop() {
        while (true) {
            delay(TICK_MS)
            lock.withLock {
                container.usageAccountant.tick()
                EnforcementState.setClockWarning(
                    container.clockWatcher.check(System.currentTimeMillis(), SystemClock.elapsedRealtime(), ZoneId.systemDefault().id)
                        ?: EnforcementState.clockWarning.value,
                )
                container.usageAccountant.current?.let { evaluate(it) }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString()
        scope.launch { lock.withLock { handle(pkg, cls) } }
    }

    private suspend fun handle(pkg: String, className: String?) {
        if (SettingsGuard.isSensitive(pkg, className) && container.session.mode.value == Mode.CHILD && !container.session.unlockedWithin(SettingsGuard.PARENT_GRACE_MILLIS)) {
            performGlobalAction(GLOBAL_ACTION_HOME)
            overlay.show("Settings are locked", "This screen can remove, reset or switch off Family App Check, so it is locked. Ask a parent to unlock it.", null)
            return
        }
        if (allowlist.isIgnorable(pkg) && pkg != packageName) return
        if (allowlist.isAllowlisted(pkg)) { container.usageAccountant.onForeground(null); lastForeground = null; return }
        lastForeground = pkg
        if (screenInteractive) evaluate(pkg)
    }

    /** Decides for [pkg] and updates counting. Caller holds [lock]. */
    private suspend fun evaluate(pkg: String) {
        val acct = container.usageAccountant
        val policy = policies[pkg]
        when (val v = EnforcementRules.verdict(policy, acct.usedToday(pkg), blockUnreviewed = strict && policy == null && isUserInstalled(pkg))) {
            Verdict.Allow -> acct.onForeground(pkg)
            is Verdict.Block -> { acct.onForeground(null); block(pkg, v) }
        }
    }

    private fun block(pkg: String, v: Verdict.Block) {
        val label = runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
        val message = when (v.reason) {
            BlockReason.DENIED -> "$label is not allowed right now. Ask a parent if you want to use it."
            BlockReason.LIMIT_REACHED -> "You have used today's ${(v.limitMillis ?: 0) / 60_000} min for $label. It opens again tomorrow, or ask a parent for more time."
            BlockReason.NOT_REVIEWED -> "$label is new on this phone and a parent has not approved it yet. Ask a parent to review it."
        }
        val title = when (v.reason) { BlockReason.DENIED -> "App blocked"; BlockReason.LIMIT_REACHED -> "Time's up"; BlockReason.NOT_REVIEWED -> "Ask a parent first" }
        val askLabel = if (v.reason == BlockReason.NOT_REVIEWED) "Ask a parent to review it" else "Ask a parent for more time"
        val note = if (v.reason == BlockReason.NOT_REVIEWED) "New app: please review" else "More time requested"
        lastForeground = null
        performGlobalAction(GLOBAL_ACTION_HOME)
        overlay.show(title, message, {
            scope.launch {
                val id = childId ?: return@launch
                val r = container.requestRepository.submit(id, pkg, note)
                check(r is SubmitResult.Created || r is SubmitResult.AlreadyPending)
            }
        }, askLabel)
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        goOffline()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        goOffline()
        scope.cancel()
        super.onDestroy()
    }

    private fun goOffline() {
        if (!EnforcementState.connected.value) return
        EnforcementState.setConnected(false)
        runCatching { unregisterReceiver(screenReceiver) }
        runCatching { unregisterReceiver(packageReceiver) }
        if (::overlay.isInitialized) overlay.dismiss()
        Notifier(this).notify(Notifier.ID_PROTECTION_LOST, "App blocking is off",
            "Family App Check's accessibility access stopped, so app limits are not being enforced. A parent can turn it back on in Settings.")
    }

    companion object { const val TICK_MS = 5_000L }
}
