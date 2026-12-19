package com.happypuppy.cipherpursuit.ios

import com.badlogic.gdx.backends.iosrobovm.IOSApplication
import com.badlogic.gdx.backends.iosrobovm.IOSApplicationConfiguration
import com.badlogic.gdx.graphics.glutils.HdpiMode
import com.happypuppy.cipherpursuit.CipherPursuitGdxGame
import com.happypuppy.cipherpursuit.platform.SafeInsetsPx
import org.robovm.apple.foundation.NSAutoreleasePool
import org.robovm.apple.foundation.NSBundle
import org.robovm.apple.uikit.UIApplication
import org.robovm.objc.ObjCClass

class IOSLauncher : IOSApplication.Delegate() {
    internal var iosApplication: IOSApplication? = null
        private set

    override fun createApplication(): IOSApplication {
        val config = IOSApplicationConfiguration().apply {
            useAccelerometer = false
            useCompass = false
            useHaptics = false
            allowIpod = true
            statusBarVisible = true
            orientationPortrait = true
            orientationLandscape = false
            hdpiMode = HdpiMode.Logical
        }
        val (versionName, versionCode) = readBundleVersion()
        val bridge = IosPlatformBridge(
            appVersionName = versionName,
            appVersionCode = versionCode,
            safeInsetsProvider = { readSafeAreaInsets() },
            windowBoundsProvider = { readWindowBoundsPoints() },
        )
        return IOSApplication(CipherPursuitGdxGame(bridge = bridge), config).also {
            iosApplication = it
        }
    }

    private fun readBundleVersion(): Pair<String, Int> = try {
        val bundle = NSBundle.getMainBundle()
        val name = bundle.getInfoDictionaryObject("CFBundleShortVersionString")?.toString()?.takeIf { it.isNotBlank() } ?: "1.0.0"
        val code = bundle.getInfoDictionaryObject("CFBundleVersion")?.toString()?.toIntOrNull() ?: 1
        name to code
    } catch (_: Throwable) {
        "1.0.0" to 1
    }

    private fun readSafeAreaInsets(): SafeInsetsPx = try {
        val insets = iosApplication?.uiWindow?.safeAreaInsets
        if (insets == null) {
            SafeInsetsPx()
        } else {
            SafeInsetsPx(insets.top.toFloat(), insets.bottom.toFloat(), insets.left.toFloat(), insets.right.toFloat())
        }
    } catch (_: Throwable) {
        SafeInsetsPx()
    }

    private fun readWindowBoundsPoints(): Pair<Int, Int>? = try {
        val bounds = iosApplication?.uiWindow?.bounds ?: return null
        val w = bounds.size.width.toInt()
        val h = bounds.size.height.toInt()
        if (w > 0 && h > 0) w to h else null
    } catch (_: Throwable) {
        null
    }

    companion object {
        @JvmStatic
        fun main(argv: Array<String>) {
            val pool = NSAutoreleasePool()
            ObjCClass.getByType(IOSSceneDelegate::class.java)
            UIApplication.main<UIApplication, IOSLauncher>(argv, null, IOSLauncher::class.java)
            pool.close()
        }
    }
}
