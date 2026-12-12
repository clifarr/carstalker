package com.carstalker.app.service

import java.util.Locale

/**
 * Phone families whose battery management can interrupt a recording that is already running in
 * the background. The family is inferred from [android.os.Build.MANUFACTURER] and
 * [android.os.Build.BRAND]; it is never used to claim that a proprietary switch is enabled or
 * disabled, because Android exposes no API for those switches.
 */
enum class OemFamily {
    XIAOMI,
    SAMSUNG,
    GOOGLE,
    OPPO,
    ONEPLUS,
    REALME,
    VIVO,
    HUAWEI,
    HONOR,
    MOTOROLA,
    NOTHING,
    SONY,
    ASUS,
    HMD,
    TRANSSION,
    ZTE,
    TCL,
    FAIRPHONE,
    GENERIC,
}

/** How much confidence the app can place in the navigation described by a guide. */
enum class GuideConfidence {
    /** Documented by the manufacturer. */
    DOCUMENTED,

    /** Exercised by CarStalker's own device testing. */
    TESTED,

    /** Reported by users/community sources; menu names and paths vary by firmware. */
    COMMUNITY,

    /** Plain Android settings only. */
    GENERIC,
}

/** A settings screen the app can try to open. */
enum class SettingsDestination {
    ANDROID_APP_INFO,
    ANDROID_BATTERY_OPTIMIZATION_LIST,
    ANDROID_BATTERY_SAVER,
    SAMSUNG_NEVER_SLEEPING,
    XIAOMI_BATTERY,
    XIAOMI_AUTOSTART,
}

/**
 * One manufacturer setting that Android cannot read. The app can only describe the step and
 * offer a shortcut; it can never verify that the switch is in the requested position.
 */
data class BackgroundStep(
    val text: String,
    val actionLabel: String? = null,
    val action: SettingsDestination? = null,
)

/**
 * Manufacturer-specific background-recording guidance.
 *
 * [summary] is the short dashboard copy used only after the app observed a problem. [steps] are
 * the manufacturer settings worth checking; Android exposes no API to verify them.
 */
data class BackgroundOemGuide(
    val family: OemFamily,
    val title: String,
    val summary: String,
    val steps: List<BackgroundStep>,
    val needsOemSpecificExplanation: Boolean,
    val sourceConfidence: GuideConfidence,
)

/**
 * Pure classifier for the manufacturer/brand strings reported by Android.
 *
 * Specific brands are matched before their parent families so a POCO phone is not reported as a
 * generic Xiaomi, and an Honor phone is not reported as Huawei. Strings are normalised with
 * [Locale.ROOT] and may be null or blank on unusual builds.
 */
object OemClassifier {

    fun classify(manufacturer: String?, brand: String?): OemFamily {
        val names = listOfNotNull(manufacturer, brand)
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
        if (names.isEmpty()) return OemFamily.GENERIC

        fun matches(vararg aliases: String): Boolean = names.any { name ->
            aliases.any { alias -> name == alias || name.startsWith("$alias ") || name.startsWith("$alias-") }
        }

        // Specific brands first: Redmi/POCO belong to Xiaomi, iQOO to vivo, Honor is not Huawei.
        if (matches("poco", "pocophone", "redmi")) return OemFamily.XIAOMI
        if (matches("oneplus", "one plus")) return OemFamily.ONEPLUS
        if (matches("realme")) return OemFamily.REALME
        if (matches("iqoo")) return OemFamily.VIVO
        if (matches("honor")) return OemFamily.HONOR

        if (matches("xiaomi", "mi")) return OemFamily.XIAOMI
        if (matches("samsung")) return OemFamily.SAMSUNG
        if (matches("google")) return OemFamily.GOOGLE
        if (matches("oppo")) return OemFamily.OPPO
        if (matches("vivo")) return OemFamily.VIVO
        if (matches("huawei")) return OemFamily.HUAWEI
        if (matches("motorola", "lenovo", "moto")) return OemFamily.MOTOROLA
        if (matches("nothing")) return OemFamily.NOTHING
        if (matches("sony", "xperia")) return OemFamily.SONY
        if (matches("asus", "rog")) return OemFamily.ASUS
        if (matches("hmd", "nokia")) return OemFamily.HMD
        if (matches("tecno", "infinix", "itel", "transsion")) return OemFamily.TRANSSION
        if (matches("zte", "nubia", "redmagic", "red magic")) return OemFamily.ZTE
        if (matches("tcl")) return OemFamily.TCL
        if (matches("fairphone")) return OemFamily.FAIRPHONE
        return OemFamily.GENERIC
    }
}

/** The guidance registry. Add a family here, not a branch in the UI. */
object OemBackgroundGuides {

    private fun step(
        text: String,
        actionLabel: String? = null,
        action: SettingsDestination? = null,
    ) = BackgroundStep(text, actionLabel, action)

