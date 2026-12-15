package com.happypuppy.cipherpursuit

import com.happypuppy.cipherpursuit.render.PursuitSprites
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AndroidSplashContractTest {

    private fun resolveAppDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "src/main/res").exists()) cwd else File(cwd, "app")
    }

    @Test
    fun splashThemeResourcesAndBrandAssetsMatchCanvasContract() {
        val appDir = resolveAppDir()
        val colorsXml = File(appDir, "src/main/res/values/colors.xml").readText()
        val stylesXml = File(appDir, "src/main/res/values/styles.xml").readText()
        val stylesV31Xml = File(appDir, "src/main/res/values-v31/styles.xml").readText()
        val manifestXml = File(appDir, "src/main/AndroidManifest.xml").readText()
        val splashIcon = File(appDir, "src/main/res/drawable/ic_splash.xml")
        val splashBranding = File(appDir, "src/main/res/drawable-xxxhdpi/splash_branding_happy_puppy.webp")
        val splashBrandingNight = File(appDir, "src/main/res/drawable-night-xxxhdpi/splash_branding_happy_puppy.webp")
        val studioLogo = File(appDir, "src/main/assets/images/happy_puppy_logo.png")

        assertTrue("colors.xml must pin #0B1020", colorsXml.contains("#0B1020", ignoreCase = true))
        assertTrue(stylesXml.contains("Theme.CipherPursuit"))
        assertTrue(stylesXml.contains("Theme.CipherPursuit.Starting"))
        assertTrue(stylesXml.contains("Theme.SplashScreen"))
        assertTrue(stylesXml.contains("windowSplashScreenBackground"))
        assertTrue(stylesXml.contains("windowSplashScreenAnimatedIcon"))
        assertTrue(stylesXml.contains("postSplashScreenTheme"))

        assertTrue(stylesV31Xml.contains("Theme.CipherPursuit.Starting"))
        assertTrue(stylesV31Xml.contains("windowSplashScreenBrandingImage"))
        assertTrue(manifestXml.contains("@style/Theme.CipherPursuit"))
        assertTrue(manifestXml.contains("@style/Theme.CipherPursuit.Starting"))

        assertTrue(splashIcon.exists() && splashIcon.length() > 0L)
        assertTrue(splashBranding.exists() && splashBranding.length() > 0L)
        assertTrue(splashBrandingNight.exists() && splashBrandingNight.length() > 0L)
        assertTrue(studioLogo.exists() && studioLogo.length() > 0L)
        assertEquals(1_200L, AndroidLauncher.SPLASH_MAX_HOLD_MS)
    }

    @Test
    fun allRequiredAssetsExistInSharedAssetRoot() {
        val assetsDir = File(resolveAppDir(), "src/main/assets")
        for (relPath in PursuitSprites.REQUIRED_ASSETS) {
            val f = File(assetsDir, relPath)
            assertTrue("Missing asset: $relPath", f.exists() && f.length() > 0L)
        }
    }
}
