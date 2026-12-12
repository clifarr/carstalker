package com.carstalker.app

import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.carstalker.app.service.BatterySettingsNavigator
import com.carstalker.app.service.OpenedSettings
import com.carstalker.app.service.SettingsDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies the settings intents and the fallback chain. Only intent construction and launching
 * are tested: an OEM activity accepting the intent proves nothing about the option existing.
 */
@RunWith(AndroidJUnit4::class)
class BatterySettingsNavigatorTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun samsungNeverSleepingIntentMatchesTheDocumentedContract() {
        val intent = BatterySettingsNavigator.samsungNeverSleepingAppsIntent()
        assertEquals(
            "com.samsung.android.sm.ACTION_OPEN_CHECKABLE_LISTACTIVITY",
            intent.action,
        )
        assertEquals("com.samsung.android.lool", intent.`package`)
        assertEquals(2, intent.getIntExtra("activity_type", -1))
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }

    @Test
    fun xiaomiBatteryActionCarriesPackageAndLabel() {
        val intent = BatterySettingsNavigator.xiaomiBatteryActionIntent(context)
        assertEquals("miui.intent.action.HIDDEN_APPS_CONFIG_ACTIVITY", intent.action)
        assertEquals(null, intent.component)
        assertEquals(context.packageName, intent.getStringExtra("package_name"))
        assertTrue(intent.getStringExtra("package_label").orEmpty().isNotBlank())
    }

    @Test
    fun xiaomiBatteryIntentCarriesPackageAndLabel() {
        val intent = BatterySettingsNavigator.xiaomiBatteryIntent(context)
        assertNotNull(intent.component)
        assertEquals("com.miui.powerkeeper", intent.component?.packageName)
        assertEquals(
            "com.miui.powerkeeper.ui.HiddenAppsConfigActivity",
            intent.component?.className,
        )
        assertEquals(context.packageName, intent.getStringExtra("package_name"))
        assertTrue(intent.getStringExtra("package_label").orEmpty().isNotBlank())
    }

    @Test
    fun xiaomiPowerDetailCarriesPackageLabelAndUid() {
        val intent = BatterySettingsNavigator.xiaomiPowerDetailIntent(context)
        assertNotNull(intent.component)
        assertEquals("com.miui.securitycenter", intent.component?.packageName)
        assertEquals(
            "com.miui.powercenter.legacypowerrank.PowerDetailActivity",
            intent.component?.className,
        )
        assertEquals(context.packageName, intent.getStringExtra("package_name"))
        assertTrue(intent.getStringExtra("package_label").orEmpty().isNotBlank())
        assertEquals(context.applicationInfo.uid, intent.getIntExtra("uid", -1))
    }

    @Test
    fun xiaomiAutostartActionUsesTheMiuiAction() {
        val intent = BatterySettingsNavigator.xiaomiAutostartActionIntent()
        assertEquals("miui.intent.action.OP_AUTO_START", intent.action)
        assertEquals(null, intent.component)
    }

    @Test
    fun xiaomiAutostartIntentUsesTheSecurityCenterComponent() {
        val intent = BatterySettingsNavigator.xiaomiAutostartIntent()
        assertNotNull(intent.component)
        assertEquals("com.miui.securitycenter", intent.component?.packageName)
        assertEquals(
            "com.miui.permcenter.autostart.AutoStartManagementActivity",
            intent.component?.className,
        )
    }

    @Test
    fun batterySaverIntentUsesTheSystemAction() {
        val intent = BatterySettingsNavigator.batterySaverSettingsIntent()
        assertEquals(Settings.ACTION_BATTERY_SAVER_SETTINGS, intent.action)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }

    @Test
    fun appInfoIntentTargetsThisPackage() {
        val intent = BatterySettingsNavigator.appInfoIntent(context)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, intent.action)
        assertEquals("package:${context.packageName}", intent.data.toString())
    }

    @Test
    fun anUnavailableOemPageFallsBackToAppInfo() {
        val launched = mutableListOf<Intent>()
        val recording = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                if (intent.action == "com.samsung.android.sm.ACTION_OPEN_CHECKABLE_LISTACTIVITY") {
                    throw ActivityNotFoundException()
                }
                launched += intent
            }
        }

        val result = BatterySettingsNavigator.open(
            recording,
            SettingsDestination.SAMSUNG_NEVER_SLEEPING,
        )

        assertEquals(OpenedSettings.APP_INFO_FALLBACK, result)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, launched.single().action)
    }

    @Test
    fun aMissingAppInfoScreenFallsBackToTheBatteryList() {
        val launched = mutableListOf<Intent>()
        val recording = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                if (intent.action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS) {
                    throw ActivityNotFoundException()
                }
                launched += intent
            }
        }

        val result = BatterySettingsNavigator.open(
            recording,
            SettingsDestination.ANDROID_APP_INFO,
        )

        assertEquals(OpenedSettings.BATTERY_LIST_FALLBACK, result)
        assertEquals(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, launched.single().action)
    }

    @Test
    fun everyDestinationFailingIsReportedAsUnavailable() {
        val recording = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                throw ActivityNotFoundException()
            }
        }

        assertEquals(
            OpenedSettings.UNAVAILABLE,
            BatterySettingsNavigator.open(recording, SettingsDestination.XIAOMI_BATTERY),
        )
    }

    @Test
    fun aRemovedXiaomiActivityFallsBackToTheActionIntent() {
        // HyperOS 3 removed the exported HiddenAppsConfigActivity; the action is still answered.
        val launched = mutableListOf<Intent>()
        val recording = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                launched += intent
            }
        }

        val result = BatterySettingsNavigator.open(
            recording,
            SettingsDestination.XIAOMI_BATTERY,
        )

        assertEquals(OpenedSettings.REQUESTED_OEM_PAGE, result)
        assertEquals("miui.intent.action.HIDDEN_APPS_CONFIG_ACTIVITY", launched.single().action)
    }

    @Test
    fun aRemovedXiaomiActionFallsBackToTheExplicitComponent() {
        val launched = mutableListOf<Intent>()
        val recording = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                if (intent.action == "miui.intent.action.HIDDEN_APPS_CONFIG_ACTIVITY") {
                    throw ActivityNotFoundException()
                }
                launched += intent
            }
        }

        val result = BatterySettingsNavigator.open(
            recording,
            SettingsDestination.XIAOMI_BATTERY,
        )

        assertEquals(OpenedSettings.REQUESTED_OEM_PAGE, result)
        assertEquals("com.miui.powerkeeper", launched.single().component?.packageName)
    }

    @Test
    fun aRemovedPerAppScreenFallsBackToTheXiaomiPowerSettings() {
        val launched = mutableListOf<Intent>()
        val recording = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                val isPerApp = intent.action == "miui.intent.action.HIDDEN_APPS_CONFIG_ACTIVITY" ||
                    intent.component?.packageName == "com.miui.powerkeeper" ||
                    intent.component?.className?.endsWith("PowerDetailActivity") == true
                if (isPerApp) throw ActivityNotFoundException()
                launched += intent
            }
        }

        val result = BatterySettingsNavigator.open(
            recording,
            SettingsDestination.XIAOMI_BATTERY,
        )

        assertEquals(OpenedSettings.OEM_BATTERY_FALLBACK, result)
        assertEquals("com.miui.securitycenter", launched.single().component?.packageName)
        assertEquals(
            "com.miui.powercenter.PowerSettings",
            launched.single().component?.className,
        )
        assertNotNull(
            BatterySettingsNavigator.fallbackMessage(
                result,
                SettingsDestination.XIAOMI_BATTERY,
                "Xiaomi",
            ),
        )
    }

    @Test
    fun hyperOsOpensThePerAppBatteryPageBeforeTheGeneralList() {
        // HyperOS 3 removed the old activity; the exported PowerDetailActivity carries the
        // "No restrictions" choices and is preferred over the general battery options.
        val launched = mutableListOf<Intent>()
        val recording = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                val isRemoved = intent.action == "miui.intent.action.HIDDEN_APPS_CONFIG_ACTIVITY" ||
                    intent.component?.packageName == "com.miui.powerkeeper"
                if (isRemoved) throw ActivityNotFoundException()
                launched += intent
            }
        }

        val result = BatterySettingsNavigator.open(
            recording,
            SettingsDestination.XIAOMI_BATTERY,
        )

        assertEquals(OpenedSettings.REQUESTED_OEM_PAGE, result)
        assertEquals(
            "com.miui.powercenter.legacypowerrank.PowerDetailActivity",
            launched.single().component?.className,
        )
    }

    @Test
    fun aSecurityRestrictionTriesTheNextDestination() {
        val launched = mutableListOf<Intent>()
        val recording = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                val isXiaomi = intent.action == "miui.intent.action.HIDDEN_APPS_CONFIG_ACTIVITY" ||
                    intent.component?.packageName == "com.miui.powerkeeper" ||
                    intent.component?.packageName == "com.miui.securitycenter"
                if (isXiaomi) throw SecurityException("not exported")
                launched += intent
            }
        }

        val result = BatterySettingsNavigator.open(
            recording,
            SettingsDestination.XIAOMI_BATTERY,
        )

        assertEquals(OpenedSettings.APP_INFO_FALLBACK, result)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, launched.single().action)
    }

    @Test
    fun xiaomiAutostartFallsBackFromTheActionToTheComponent() {
        val launched = mutableListOf<Intent>()
        val recording = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                if (intent.action == "miui.intent.action.OP_AUTO_START") {
                    throw ActivityNotFoundException()
                }
                launched += intent
            }
        }

        val result = BatterySettingsNavigator.open(
            recording,
            SettingsDestination.XIAOMI_AUTOSTART,
        )

        assertEquals(OpenedSettings.REQUESTED_OEM_PAGE, result)
        assertEquals(
            "com.miui.permcenter.autostart.AutoStartManagementActivity",
            launched.single().component?.className,
        )
    }

    @Test
    fun aSamsungFirmwareThatIgnoresThePackageStillOpensThePage() {
        val launched = mutableListOf<Intent>()
        val recording = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                if (intent.`package` != null) throw ActivityNotFoundException()
                launched += intent
            }
        }

        val result = BatterySettingsNavigator.open(
            recording,
            SettingsDestination.SAMSUNG_NEVER_SLEEPING,
        )

        assertEquals(OpenedSettings.REQUESTED_OEM_PAGE, result)
        assertEquals(
            "com.samsung.android.sm.ACTION_OPEN_CHECKABLE_LISTACTIVITY",
            launched.single().action,
        )
        assertEquals(2, launched.single().getIntExtra("activity_type", -1))
    }

    @Test
    fun aFallbackIsExplainedInsteadOfClaimingTheOemPageOpened() {
        assertEquals(
            null,
            BatterySettingsNavigator.fallbackMessage(
                OpenedSettings.REQUESTED_OEM_PAGE,
                SettingsDestination.SAMSUNG_NEVER_SLEEPING,
                "Samsung",
            ),
        )
        assertNotNull(
            BatterySettingsNavigator.fallbackMessage(
                OpenedSettings.APP_INFO_FALLBACK,
                SettingsDestination.SAMSUNG_NEVER_SLEEPING,
                "Samsung",
            ),
        )
    }
}
