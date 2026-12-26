package com.happypuppy.cipherpursuit

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.happypuppy.cipherpursuit.audio.PursuitAudioController
import com.happypuppy.cipherpursuit.input.PursuitControls
import com.happypuppy.cipherpursuit.platform.GdxPreferencesStore
import com.happypuppy.cipherpursuit.platform.HeadlessPlatformBridge
import com.happypuppy.cipherpursuit.platform.PlatformBridge
import com.happypuppy.cipherpursuit.render.PursuitSprites
import com.happypuppy.cipherpursuit.render.PursuitWorldRenderer
import com.happypuppy.cipherpursuit.render.RoadRenderer
import com.happypuppy.cipherpursuit.sim.ChassisSpec
import com.happypuppy.cipherpursuit.sim.DifficultyMode
import com.happypuppy.cipherpursuit.sim.FixedTimestepDriver
import com.happypuppy.cipherpursuit.sim.GadgetType
import com.happypuppy.cipherpursuit.sim.GameMode
import com.happypuppy.cipherpursuit.sim.GamePhase
import com.happypuppy.cipherpursuit.sim.HighScoreEntry
import com.happypuppy.cipherpursuit.sim.PursuitEngine
import com.happypuppy.cipherpursuit.sim.PursuitSaveCodec
import com.happypuppy.cipherpursuit.sim.PursuitSettingsSnapshot
import com.happypuppy.cipherpursuit.sim.SimEvent
import com.happypuppy.cipherpursuit.ui.ConfirmKind
import com.happypuppy.cipherpursuit.ui.GameUiPalette
import com.happypuppy.cipherpursuit.ui.PursuitLayoutSnapshot
import com.happypuppy.cipherpursuit.ui.PursuitTypography
import com.happypuppy.cipherpursuit.ui.PursuitUiOverlay
import com.happypuppy.cipherpursuit.ui.PursuitUiTokens
import com.happypuppy.cipherpursuit.ui.RouteNavigator
import com.happypuppy.cipherpursuit.ui.SafeWorldMargins
import com.happypuppy.cipherpursuit.ui.ScreenRoute
import com.happypuppy.cipherpursuit.ui.StartupSplashController
import com.happypuppy.cipherpursuit.ui.UiAction
import com.happypuppy.cipherpursuit.ui.UiLayoutCalculator

