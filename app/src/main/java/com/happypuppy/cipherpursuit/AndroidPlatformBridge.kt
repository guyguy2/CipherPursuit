package com.happypuppy.cipherpursuit

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.WindowInsets
import com.happypuppy.cipherpursuit.platform.HapticKind
import com.happypuppy.cipherpursuit.platform.PlatformBridge
import com.happypuppy.cipherpursuit.platform.SafeInsetsPx

class AndroidPlatformBridge(
    private val activity: Activity,
    private val safeInsetsProvider: () -> SafeInsetsPx,
) : PlatformBridge {

    private val appContext: Context = activity.applicationContext

    @Volatile
    private var cachedSystemReducedMotion: Boolean = querySystemReducedMotion()

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator?.takeIf { it.hasVibrator() }
        } else {
            @Suppress("DEPRECATION")
            (appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)?.takeIf { it.hasVibrator() }
        }
    } catch (_: Throwable) {
        null
    }

    override val appVersionName: String = BuildConfig.VERSION_NAME
    override val appVersionCode: Int = BuildConfig.VERSION_CODE
    override val storeDisplayName: String = "Google Play"
    override val privacyPolicyUrl: String = PRIVACY_POLICY_URL

    override fun readSafeInsetsPx(): SafeInsetsPx = safeInsetsProvider()

    override fun readScreenSizePx(): Pair<Int, Int> {
        val dm = appContext.resources.displayMetrics
        return dm.widthPixels.coerceAtLeast(1) to dm.heightPixels.coerceAtLeast(1)
    }

    override fun readScreenWidthPx(): Int =
        appContext.resources.displayMetrics.widthPixels.coerceAtLeast(1)

    override fun readScreenHeightPx(): Int =
        appContext.resources.displayMetrics.heightPixels.coerceAtLeast(1)

    override fun readDensityScale(): Float =
        appContext.resources.displayMetrics.density.coerceAtLeast(1f)

    override fun isSystemReducedMotion(): Boolean = cachedSystemReducedMotion

    override fun refreshSystemState() {
        cachedSystemReducedMotion = querySystemReducedMotion()
    }

    private fun querySystemReducedMotion(): Boolean {
        val scale = try {
            Settings.Global.getFloat(
                appContext.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f,
            )
        } catch (_: Throwable) {
            1.0f
        }
        return scale == 0f
    }

    override fun triggerHaptic(kind: HapticKind) {
        val vib = vibrator ?: return
        val (durationMs, amplitude) = when (kind) {
            HapticKind.UI_TAP -> 12L to 80
            HapticKind.CANNON_FIRE -> 6L to 40
            HapticKind.GADGET_FIRE -> 22L to 150
            HapticKind.HIT_IMPACT -> 24L to 160
            HapticKind.EXPLOSION -> 38L to 210
            HapticKind.RIG_DOCK -> 32L to 180
            HapticKind.CIVILIAN_PENALTY -> 45L to 220
            HapticKind.GAME_OVER -> 60L to 255
        }
        try {
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        } catch (_: Throwable) {
            // Ignore hardware/permission vibration failures.
        }
    }

    override fun openPrivacyPolicy() {
        activity.runOnUiThread {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(privacyPolicyUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                activity.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                // Best effort when no browser installed.
            }
        }
    }

    override fun requestStoreReview() {
        activity.runOnUiThread {
            val pkg = appContext.packageName
            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse(playStoreMarketUri(pkg))).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                activity.startActivity(marketIntent)
            } catch (_: ActivityNotFoundException) {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(playStoreWebUrl(pkg))).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    activity.startActivity(webIntent)
                } catch (_: ActivityNotFoundException) {
                    // Best effort.
                }
            }
        }
    }

    companion object {
        const val PRIVACY_POLICY_URL = "https://guyguy2.github.io/CipherPursuit/privacy.html"

        fun readWindowInsetsCompat(activity: Activity): SafeInsetsPx {
            val rootInsets = activity.window?.decorView?.rootWindowInsets ?: return SafeInsetsPx()
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val i = rootInsets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                SafeInsetsPx(i.top.toFloat(), i.bottom.toFloat(), i.left.toFloat(), i.right.toFloat())
            } else {
                @Suppress("DEPRECATION")
                SafeInsetsPx(
                    top = rootInsets.systemWindowInsetTop.toFloat(),
                    bottom = rootInsets.systemWindowInsetBottom.toFloat(),
                    left = rootInsets.systemWindowInsetLeft.toFloat(),
                    right = rootInsets.systemWindowInsetRight.toFloat(),
                )
            }
        }

        fun playStoreMarketUri(packageName: String): String =
            "market://details?id=$packageName"

        fun playStoreWebUrl(packageName: String): String =
            "https://play.google.com/store/apps/details?id=$packageName"
    }
}
