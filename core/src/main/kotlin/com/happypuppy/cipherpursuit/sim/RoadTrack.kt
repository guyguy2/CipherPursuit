package com.happypuppy.cipherpursuit.sim

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class RoadSample {
    var centerOffsetX: Float = 0f
    var halfWidth: Float = 156f
    var biome: Biome = Biome.METRO_EXPRESSWAY
    var surface: RoadSurface = RoadSurface.ASPHALT
    var isIceZone: Boolean = false
    var isBoathouseGate: Boolean = false
    var isWaterChannel: Boolean = false

    var forkActive: Boolean = false
    var forkProgress: Float = 0f
    var forkSeparation: Float = 0f
    var leftCenterX: Float = 0f
    var leftHalfWidth: Float = 56f
    var leftBiome: Biome = Biome.METRO_EXPRESSWAY
    var leftIsWater: Boolean = false
    var rightCenterX: Float = 0f
    var rightHalfWidth: Float = 56f
    var rightBiome: Biome = Biome.METRO_EXPRESSWAY
    var rightIsWater: Boolean = false
    var dividerHalfWidth: Float = DIVIDER_HALF_WIDTH

    fun effectiveHalfWidthAt(localX: Float): Float {
        if (!forkActive || forkProgress <= 0.05f) return halfWidth
        return if (localX < centerOffsetX) leftHalfWidth else rightHalfWidth
    }

    fun effectiveCenterAt(localX: Float): Float {
        if (!forkActive || forkProgress <= 0.05f) return centerOffsetX
        return if (localX < centerOffsetX) leftCenterX else rightCenterX
    }

    companion object {
        const val DIVIDER_HALF_WIDTH = 18f
        const val BRANCH_HALF_WIDTH = 62f
    }
}

enum class ForkBranchChoice {
    NONE,
    LEFT,
    RIGHT,
}

data class EndlessSegment(
    val startDist: Float,
    val endDist: Float,
    val biome: Biome,
    val isWaterChannel: Boolean,
    val hasForkAtEnd: Boolean,
    val leftForkBiome: Biome,
    val rightForkBiome: Biome,
    val leftForkWater: Boolean,
    val rightForkWater: Boolean,
    var chosenBranch: ForkBranchChoice = ForkBranchChoice.NONE,
)

/**
 * Pure-Kotlin spline road generator supporting:
 * - Centered 540 u play corridor (`localX in -270..+270`)
 * - 4 Biomes with asphalt, dirt shoulders, ice sheets, bridges, boathouse gates, and water channels
 * - Contract re-merging forks and Endless biome-locking forks (with guaranteed exit boathouses)
 */
class RoadTrack {
    var gameMode: GameMode = GameMode.CONTRACT
        private set
    var contract: ContractSpec? = null
        private set

    private val endlessSegments = ArrayList<EndlessSegment>(16)
    private var rng = DeterministicRng()
    private val probeSample = RoadSample()
    private val forkSample = RoadSample()
    private val fallbackEndlessSegment = EndlessSegment(
        0f, 2000f, Biome.METRO_EXPRESSWAY, false, true,
        Biome.CANYON_SWITCHBACKS, Biome.COASTAL_CAUSEWAY, false, true,
    )

    // Contract fork coordinates
    var contractForkStartDist: Float = -1f
        private set
    var contractForkEndDist: Float = -1f
        private set
    var contractWaterStartDist: Float = -1f
        private set
    var contractWaterEndDist: Float = -1f
        private set

    fun configureContract(spec: ContractSpec) {
        gameMode = GameMode.CONTRACT
        contract = spec
        endlessSegments.clear()
        rng.reseed(0xC047A000L + spec.id * 997L)

        if (spec.hasFork) {
            contractForkStartDist = spec.targetDistance * 0.34f
            contractForkEndDist = contractForkStartDist + FORK_SPLIT_LEN + CONTRACT_FORK_HOLD_LEN + FORK_MERGE_LEN
        } else {
            contractForkStartDist = -1f
            contractForkEndDist = -1f
        }

        if (spec.hasWaterSection) {
            contractWaterStartDist = when (spec.id) {
                10 -> 1800f
                11 -> 900f
                else -> spec.targetDistance * 0.42f
            }
            contractWaterEndDist = if (spec.id == 12) {
                spec.targetDistance + 4000f // Finale ends in water vs Typhoon Boss
            } else if (spec.id == 10) {
                spec.targetDistance - 1200f // Contract 10 demonstrates exit boathouse back to road
            } else {
                spec.targetDistance + 4000f
            }
        } else {
            contractWaterStartDist = -1f
            contractWaterEndDist = -1f
        }
    }

