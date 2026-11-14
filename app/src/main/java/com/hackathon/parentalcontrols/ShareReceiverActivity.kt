package com.hackathon.parentalcontrols

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.hackathon.parentalcontrols.domain.requests.PackageInput

/**
 * Receives a Play Store link shared from another app. Exported, so input is untrusted: only a
 * validated https://play.google.com package ID is forwarded, never the raw text. This records a
 * request to the parent inside this app; it does not intercept or approve an install.
 */
class ShareReceiverActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent?.takeIf { it.action == Intent.ACTION_SEND }?.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty().take(2048)
        when (val r = PackageInput.fromSharedText(text)) {
            is PackageInput.Valid -> startActivity(Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_SHARED_PACKAGE, r.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
            is PackageInput.Invalid -> Toast.makeText(this, r.reason, Toast.LENGTH_LONG).show()
        }
        finish()
    }
}
