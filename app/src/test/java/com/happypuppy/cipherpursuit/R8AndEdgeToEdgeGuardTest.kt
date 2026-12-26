package com.happypuppy.cipherpursuit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class R8AndEdgeToEdgeGuardTest {

    private fun resolveAppDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "proguard-rules.pro").exists()) cwd else File(cwd, "app")
    }

    @Test
    fun manifestHasZeroInternetPermissionAndLocksPortrait() {
        val manifestXml = File(resolveAppDir(), "src/main/AndroidManifest.xml").readText()
        assertFalse(
            "Offline-first game must not request INTERNET permission",
            manifestXml.contains("android.permission.INTERNET"),
        )
        assertTrue(
            "Manifest must specify portrait screenOrientation",
            manifestXml.contains("android:screenOrientation=\"portrait\""),
        )
        assertTrue(
            "Manifest must declare android:appCategory=\"game\" for Android 16 large-screen orientation exemption",
            manifestXml.contains("android:appCategory=\"game\""),
        )
        val configMatch = Regex("""android:configChanges="([^"]+)"""").find(manifestXml)
        assertTrue("Manifest must declare android:configChanges", configMatch != null)
        val flags = configMatch!!.groupValues[1].split("|").map { it.trim() }.toSet()
        assertTrue("configChanges must include smallestScreenSize", "smallestScreenSize" in flags)
        assertTrue("configChanges must include uiMode", "uiMode" in flags)
        assertTrue("configChanges must include density", "density" in flags)
    }

    @Test
    fun androidLauncherRegistersInsetsBeforeInitializeWithoutGlThreadViewAccess() {
        val launcherSrc = File(
            resolveAppDir(),
            "src/main/java/com/happypuppy/cipherpursuit/AndroidLauncher.kt",
        ).readText()
        val listenerIdx = launcherSrc.indexOf("setOnApplyWindowInsetsListener")
        val initIdx = launcherSrc.indexOf("initialize(")
        assertTrue("AndroidLauncher must register setOnApplyWindowInsetsListener", listenerIdx >= 0)
        assertTrue("AndroidLauncher must call initialize(", initIdx >= 0)
        assertTrue(
            "setOnApplyWindowInsetsListener must be attached before initialize(...) to avoid GL-thread View reads",
            listenerIdx < initIdx,
        )
        val providerLine = launcherSrc.substringAfter("safeInsetsProvider").substringBefore(")")
        assertFalse(
            "safeInsetsProvider must read cachedInsets only, never call readWindowInsetsCompat on GL thread",
            providerLine.contains("readWindowInsetsCompat"),
        )
    }

    @Test
    fun proguardRulesAvoidBlanketLibgdxKeepWildcards() {
        val proguardRules = File(resolveAppDir(), "proguard-rules.pro").readText()
        val activeLines = proguardRules.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .joinToString("\n")

        assertFalse(activeLines.contains("com.badlogic.gdx.backends.android.**"))
        assertFalse(activeLines.contains("com.badlogic.gdx.graphics.**"))
        assertFalse(activeLines.contains("com.badlogic.gdx.utils.**"))
        assertFalse(activeLines.contains("-dontwarn com.badlogic.gdx.**"))
        assertTrue(
            activeLines.contains("-keepclasseswithmembernames,includedescriptorclasses") &&
                activeLines.contains("native <methods>;"),
        )
    }

    @Test
    fun api28AndApi35StylesEnforceEdgeToEdgeAndCutoutContract() {
        val appDir = resolveAppDir()
        val stylesV28 = File(appDir, "src/main/res/values-v28/styles.xml")
        assertTrue("values-v28/styles.xml must exist", stylesV28.exists())
        assertTrue(stylesV28.readText().contains("shortEdges"))

        val stylesV35 = File(appDir, "src/main/res/values-v35/styles.xml")
        assertTrue("values-v35/styles.xml must exist", stylesV35.exists())
        val v35Xml = stylesV35.readText()
        assertTrue(v35Xml.contains("Theme.CipherPursuit"))
        assertTrue(v35Xml.contains("android:windowBackground"))
        assertTrue(v35Xml.contains("always"))
        assertFalse(v35Xml.contains("android:statusBarColor"))
        assertFalse(v35Xml.contains("android:navigationBarColor"))
    }

    @Test
    fun playStoreLinksUseExpectedPackageFormat() {
        assertEquals(
            "market://details?id=com.happypuppy.cipherpursuit",
            AndroidPlatformBridge.playStoreMarketUri("com.happypuppy.cipherpursuit"),
        )
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.happypuppy.cipherpursuit",
            AndroidPlatformBridge.playStoreWebUrl("com.happypuppy.cipherpursuit"),
        )
    }
}
