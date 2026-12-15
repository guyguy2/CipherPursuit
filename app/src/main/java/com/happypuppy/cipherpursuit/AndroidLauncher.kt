package com.happypuppy.cipherpursuit

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowInsets
import android.view.WindowManager
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.happypuppy.cipherpursuit.platform.SafeInsetsPx

class AndroidLauncher : AndroidApplication() {
    @Volatile
    private var cachedInsets: SafeInsetsPx = SafeInsetsPx()

    @Volatile
    private var hasAppliedInsets: Boolean = false

    @Volatile
    private var firstFrameRendered: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        val splashStartMs = SystemClock.uptimeMillis()
        splashScreen.setKeepOnScreenCondition {
            !firstFrameRendered && (SystemClock.uptimeMillis() - splashStartMs) < SPLASH_MAX_HOLD_MS
        }
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                @Suppress("DEPRECATION")
                window.setDecorFitsSystemWindows(false)
            }
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = Color.TRANSPARENT
        }

        val config = AndroidApplicationConfiguration().apply {
            useAccelerometer = false
            useCompass = false
            useImmersiveMode = false
        }

        val bridge = AndroidPlatformBridge(
            activity = this,
            safeInsetsProvider = {
                if (hasAppliedInsets) cachedInsets else AndroidPlatformBridge.readWindowInsetsCompat(this)
            },
        )

        initialize(
            CipherPursuitGdxGame(
                bridge = bridge,
                onFirstFrameRendered = { firstFrameRendered = true },
            ),
            config,
        )

        val decorView = window.decorView
        decorView.setOnApplyWindowInsetsListener { view, windowInsets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val i = windowInsets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                cachedInsets = SafeInsetsPx(i.top.toFloat(), i.bottom.toFloat(), i.left.toFloat(), i.right.toFloat())
            } else {
                @Suppress("DEPRECATION")
                cachedInsets = SafeInsetsPx(
                    top = windowInsets.systemWindowInsetTop.toFloat(),
                    bottom = windowInsets.systemWindowInsetBottom.toFloat(),
                    left = windowInsets.systemWindowInsetLeft.toFloat(),
                    right = windowInsets.systemWindowInsetRight.toFloat(),
                )
            }
            hasAppliedInsets = true
            view.onApplyWindowInsets(windowInsets)
        }
        decorView.requestApplyInsets()
    }

    companion object {
        const val SPLASH_MAX_HOLD_MS = 1_200L
    }
}
