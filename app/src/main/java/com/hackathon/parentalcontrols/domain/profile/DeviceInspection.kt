package com.hackathon.parentalcontrols.domain.profile

/** Requested, granted and observed use are different facts; this records the first two only. */
data class PermissionSnapshot(
    val packageName: String,
    val versionCode: Long,
    val requestedPermissions: Set<String>,
    val grantedPermissions: Set<String>,
    val observedAt: Long,
)

data class InstalledApp(val packageName: String, val label: String, val versionName: String?, val isSystem: Boolean)

data class PermissionChange(val newlyDeclared: Set<String>, val newlyGranted: Set<String>, val removed: Set<String>, val versionChanged: Boolean) {
    val isEmpty get() = newlyDeclared.isEmpty() && newlyGranted.isEmpty() && removed.isEmpty() && !versionChanged

    /** Neutral wording: a permission appearing is not evidence of data theft. */
    fun describe(): List<String> = buildList {
        newlyDeclared.sorted().forEach { add("New permission declared: ${it.substringAfterLast('.')}") }
        newlyGranted.sorted().forEach { add("Permission granted: ${it.substringAfterLast('.')}") }
        removed.sorted().forEach { add("Permission no longer declared: ${it.substringAfterLast('.')}") }
    }

    companion object {
        fun diff(old: PermissionSnapshot?, new: PermissionSnapshot): PermissionChange? {
            if (old == null) return null
            return PermissionChange(
                newlyDeclared = new.requestedPermissions - old.requestedPermissions,
                newlyGranted = new.grantedPermissions - old.grantedPermissions,
                removed = old.requestedPermissions - new.requestedPermissions,
                versionChanged = old.versionCode != new.versionCode,
            )
        }
    }
}

interface DeviceInspectionProvider {
    suspend fun launchableApps(): List<InstalledApp>
    suspend fun inspect(packageName: String): PermissionSnapshot?
    /** Permissions classed "dangerous" by the platform; a presence flag, not a finding of misuse. */
    fun isRuntimeSensitive(permission: String): Boolean
}
