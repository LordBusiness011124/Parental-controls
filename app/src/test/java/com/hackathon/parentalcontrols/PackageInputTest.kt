package com.hackathon.parentalcontrols

import com.hackathon.parentalcontrols.domain.requests.PackageInput
import com.hackathon.parentalcontrols.domain.requests.PackageInput.Invalid
import com.hackathon.parentalcontrols.domain.requests.PackageInput.Valid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageInputTest {
    @Test fun acceptsPackageNames() = assertEquals(Valid("com.example.app_1"), PackageInput.parse(" com.example.app_1 "))

    @Test fun acceptsPlayUrl() {
        assertEquals(Valid("com.example.app"), PackageInput.parse("https://play.google.com/store/apps/details?id=com.example.app&hl=en"))
    }

    @Test fun extractsUrlFromShareText() {
        assertEquals(Valid("com.x.y"), PackageInput.fromSharedText("Try this! https://play.google.com/store/apps/details?id=com.x.y"))
    }

    @Test fun rejectsLookalikeHostsSchemesAndCredentials() {
        listOf(
            "http://play.google.com/store/apps/details?id=com.x.y",
            "https://play.google.com.evil.example/store/apps/details?id=com.x.y",
            "https://evil.example/?id=com.x.y",
            "https://user@play.google.com/store/apps/details?id=com.x.y",
            "javascript:alert(1)",
            "intent://x#Intent;end",
        ).forEach { assertTrue(it, PackageInput.parse(it) is Invalid) }
    }

    @Test fun rejectsBadPackageIds() {
        listOf("", "single", "com..x", "1com.x", "com.x; drop table", "https://play.google.com/store/apps/details?id=../x", "a".repeat(200) + ".b")
            .forEach { assertTrue(it, PackageInput.parse(it) is Invalid) }
    }
}
