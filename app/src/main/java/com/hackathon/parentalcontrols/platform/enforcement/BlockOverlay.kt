package com.hackathon.parentalcontrols.platform.enforcement

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** A full-screen accessibility overlay explaining a block. Always offers emergency calling. */
class BlockOverlay(private val service: AccessibilityService) {
    private val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: View? = null

    val isShowing get() = view != null

    fun show(title: String, message: String, onAskMore: (() -> Unit)?, askLabel: String = "Ask a parent for more time") {
        dismiss()
        val pad = (24 * service.resources.displayMetrics.density).toInt()
        fun button(text: String, click: (Button) -> Unit) = Button(service).apply { this.text = text; setOnClickListener { click(this) } }
        val root = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F2121212"))
            setPadding(pad, pad, pad, pad)
            addView(TextView(service).apply { text = title; textSize = 24f; setTextColor(Color.WHITE); gravity = Gravity.CENTER })
            addView(TextView(service).apply { text = message; textSize = 16f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(0, pad, 0, pad) })
            if (onAskMore != null) addView(button(askLabel) { it.isEnabled = false; it.text = "Request sent"; onAskMore() })
            addView(button("Emergency call") {
                service.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                dismiss()
            })
            addView(button("OK") { dismiss() })
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        )
        wm.addView(root, lp)
        view = root
    }

    fun dismiss() {
        view?.let { runCatching { wm.removeView(it) } }
        view = null
    }
}