    fun forFamily(family: OemFamily): BackgroundOemGuide = when (family) {
        OemFamily.XIAOMI -> BackgroundOemGuide(
            family = family,
            title = "Xiaomi / Redmi / POCO",
            summary = "HyperOS and MIUI may restrict long-running Bluetooth recording after the " +
                "screen turns off. If you see gaps, set CarStalker to No restrictions and check " +
                "Background autostart if available.",
            steps = listOf(
                step(
                    "Set CarStalker's battery saving to No restrictions.",
                    "Open battery settings",
                    SettingsDestination.XIAOMI_BATTERY,
                ),
                step(
                    "Allow Background autostart (Autostart) for CarStalker, where this menu exists.",
                    "Open autostart settings",
                    SettingsDestination.XIAOMI_AUTOSTART,
                ),
            ),
            needsOemSpecificExplanation = true,
            sourceConfidence = GuideConfidence.TESTED,
        )

        OemFamily.SAMSUNG -> BackgroundOemGuide(
            family = family,
            title = "Samsung",
            summary = "Samsung may put infrequently used apps to sleep. If a recording stopped in " +
                "the background, add CarStalker under Never sleeping apps.",
            steps = listOf(
                step(
                    "Add CarStalker to Never sleeping apps (Settings → Battery → Background usage " +
                        "limits). Some One UI versions call it Never auto sleeping apps.",
                    "Open Never sleeping apps",
                    SettingsDestination.SAMSUNG_NEVER_SLEEPING,
                ),
            ),
            needsOemSpecificExplanation = true,
            sourceConfidence = GuideConfidence.DOCUMENTED,
        )

        OemFamily.GOOGLE -> BackgroundOemGuide(
            family = family,
            title = "Google Pixel",
            summary = "If recordings stop with the screen off, check CarStalker's Allow background " +
                "usage setting.",
            steps = listOf(
                step(
                    "Set Allow background usage to Unrestricted if recordings stop with the " +
                        "screen off.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
            ),
            needsOemSpecificExplanation = false,
            sourceConfidence = GuideConfidence.GENERIC,
        )

        OemFamily.OPPO -> BackgroundOemGuide(
            family = family,
            title = "OPPO (ColorOS)",
            summary = "Check CarStalker's battery settings for Allow background activity or " +
                "Unrestricted. Some ColorOS versions also include Auto-launch.",
            steps = listOf(
                step(
                    "Allow background activity or Unrestricted for CarStalker, where the menu " +
                        "offers it.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
                step(
                    "Allow Auto-launch for CarStalker, if ColorOS shows it.",
                ),
            ),
            needsOemSpecificExplanation = true,
            sourceConfidence = GuideConfidence.COMMUNITY,
        )

        OemFamily.ONEPLUS -> BackgroundOemGuide(
            family = family,
            title = "OnePlus (OxygenOS)",
            summary = "Check CarStalker's battery settings for Allow background activity or " +
                "Unrestricted. Some OxygenOS versions also include Auto-launch.",
            steps = listOf(
                step(
                    "Allow background activity or Unrestricted for CarStalker, where the menu " +
                        "offers it.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
                step(
                    "Allow Auto-launch for CarStalker, if OxygenOS shows it.",
                ),
            ),
            needsOemSpecificExplanation = true,
            sourceConfidence = GuideConfidence.COMMUNITY,
        )

        OemFamily.REALME -> BackgroundOemGuide(
            family = family,
            title = "Realme (realme UI)",
            summary = "Check CarStalker's battery settings for unrestricted background activity " +
                "and Auto-launch, where available.",
            steps = listOf(
                step(
                    "Allow unrestricted background activity for CarStalker, where the menu offers it.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
                step(
                    "Allow Auto-launch for CarStalker, if realme UI shows it.",
                ),
            ),
            needsOemSpecificExplanation = true,
            sourceConfidence = GuideConfidence.COMMUNITY,
        )

        OemFamily.VIVO -> BackgroundOemGuide(
            family = family,
            title = "Vivo / iQOO",
            summary = "Check Autostart and background power management, and allow CarStalker to " +
                "run in the background.",
            steps = listOf(
                step(
                    "Allow CarStalker in Autostart / background power management.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
                step(
                    "Allow background activity for CarStalker where the menu offers it.",
                ),
            ),
            needsOemSpecificExplanation = true,
            sourceConfidence = GuideConfidence.COMMUNITY,
        )

        OemFamily.HUAWEI -> BackgroundOemGuide(
            family = family,
            title = "Huawei (EMUI / HarmonyOS)",
            summary = "Huawei's App launch settings can stop background recording. Allow " +
                "Auto-launch, Secondary launch and Run in background if those controls exist.",
            steps = listOf(
                step(
                    "Open App launch → Manage manually for CarStalker, then allow Auto-launch, " +
                        "Secondary launch and Run in background where those controls exist.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
            ),
            needsOemSpecificExplanation = true,
            sourceConfidence = GuideConfidence.COMMUNITY,
        )

        OemFamily.HONOR -> BackgroundOemGuide(
            family = family,
            title = "Honor (MagicOS)",
            summary = "Honor's App launch settings can stop background recording. Check " +
                "Auto-launch and background activity if recordings stop.",
            steps = listOf(
                step(
                    "Open App launch / Manage automatically for CarStalker, then allow background " +
                        "activity and, if present, Auto-launch.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
            ),
            needsOemSpecificExplanation = true,
            sourceConfidence = GuideConfidence.COMMUNITY,
        )

        OemFamily.MOTOROLA -> BackgroundOemGuide(
            family = family,
            title = "Motorola / Lenovo",
            summary = "Motorola and Lenovo phones usually use standard Android battery settings. " +
                "Check them only if recordings stop.",
            steps = listOf(
                step(
                    "Review CarStalker's standard Android battery setting in App info.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
            ),
            needsOemSpecificExplanation = false,
            sourceConfidence = GuideConfidence.GENERIC,
        )

        OemFamily.NOTHING -> BackgroundOemGuide(
            family = family,
            title = "Nothing",
            summary = "Nothing phones use standard Android background settings. Check them only if " +
                "recordings stop.",
            steps = listOf(
                step(
                    "Review CarStalker's standard Android battery setting in App info.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
            ),
            needsOemSpecificExplanation = false,
            sourceConfidence = GuideConfidence.GENERIC,
        )

        OemFamily.SONY -> BackgroundOemGuide(
            family = family,
            title = "Sony Xperia",
            summary = "Sony phones use standard Android battery settings. Check Stamina mode only " +
                "if recordings stop.",
            steps = listOf(
                step(
                    "Review CarStalker's standard Android battery setting in App info.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
                step(
                    "Check whether Stamina mode is restricting background apps.",
                ),
            ),
            needsOemSpecificExplanation = false,
            sourceConfidence = GuideConfidence.GENERIC,
        )

        OemFamily.ASUS -> BackgroundOemGuide(
            family = family,
            title = "ASUS / ROG",
            summary = "ASUS phones usually use standard Android battery settings. Check the ASUS " +
                "battery manager only if recordings stop.",
            steps = listOf(
                step(
                    "Review CarStalker's standard Android battery setting in App info.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
                step(
                    "Check the ASUS/ROG battery manager for a background restriction on CarStalker.",
                ),
            ),
            needsOemSpecificExplanation = false,
            sourceConfidence = GuideConfidence.GENERIC,
        )

        OemFamily.HMD -> BackgroundOemGuide(
            family = family,
            title = "HMD / Nokia",
            summary = "HMD and Nokia phones use standard Android background settings. Check them " +
                "only if recordings stop.",
            steps = listOf(
                step(
                    "Review CarStalker's standard Android battery setting in App info.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
            ),
            needsOemSpecificExplanation = false,
            sourceConfidence = GuideConfidence.GENERIC,
        )

        OemFamily.TRANSSION -> BackgroundOemGuide(
            family = family,
            title = "Tecno / Infinix / itel",
            summary = "Transsion phones vary widely. Check App launch, background-running and " +
                "power-management settings if recordings stop.",
            steps = listOf(
                step(
                    "Allow CarStalker in App launch or the power manager, where those menus exist.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
                step(
                    "Allow Auto-launch or background running for CarStalker, if present.",
                ),
            ),
            needsOemSpecificExplanation = true,
            sourceConfidence = GuideConfidence.COMMUNITY,
        )

        OemFamily.ZTE -> BackgroundOemGuide(
            family = family,
            title = "ZTE / Nubia / RedMagic",
            summary = "Check Android's app battery setting first, then the OEM battery or " +
                "auto-launch manager if recordings stop.",
            steps = listOf(
                step(
                    "Review CarStalker's standard Android battery setting in App info.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
                step(
                    "Check the OEM battery or auto-launch manager for a restriction on CarStalker.",
                ),
            ),
            needsOemSpecificExplanation = true,
            sourceConfidence = GuideConfidence.COMMUNITY,
        )

        OemFamily.TCL -> BackgroundOemGuide(
            family = family,
            title = "TCL",
            summary = "TCL phones use standard Android background settings. Check them only if " +
                "recordings stop.",
            steps = listOf(
                step(
                    "Review CarStalker's standard Android battery setting in App info.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
            ),
            needsOemSpecificExplanation = false,
            sourceConfidence = GuideConfidence.GENERIC,
        )

        OemFamily.FAIRPHONE -> BackgroundOemGuide(
            family = family,
            title = "Fairphone",
            summary = "Fairphone uses standard Android background settings. Check them only if " +
                "recordings stop.",
            steps = listOf(
                step(
                    "Review CarStalker's standard Android battery setting in App info.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
            ),
            needsOemSpecificExplanation = false,
            sourceConfidence = GuideConfidence.GENERIC,
        )

        OemFamily.GENERIC -> BackgroundOemGuide(
            family = family,
            title = "Android",
            summary = "If recordings stop with the screen off, check CarStalker's background usage " +
                "setting.",
            steps = listOf(
                step(
                    "Review CarStalker's standard Android battery setting in App info.",
                    "Open app settings",
                    SettingsDestination.ANDROID_APP_INFO,
                ),
            ),
            needsOemSpecificExplanation = false,
            sourceConfidence = GuideConfidence.GENERIC,
        )
    }
}
