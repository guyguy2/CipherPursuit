package com.happypuppy.cipherpursuit.ios

import com.happypuppy.cipherpursuit.platform.HapticKind
import com.happypuppy.cipherpursuit.platform.PlatformBridge
import com.happypuppy.cipherpursuit.platform.SafeInsetsPx
import org.robovm.apple.dispatch.DispatchQueue
import org.robovm.apple.foundation.NSThread
import org.robovm.apple.foundation.NSURL
import org.robovm.apple.storekit.SKStoreReviewController
import org.robovm.apple.uikit.UIAccessibilityGlobals
import org.robovm.apple.uikit.UIApplication
import org.robovm.apple.uikit.UIApplicationOpenURLOptions
import org.robovm.apple.uikit.UIImpactFeedbackGenerator
import org.robovm.apple.uikit.UIImpactFeedbackStyle
import org.robovm.apple.uikit.UIScreen
import org.robovm.objc.block.VoidBooleanBlock

class IosPlatformBridge(
    override val appVersionName: String,
    override val appVersionCode: Int,
    private val safeInsetsProvider: () -> SafeInsetsPx,
) : PlatformBridge {

    private val lightGen by lazy { UIImpactFeedbackGenerator(UIImpactFeedbackStyle.Light) }
    private val mediumGen by lazy { UIImpactFeedbackGenerator(UIImpactFeedbackStyle.Medium) }
    private val heavyGen by lazy { UIImpactFeedbackGenerator(UIImpactFeedbackStyle.Heavy) }

    override val storeDisplayName: String = "App Store"
    override val privacyPolicyUrl: String = "https://guyguy2.github.io/CipherPursuit/privacy.html"

    override fun readSafeInsetsPx(): SafeInsetsPx = safeInsetsProvider()

    override fun readScreenSizePx(): Pair<Int, Int> {
        val bounds = UIScreen.getMainScreen().bounds
        val w = bounds.size.width.toInt().coerceAtLeast(1)
        val h = bounds.size.height.toInt().coerceAtLeast(1)
        return w to h
    }

    override fun readDensityScale(): Float = 1f // Logical points mode matches readScreenSizePx

    override fun isSystemReducedMotion(): Boolean = try {
        UIAccessibilityGlobals.isReduceMotionEnabled()
    } catch (_: Throwable) {
        false
    }

    override fun triggerHaptic(kind: HapticKind) {
        runOnMainThread {
            try {
                when (kind) {
                    HapticKind.UI_TAP, HapticKind.CANNON_FIRE -> lightGen.impactOccurred()
                    HapticKind.GADGET_FIRE, HapticKind.HIT_IMPACT, HapticKind.RIG_DOCK -> mediumGen.impactOccurred()
                    HapticKind.EXPLOSION, HapticKind.CIVILIAN_PENALTY, HapticKind.GAME_OVER -> heavyGen.impactOccurred()
                }
            } catch (_: Throwable) {
                // Best effort on simulator / unsupported hardware.
            }
        }
    }

    override fun openPrivacyPolicy() {
        runOnMainThread {
            try {
                UIApplication.getSharedApplication().openURL(
                    NSURL(privacyPolicyUrl),
                    UIApplicationOpenURLOptions(),
                    VoidBooleanBlock { },
                )
            } catch (_: Throwable) {
                // Ignore
            }
        }
    }

    override fun requestStoreReview() {
        runOnMainThread {
            try {
                if (APPLE_APP_ID.isNotBlank()) {
                    UIApplication.getSharedApplication().openURL(
                        NSURL("https://apps.apple.com/app/id$APPLE_APP_ID?action=write-review"),
                        UIApplicationOpenURLOptions(),
                        VoidBooleanBlock { },
                    )
                } else {
                    @Suppress("DEPRECATION")
                    SKStoreReviewController.requestReview()
                }
            } catch (_: Throwable) {
                // Best effort
            }
        }
    }

    private fun runOnMainThread(block: () -> Unit) {
        if (NSThread.isCurrentThreadMainThread()) {
            block()
        } else {
            DispatchQueue.getMainQueue().async { block() }
        }
    }

    companion object {
        private const val APPLE_APP_ID = ""
    }
}