    fun configureEndless(seed: Long, startBiome: Biome = Biome.METRO_EXPRESSWAY) {
        gameMode = GameMode.ENDLESS
        contract = null
        contractForkStartDist = -1f
        contractForkEndDist = -1f
        contractWaterStartDist = -1f
        contractWaterEndDist = -1f
        endlessSegments.clear()
        rng.reseed(seed)

        val segLen = 2000f
        val leftBiome = pickNextBiome(startBiome, preferWater = false)
        val rightBiome = pickNextBiome(startBiome, preferWater = true)
        endlessSegments.add(
            EndlessSegment(
                startDist = 0f,
                endDist = segLen,
                biome = startBiome,
                isWaterChannel = false,
                hasForkAtEnd = true,
                leftForkBiome = leftBiome,
                rightForkBiome = rightBiome,
                leftForkWater = false,
                rightForkWater = (rightBiome == Biome.COASTAL_CAUSEWAY),
            ),
        )
    }

    private fun pickNextBiome(current: Biome, preferWater: Boolean): Biome {
        if (preferWater && current != Biome.COASTAL_CAUSEWAY) return Biome.COASTAL_CAUSEWAY
        val all = Biome.entries
        val idx = (all.indexOf(current) + 1 + rng.nextInt(all.size - 1)) % all.size
        return all[idx]
    }

    /**
     * Ensures endless segments are generated ahead of [worldDist] and commits branch choices
     * once the player passes the fork commit distance.
     */
    fun updateEndlessProgress(worldDist: Float, playerLocalX: Float) {
        if (gameMode != GameMode.ENDLESS || endlessSegments.isEmpty()) return

        while (endlessSegments.last().endDist < worldDist + 3200f) {
            val prev = endlessSegments.last()
            val chosen = if (prev.chosenBranch != ForkBranchChoice.NONE) {
                prev.chosenBranch
            } else {
                // Default straight-ish choice if generating well ahead
                ForkBranchChoice.LEFT
            }
            val nextBiome = if (chosen == ForkBranchChoice.RIGHT) prev.rightForkBiome else prev.leftForkBiome
            val nextWater = if (prev.isWaterChannel) {
                // Water segment always transitions back to land via exit boathouse
                false
            } else {
                if (chosen == ForkBranchChoice.RIGHT) prev.rightForkWater else prev.leftForkWater
            }
            val segLen = if (nextWater) 1800f else 1900f + rng.nextInt(4) * 120f
            val lBiome = if (nextWater) Biome.METRO_EXPRESSWAY else pickNextBiome(nextBiome, preferWater = false)
            val rBiome = if (nextWater) Biome.CANYON_SWITCHBACKS else pickNextBiome(nextBiome, preferWater = true)
            endlessSegments.add(
                EndlessSegment(
                    startDist = prev.endDist,
                    endDist = prev.endDist + segLen,
                    biome = nextBiome,
                    isWaterChannel = nextWater,
                    hasForkAtEnd = !nextWater, // Water segments end in exit boathouse rather than fork
                    leftForkBiome = lBiome,
                    rightForkBiome = rBiome,
                    leftForkWater = false,
                    rightForkWater = (!nextWater && rBiome == Biome.COASTAL_CAUSEWAY),
                ),
            )
        }

        // Lock active branch if player just crossed a fork decision point
        for (i in 0 until endlessSegments.size) {
            val seg = endlessSegments[i]
            if (seg.hasForkAtEnd && seg.chosenBranch == ForkBranchChoice.NONE) {
                val forkApex = seg.endDist - 120f
                if (worldDist >= forkApex) {
                    sampleAt(forkApex - 20f, forkSample)
                    seg.chosenBranch = if (playerLocalX < forkSample.centerOffsetX) {
                        ForkBranchChoice.LEFT
                    } else {
                        ForkBranchChoice.RIGHT
                    }
                    // Update the following segment if already pre-generated
                    if (i + 1 < endlessSegments.size) {
                        val next = endlessSegments[i + 1]
                        val targetBiome = if (seg.chosenBranch == ForkBranchChoice.RIGHT) {
                            seg.rightForkBiome
                        } else {
                            seg.leftForkBiome
                        }
                        val targetWater = if (seg.chosenBranch == ForkBranchChoice.RIGHT) {
                            seg.rightForkWater
                        } else {
                            seg.leftForkWater
                        }
                        endlessSegments[i + 1] = next.copy(
                            biome = targetBiome,
                            isWaterChannel = targetWater,
                            hasForkAtEnd = !targetWater,
                        )
                    }
                }
            }
        }
    }

