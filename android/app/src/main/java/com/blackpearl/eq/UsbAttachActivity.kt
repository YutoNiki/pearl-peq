package com.blackpearl.eq

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import com.blackpearl.eq.data.AppPreferences

/**
 * Lightweight invisible trampoline for USB_DEVICE_ATTACHED.
 *
 * Keeping this handler permanently enabled preserves Android's persistent USB
 * permission grant ("Always open PearlPEQ when TE-C is connected"). When
 * auto-launch is disabled in settings, this activity finishes immediately with
 * no visible UI so the app does not interrupt the user, while Android still
 * grants USB permission for subsequent manual launches.
 */
class UsbAttachActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as? PearlApplication)?.dacController?.onUsbAttached()
        if (AppPreferences(this).loadAutoLaunchOnUsb()) {
            val launch = Intent(this, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                )
            }
            startActivity(launch)
        }
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}
