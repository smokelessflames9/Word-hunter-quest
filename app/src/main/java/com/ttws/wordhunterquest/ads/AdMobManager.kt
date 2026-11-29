package com.ttws.wordhunterquest.ads

import android.content.Context
import android.os.Build
import android.util.Log
import com.google.android.gms.ads.MobileAds
import com.ttws.wordhunterquest.ui.components.isTelevisionDevice
import java.util.concurrent.atomic.AtomicBoolean

object AdMobManager {
    private const val TAG = "AdMobManager"
    private val initialized = AtomicBoolean(false)

    fun isEmulator(): Boolean {
        return Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.startsWith("unknown") ||
            Build.MODEL.contains("google_sdk") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for") ||
            Build.MODEL.contains("sdk_gphone") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.PRODUCT.contains("sdk") ||
            Build.PRODUCT.contains("emulator")
    }

    /**
     * AdMob WebView SDK is disabled on emulators and TV form factors (Fire TV / Android TV)
     * where D-pad focus must remain unobstructed and Google Play Services may be absent.
     */
    fun shouldSkipAds(context: Context): Boolean {
        return isEmulator() || isTelevisionDevice(context)
    }

    /**
     * Initializes Google Mobile Ads SDK once at application startup.
     */
    fun initialize(context: Context) {
        if (shouldSkipAds(context)) return
        if (!initialized.compareAndSet(false, true)) return

        try {
            MobileAds.initialize(context.applicationContext) { initializationStatus ->
                Log.d(TAG, "AdMob SDK Initialized: ${initializationStatus.adapterStatusMap.keys}")
            }
        } catch (t: Throwable) {
            initialized.set(false)
            Log.w(TAG, "AdMob initialization skipped on this device: ${t.message}")
        }
    }
}