    fun selectEndlessBranch(worldDist: Float, branch: ForkBranchChoice) {
        if (gameMode != GameMode.ENDLESS) return
        for (i in endlessSegments.indices) {
            val seg = endlessSegments[i]
            if (worldDist in seg.startDist..seg.endDist && seg.hasForkAtEnd) {
                seg.chosenBranch = branch
                if (i + 1 < endlessSegments.size) {
                    val next = endlessSegments[i + 1]
                    val targetBiome = if (branch == ForkBranchChoice.RIGHT) seg.rightForkBiome else seg.leftForkBiome
                    val targetWater = if (branch == ForkBranchChoice.RIGHT) seg.rightForkWater else seg.leftForkWater
                    endlessSegments[i + 1] = next.copy(
                        biome = targetBiome,
                        isWaterChannel = targetWater,
                        hasForkAtEnd = !targetWater,
                    )
                }
                break
            }
        }
    }

    fun sampleAt(worldDist: Float, out: RoadSample) {
        val d = worldDist.coerceAtLeast(0f)
        if (gameMode == GameMode.CONTRACT) {
            sampleContractAt(d, out)
        } else {
            sampleEndlessAt(d, out)
        }
    }

    private fun sampleContractAt(d: Float, out: RoadSample) {
        val spec = contract
        val biome = spec?.biome ?: Biome.METRO_EXPRESSWAY
        val inWater = contractWaterStartDist >= 0f && d in contractWaterStartDist..contractWaterEndDist
        val entryGate = contractWaterStartDist >= 0f && abs(d - contractWaterStartDist) <= BOATHOUSE_GATE_HALF_LEN
        val exitGate = contractWaterStartDist >= 0f &&
            contractWaterEndDist < (spec?.targetDistance ?: 99999f) &&
            abs(d - contractWaterEndDist) <= BOATHOUSE_GATE_HALF_LEN

        val curveAmp = when (biome) {
            Biome.METRO_EXPRESSWAY -> 54f
            Biome.CANYON_SWITCHBACKS -> 96f
            Biome.ALPINE_ICE_PASS -> 82f
            Biome.COASTAL_CAUSEWAY -> if (inWater) 66f else 60f
        }
        val curveFreq = when (biome) {
            Biome.METRO_EXPRESSWAY -> 0.0011f
            Biome.CANYON_SWITCHBACKS -> 0.0021f
            Biome.ALPINE_ICE_PASS -> 0.0017f
            Biome.COASTAL_CAUSEWAY -> 0.0013f
        }
        // Keep spawn straight for first 450 u and near boss finish
        val fadeIn = (d / 450f).coerceIn(0f, 1f)
        var centerX = (sin(d * curveFreq) * 0.7f + sin(d * curveFreq * 0.43f + 0.9f) * 0.3f) * curveAmp * fadeIn
        centerX = centerX.coerceIn(-125f, 125f)

        val iceBand = biome == Biome.ALPINE_ICE_PASS && !inWater && (
            ((d % 1600f) in 520f..1060f) && d > 500f
            )

        out.biome = biome
        out.isWaterChannel = inWater
        out.isBoathouseGate = entryGate || exitGate
        out.isIceZone = iceBand
        out.halfWidth = when {
            out.isBoathouseGate -> 92f
            inWater -> 184f
            else -> biome.baseHalfWidth
        }
        out.surface = when {
            out.isBoathouseGate -> RoadSurface.BOATHOUSE_GATE
            inWater -> RoadSurface.WATER_CHANNEL
            iceBand -> RoadSurface.ICE_SHEET
            biome == Biome.COASTAL_CAUSEWAY -> RoadSurface.BRIDGE_DECK
            else -> RoadSurface.ASPHALT
        }
        out.centerOffsetX = centerX

        // Contract re-merging fork
        if (contractForkStartDist >= 0f && d in contractForkStartDist..contractForkEndDist) {
            val local = d - contractForkStartDist
            val splitEnd = FORK_SPLIT_LEN
            val holdEnd = splitEnd + CONTRACT_FORK_HOLD_LEN
            val mergeEnd = holdEnd + FORK_MERGE_LEN
            val progress = when {
                local < splitEnd -> smoothStep(local / splitEnd)
                local < holdEnd -> 1f
                else -> 1f - smoothStep((local - holdEnd) / (mergeEnd - holdEnd))
            }
            // Dampen spine curve during fork so both branches stay inside corridor [-270..270]
            out.centerOffsetX = centerX * (1f - 0.65f * progress)
            val baseSep = out.halfWidth * 0.5f
            val targetSep = RoadSample.BRANCH_HALF_WIDTH + RoadSample.DIVIDER_HALF_WIDTH
            val sep = lerp(baseSep, targetSep, progress)
            out.forkActive = progress > 0.02f
            out.forkProgress = progress
            out.forkSeparation = sep
            out.leftCenterX = out.centerOffsetX - sep
            out.rightCenterX = out.centerOffsetX + sep
            out.leftHalfWidth = lerp(out.halfWidth * 0.5f, RoadSample.BRANCH_HALF_WIDTH, progress)
            out.rightHalfWidth = lerp(out.halfWidth * 0.5f, RoadSample.BRANCH_HALF_WIDTH, progress)
            out.leftBiome = biome
            out.rightBiome = biome
            out.leftIsWater = inWater
            out.rightIsWater = inWater
            val gap = (out.rightCenterX - out.rightHalfWidth) - (out.leftCenterX + out.leftHalfWidth)
            out.dividerHalfWidth = (gap * 0.5f).coerceAtLeast(0f)
        } else {
            out.forkActive = false
            out.forkProgress = 0f
            out.forkSeparation = 0f
            out.leftCenterX = out.centerOffsetX
            out.rightCenterX = out.centerOffsetX
            out.leftHalfWidth = out.halfWidth
            out.rightHalfWidth = out.halfWidth
            out.leftBiome = biome
            out.rightBiome = biome
            out.leftIsWater = inWater
            out.rightIsWater = inWater
            out.dividerHalfWidth = 0f
        }
    }

