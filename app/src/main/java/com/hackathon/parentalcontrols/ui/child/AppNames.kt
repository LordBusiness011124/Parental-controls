package com.hackathon.parentalcontrols.ui.child

import java.util.concurrent.ConcurrentHashMap

/** Names of apps the child picked from live search results, so screens can show a name instead of a package id. In memory only. */
object AppNames {
    private val names = ConcurrentHashMap<String, String>()
    fun remember(pkg: String, name: String) { names[pkg] = name }
    fun get(pkg: String): String? = names[pkg]
}
