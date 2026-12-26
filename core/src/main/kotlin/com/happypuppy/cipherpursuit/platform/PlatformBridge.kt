package com.happypuppy.cipherpursuit.platform

import com.happypuppy.cipherpursuit.sim.PreferencesStore

data class SafeInsetsPx(
    val top: Float = 0f,
    val bottom: Float = 0f,
    val left: Float = 0f,
    val right: Float = 0f,
)

enum class HapticKind {
    UI_TAP,
    CANNON_FIRE,
    GADGET_FIRE,
    HIT_IMPACT,
    EXPLOSION,
    RIG_DOCK,
    CIVILIAN_PENALTY,
    GAME_OVER,
}

/**
 * Pure-Kotlin platform abstraction injected from :app (Android) or :ios (MobiVM).
 */
interface PlatformBridge {
    val appVersionName: String
    val appVersionCode: Int
    val storeDisplayName: String
    val privacyPolicyUrl: String

    fun readSafeInsetsPx(): SafeInsetsPx
    fun readScreenSizePx(): Pair<Int, Int>
    fun readScreenWidthPx(): Int = readScreenSizePx().first
    fun readScreenHeightPx(): Int = readScreenSizePx().second
    fun readDensityScale(): Float // pixels per 1 dp
    fun isSystemReducedMotion(): Boolean
    fun refreshSystemState() = Unit
    fun triggerHaptic(kind: HapticKind)
    fun openPrivacyPolicy()
    fun requestStoreReview()
    fun createPreferencesStore(): PreferencesStore? = null
}

class HeadlessPlatformBridge(
    override val appVersionName: String = "1.0.0",
    override val appVersionCode: Int = 1,
    override val storeDisplayName: String = "Google Play",
    override val privacyPolicyUrl: String = "https://guyguy2.github.io/CipherPursuit/privacy.html",
    private val safeInsets: SafeInsetsPx = SafeInsetsPx(),
    private val screenSize: Pair<Int, Int> = 1080 to 2400,
    private val densityScale: Float = 2.625f,
    private val reducedMotion: Boolean = false,
) : PlatformBridge {
    override fun readSafeInsetsPx(): SafeInsetsPx = safeInsets
    override fun readScreenSizePx(): Pair<Int, Int> = screenSize
    override fun readScreenWidthPx(): Int = screenSize.first
    override fun readScreenHeightPx(): Int = screenSize.second
    override fun readDensityScale(): Float = densityScale
    override fun isSystemReducedMotion(): Boolean = reducedMotion
    override fun triggerHaptic(kind: HapticKind) = Unit
    override fun openPrivacyPolicy() = Unit
    override fun requestStoreReview() = Unit
}
