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
    private var platformBridge: IosPlatformBridge? = null
    @Volatile
    private var cachedSafeInsets: SafeInsetsPx = SafeInsetsPx()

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
            windowWidthProvider = { readWindowWidthPoints() },
            windowHeightProvider = { readWindowHeightPoints() },
        )
        platformBridge = bridge
        return IOSApplication(CipherPursuitGdxGame(bridge = bridge), config).also {
            iosApplication = it
        }
    }

    override fun didBecomeActive(application: UIApplication) {
        super.didBecomeActive(application)
        platformBridge?.refreshSystemState()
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
            cachedSafeInsets
        } else {
            val top = insets.top.toFloat()
            val bottom = insets.bottom.toFloat()
            val left = insets.left.toFloat()
            val right = insets.right.toFloat()
            val cur = cachedSafeInsets
            if (cur.top != top || cur.bottom != bottom || cur.left != left || cur.right != right) {
                cachedSafeInsets = SafeInsetsPx(top, bottom, left, right)
            }
            cachedSafeInsets
        }
    } catch (_: Throwable) {
        cachedSafeInsets
    }

    private fun readWindowBoundsPoints(): Pair<Int, Int>? = try {
        val bounds = iosApplication?.uiWindow?.bounds ?: return null
        val w = bounds.size.width.toInt()
        val h = bounds.size.height.toInt()
        if (w > 0 && h > 0) w to h else null
    } catch (_: Throwable) {
        null
    }

    private fun readWindowWidthPoints(): Int = try {
        iosApplication?.uiWindow?.bounds?.size?.width?.toInt()?.takeIf { it > 0 } ?: 0
    } catch (_: Throwable) {
        0
    }

    private fun readWindowHeightPoints(): Int = try {
        iosApplication?.uiWindow?.bounds?.size?.height?.toInt()?.takeIf { it > 0 } ?: 0
    } catch (_: Throwable) {
        0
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
