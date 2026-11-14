package com.hackathon.parentalcontrols.domain.requests

import java.net.URI

/** Validates untrusted text from the child (typed/pasted) or a shared Play link before it is stored. */
sealed interface PackageInput {
    data class Valid(val packageName: String) : PackageInput
    data class Invalid(val reason: String) : PackageInput

    companion object {
        private val PACKAGE = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")
        private const val MAX_LEN = 150
        private val PLAY_HOSTS = setOf("play.google.com")

        fun isPackageName(s: String) = s.length <= MAX_LEN && PACKAGE.matches(s)

        fun parse(raw: String): PackageInput {
            val text = raw.trim()
            if (text.isEmpty()) return Invalid("Enter a Play Store link or package name.")
            if (text.length > 2048) return Invalid("That is too long.")
            if (isPackageName(text)) return Valid(text)
            return fromPlayUrl(text)
        }

        /** A shared message may be "Check out X https://play.google.com/..."; take the first https URL. */
        fun fromSharedText(shared: String): PackageInput {
            val url = Regex("https://\\S+").find(shared)?.value ?: return parse(shared)
            return fromPlayUrl(url)
        }

        private fun fromPlayUrl(text: String): PackageInput {
            val uri = try { URI(text) } catch (e: Exception) { return Invalid("That is not a valid link.") }
            if (uri.scheme != "https" || uri.host?.lowercase() !in PLAY_HOSTS || uri.userInfo != null) {
                return Invalid("Only https://play.google.com links are accepted.")
            }
            val id = uri.rawQuery?.split('&')?.mapNotNull {
                val (k, v) = it.split('=', limit = 2).let { p -> p[0] to p.getOrElse(1) { "" } }
                if (k == "id") v else null
            }?.firstOrNull()
            return if (id != null && isPackageName(id)) Valid(id) else Invalid("No valid app ID found in that link.")
        }
    }
}
