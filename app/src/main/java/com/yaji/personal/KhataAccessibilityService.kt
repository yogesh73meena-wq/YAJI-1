package com.yaji.personal

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.util.Log

class KhataAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d("YAJI_KHATA", "Yaji Accessibility Service CONNECTED")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val packageName = event.packageName?.toString() ?: return
        Log.d("YAJI_KHATA", "Active package: $packageName")
    }

    override fun onInterrupt() {
        Log.d("YAJI_KHATA", "Service interrupted")
    }
}
