package com.hackathon.parentalcontrols.platform.inspection

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.os.Build
import com.hackathon.parentalcontrols.domain.profile.DeviceInspectionProvider
import com.hackathon.parentalcontrols.domain.profile.InstalledApp
import com.hackathon.parentalcontrols.domain.profile.PermissionSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Sees only packages visible through the manifest's scoped <queries> (launchable apps); no
 * QUERY_ALL_PACKAGES. Cannot inspect an app that is not installed.
 */
class PackageManagerInspector(private val context: Context, private val clock: () -> Long = System::currentTimeMillis) : DeviceInspectionProvider {
    private val pm get() = context.packageManager

    override suspend fun launchableApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0).map { it.activityInfo }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .map {
                InstalledApp(it.packageName, it.loadLabel(pm).toString(),
                    runCatching { pm.getPackageInfo(it.packageName, 0).versionName }.getOrNull(),
                    it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0)
            }.sortedBy { it.label.lowercase() }
    }

    @Suppress("DEPRECATION")
    override suspend fun inspect(packageName: String): PermissionSnapshot? = withContext(Dispatchers.IO) {
        val info: PackageInfo = try {
            if (Build.VERSION.SDK_INT >= 33) pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
            else pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
        } catch (e: PackageManager.NameNotFoundException) { return@withContext null }
        val requested = info.requestedPermissions.orEmpty()
        val flags = info.requestedPermissionsFlags ?: IntArray(0)
        val granted = requested.filterIndexed { i, _ -> flags.getOrNull(i)?.and(PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0 }
        PermissionSnapshot(packageName, info.longVersionCode, requested.toSet(), granted.toSet(), clock())
    }

    override fun isRuntimeSensitive(permission: String): Boolean = try {
        pm.getPermissionInfo(permission, 0).protection == PermissionInfo.PROTECTION_DANGEROUS
    } catch (e: PackageManager.NameNotFoundException) { false }
}
