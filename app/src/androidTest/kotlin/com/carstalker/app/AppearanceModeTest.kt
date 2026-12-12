package com.carstalker.app

import android.app.UiModeManager
import android.content.res.Configuration
import android.os.Build
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.carstalker.app.data.ThemeMode
import com.carstalker.app.ui.theme.applicationNightMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression coverage for the appearance setting. `setApplicationNightMode` persists per app, so
 * choosing System must clear a previously forced Dark/Light override instead of leaving it in
 * place.
 */
@RunWith(AndroidJUnit4::class)
class AppearanceModeTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val uiMode: UiModeManager? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(UiModeManager::class.java)
        } else {
            null
        }
    }

    @Before
    fun requireApi31() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
    }

    @After
    fun restoreSystemMode() {
        runCatching { uiMode?.setApplicationNightMode(UiModeManager.MODE_NIGHT_AUTO) }
    }

    @Test
    fun systemMapsToAutoSoThePerAppOverrideIsCleared() {
        assertEquals(UiModeManager.MODE_NIGHT_AUTO, applicationNightMode(ThemeMode.SYSTEM))
    }

    @Test
    fun darkAndLightForceTheirNightMode() {
        assertEquals(UiModeManager.MODE_NIGHT_YES, applicationNightMode(ThemeMode.DARK))
        assertEquals(UiModeManager.MODE_NIGHT_NO, applicationNightMode(ThemeMode.LIGHT))
    }

    @Test
    fun choosingSystemFollowsThePhoneAgainAfterAForcedMode() {
        val manager = uiMode ?: return
        manager.setApplicationNightMode(UiModeManager.MODE_NIGHT_YES)
        assertEquals(
            Configuration.UI_MODE_NIGHT_YES,
            waitForNightMode(Configuration.UI_MODE_NIGHT_YES),
        )

        manager.setApplicationNightMode(applicationNightMode(ThemeMode.SYSTEM))
        // The instrumentation package is a different app and always follows the system, so its
        // night mode is the value the target package should adopt after the override is cleared.
        val systemNight = InstrumentationRegistry.getInstrumentation().context
            .resources.configuration.nightMode()
        assertEquals(systemNight, waitForNightMode(systemNight))
    }

    /**
     * The app configuration is updated through a configuration change, which can arrive a moment
     * after the call. Poll briefly instead of assuming it is synchronous.
     */
    private fun waitForNightMode(expected: Int): Int {
        val deadline = SystemClock.uptimeMillis() + 2_000
        var mode = context.resources.configuration.nightMode()
        while (mode != expected && SystemClock.uptimeMillis() < deadline) {
            Thread.sleep(50)
            mode = context.resources.configuration.nightMode()
        }
        return mode
    }
}

private fun Configuration.nightMode(): Int = uiMode and Configuration.UI_MODE_NIGHT_MASK