    private fun sampleEndlessAt(d: Float, out: RoadSample) {
        var segIdx = endlessSegments.indexOfFirst { d >= it.startDist && d < it.endDist }
        val seg = if (segIdx >= 0) {
            endlessSegments[segIdx]
        } else {
            segIdx = endlessSegments.lastIndex
            if (endlessSegments.isNotEmpty()) endlessSegments.last() else fallbackEndlessSegment
        }
        val prevSeg = if (segIdx > 0) endlessSegments[segIdx - 1] else null
        val segProgress = ((d - seg.startDist) / (seg.endDist - seg.startDist).coerceAtLeast(1f)).coerceIn(0f, 1f)
        val biome = seg.biome
        val inWater = seg.isWaterChannel
        val entryGate = inWater && abs(d - seg.startDist) <= BOATHOUSE_GATE_HALF_LEN
        val exitGate = inWater && abs(d - seg.endDist) <= BOATHOUSE_GATE_HALF_LEN

        val fadeIn = (d / 450f).coerceIn(0f, 1f)
        val curveAmp = when (biome) {
            Biome.METRO_EXPRESSWAY -> 58f
            Biome.CANYON_SWITCHBACKS -> 94f
            Biome.ALPINE_ICE_PASS -> 80f
            Biome.COASTAL_CAUSEWAY -> 64f
        }
        val curveFreq = when (biome) {
            Biome.METRO_EXPRESSWAY -> 0.0012f
            Biome.CANYON_SWITCHBACKS -> 0.0020f
            Biome.ALPINE_ICE_PASS -> 0.0016f
            Biome.COASTAL_CAUSEWAY -> 0.0013f
        }
        var centerX = sin(d * curveFreq) * curveAmp * fadeIn
        centerX = centerX.coerceIn(-120f, 120f)

        val iceBand = biome == Biome.ALPINE_ICE_PASS && !inWater && (segProgress in 0.25f..0.72f)

        out.biome = biome
        out.isWaterChannel = inWater
        out.isBoathouseGate = entryGate || exitGate
        out.isIceZone = iceBand
        var baseHalfW = when {
            out.isBoathouseGate -> 92f
            inWater -> 184f
            else -> biome.baseHalfWidth
        }

        // Smoothly widen & re-center from the chosen branch at segment start (zero seam jump)
        val distIntoSeg = d - seg.startDist
        if (prevSeg != null && prevSeg.hasForkAtEnd && distIntoSeg < FORK_MERGE_LEN) {
            val mergeT = smoothStep(distIntoSeg / FORK_MERGE_LEN)
            val branchSign = if (prevSeg.chosenBranch == ForkBranchChoice.RIGHT) 1f else -1f
            val startSep = branchSign * (RoadSample.BRANCH_HALF_WIDTH + RoadSample.DIVIDER_HALF_WIDTH)
            val prevEndSpine = sin(seg.startDist * 0.0012f) * 30f
            val startCenter = prevEndSpine + startSep
            centerX = lerp(startCenter, centerX, mergeT)
            baseHalfW = lerp(RoadSample.BRANCH_HALF_WIDTH, baseHalfW, mergeT)
        }

        out.halfWidth = baseHalfW
        out.surface = when {
            out.isBoathouseGate -> RoadSurface.BOATHOUSE_GATE
            inWater -> RoadSurface.WATER_CHANNEL
            iceBand -> RoadSurface.ICE_SHEET
            biome == Biome.COASTAL_CAUSEWAY -> RoadSurface.BRIDGE_DECK
            else -> RoadSurface.ASPHALT
        }
        out.centerOffsetX = centerX

        val forkWindowStart = seg.endDist - FORK_SPLIT_LEN
        if (seg.hasForkAtEnd && d >= forkWindowStart) {
            val t = ((d - forkWindowStart) / FORK_SPLIT_LEN).coerceIn(0f, 1f)
            val progress = smoothStep(t)
            out.centerOffsetX = centerX * (1f - 0.7f * progress)
            val baseSep = out.halfWidth * 0.5f
            val targetSep = RoadSample.BRANCH_HALF_WIDTH + RoadSample.DIVIDER_HALF_WIDTH
            val sep = lerp(baseSep, targetSep, progress)
            out.forkActive = progress > 0.02f
            out.forkProgress = progress
            out.forkSeparation = sep
            out.leftCenterX = out.centerOffsetX - sep
            out.rightCenterX = out.centerOffsetX + sep
            out.leftHalfWidth = lerp(out.halfWidth * 0.5f, RoadSample.BRANCH_HALF_WIDTH, progress)
            out.rightHalfWidth = lerp(out.halfWidth * 0.5f, RoadSample.BRANCH_HALF_WIDTH, progress)
            out.leftBiome = seg.leftForkBiome
            out.rightBiome = seg.rightForkBiome
            out.leftIsWater = seg.leftForkWater
            out.rightIsWater = seg.rightForkWater
            val gap = (out.rightCenterX - out.rightHalfWidth) - (out.leftCenterX + out.leftHalfWidth)
            out.dividerHalfWidth = (gap * 0.5f).coerceAtLeast(0f)
        } else {
            out.forkActive = false
            out.forkProgress = 0f
            out.forkSeparation = 0f
            out.leftCenterX = out.centerOffsetX
            out.rightCenterX = out.centerOffsetX
            out.leftHalfWidth = out.halfWidth
            out.rightHalfWidth = out.halfWidth
            out.leftBiome = biome
            out.rightBiome = biome
            out.leftIsWater = inWater
            out.rightIsWater = inWater
            out.dividerHalfWidth = 0f
        }
    }

    fun isForkGantryAhead(worldDist: Float): Boolean {
        if (gameMode == GameMode.CONTRACT) {
            return contractForkStartDist >= 0f && worldDist in (contractForkStartDist - 600f)..contractForkStartDist
        }
        val seg = endlessSegments.firstOrNull { worldDist >= it.startDist && worldDist < it.endDist } ?: return false
        if (!seg.hasForkAtEnd) return false
        val forkWindowStart = seg.endDist - FORK_SPLIT_LEN
        return worldDist in (forkWindowStart - 600f)..forkWindowStart
    }

    fun isIceAhead(worldDist: Float): Boolean {
        sampleAt(worldDist + 420f, probeSample)
        return probeSample.isIceZone
    }

    private fun smoothStep(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    companion object {
        const val CORRIDOR_HALF_WIDTH = 270f
        const val FORK_SPLIT_LEN = 420f
        const val CONTRACT_FORK_HOLD_LEN = 700f
        const val FORK_MERGE_LEN = 420f
        const val BOATHOUSE_GATE_HALF_LEN = 110f
    }
}
