package com.carstalker.app

import com.carstalker.app.service.GuideConfidence
import com.carstalker.app.service.OemBackgroundGuides
import com.carstalker.app.service.OemClassifier
import com.carstalker.app.service.OemFamily
import com.carstalker.app.service.SettingsDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OemClassifierTest {

    @Test
    fun `each listed manufacturer maps to its family`() {
        val cases = mapOf(
            ("Xiaomi" to "xiaomi") to OemFamily.XIAOMI,
            ("samsung" to "samsung") to OemFamily.SAMSUNG,
            ("Google" to "google") to OemFamily.GOOGLE,
            ("OPPO" to "oppo") to OemFamily.OPPO,
            ("OnePlus" to "oneplus") to OemFamily.ONEPLUS,
            ("realme" to "realme") to OemFamily.REALME,
            ("vivo" to "vivo") to OemFamily.VIVO,
            ("HUAWEI" to "huawei") to OemFamily.HUAWEI,
            ("HONOR" to "honor") to OemFamily.HONOR,
            ("motorola" to "motorola") to OemFamily.MOTOROLA,
            ("Lenovo" to "lenovo") to OemFamily.MOTOROLA,
            ("Nothing" to "nothing") to OemFamily.NOTHING,
            ("Sony" to "sony") to OemFamily.SONY,
            ("asus" to "asus") to OemFamily.ASUS,
            ("HMD Global" to "nokia") to OemFamily.HMD,
            ("TECNO" to "tecno") to OemFamily.TRANSSION,
            ("INFINIX" to "infinix") to OemFamily.TRANSSION,
            ("itel" to "itel") to OemFamily.TRANSSION,
            ("ZTE" to "zte") to OemFamily.ZTE,
            ("nubia" to "nubia") to OemFamily.ZTE,
            ("TCL" to "tcl") to OemFamily.TCL,
            ("Fairphone" to "fairphone") to OemFamily.FAIRPHONE,
        )
        cases.forEach { (device, family) ->
            assertEquals("$device should be $family", family, OemClassifier.classify(device.first, device.second))
        }
    }

    @Test
    fun `sub-brands map to their parent family`() {
        assertEquals(OemFamily.XIAOMI, OemClassifier.classify("Xiaomi", "Redmi"))
        assertEquals(OemFamily.XIAOMI, OemClassifier.classify("Xiaomi", "POCO"))
        assertEquals(OemFamily.XIAOMI, OemClassifier.classify("Xiaomi", "POCOPHONE"))
        assertEquals(OemFamily.XIAOMI, OemClassifier.classify("poco", "poco"))
        assertEquals(OemFamily.XIAOMI, OemClassifier.classify("Xiaomi", "Mi"))
        assertEquals(OemFamily.VIVO, OemClassifier.classify("vivo", "iQOO"))
        assertEquals(OemFamily.ONEPLUS, OemClassifier.classify("OnePlus", "OnePlus"))
        assertEquals(OemFamily.ONEPLUS, OemClassifier.classify("One plus", "One plus"))
        assertEquals(OemFamily.REALME, OemClassifier.classify("realme", "realme"))
    }

    @Test
    fun `honor is not classified as huawei and oneplus is not oppo`() {
        assertEquals(OemFamily.HONOR, OemClassifier.classify("HONOR", "HONOR"))
        assertEquals(OemFamily.ONEPLUS, OemClassifier.classify("OnePlus", "OnePlus"))
        assertEquals(OemFamily.OPPO, OemClassifier.classify("OPPO", "OPPO"))
    }

    @Test
    fun `mixed case and whitespace are normalised`() {
        assertEquals(OemFamily.SAMSUNG, OemClassifier.classify("  SaMsUnG ", "SAMSUNG"))
        assertEquals(OemFamily.XIAOMI, OemClassifier.classify("XIAOMI", " Redmi "))
    }

    @Test
    fun `null blank and unknown values fall back to generic`() {
        assertEquals(OemFamily.GENERIC, OemClassifier.classify(null, null))
        assertEquals(OemFamily.GENERIC, OemClassifier.classify("", "  "))
        assertEquals(OemFamily.GENERIC, OemClassifier.classify("Acme", "Acme"))
    }

    @Test
    fun `a known brand wins over an unknown manufacturer`() {
        assertEquals(OemFamily.SAMSUNG, OemClassifier.classify("Acme", "samsung"))
    }
}

class OemBackgroundGuideTest {

    @Test
    fun `every family has a guide with steps`() {
        OemFamily.entries.forEach { family ->
            val guide = OemBackgroundGuides.forFamily(family)
            assertEquals(family, guide.family)
            assertTrue("$family needs a title", guide.title.isNotBlank())
            assertTrue("$family needs a summary", guide.summary.isNotBlank())
            assertTrue("$family needs at least one step", guide.steps.isNotEmpty())
            guide.steps.forEach { step ->
                assertTrue("$family step needs text", step.text.isNotBlank())
                if (step.action != null) {
                    assertTrue(
                        "${step.text} has an action without a label",
                        !step.actionLabel.isNullOrBlank(),
                    )
                }
            }
        }
    }

    @Test
    fun `only xiaomi offers its internal components`() {
        val xiaomi = OemBackgroundGuides.forFamily(OemFamily.XIAOMI)
        assertTrue(
            xiaomi.steps.any { it.action == SettingsDestination.XIAOMI_BATTERY },
        )
        assertTrue(
            xiaomi.steps.any { it.action == SettingsDestination.XIAOMI_AUTOSTART },
        )

        OemFamily.entries
            .filter { it != OemFamily.XIAOMI }
            .forEach { family ->
                OemBackgroundGuides.forFamily(family).steps.forEach { step ->
                    assertTrue(
                        "$family must not use Xiaomi's internal components",
                        step.action != SettingsDestination.XIAOMI_BATTERY &&
                            step.action != SettingsDestination.XIAOMI_AUTOSTART,
                    )
                }
            }
    }

    @Test
    fun `only samsung offers the documented never sleeping page`() {
        assertTrue(
            OemBackgroundGuides.forFamily(OemFamily.SAMSUNG).steps.any {
                it.action == SettingsDestination.SAMSUNG_NEVER_SLEEPING
            },
        )
        OemFamily.entries
            .filter { it != OemFamily.SAMSUNG }
            .forEach { family ->
                OemBackgroundGuides.forFamily(family).steps.forEach { step ->
                    assertTrue(
                        "$family must not use Samsung's activity",
                        step.action != SettingsDestination.SAMSUNG_NEVER_SLEEPING,
                    )
                }
            }
    }

    @Test
    fun `samsung guidance is documented and xiaomi is tested`() {
        assertEquals(
            GuideConfidence.DOCUMENTED,
            OemBackgroundGuides.forFamily(OemFamily.SAMSUNG).sourceConfidence,
        )
        assertEquals(
            GuideConfidence.TESTED,
            OemBackgroundGuides.forFamily(OemFamily.XIAOMI).sourceConfidence,
        )
    }

    @Test
    fun `generic guidance never claims an OEM setting is required`() {
        val guide = OemBackgroundGuides.forFamily(OemFamily.GENERIC)
        assertFalse(guide.needsOemSpecificExplanation)
        assertTrue(
            guide.steps.all { it.action == SettingsDestination.ANDROID_APP_INFO },
        )
        assertNotNull(guide.summary)
    }
}
