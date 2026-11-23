package com.hackathon.parentalcontrols.domain.enforcement

import com.hackathon.parentalcontrols.domain.policies.AppPolicy
import com.hackathon.parentalcontrols.domain.profile.InstalledApp

/** Apps a child has installed that no parent has decided about yet. System apps and this app are never listed. */
object NewApps {
    fun pending(apps: List<InstalledApp>, policies: List<AppPolicy>, ownPackage: String): List<InstalledApp> {
        val decided = policies.map { it.packageName }.toSet()
        return apps.filter { !it.isSystem && it.packageName != ownPackage && it.packageName !in decided }
            .sortedBy { it.label.lowercase() }
    }
}
