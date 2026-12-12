package com.carstalker.app.service

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Where a settings request actually landed after trying the fallback chain. */
enum class OpenedSettings {
    /** The manufacturer's per-app page or documented list opened. */
    REQUESTED_OEM_PAGE,

    /** The manufacturer's general battery screen opened; the app still has to be picked there. */
    OEM_BATTERY_FALLBACK,

    APP_INFO_FALLBACK,
    BATTERY_LIST_FALLBACK,
    GENERAL_SETTINGS_FALLBACK,
    UNAVAILABLE,
}

/**
 * Opens battery settings without assuming that an OEM activity exists.
 *
 * Android 11+ package-visibility filtering can hide an OEM activity from `resolveActivity`, and
 * an OEM update can remove an internal activity entirely. Success is therefore decided by
 * actually launching the intent and catching the failure, not by a package query. Every request
 * ends at Android's app info screen, the battery-optimisation list or general Settings rather
 * than silently doing nothing.
 */
object BatterySettingsNavigator {

    /**
     * Samsung's documented "Never sleeping apps" screen. Only offer this on Samsung devices:
     * the action and package belong to Samsung's device-care app.
     */
    fun samsungNeverSleepingAppsIntent(): Intent = Intent(
        "com.samsung.android.sm.ACTION_OPEN_CHECKABLE_LISTACTIVITY",
    ).apply {
        setPackage("com.samsung.android.lool")
        putExtra("activity_type", 2) // 0 sleeping, 1 deep sleeping, 2 never sleeping
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /**
     * Same Samsung action without a package restriction. Used only after the documented intent
     * fails, so a firmware that moved the activity into another package can still answer.
     */
    fun samsungNeverSleepingAppsImplicitIntent(): Intent = Intent(
        "com.samsung.android.sm.ACTION_OPEN_CHECKABLE_LISTACTIVITY",
    ).apply {
        addCategory(Intent.CATEGORY_DEFAULT)
        putExtra("activity_type", 2)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /**
     * MIUI/HyperOS per-app battery screen as an implicit action. HyperOS 3 removed the exported
     * `com.miui.powerkeeper.ui.HiddenAppsConfigActivity`, but the action is still answered by
     * the battery screen, so it is tried before the explicit component.
     */
    fun xiaomiBatteryActionIntent(context: Context): Intent =
        Intent("miui.intent.action.HIDDEN_APPS_CONFIG_ACTIVITY").apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            putExtra("package_name", context.packageName)
            putExtra("package_label", appLabel(context))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    /**
     * MIUI/HyperOS per-app battery screen as an explicit component. This is an OEM internal
     * component, not a stable Android API, so the caller must keep the fallback path.
     */
    fun xiaomiBatteryIntent(context: Context): Intent = Intent().apply {
        component = ComponentName(
            "com.miui.powerkeeper",
            "com.miui.powerkeeper.ui.HiddenAppsConfigActivity",
        )
        putExtra("package_name", context.packageName)
        putExtra("package_label", appLabel(context))
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /**
     * HyperOS 3 per-app battery page: the screen behind App info → Power, with the
     * "No restrictions" / "Battery saver (recommended)" choices. It is exported without a
     * permission, but needs the app's uid as well as its package to show the battery-saver
     * section instead of only the usage summary.
     */
    fun xiaomiPowerDetailIntent(context: Context): Intent = Intent().apply {
        component = ComponentName(
            "com.miui.securitycenter",
            "com.miui.powercenter.legacypowerrank.PowerDetailActivity",
        )
        putExtra("package_name", context.packageName)
        putExtra("package_label", appLabel(context))
        putExtra("uid", context.applicationInfo.uid)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** MIUI/HyperOS battery settings list; the last OEM attempt before Android's own screens. */
    fun xiaomiPowerSettingsIntent(): Intent = Intent().apply {
        component = ComponentName(
            "com.miui.securitycenter",
            "com.miui.powercenter.PowerSettings",
        )
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** MIUI/HyperOS autostart list as an implicit action. */
    fun xiaomiAutostartActionIntent(): Intent =
        Intent("miui.intent.action.OP_AUTO_START").apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    /** MIUI/HyperOS autostart list, where the ROM exposes it. */
    fun xiaomiAutostartIntent(): Intent = Intent().apply {
        component = ComponentName(
            "com.miui.securitycenter",
            "com.miui.permcenter.autostart.AutoStartManagementActivity",
        )
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun appInfoIntent(context: Context): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun batteryOptimizationListIntent(): Intent = Intent(
        Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** System battery saver (the user-facing toggle), a documented Android screen. */
    fun batterySaverSettingsIntent(): Intent = Intent(
        Settings.ACTION_BATTERY_SAVER_SETTINGS,
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun generalSettingsIntent(): Intent = Intent(Settings.ACTION_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /**
     * Tries [destination], then App info, the battery-optimisation list and general Settings.
     * The returned value says which one worked so the UI can explain a fallback instead of
     * pretending the OEM page was opened.
     */
    fun open(context: Context, destination: SettingsDestination): OpenedSettings {
        val attempts = buildList {
            preferredIntents(context, destination).forEach {
                add(it to OpenedSettings.REQUESTED_OEM_PAGE)
            }
            // HyperOS 3 removed the per-app battery activity. Its general battery screen still
            // lets the user pick CarStalker, so it is tried before Android's App info.
            if (destination == SettingsDestination.XIAOMI_BATTERY) {
                add(xiaomiPowerSettingsIntent() to OpenedSettings.OEM_BATTERY_FALLBACK)
            }
            if (destination != SettingsDestination.ANDROID_APP_INFO) {
                add(appInfoIntent(context) to OpenedSettings.APP_INFO_FALLBACK)
            }
            if (destination != SettingsDestination.ANDROID_BATTERY_OPTIMIZATION_LIST) {
                add(batteryOptimizationListIntent() to OpenedSettings.BATTERY_LIST_FALLBACK)
            }
            add(generalSettingsIntent() to OpenedSettings.GENERAL_SETTINGS_FALLBACK)
        }
        for ((intent, result) in attempts) {
            try {
                context.startActivity(intent)
                return result
            } catch (_: ActivityNotFoundException) {
                // Try the next destination.
            } catch (_: SecurityException) {
                // The OEM activity exists but is not exported for this caller; try the next one.
            }
        }
        return OpenedSettings.UNAVAILABLE
    }

    /**
     * Explains a fallback in plain language. Null means the requested page (or the normal
     * Android App info page) was opened and no explanation is needed.
     */
    fun fallbackMessage(result: OpenedSettings, destination: SettingsDestination, title: String): String? =
        when (result) {
            OpenedSettings.REQUESTED_OEM_PAGE -> null
            OpenedSettings.OEM_BATTERY_FALLBACK ->
                "Opened $title's battery settings. For CarStalker's per-app setting, open App info → Power."
            OpenedSettings.APP_INFO_FALLBACK ->
                if (destination == SettingsDestination.ANDROID_APP_INFO) {
                    null
                } else {
                    "Couldn't open $title's page directly. Open Battery settings from App info."
                }
            OpenedSettings.BATTERY_LIST_FALLBACK ->
                "Couldn't open the app info screen. Find CarStalker in the battery optimisation list."
            OpenedSettings.GENERAL_SETTINGS_FALLBACK ->
                "Couldn't open the battery screen. Open Settings → Apps → CarStalker → Battery."
            OpenedSettings.UNAVAILABLE ->
                "No settings screen accepted that request. Open Settings → Apps → CarStalker → Battery."
        }

    /**
     * Ordered attempts for one destination. OEM screens are offered from the most specific
     * intent to the most general, so a firmware that removed one activity still lands on a
     * battery screen instead of jumping straight to App info.
     */
    private fun preferredIntents(context: Context, destination: SettingsDestination): List<Intent> =
        when (destination) {
            SettingsDestination.ANDROID_APP_INFO -> listOf(appInfoIntent(context))
            SettingsDestination.ANDROID_BATTERY_OPTIMIZATION_LIST ->
                listOf(batteryOptimizationListIntent())
            SettingsDestination.ANDROID_BATTERY_SAVER -> listOf(batterySaverSettingsIntent())
            SettingsDestination.SAMSUNG_NEVER_SLEEPING -> listOf(
                samsungNeverSleepingAppsIntent(),
                samsungNeverSleepingAppsImplicitIntent(),
            )
            SettingsDestination.XIAOMI_BATTERY -> listOf(
                xiaomiBatteryActionIntent(context),
                xiaomiBatteryIntent(context),
                xiaomiPowerDetailIntent(context),
            )
            SettingsDestination.XIAOMI_AUTOSTART -> listOf(
                xiaomiAutostartActionIntent(),
                xiaomiAutostartIntent(),
            )
        }

    private fun appLabel(context: Context): String = runCatching {
        val info = context.packageManager.getApplicationInfo(context.packageName, 0)
        context.packageManager.getApplicationLabel(info).toString()
    }.getOrDefault("CarStalker")
}
