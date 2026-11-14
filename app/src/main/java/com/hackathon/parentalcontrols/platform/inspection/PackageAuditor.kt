package com.hackathon.parentalcontrols.platform.inspection

import com.hackathon.parentalcontrols.data.db.PermissionSnapshotEntity
import com.hackathon.parentalcontrols.data.db.UsageDao
import com.hackathon.parentalcontrols.domain.alerts.AlertRepository
import com.hackathon.parentalcontrols.domain.alerts.AlertType
import com.hackathon.parentalcontrols.domain.profile.DeviceInspectionProvider
import com.hackathon.parentalcontrols.domain.profile.PermissionChange
import com.hackathon.parentalcontrols.domain.profile.PermissionSnapshot
import java.security.MessageDigest

/**
 * Rechecks visible packages against stored permission snapshots. Runs at app start, from periodic
 * work and after package-change broadcasts, so a missed event is still caught. Heavy work happens
 * here, never in a receiver. Wording is neutral: a permission appearing is not evidence of misuse,
 * and a new package is a post-install observation, not install prevention.
 */
class PackageAuditor(
    private val inspector: DeviceInspectionProvider,
    private val dao: UsageDao,
    private val alerts: AlertRepository,
    private val baselineDone: suspend () -> Boolean,
    private val markBaselineDone: suspend () -> Unit,
) {
    /** Returns ids of alerts newly created by this pass. */
    suspend fun recheck(): List<Long> {
        val created = mutableListOf<Long>()
        val first = !baselineDone()
        for (app in inspector.launchableApps()) {
            if (app.isSystem) continue
            val new = inspector.inspect(app.packageName) ?: continue
            val oldEntity = dao.snapshot(app.packageName)
            val old = oldEntity?.toSnapshot()
            if (old == null && !first) {
                alerts.raise(app.packageName, "installed:${new.versionCode}", AlertType.NEW_APP_INSTALLED,
                    "${app.label} is now visible on this device. This is noticed after installation; it could not be prevented by this app. Review it before the child uses it.")?.let(created::add)
            }
            val change = PermissionChange.diff(old, new)
            if (change != null && (change.newlyDeclared.isNotEmpty() || change.newlyGranted.isNotEmpty())) {
                val rev = "perm:${new.versionCode}:" + digest(change.newlyDeclared.sorted() + "|" + change.newlyGranted.sorted())
                alerts.raise(app.packageName, rev, AlertType.PERMISSION_CHANGED,
                    "${app.label}: " + change.describe().filterNot { it.startsWith("Permission no longer") }.joinToString("; ") + ". Review whether this fits how your child uses the app.")?.let(created::add)
            }
            dao.upsertSnapshot(new.toEntity())
        }
        if (first) markBaselineDone()
        return created
    }

    private fun digest(s: Any) = MessageDigest.getInstance("SHA-256").digest(s.toString().toByteArray()).take(6).joinToString("") { "%02x".format(it) }
}

fun PermissionSnapshot.toEntity() = PermissionSnapshotEntity(packageName, versionCode, requestedPermissions.sorted().joinToString("\n"),
    grantedPermissions.sorted().joinToString("\n"), observedAt)

fun PermissionSnapshotEntity.toSnapshot() = PermissionSnapshot(packageName, versionCode,
    requestedPermissions.split('\n').filter(String::isNotEmpty).toSet(), grantedPermissions.split('\n').filter(String::isNotEmpty).toSet(), observedAt)