class CipherPursuitGdxGame(
    private val bridge: PlatformBridge = HeadlessPlatformBridge(),
    private val onFirstFrameRendered: () -> Unit = {},
) : ApplicationAdapter() {

    private lateinit var camera: OrthographicCamera
    private lateinit var viewport: ExtendViewport
    private lateinit var batch: SpriteBatch
    private lateinit var shapes: ShapeRenderer
    private lateinit var font: BitmapFont
    private var fontScaleBase: Float = 0.44f

    private lateinit var saveCodec: PursuitSaveCodec
    private lateinit var settings: PursuitSettingsSnapshot
    private lateinit var engine: PursuitEngine
    private lateinit var sprites: PursuitSprites
    private lateinit var roadRenderer: RoadRenderer
    private lateinit var worldRenderer: PursuitWorldRenderer
    private lateinit var audio: PursuitAudioController
    private lateinit var controls: PursuitControls
    private lateinit var uiOverlay: PursuitUiOverlay
    private lateinit var currentLayout: PursuitLayoutSnapshot

    private val navigator = RouteNavigator()
    private val splash = StartupSplashController()
    private val touchVec = Vector2()
    private val frameEvents = ArrayList<SimEvent>(24)
    private val shakeOffset = FloatArray(2)

    private var animClock: Float = 0f
    private var endRecorded: Boolean = false
    private var isNewBest: Boolean = false
    private var firstFrameNotified: Boolean = false
    private var lastCatchBack: Boolean? = null
    private var cachedSystemReducedMotion: Boolean = false

    // Memoized layout inputs so steady frames skip recomputeLayout() allocations
    private var layoutInitialized: Boolean = false
    private var lastLayoutWorldW: Float = 0f
    private var lastLayoutWorldH: Float = 0f
    private var lastLayoutScreenW: Int = 0
    private var lastLayoutScreenH: Int = 0
    private var lastSafeTop: Float = 0f
    private var lastSafeBottom: Float = 0f
    private var lastSafeLeft: Float = 0f
    private var lastSafeRight: Float = 0f
    private var lastDensity: Float = 0f
    private var lastLeftHanded: Boolean = false
    private var lastAutoFire: Boolean = true

    override fun create() {
        camera = OrthographicCamera()
        viewport = ExtendViewport(PursuitUiTokens.BASE_WORLD_W, PursuitUiTokens.BASE_WORLD_H, camera)
        viewport.apply(true)

        batch = SpriteBatch()
        shapes = ShapeRenderer()

        val fontFile = Gdx.files.internal("fonts/arcade_ui.fnt")
        if (fontFile.exists()) {
            font = BitmapFont(fontFile).apply {
                region.texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
                setUseIntegerPositions(false)
                setFixedWidthGlyphs("0123456789")
            }
            fontScaleBase = PursuitTypography.FONT_SCALE_BASE
        } else {
            font = BitmapFont().apply {
                setFixedWidthGlyphs("0123456789")
            }
            fontScaleBase = 1.15f
        }

        val store = bridge.createPreferencesStore() ?: GdxPreferencesStore()
        saveCodec = PursuitSaveCodec(store)
        settings = saveCodec.load()

        engine = PursuitEngine().apply {
            setViewportWorldHeight(viewport.worldHeight)
            configureLoadout(
                chassis = ChassisSpec.fromId(settings.selectedChassisId),
                slotA = settings.slotAGadget,
                slotB = settings.slotBGadget,
                autoFire = settings.autoFire,
                difficulty = settings.difficulty,
                savedHighScore = settings.highScore,
            )
        }

        refreshSystemReducedMotion()

        sprites = PursuitSprites()
        roadRenderer = RoadRenderer()
        worldRenderer = PursuitWorldRenderer(sprites)
        audio = PursuitAudioController(bridge).apply {
            loadAssets()
            applySettings(settings, effectiveReducedMotion())
        }
        controls = PursuitControls().apply {
            steerSensitivity = settings.steerSensitivity
            autoFire = settings.autoFire
        }
        uiOverlay = PursuitUiOverlay(sprites, fontScaleBase, bridge)
        recomputeLayout()

        Gdx.input.setCatchKey(Input.Keys.BACK, true)
        lastCatchBack = true

        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                if (splash.isActive) {
                    if (splash.skip()) {
                        audio.playUiTap()
                        navigator.finishIntro()
                    }
                    return true
                }
                viewport.unproject(touchVec.set(screenX.toFloat(), screenY.toFloat()))
                val action = uiOverlay.handleTouchDown(
                    touchVec.x, touchVec.y,
                    navigator.route, navigator.confirmKind,
                    engine, settings, currentLayout,
                )
                if (action != null) {
                    audio.playUiTap()
                    dispatchAction(action)
                    return true
                }
                if (navigator.route == ScreenRoute.IN_GAME &&
                    engine.phase == GamePhase.PLAYING &&
                    navigator.confirmKind == ConfirmKind.NONE
                ) {
                    return controls.onTouchDown(
                        pointer, touchVec.x, touchVec.y, currentLayout,
                        onGadgetA = { engine.activateGadgetSlotA() },
                        onGadgetB = { engine.activateGadgetSlotB() },
                    )
                }
                return true
            }

            override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
                if (splash.isActive) return true
                if (navigator.route != ScreenRoute.IN_GAME || engine.phase != GamePhase.PLAYING) return true
                viewport.unproject(touchVec.set(screenX.toFloat(), screenY.toFloat()))
                return controls.onTouchDragged(pointer, touchVec.x, touchVec.y)
            }

            override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                if (splash.isActive) return true
                return controls.onTouchUp(pointer)
            }

            override fun keyDown(keycode: Int): Boolean {
                if (splash.isActive) {
                    if (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER) {
                        splash.skip()
                        navigator.finishIntro()
                        return true
                    }
                    return false
                }
                if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE || keycode == Input.Keys.P) {
                    if (navigator.route == ScreenRoute.TITLE && keycode != Input.Keys.P) {
                        return false
                    }
                    handleBackOrPause()
                    return true
                }
                if (navigator.route == ScreenRoute.IN_GAME && engine.phase == GamePhase.PLAYING) {
                    when (keycode) {
                        Input.Keys.A, Input.Keys.LEFT -> controls.setKeyState(left = true)
                        Input.Keys.D, Input.Keys.RIGHT -> controls.setKeyState(right = true)
                        Input.Keys.W, Input.Keys.UP -> controls.setKeyState(up = true)
                        Input.Keys.S, Input.Keys.DOWN -> controls.setKeyState(down = true)
                        Input.Keys.SPACE -> controls.setKeyState(fire = true)
                        Input.Keys.NUM_1, Input.Keys.J -> engine.activateGadgetSlotA()
                        Input.Keys.NUM_2, Input.Keys.K -> engine.activateGadgetSlotB()
                    }
                    return true
                }
                return false
            }

            override fun keyUp(keycode: Int): Boolean {
                when (keycode) {
                    Input.Keys.A, Input.Keys.LEFT -> controls.setKeyState(left = false)
                    Input.Keys.D, Input.Keys.RIGHT -> controls.setKeyState(right = false)
                    Input.Keys.W, Input.Keys.UP -> controls.setKeyState(up = false)
                    Input.Keys.S, Input.Keys.DOWN -> controls.setKeyState(down = false)
                    Input.Keys.SPACE -> controls.setKeyState(fire = false)
                }
                return false
            }
        }
    }

    override fun resize(width: Int, height: Int) {
        viewport.update(width, height, true)
        engine.setViewportWorldHeight(viewport.worldHeight)
        recomputeLayoutIfNeeded(force = true)
    }

    override fun pause() {
        if (navigator.route == ScreenRoute.IN_GAME && engine.phase == GamePhase.PLAYING) {
            engine.pauseIfPlaying()
            controls.reset()
        }
        audio.clearTrauma()
        audio.stopLoop()
        audio.syncMusic(shouldPlay = false, bossActive = false)
    }

    override fun resume() {
        refreshSystemReducedMotion()
        recomputeLayoutIfNeeded(force = true)
    }

    override fun render() {
        val rawDt = Gdx.graphics.deltaTime.coerceIn(0f, 0.05f)
        animClock += rawDt
        val effReduced = effectiveReducedMotion()
        audio.applySettings(settings, effReduced)

        if (splash.isActive) {
            splash.step(rawDt, effReduced)
            if (!splash.isActive) {
                navigator.finishIntro()
            }
        } else if (navigator.route == ScreenRoute.IN_GAME) {
            if (engine.phase == GamePhase.PLAYING) {
                engine.setControlInputs(
                    steer = controls.steerOutput,
                    throttle = controls.throttleOutput,
                    held = controls.isSteeringHeld,
                    manualFire = controls.isManualFireHeld,
                )
                val directDx = controls.consumePendingSteerDelta()
                if (directDx != 0f) {
                    engine.addDirectSteerDelta(directDx)
                }
                val steps = engine.stepFrame(rawDt)
                if (steps > 0) {
                    controls.decayPerFrame(steps * FixedTimestepDriver.STEP_SECONDS)
                }

                frameEvents.clear()
                engine.drainEvents(frameEvents)
                if (frameEvents.isNotEmpty()) {
                    audio.onSimEvents(frameEvents)
                }

                if ((engine.phase == GamePhase.LEVEL_COMPLETE || engine.phase == GamePhase.GAME_OVER) && !endRecorded) {
                    recordEndOfRun()
                    controls.reset()
                    audio.clearTrauma()
                }
            }
        }

        // Sync audio loops & music
        val inActivePlay = !splash.isActive && navigator.route == ScreenRoute.IN_GAME && engine.phase == GamePhase.PLAYING
        audio.syncVehicleLoop(inActivePlay, engine.player.mode, engine.player.forwardSpeed)
        audio.syncMusic(
            shouldPlay = !splash.isActive && (navigator.route == ScreenRoute.IN_GAME && engine.phase == GamePhase.PLAYING),
            bossActive = inActivePlay && engine.director.hasActiveBoss(),
        )

        // Update back-key catching
        val catchBack = navigator.route != ScreenRoute.TITLE
        if (catchBack != lastCatchBack) {
            Gdx.input.setCatchKey(Input.Keys.BACK, catchBack)
            lastCatchBack = catchBack
        }

        recomputeLayoutIfNeeded()

        Gdx.gl.glClearColor(GameUiPalette.BG_CANVAS.r, GameUiPalette.BG_CANVAS.g, GameUiPalette.BG_CANVAS.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        val baseCamX = viewport.worldWidth * 0.5f
        val baseCamY = viewport.worldHeight * 0.5f
        if (inActivePlay) {
            audio.stepShake(rawDt, shakeOffset)
        } else {
            audio.clearTrauma()
            shakeOffset[0] = 0f
            shakeOffset[1] = 0f
        }

        if (navigator.route == ScreenRoute.IN_GAME) {
            // Apply camera shake strictly to world rendering
            camera.position.set(baseCamX + shakeOffset[0], baseCamY + shakeOffset[1], 0f)
            camera.update()
            batch.projectionMatrix = camera.combined
            shapes.projectionMatrix = camera.combined

            roadRenderer.render(
                shapes = shapes,
                track = engine.roadTrack,
                worldDist = engine.worldDist,
                playerScreenY = engine.player.screenY,
                worldW = viewport.worldWidth,
                worldH = viewport.worldHeight,
            )
            worldRenderer.render(
                batch = batch,
                shapes = shapes,
                engine = engine,
                worldW = viewport.worldWidth,
                worldH = viewport.worldHeight,
                animClock = animClock,
                reducedMotion = effReduced,
            )
        }

        // Restore unshaken camera before UI overlay and subsequent viewport.unproject() touch hits
        camera.position.set(baseCamX, baseCamY, 0f)
        camera.update()
        batch.projectionMatrix = camera.combined
        shapes.projectionMatrix = camera.combined

        if (splash.isActive) {
            if (splash.isRevealingUnderlying) {
                uiOverlay.renderOverlay(
                    batch, shapes, font, ScreenRoute.TITLE, ConfirmKind.NONE,
                    engine, settings, currentLayout, controls.currentThrottleNorm, isNewBest,
                )
            }
            uiOverlay.renderIntro(batch, shapes, font, splash, viewport.worldWidth, viewport.worldHeight)
        } else {
            uiOverlay.renderOverlay(
                batch, shapes, font, navigator.route, navigator.confirmKind,
                engine, settings, currentLayout, controls.currentThrottleNorm, isNewBest,
            )
        }

        if (!firstFrameNotified) {
            firstFrameNotified = true
            onFirstFrameRendered()
        }
    }

    private fun dispatchAction(action: UiAction) {
        when (action) {
            UiAction.OpenContracts -> navigator.openRoute(ScreenRoute.CONTRACT_SELECT)
            UiAction.OpenGarage -> navigator.openRoute(ScreenRoute.GARAGE)
            UiAction.OpenHighScores -> navigator.openRoute(ScreenRoute.HIGH_SCORES)
            UiAction.OpenSettings -> navigator.openRoute(ScreenRoute.SETTINGS)
            UiAction.OpenAbout -> navigator.openRoute(ScreenRoute.ABOUT)
            UiAction.Back -> {
                if (navigator.route == ScreenRoute.IN_GAME) {
                    engine.returnToReady()
                    navigator.openRoute(ScreenRoute.TITLE)
                } else {
                    navigator.navigateBack()
                }
            }
            UiAction.PlayEndless -> startEndlessRun()
            is UiAction.PlayContract -> startContractRun(action.contractId)
            UiAction.NextSector -> {
                val nextId = ((engine.activeContract?.id ?: 1) + 1).coerceAtMost(12)
                startContractRun(nextId)
            }
            UiAction.RetryRun -> {
                val cid = engine.activeContract?.id
                if (engine.gameMode == GameMode.CONTRACT && cid != null) {
                    startContractRun(cid)
                } else {
                    startEndlessRun()
                }
            }
            UiAction.PauseGame -> {
                engine.pauseIfPlaying()
                controls.reset()
                audio.clearTrauma()
            }
            UiAction.ResumeGame -> engine.resumeIfPaused()
            UiAction.RequestRestart -> navigator.openConfirm(ConfirmKind.RESTART_RUN)
            UiAction.RequestMainMenu -> navigator.openConfirm(ConfirmKind.ABORT_TO_MENU)
            UiAction.RequestResetScores -> navigator.openConfirm(ConfirmKind.RESET_SCORES)
            UiAction.ConfirmCancel -> navigator.dismissConfirm()
            UiAction.ConfirmAccept -> {
                val kind = navigator.confirmKind
                navigator.dismissConfirm()
                when (kind) {
                    ConfirmKind.RESET_SCORES -> settings = saveCodec.resetHighScores(settings)
                    ConfirmKind.RESTART_RUN -> dispatchAction(UiAction.RetryRun)
                    ConfirmKind.ABORT_TO_MENU -> {
                        engine.returnToReady()
                        controls.reset()
                        audio.clearTrauma()
                        navigator.openRoute(ScreenRoute.TITLE)
                    }
                    ConfirmKind.NONE -> Unit
                }
            }
            is UiAction.SelectBiomeTab -> uiOverlay.setContractBiome(action.biome)
            is UiAction.SelectChassis -> {
                val spec = ChassisSpec.fromId(action.chassisId)
                if (settings.isChassisUnlocked(spec)) {
                    settings = settings.copy(selectedChassisId = spec.id).also { saveCodec.save(it) }
                }
            }
            UiAction.CycleSlotAGadget -> {
                val next = cycleGadget(settings.slotAGadget)
                settings = settings.copy(slotAGadget = next).also { saveCodec.save(it) }
            }
            UiAction.CycleSlotBGadget -> {
                val next = cycleGadget(settings.slotBGadget)
                settings = settings.copy(slotBGadget = next).also { saveCodec.save(it) }
            }
            UiAction.RigSwapSlotA -> {
                val next = cycleGadget(engine.slotAGadget)
                engine.swapSlotGadget(isSlotA = true, next)
                settings = settings.copy(slotAGadget = next).also { saveCodec.save(it) }
            }
            UiAction.RigSwapSlotB -> {
                val next = cycleGadget(engine.slotBGadget)
                engine.swapSlotGadget(isSlotA = false, next)
                settings = settings.copy(slotBGadget = next).also { saveCodec.save(it) }
            }
            UiAction.ToggleSound -> updateSettings(settings.copy(soundEnabled = !settings.soundEnabled))
            UiAction.ToggleMusic -> updateSettings(settings.copy(musicEnabled = !settings.musicEnabled))
            UiAction.ToggleHaptics -> updateSettings(settings.copy(hapticsEnabled = !settings.hapticsEnabled))
            UiAction.ToggleReducedMotion -> updateSettings(settings.copy(reducedMotion = !settings.reducedMotion))
            UiAction.ToggleAutoFire -> {
                val next = !settings.autoFire
                controls.autoFire = next
                engine.autoFireEnabled = next
                updateSettings(settings.copy(autoFire = next))
            }
            UiAction.ToggleLeftHanded -> updateSettings(settings.copy(leftHandedHud = !settings.leftHandedHud))
            UiAction.CycleSensitivity -> {
                val steps = floatArrayOf(0.7f, 1.0f, 1.3f, 1.6f)
                val idx = steps.indexOfFirst { kotlin.math.abs(it - settings.steerSensitivity) < 0.08f }
                val next = steps[(idx + 1) % steps.size]
                controls.steerSensitivity = next
                updateSettings(settings.copy(steerSensitivity = next))
            }
            UiAction.CycleDifficulty -> {
                val all = DifficultyMode.entries
                val next = all[(all.indexOf(settings.difficulty) + 1) % all.size]
                updateSettings(settings.copy(difficulty = next))
            }
            UiAction.OpenPrivacyPolicy -> bridge.openPrivacyPolicy()
            UiAction.RateApp -> bridge.requestStoreReview()
        }
    }

    private fun cycleGadget(current: GadgetType): GadgetType {
        val all = GadgetType.entries
        return all[(all.indexOf(current) + 1) % all.size]
    }

    private fun updateSettings(updated: PursuitSettingsSnapshot) {
        settings = updated
        saveCodec.save(updated)
    }

    private fun startContractRun(contractId: Int) {
        applyLoadoutToEngine()
        endRecorded = false
        isNewBest = false
        controls.reset()
        engine.startContract(contractId)
        navigator.openRoute(ScreenRoute.IN_GAME)
    }

    private fun startEndlessRun() {
        applyLoadoutToEngine()
        endRecorded = false
        isNewBest = false
        controls.reset()
        engine.startEndless(seed = System.nanoTime())
        navigator.openRoute(ScreenRoute.IN_GAME)
    }

    private fun applyLoadoutToEngine() {
        engine.configureLoadout(
            chassis = ChassisSpec.fromId(settings.selectedChassisId),
            slotA = settings.slotAGadget,
            slotB = settings.slotBGadget,
            autoFire = settings.autoFire,
            difficulty = settings.difficulty,
            savedHighScore = settings.highScore,
        )
    }

    private fun recordEndOfRun() {
        endRecorded = true
        if (engine.gameMode == GameMode.ENDLESS) {
            val prevBest = settings.highScore
            isNewBest = engine.score > prevBest && engine.score > 0
            settings = saveCodec.recordEndlessScore(
                settings,
                HighScoreEntry(
                    score = engine.score,
                    biomeOrdinal = engine.currentRoadSample.biome.ordinal,
                    chassisId = engine.chassis.id,
                ),
            )
        } else if (engine.phase == GamePhase.LEVEL_COMPLETE) {
            val cid = engine.activeContract?.id ?: 1
            settings = saveCodec.recordContractStars(settings, cid, engine.starsEarned)
        }
    }

    private fun handleBackOrPause() {
        if (navigator.confirmKind != ConfirmKind.NONE) {
            navigator.dismissConfirm()
            return
        }
        if (navigator.route == ScreenRoute.IN_GAME) {
            when (engine.phase) {
                GamePhase.PLAYING -> {
                    engine.pauseIfPlaying()
                    controls.reset()
                }
                GamePhase.PAUSED -> engine.resumeIfPaused()
                GamePhase.LEVEL_COMPLETE, GamePhase.GAME_OVER -> {
                    engine.returnToReady()
                    navigator.openRoute(ScreenRoute.TITLE)
                }
                GamePhase.READY -> navigator.openRoute(ScreenRoute.TITLE)
            }
        } else {
            navigator.navigateBack()
        }
    }

    private fun refreshSystemReducedMotion() {
        bridge.refreshSystemState()
        cachedSystemReducedMotion = bridge.isSystemReducedMotion()
    }

    private fun effectiveReducedMotion(): Boolean =
        settings.reducedMotion || cachedSystemReducedMotion

    private fun recomputeLayoutIfNeeded(force: Boolean = false) {
        val worldW = viewport.worldWidth
        val worldH = viewport.worldHeight
        val screenWpx = bridge.readScreenWidthPx()
        val screenHpx = bridge.readScreenHeightPx()
        val px = bridge.readSafeInsetsPx()
        val density = bridge.readDensityScale()
        val leftHanded = settings.leftHandedHud
        val autoFire = settings.autoFire
        if (!force && layoutInitialized &&
            worldW == lastLayoutWorldW &&
            worldH == lastLayoutWorldH &&
            screenWpx == lastLayoutScreenW &&
            screenHpx == lastLayoutScreenH &&
            px.top == lastSafeTop &&
            px.bottom == lastSafeBottom &&
            px.left == lastSafeLeft &&
            px.right == lastSafeRight &&
            density == lastDensity &&
            leftHanded == lastLeftHanded &&
            autoFire == lastAutoFire
        ) {
            return
        }
        layoutInitialized = true
        lastLayoutWorldW = worldW
        lastLayoutWorldH = worldH
        lastLayoutScreenW = screenWpx
        lastLayoutScreenH = screenHpx
        lastSafeTop = px.top
        lastSafeBottom = px.bottom
        lastSafeLeft = px.left
        lastSafeRight = px.right
        lastDensity = density
        lastLeftHanded = leftHanded
        lastAutoFire = autoFire

        val safeWpx = screenWpx.coerceAtLeast(1).toFloat()
        val safeHpx = screenHpx.coerceAtLeast(1).toFloat()
        val safe = SafeWorldMargins(
            top = (px.top / safeHpx) * worldH,
            bottom = (px.bottom / safeHpx) * worldH,
            left = (px.left / safeWpx) * worldW,
            right = (px.right / safeWpx) * worldW,
        )
        currentLayout = UiLayoutCalculator.compute(
            worldW = worldW,
            worldH = worldH,
            safe = safe,
            screenWpx = screenWpx,
            screenHpx = screenHpx,
            densityScale = density,
            leftHandedHud = leftHanded,
            autoFire = autoFire,
        )
    }

    private fun recomputeLayout() = recomputeLayoutIfNeeded(force = true)

    override fun dispose() {
        batch.dispose()
        shapes.dispose()
        font.dispose()
        sprites.dispose()
        audio.dispose()
    }
}
