package com.carstalker.app.service

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.carstalker.app.data.RecordingStall

/**
 * Facts about background recording that Android can legitimately report.
 *
 * Proprietary OEM switches (Xiaomi's No restrictions, Samsung's Never sleeping list, ColorOS
 * background activity, Huawei App launch, autostart flags) have no public API. They are never
 * guessed from [androidBatteryExempt]: that field describes only the standard Android exemption.
 */
data class BackgroundHealthStatus(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val sdkInt: Int,
    val oemFamily: OemFamily,
    val androidBatteryExempt: Boolean?,
    val androidBackgroundRestricted: Boolean?,
    val notificationsAllowed: Boolean?,
    /** System battery saver, a real Android signal (unlike manufacturer battery switches). */
    val powerSaveMode: Boolean?,
    val recordingServiceActive: Boolean,
    val lastSampleAgeMs: Long?,
    val lastRecordingInterruption: RecordingStall?,
    /** Always null: Android exposes no supported way to read OEM-specific battery controls. */
    val oemSpecificSettingsVerified: Boolean? = null,
)

/**
 * How the phone's battery management treats a recording that keeps running in the background.
 *
 * A foreground service and a partial wake lock are not enough on some ROMs. MIUI/HyperOS freeze
 * an app they consider idle once the screen is off, and the ongoing notification stays visible
 * because the system draws it, not the frozen process. The user has to exempt CarStalker from
 * battery saving, so the app reports what Android can verify and offers direct settings links
 * with a fallback for the rest.
 */
object BackgroundRecordingPolicy {

    /** True when Android will not apply Doze or app-freezer restrictions to this app. */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean? = runCatching {
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return null
        power.isIgnoringBatteryOptimizations(context.packageName)
    }.getOrNull()

    /**
     * General Android background restriction, not an OEM switch. Available from Android 9.
     * Null means the platform cannot report it.
     */
    fun isBackgroundRestricted(context: Context): Boolean? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return runCatching {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return null
            manager.isBackgroundRestricted
        }.getOrNull()
    }

    /**
     * System battery saver mode. Unlike manufacturer battery controls this is a documented
     * Android signal, and it can defer background work even with a foreground service.
     */
    fun isPowerSaveMode(context: Context): Boolean? = runCatching {
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return null
        power.isPowerSaveMode
    }.getOrNull()

    /**
     * Whether the app may show notifications. On Android 13+ this includes the runtime
     * permission. A denied notification does not by itself prevent a foreground service from
     * running; it only makes the ongoing notice less visible, which the UI explains separately.
     */
    fun notificationsAllowed(context: Context): Boolean? = runCatching {
        val permissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        permissionGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }.getOrNull()

    /** Snapshot of the facts shown by Settings and the recording UI. */
    fun healthStatus(
        context: Context,
        session: ObdSession,
        now: Long = System.currentTimeMillis(),
    ): BackgroundHealthStatus {
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val brand = Build.BRAND.orEmpty()
        val progress = session.recordingProgress()
        val lastSampleAge = if (session.isRecording && progress.lastSampleAt > 0L) {
            (now - progress.lastSampleAt).coerceAtLeast(0L)
        } else {
            null
        }
        return BackgroundHealthStatus(
            manufacturer = manufacturer,
            brand = brand,
            model = Build.MODEL.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            oemFamily = OemClassifier.classify(manufacturer, brand),
            androidBatteryExempt = isIgnoringBatteryOptimizations(context),
            androidBackgroundRestricted = isBackgroundRestricted(context),
            notificationsAllowed = notificationsAllowed(context),
            powerSaveMode = isPowerSaveMode(context),
            recordingServiceActive = RecordingService.isRunning.value,
            lastSampleAgeMs = lastSampleAge,
            lastRecordingInterruption = session.recordingStall.value,
        )
    }
}
