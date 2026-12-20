# Cipher Pursuit - 16-Bit Spy Hunter Spiritual Successor Design & Implementation Plan

## 1. Research Summary & Mobile Adaptation (*Spy Hunter*, 1983 Bally Midway)

### 1.1 Historical Overview & Core Design Pillars
*Spy Hunter* (1983), designed by **George Gomez** at **Bally Midway**, defined the vertical-scrolling vehicular combat genre on arcade hardware (MCR-3 / Motorola 6809 + dual-Z80 sound boards). Rather than a pure lap-based racer, it fused high-speed survival driving with tactical gadget warfare:
- **Continuous Forward Pursuit & Speed Modulation:** Players piloted the armed **G-6155 Interceptor** up an endless scrolling highway using a yoke wheel, analog accelerator pedal, and a two-position **Low / High Gear** shifter. Speed directly controlled survival: High Gear built distance points and outran roadblocks, while Low Gear preserved cornering precision through bridges, detours, and `"ICY ROADS AHEAD"` traction loss.
- **Civilian Safety Constraint:** Unarmed civilian sedans, compacts, and motorcycles shared the road. Destroying or ramming civilians did not kill the player directly, but triggered an immediate **"NO POINTS"** penalty timer that froze score accumulation and reinforced disciplined target discrimination.
- **Asymmetric Syndicate Threat Roster:** Opponents attacked with distinct spatial roles rather than identical bumper cars:
  - **Switchblade:** Side-mounted tire-slashing blades demanding horizontal spacing.
  - **Road Lord:** Heavy front/rear bulletproof armor impervious to basic machine guns, forcing players to flank, pit-maneuver into barriers, or deploy special weapons.
  - **The Enforcer (Limo):** Side-firing shotgun assailant punishing passive lane camping.
  - **Mad Bomber (Helicopter):** Overhead aircraft dropping timed road/water bombs, vulnerable only to **surface-to-air missiles**.
  - **Watercraft Threats:** **Barrel Dumpers** and **Doctor Torpedo** boats encountered after entering a boathouse.
- **The Weapons Van (Mid-Chase Risk/Reward Resupply):** Periodically, an allied hauler pulled onto the shoulder, surged ahead, and dropped its rear ramp. Driving cleanly into the moving bay during live traffic restored capabilities and loaded limited-charge gadgets (**Oil Slick**, **Smoke Screen**, **Missiles**, **Lasers**), which were lost if the car suffered heavy damage.
- **Dynamic Environment Transitions & Road Forks:** Branching forks forced split-second lane commitments leading into alternate terrains (narrow bridges, icy regions, and boathouse waterways where the car morphed into an armed speedboat).

### 1.2 Mobile Touch UX Friction Points & Concrete Solutions

| Mobile UX Friction Point | Classic Failure Mode on Touchscreens | Cipher Pursuit Mobile Solution |
|---|---|---|
| **Emulating Arcade Yoke + Foot Pedal on Glass** | Virtual D-pads flatten micro-steering into twitchy 8-way jumps, while separate Gas/Brake/Steer pads crowd portrait thumbs. | **Relative Horizontal Drag + Vertical Throttle Deck:** Dragging horizontally anywhere in the lower steering deck (`y = safeBottom..260 u`) steers laterally with smooth velocity damping (`3.0 u` jitter deadzone, tunable `0.7x..1.6x` sensitivity), while vertical drag modulates speed smoothly between **Low (`264 u/s`, `0.55x`)**, **Cruise (`480 u/s`, `1.00x`)**, and **Overdrive (`696 u/s`, `1.45x`)**. Lifting the thumb smoothly eases speed back toward **Cruise (`480 u/s`)** over `0.35 s`. |
| **Thumb Occlusion Over Upcoming Road Forks & Mines** | Dragging directly on top of the spy car covers incoming forks, oil, and mine-dropper trails beneath the player's finger. | **Portrait `540 x 960` Forward-Lookahead Framing:** Using `ExtendViewport(540f, 960f)`, the player vehicle rides at `y = 290..410 u` (above the lower steering deck), leaving `> 550 u` (and `> 750 u` on 20:9 phones) of unobstructed vertical sightline ahead for forks, helicopters, and Weapons Rig cues. |
| **Simultaneous Steering + Firing + Gadget Activation** | Classic cabinets required holding fire while steering and tapping yoke triggers - impossible with one thumb and cramped for two. | **Auto-Fire Primary Cannon Toggle (Default `ON`) + `>= 48 dp` Gadget Pad:** Twin front autocannons auto-fire by default (or via a manual **`FIRE`** button `>= 76 u` if toggled `OFF`), freeing the right thumb for edge-anchored **`GADGET A` (`84 x 84 u`)** and **`GADGET B` (`76 x 76 u`)** triggers, both floored dynamically to `>= 48 dp` physical size across phones and iPads. |
| **Sudden One-Hit Spinouts & Unfair Off-Screen Rams** | Arcade quarter-munching instant deaths on minor shoulder grazes or blind rear spawns frustrate short mobile sessions. | **3-Segment Chassis Armor + `0.45 s` Telegraph Glints:** Side-Rammers, Blade-Wheels, and Helicopter bomb zones flash high-contrast amber/red telegraphs before activating; minor scrapes shave 1 armor pip (`1.1 s` invulnerability blink) instead of instant game over, while Weapons Rig docking repairs armor mid-run. |
| **Unstructured Endless Runs vs. Mobile Session Length** | A pure endless highway has no short-session victory arc for 2-minute commutes. | **Dual-Mode Offline Progression:** **12 Contract Missions** (`60-110 s` curated sectors with Par goals and end-of-sector Bosses) alongside **Endless Pursuit** (classic multi-biome chase with escalating Threat Levels). |

---

## 2. Project Identity, Original Twists & Toolchain

### 2.1 Finalized Project Identity
- **Title:** **Cipher Pursuit**
- **Repository Directory:** `/Users/guy/dev/android/games/cipher-pursuit/`
- **Package ID / Bundle ID:** `com.happypuppy.cipherpursuit` (`cicd/apps.json` alias: `cipherpursuit`; zero underscores for Apple `CFBundleIdentifier` compliance)
- **Engine & Language:** libGDX `1.14.2` (Kotlin)
- **Cross-Platform Target:** Android (`:app`) + iOS Universal (`:ios`, MobiVM `3.0.2`) sharing `:core` (`libGDX` + pure-Kotlin `sim/`).
- **Orientation:** Portrait (`portrait` on phones, `portrait` / `portraitUpsideDown` on iPad) using `ExtendViewport(540f, 960f)` (Y-up virtual units).
  - *Why Portrait & How `ExtendViewport` Scales:* Vertical road combat demands long forward sightlines to read oncoming traffic, branching forks, overhead gunships, and Weapons Rig cues while thumbs stay in the bottom deck. On tall phones (`Pixel_10` 20:9), `ExtendViewport(540f, 960f)` extends `worldHeight` smoothly (`~1170-1200 u`) for extra forward road view; on 4:3 iPads, it extends `worldWidth` (`~720 u`), centering the `540 u` active road corridor (`playCenterX = worldWidth * 0.5f`) with lush biome terrain filling the side margins and HUD/controls anchored dynamically to `safeLeft` / `safeRight`.

### 2.2 Original Spiritual-Successor Twists (Beyond a Clone)
1. **Three Unlockable Spy Vehicles (Offline Milestone Unlocks, Zero Monetization):**
   Each vehicle features a distinct 16-bit road sprite, matching Hydrofoil watercraft sprite, and deterministic handling profile:
   - **Cipher-7 Interceptor** *(Starter - Balanced)*: `3` Armor pips, `1.00x` lateral response, `1.00x` cannon heat-rate, `2` gadget slots.
   - **Kestrel-GT** *(Unlock: 10 Contract Stars - Agile Recon)*: `3` Armor pips, `1.22x` lateral agility, `+30%` ice traction, `20%` faster gadget cooldowns, narrower hitbox (`-10%` width).
   - **Bastion-R8** *(Unlock: 20 Contract Stars - Heavy Enforcer)*: `4` Armor pips, `1.35x` ramming mass vs. Side-Rammers, **permanent `+1` max ammo capacity** on each equipped gadget slot, slightly wider turning radius.
2. **Contract Missions (12 Sectors Across 4 Biomes) + Endless Pursuit:**
   - **Contract Mode:** 12 handcrafted operations (3 per biome) lasting `60-110 s` each with clear primary/bonus objectives awarding `1-3 Stars`.
   - **Endless Pursuit Mode:** Seamless looping highway across all 4 biomes with player-chosen road forks, escalating Syndicate Threat Levels (`1..10`), and Boss ambushes every 5 sectors.
3. **Combo Multiplier Streaks (`1x` to `8x`) + Near-Miss Drift Bonus:**
   - Eliminating syndicate vehicles or performing tight high-speed overtakes (`< 16 u` clearance without collision) builds a decaying `4.5 s` **Combo Gauge** (`1x -> 2x -> 3x -> 5x -> 8x`).
   - Ramming or shooting a civilian triggers **`NO POINTS` (`4.0 s` penalty freeze)** and resets the active multiplier to `1x` without ending the run.
4. **Weapons Rig Tactical Bay (`Vanguard Rig`):**
   - Fresh installs equip **`Slot A = Homing SAM Rockets`** and **`Slot B = Oil Slick`** by default; all 5 gadgets (**Oil Slick**, **Smoke Screen**, **Homing SAM Rockets**, **EMP Burst**, **Nitro Shield**) are selectable in the Garage and swappable mid-chase during Rig docking.
   - When the player docks up the lowered rear ramp of the **Vanguard Rig**, the bay shields the car for `1.2 s`, repairs up to `2` Armor pips, refills both gadget slots to max ammo, and shows quick-tap bay swap chips (`>= 72 u`) if the player wants to change loadout mid-run.
5. **100% Offline-First Privacy:**
   - Zero `INTERNET` permission in `AndroidManifest.xml`, zero analytics SDKs, zero ads, and a local 5-slot Endless Pursuit High-Score Board + per-Contract Star ledger stored atomically on device.

### 2.3 Cross-Platform Toolchain & Workspace Contracts (`:core`, `:app`, `:ios`)
Follow `/Users/guy/dev/android/games/AGENTS.md`, `/Users/guy/dev/android/games/common_ui/STANDARDS.md`, `/Users/guy/dev/android/games/common_ui/libgdx/LIBGDX_GUIDE.md`, and `/Users/guy/dev/android/android-hub/docs/IOS_STRATEGY.md` (Section 3.2):
- **`:core` (`java-library` + `org.jetbrains.kotlin.jvm`, Kotlin `2.2.10`, JVM 11 bytecode target for RoboVM AOT safety):**
  - `sim/` package contains **zero `android.*`, zero `androidx.*`, and zero `com.badlogic.gdx.*` imports** so `./gradlew :core:test` runs deterministically in `< 1 s`.
  - Rendering, input, audio, and Option A UI layers in `:core` contain zero `android.*` or `BuildConfig` references and receive device capabilities (haptics, safe-area insets, pixel-to-dp density scale, reduced-motion OS check, app version metadata, store review/privacy hooks) via `PlatformBridge` injected into `CipherPursuitGdxGame`.
- **`:app` (`com.android.application`, JVM 17, Gradle `9.9.2`, AGP `9.5.2`, GPP `4.1.2`):**
  - `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, `abiFilters += listOf("arm64-v8a", "x86_64")`, `androidx.core:core-splashscreen:1.2.0` (`installSplashScreen()` held until `onFirstFrameRendered` with `1,200 ms` safety timeout), `:app:copyAndroidNatives` + `useLegacyPackaging = false` for 16 KB ELF page alignment.
  - Minimal JNI-only `proguard-rules.pro` (`isMinifyEnabled = true`, `isShrinkResources = true`, `ndk.debugSymbolLevel = "SYMBOL_TABLE"`, R8 `noOptimizationPercentage < 15%` and `noShrinkingPercentage < 15%`), `values/styles.xml` (API 26-27), `values-v28/styles.xml` (`shortEdges`), `values-v31/styles.xml` (Android 12+ splash icon + `drawable-night-xxxhdpi/splash_branding_happy_puppy.webp`), `values-v35/styles.xml` (edge-to-edge without deprecated bar attrs, `windowLayoutInDisplayCutoutMode="always"`), **zero `INTERNET` permission**, and `:app:testDebugUnitTest` wired to depend on `:core:test`.
- **`:ios` (`org.jetbrains.kotlin.jvm` + `com.mobidevelop.robovm:robovm-gradle-plugin:3.0.2`, JVM 11):**
  - Mapped via `pluginManagement.resolutionStrategy` in `settings.gradle.kts`, keeping MobiVM tasks lazy and decoupled from `:app:*` and `:core:test`.
  - Applies all verified `games/simple-snake` pilot contracts: `IOSSceneDelegate` + `ObjCClass.getByType(IOSSceneDelegate::class.java)` before `UIApplication.main`, `IOSApplicationConfiguration` with `hdpiMode = HdpiMode.Logical`, `safeInsetsPxProvider` reading `UIWindow.safeAreaInsets`, `IosPlatformBridge` (`UIImpactFeedbackGenerator`, `UIAccessibilityGlobals.isReduceMotionEnabled()`, `SKStoreReviewController.requestReview()` fallback when `APPLE_APP_ID` is empty), `robovm.properties`, `data/Assets.xcassets`, `ITSAppUsesNonExemptEncryption = false` + `MinimumOSVersion = 16.0` in `Info.plist.xml`, trimmed `forceLinkClasses` (`com.happypuppy.cipherpursuit.ios.IOSSceneDelegate`), `../app/src/main/assets` single asset root in `robovm.xml`, and Universal iPhone + iPad (`UIDeviceFamily [1, 2]`).
- **Workspace Compliance:** MIT `LICENSE` (`Copyright (c) 2026 guyguy2`), `AGENTS.md` + `CLAUDE.md -> AGENTS.md` symlink, synced shared skills, `gradle/gradle-daemon-jvm.properties` pinned to JDK 21, and `Pixel_10` verification (`-s emulator-5564`).

---

## 3. Pure-Kotlin Road & Vehicle Simulation (`core/src/main/kotlin/.../sim/`)

All files in `sim/` MUST contain **zero `android.*`, zero `androidx.*`, and zero `com.badlogic.gdx.*` imports**.

### 3.1 Fixed-Timestep Loop & Deterministic PRNG (`PursuitEngine.kt`)
- **Fixed Step:** `STEP = 1f / 60f` (`60 Hz`), raw `dt` clamped to `<= 0.05f`, max `4` substeps per frame via `FixedTimestepDriver` (aligned with `PureSimLoopContract.kt`).
- **Deterministic PRNG:** Pure-Kotlin `SplitMix64` seeded per Contract ID (reproducible traffic/enemy choreography) or run seed in Endless Pursuit so unit tests replay exact collisions, forks, and Weapons Rig schedules deterministically.
- **Zero-Allocation Tick:** Pre-allocated fixed-capacity object pools (`EnemyPool` max 16, `CivilianPool` max 12, `ProjectilePool` max 64, `HazardPool` max 24, `ParticleEventQueue` ring buffer) so `stepFrame()` produces zero GC churn.

### 3.2 Road Geometry, Biomes, Forks & Hydrofoil Transitions (`RoadTrack.kt`)
All road horizontal coordinates are expressed relative to the centered `540 u` play corridor (`localX in -270f..+270f`, mapped to screen `worldWidth * 0.5f + localX` by `RoadRenderer` so 4:3 iPads and 20:9 phones share identical physics!). Longitudinal progress uses `worldDist` (`1.0 wu = 1 virtual px`):
- **Cross-Section Model (`RoadSample`):**
  - `centerOffsetX: Float` (highway spine offset within `-170f..+170f` relative to corridor center, curving smoothly via piecewise cosine splines)
  - `halfWidth: Float` (standard 4-lane highway `156 u`, narrow bridge/switchback `108 u`, wide causeway `172 u`)
  - `surface: RoadSurface` (`ASPHALT`, `DIRT_SHOULDER`, `ICE_SHEET`, `BRIDGE_DECK`, `WATER_CHANNEL`, `BOATHOUSE_GATE`)
  - `forkState: ForkGeometry?` (when a fork approaches: `splitOffset` `0..1`, `leftCenterOffsetX`, `leftHalfWidth`, `leftTargetBiome`, `rightCenterOffsetX`, `rightHalfWidth`, `rightTargetBiome`, `medianDividerHalfW = 18 u`)
- **Four Distinct Biomes & Gameplay Modifiers (Unified Speeds: Low `264 u/s`, Cruise `480 u/s`, Overdrive `696 u/s`):**

| Biome | Road Width | Surface & Traction Rules | Signature Hazards & Visuals |
|---|---|---|---|
| **1. Metro Expressway** | `156 u` (`4` lanes) | `ASPHALT`: `1.00x` lateral grip, base throttle band `264..696 u/s` | Concrete K-rail construction chicanes, dense civilian commuter traffic, high-speed overpasses |
| **2. Canyon Switchbacks** | `124 u` (`3` lanes) | `ASPHALT` + `DIRT_SHOULDER` (`0.72x` grip, dust plume): tight S-curves | Falling boulder shadow zones (`1.0 s` warning circle), narrow rock-arch bridges |
| **3. Alpine Ice Pass** | `140 u` (`3-4` lanes) | `ICE_SHEET` zones (`0.34x` lateral traction, `0.25x` lateral damping): triggers `"ICE AHEAD"` banner | Sweeping black-ice bands where Overdrive slides toward snowbanks unless player eases toward Low/Cruise |
| **4. Coastal Causeway & Waterways** | `160 u` road / `184 u` river | `BRIDGE_DECK` -> `BOATHOUSE_GATE` -> `WATER_CHANNEL` (`0.82x` drift inertia, wake physics) | Entry `BOATHOUSE_GATE` morphs car -> **Hydrofoil Skimmer** (`1.0 s` gate flash); river islands split channels; **Barrel Barge** & **Torpedo Skiff** spawns; exit `BOATHOUSE_GATE` morphs Hydrofoil -> Supercar |

- **Road Fork & Boathouse Rules (Contract Mode vs. Endless Pursuit):**
  - `600 u` ahead of any fork, overhead directional gantries display the two branch icons. The road splits smoothly over `420 u` into two parallel `112 u` lanes separated by a growing central divider; hitting the blunt divider nose deals `1` armor damage and deflects the player cleanly onto the nearer branch (never an instant pit death).
  - **Contract Mode Forks:** Branches stay separated for `700 u` (offering tactical risk-reward, e.g., narrow fast lane vs. wide armored convoy lane) and smoothly **re-merge** onto the main sector trunk prior to the Sector Finish / Boss.
  - **Endless Pursuit Forks & Water Exits:** Choosing a fork locks the next `1,600-2,400 u` biome segment. Any `WATER_CHANNEL` segment in Endless Pursuit guarantees an exit `BOATHOUSE_GATE` at the end of its run (`~1,800 u`) so the player transitions seamlessly back to land biomes.

### 3.3 Vehicle Physics, Armor & Weapons Rig Docking (`VehiclePhysics.kt`)
- **Player State (`PlayerVehicle`):**
  - Corridor-relative `localX` (`-270..+270 u`), screen `y` clamped in `280..410 u` based on throttle (base cruise `y = 320 u`), lateral velocity `vx`, target speed `forwardSpeed` (`264 u/s` Low, `480 u/s` Cruise, `696 u/s` Overdrive; lifting the steering finger decays `forwardSpeed` smoothly toward `480 u/s` over `0.35 s`).
  - `mode: VehicleMode` (`SUPERCAR` or `HYDROFOIL`), `armor: Int` (`0..maxArmor`), `invulnTimer: Float`, `spinoutTimer: Float`.
  - **Off-Road Shoulder & Barrier Rules:** Drifting past `halfWidth` onto the shoulder applies `1.45x` speed drag + rumble dust; striking hard cliff/rail barriers beyond `halfWidth + 28 u` deals `1` armor impact (`0.75 s` bounce back toward lane) rather than instant shatter unless armor reaches `0`.
- **Vanguard Weapons Rig (`WeaponsRigState`):**
  - Spawns every `45 s` (or at Contract checkpoints, including a guaranteed pre-Gunship spawn at `t = 12 s` in Contracts `05`, `09`, `12`, or an emergency rescue spawn if `armor == 1` and cooldown elapsed).
  - Enters from bottom-right shoulder -> cruises ahead -> stabilizes `140 u` ahead with lowered rear ramp (`rampWidth = 52 u`, `rampLength = 64 u`, glowing cyan chevron zone).
  - **Cab/Side vs. Ramp Collision:** Grazing the Rig's cab or side walls applies a harmless `0.30 s` gentle lateral push-out (`pushOut`) with zero armor damage. Entering `rampZone` with `abs(vx) < 150 u/s` initiates `DOCKING` (`1.2 s`): car glides up the ramp, becomes invulnerable, repairs `+2` armor (capped at `maxArmor`), refills both gadget slots to max ammo, allows optional 1-tap slot swap, and launches out the front ramp at Overdrive speed with `0.8 s` exit invulnerability.

### 3.4 Syndicate Enemy AI, Bosses & Gadget Interactions (`EnemyDirector.kt`)

| Enemy Class | Medium | HP | Telegraph & Attack Pattern | Best Counterplay | Score |
|---|---|---|---|---|---|
| **Side-Rammer (`Vandal`)** | Road | `2` | Matches player `y`, flashes amber side-thruster `0.45 s`, lunges laterally (`340 u/s`) to shove player off-road | Ease/boost speed to slip lunge, cannon burst, or Nitro Shield slam | `200` |
| **Blade-Wheel (`Razorback`)** | Road | `3` | Extends red-sparking hub blades (`0.50 s` cue) and hunts player `x` from beside/behind | Horizontal spacing, Oil Slick / Smoke spinout, or front cannon at range | `300` |
| **Mine-Dropper (`Sapper`)** | Road | `4` | Rear armor deflects straight front bullets (`clang` sparks); drops proximity mines every `1.8 s` | Angled flank shot, shove into guardrail, Homing SAM Rocket, or EMP | `400` |
| **Gunship (`Skyhammer`)** | Air (Both) | `3` | Hovers overhead (`z`-layer), paints pulsing `56 u` red reticle `1.1 s` ahead of player, drops timed bomb; retreats off-screen after `2` passes (`~7 s`) if player lacks SAM/EMP | Immune to road cannons; destroy early for bonus with **Homing SAM Rocket** or low-hover **EMP Burst** | `750` |
| **Barrel Barge** | Water | `3` | Slow twin-hull river barge rolling explosive drums into center lanes | Dodge drums, strafe barge sides with hydro-cannon, or Nitro Shield smash | `250` |
| **Torpedo Skiff** | Water | `2` | Agile syndicate speedboat banking across wake and firing dual forward torpedoes | Rapid lateral weave + cannon burst or SAM lock | `500` |
| **Sector Boss (`Goliath APC` / `Typhoon Gunboat`)** | Road / Water | `18-26` | 3-phase mobile fortress filling 2 lanes: Phase 1 rear mine/torpedo salvo -> Phase 2 side-turret sweep -> Phase 3 exposed core vents | Use SAM Rockets + flanking cannon volleys during core vent openings; Vanguard Rig drops pre-boss resupply | `2,500` |

- **Five Weapons Rig Gadgets (Equipped in 2 Active Slots: `Slot A` + `Slot B`):**
  1. **Oil Slick (4 charges, `1.2 s` CD):** Drops `48 x 68 u` slick behind player; road enemies crossing spin out for `1.6 s` and smash into shoulders. *(In Hydrofoil mode: becomes **Fiery Wake Surge** igniting pursuing skiffs).*
  2. **Smoke Screen (4 charges, `1.5 s` CD):** Emits expanding rear smoke plume (`1.8 s` duration); enemies inside lose tracking and drift outward off-road.
  3. **Homing SAM Rockets (3 charges, `1.4 s` CD):** Fires twin lock-on missiles prioritizing **Skyhammer Gunships**, Boss turrets, and armored **Sappers**.
  4. **EMP Burst (2 charges, `3.0 s` CD):** Expands `160 u` cyan shockwave ring; disables nearby vehicles for `1.5 s`, vaporizes active mines/torpedoes/bombs, and damages low-hovering helicopters.
  5. **Nitro Shield (2 charges, `3.5 s` CD):** Grants `2.8 s` Overdrive (`1.55x` speed) + kinetic forcefield absorbing hits and obliterating enemy interceptors on contact. Contacting a civilian while `Nitro Shield` is active triggers a harmless `0.25 s` magnetic lane deflection (`"CIVILIAN CLEAR"`) with **zero `NO POINTS` penalty** and zero civilian damage.

### 3.5 Scoring, Combo Streaks & Contract Progression (`ContractCatalog.kt`)
- **Distance Score:** `+10 pts` per `100 u` traveled on road (`+15 pts` per `100 u` in Hydrofoil mode), multiplied by `comboMultiplier` (`1x..8x`).
- **Combo Meter:** Starts at `1x`; each syndicate takedown or `< 16 u` high-speed near-miss adds `+1` step toward next tier (`1x -> 2x -> 3x -> 5x -> 8x`) and refreshes the `4.5 s` decay timer.
- **Civilian Penalty:** Any non-shielded player collision or shot wrecking a civilian sets `noPointsTimer = 4.0f` and resets `combo = 1x`.
- **12 Contract Missions (3 Sectors x 4 Biomes):**
  - *Metro Expressway (`01-03`):* **01 Midnight Run** (Rig dock + Vandal interceptors), **02 Steel Tollway** (Blade-Wheels + re-merging fork), **03 Goliath Blockade** (Goliath APC Boss).
  - *Canyon Switchbacks (`04-06`):* **04 Redline Gorge** (rockfalls + Sapper vans), **05 Twin Fork Ambush** (Skyhammer gunship intro + pre-spawned Rig), **06 Mesa Convoy** (armored Sapper squadron + SAM challenge).
  - *Alpine Ice Pass (`07-09`):* **07 Frostbite Ascent** (black-ice throttle control), **08 Avalanche Detour** (icy switchbacks + Blade-Wheels), **09 Whiteout Interceptor** (dual Skyhammer + Goliath Mk.II Boss).
  - *Coastal Causeway (`10-12`):* **10 Boathouse Protocol** (first Hydrofoil morph + Barrel Barges), **11 Riptide Channel** (Torpedo Skiffs + river island forks), **12 Typhoon Finale** (multi-mode road-to-water pursuit ending in **Typhoon Gunboat** Boss).
  - *Star Thresholds:* `1 Star` = Reach Sector Finish, `2 Stars` = Reach Finish + Score Target, `3 Stars` = Finish + Score Target + `0` Civilian Penalties.

### 3.6 Canonical `GamePhase` State Machine, UI Routing & Persistence (`PursuitSaveCodec.kt`)
- **Simulation `GamePhase` (Pure Kotlin, strictly aligned with `PureSimLoopContract.kt`):**
  ```text
  READY ---> PLAYING <---> PAUSED
                |            |
                v            v
         LEVEL_COMPLETE   (RESTART -> PLAYING / ABORT -> READY)
                |
                v
            GAME_OVER ---> (RETRY -> PLAYING / EXIT -> READY)
  ```
- **UI `ScreenRoute` Navigator (`ui/ScreenRoute.kt`):** Manages `INTRO`, `TITLE`, `CONTRACT_SELECT`, `GARAGE`, `HIGH_SCORES`, `IN_GAME`, `SETTINGS`, and `ABOUT` independently of `sim/`'s `GamePhase`.
- **Lifecycle Pause, Back Button & Audio Contract:**
  - `create()` calls `Gdx.input.setCatchKey(Input.Keys.BACK, true)`.
  - During `PLAYING`, `onPause()` / iOS `sceneWillResignActive` / `Input.Keys.BACK` transitions `PLAYING -> PAUSED`. During `PAUSED`, `BACK` resumes (`PAUSED -> PLAYING`); on sub-screens (`CONTRACT_SELECT`, `GARAGE`, `HIGH_SCORES`, `SETTINGS`, `ABOUT`), `BACK` returns cleanly to `TITLE` or parent overlay (never silently exits mid-run).
  - Looping audio (`sfx_engine_loop` / `sfx_boat_loop`) stops immediately in `PAUSED`, `LEVEL_COMPLETE`, `GAME_OVER`, and `onPause()`.
- **Corruption-Safe Persistence (`PreferencesStore.kt` + `PursuitSaveCodec.kt`):**
  - `PreferencesStore` is a pure-Kotlin interface in `:core` (implemented by `GdxPreferencesStore` in `:core` and fake in-memory store in `:core:test`).
  - Persists `high_score` (top 5 Endless entries as pipe-delimited `score,biome,chassisId`), `contract_stars` (12-entry map), `selected_chassis` (`0..2`, clamped to `0` if target chassis is still locked), `slot_a_gadget` (default `HOMING_SAM`), `slot_b_gadget` (default `OIL_SLICK`), `auto_fire` (`true`), `left_handed_hud` (`false`), `steer_sensitivity` (`1.0f`, `0.7..1.6`), `sound_enabled` (`true`), `music_enabled` (`true`), `haptics_enabled` (`true`), `reduced_motion` (`false`), and `difficulty` (`"rookie"`, `"agent"`, `"veteran"`, default `"agent"`).
  - Every field deserializes with safe bounds/fallbacks (`try/catch` + `coerceIn`) so corrupt storage never crashes launch.

---

## 4. 16-Bit Art Direction, Asset Manifest & Synthesized Audio Pipeline

Follow `/Users/guy/dev/android/games/common_ui/ASSET_PIPELINE.md` strictly.

### 4.1 Visual Asset Direction & Processing (`scripts/process_sprites.py`)
- **Unified `image-generator` Art-Direction Prefix:**
  - *Sprites (1:1 on solid `#FF00FF` magenta, top-down vertical arcade perspective facing UP/NORTH, zero ground shadows, zero text, strictly NO pink/magenta on any vehicle/hull/prop):*
    `1980s 16-bit SNES/Neo-Geo top-down vertical arcade pixel art, crisp dark outlines, glossy metallic spy-thriller shading, strictly top-down facing UP, isolated on flat solid pure magenta #FF00FF background, zero ground shadow, strictly NO pink or magenta colors on the vehicle, NO text, NO letters, NO numbers, NO watermarks.`
  - *Title Backdrop (strictly `9:16` portrait aspect):*
    `1980s 16-bit SNES/Neo-Geo arcade pixel art, 9:16 vertical portrait key art, atmospheric midnight spy-thriller highway viaduct with twin headlights and neon coastal horizon, unobstructed dark foreground, strictly NO text, NO letters, NO numbers, NO UI chrome.`
- **Automated Alpha-Cut & Contact-Sheet QA (`scripts/process_sprites.py`):**
  - Uses `uv run --no-project --with pillow --with numpy python3 scripts/process_sprites.py`.
  - Runs 4-neighbor perimeter BFS flood-fill + interior pure-magenta cutout pass (for helicopter rotor gaps, rig ramp cavities, and hydrofoil outriggers) + 2-pixel JPEG anti-alias despill + 2 px tight-crop, scaling each sprite cleanly to `target_h` preserving true tight-cropped aspect ratio (so `PursuitWorldRenderer` draws using actual texture aspect ratio without stretching).
  - Composites every processed sprite onto a dark checkerboard (`#1C1412` / `#2C201C`) in `<appDataDir>/brain/<conversation-id>/scratch/sprite_contact_sheet.png` for mandatory visual inspection before wiring into `:app`.

### 4.2 Complete Original Visual Asset Manifest (`app/src/main/assets/`)

| Asset Path | Category | Target Height / Specs | Filter & Usage Notes |
|---|---|---|---|
| `sprites/bg_title_highway.png` | Backdrop | `576 x 1024` (0.72x dim + vignette) | `Linear`; cover-aspect Title / Garage backdrop across portrait phones & 4:3 iPads |
| `sprites/car_cipher7.png` | Player Car | `target_h = 112` RGBA (facing UP) | `Linear`; starter silver-graphite supercar with cyan windshield & twin cannons |
| `sprites/car_kestrel.png` | Player Car | `target_h = 110` RGBA (facing UP) | `Linear`; sleek teal-obsidian recon interceptor |
| `sprites/car_bastion.png` | Player Car | `target_h = 116` RGBA (facing UP) | `Linear`; heavy gunmetal armored pursuit coupe |
| `sprites/boat_hydrofoil.png` | Player Boat | `target_h = 114` RGBA (facing UP) | `Linear`; transformed twin-vane hydrofoil skimmer for Water Channels |
| `sprites/truck_vanguard_rig.png` | Allied Truck | `target_h = 220` RGBA (facing UP) | `Linear`; Mobile Weapons Hauler cab + trailer with glowing lowered rear bay ramp |
| `sprites/enemy_rammer.png` | Enemy Road | `target_h = 112` RGBA (facing UP) | `Linear`; crimson-black Syndicate Side-Rammer muscle coupe |
| `sprites/enemy_blade.png` | Enemy Road | `target_h = 112` RGBA (facing UP) | `Linear`; dark slate Interceptor with retractable side blade hubs |
| `sprites/enemy_mine_van.png` | Enemy Road | `target_h = 136` RGBA (facing UP) | `Linear`; armored olive-steel Syndicate Sapper cargo van |
| `sprites/enemy_gunship.png` | Enemy Air | `target_h = 116` RGBA (facing UP) | `Linear`; twin-rotor Syndicate attack helicopter (plus spinning rotor vector overlay) |
| `sprites/enemy_barge.png` | Enemy Water | `target_h = 148` RGBA (facing UP) | `Linear`; industrial Syndicate Barrel Barge |
| `sprites/enemy_torpedo_skiff.png` | Enemy Water | `target_h = 108` RGBA (facing UP) | `Linear`; fast Syndicate Torpedo Skiff |
| `sprites/boss_goliath.png` | Boss Road | `target_h = 220` RGBA (facing UP) | `Linear`; armored multi-axle Syndicate Juggernaut APC |
| `sprites/boss_typhoon.png` | Boss Water | `target_h = 228` RGBA (facing UP) | `Linear`; heavy catamaran Syndicate Dreadnought Gunboat |
| `sprites/civ_sedan_blue.png` | Civilian | `target_h = 102` RGBA (facing UP) | `Linear`; unarmed cobalt civilian sedan |
| `sprites/civ_compact_tan.png` | Civilian | `target_h = 96` RGBA (facing UP) | `Linear`; unarmed cream/amber civilian hatchback |
| `sprites/civ_cruiser_white.png` | Civilian Water | `target_h = 104` RGBA (facing UP) | `Linear`; unarmed white cabin cruiser for river sections |
| `sprites/prop_road_mine.png` | Hazard | `target_h = 32` RGBA | `Nearest`; pulsing proximity mine dropped by Sapper vans |
| `sprites/prop_barrel.png` | Hazard | `target_h = 36` RGBA | `Nearest`; floating explosive hazard drum in Water Channels |
| `images/happy_puppy_logo.png` | Studio Mascot | `192 x 192` RGBA | `Linear`; copied from `/Users/guy/dev/android/common/puppy_logo_w_word.png` for `StartupSplashController` |
| `fonts/arcade_ui.fnt` + `.png` | Bitmap Font | Offline Pillow BMFont atlas | Crisp glyph sheet (`scripts/generate_font.py`, zero `gdx-freetype`); calls `setFixedWidthGlyphs("0123456789")` for jitter-free HUD numbers |
| `res/drawable/ic_splash.xml` | Splash Icon | Vector within 2/3 safe circle | Referenced by `windowSplashScreenAnimatedIcon` over `#0B1020` |
| `res/drawable-night-xxxhdpi/splash_branding_happy_puppy.webp` | Splash Branding | `800 x 320` (`200 x 80 dp`) | Branded launch strip (plus `drawable-xxxhdpi/` fallback) |
| `res/mipmap-anydpi-v26/ic_launcher*.xml` | Launcher Icon | Adaptive vector foreground/bg | High-contrast Cipher-7 emblem on `#0B1020` dark navy background |

- **Procedural `RoadRenderer.kt` & Painter's Order (Zero Per-Frame Allocations):**
  1. **Terrain & Road Pass (`ShapeRenderer` + cached strips):** Full-width `[0..worldWidth]` biome terrain backdrop (city rooftops, canyon ridges, snowbanks, coastal surf), centered `540 u` curved asphalt/ice/water bands, dashed lane markers, fork chevrons, and boathouse gates.
  2. **Ground FX Pass (`ShapeRenderer`, `GL_BLEND` enabled via `GameUiPrimitives.enableAlphaBlend()`):** Tire skid marks, oil slick puddles, hydrofoil wake Vs, helicopter bomb drop reticles, and Weapons Rig ramp glow.
  3. **Sprite Pass (`SpriteBatch`):** Hazards -> Civilians -> Enemies -> Player (`car`/`hydrofoil`) -> Weapons Rig -> Smoke puffs -> Gunship Helicopter + rotating rotor -> Projectiles/Rockets.
  4. **Vector Juice Pass (`ShapeRenderer`):** Speed lines at Overdrive, Nitro Shield dome, EMP shockwave ring, pooled explosion sparks.
  5. **HUD & Option A Overlay Pass (`ShapeRenderer` + `SpriteBatch`):** Safe-area top HUD bar, lower steering deck/gadget triggers, and modal cards.

### 4.3 Original Synthesized 16-Bit Music & Sound Effects (`scripts/generate_audio.py`)
Synthesized in Python (`22050 Hz`, 16-bit mono PCM `.wav`, zero external samples, verified via `ffmpeg -af volumedetect`):
- **Music (`-6.0 dB` peak, looping `Gdx.audio.newMusic`):**
  - `assets/music/pursuit_theme.wav`: Original 142 BPM D-Dorian 16-bit FM/triangle spy chase groove (driving slap-bass ostinato + gated synth snare + brass melody stabs + bridge modulation). Zero *Peter Gunn* melodic/chordal overlap.
  - `assets/music/boss_alert.wav`: 156 BPM high-tension minor arpeggio + sub-pulse percussion for Boss encounters.
- **SFX (`-0.7 dB` peak, cooldown-throttled `>= 45 ms` via `PursuitAudioController`):**
  - `sfx_cannon.wav` (punchy twin-pulse burst), `sfx_missile.wav` (whoosh + ignite), `sfx_oil.wav` (wet slick release), `sfx_smoke.wav` (pressurized hiss), `sfx_emp.wav` (descending synth discharge), `sfx_nitro.wav` (turbine surge), `sfx_hit.wav` (metallic crunch), `sfx_explosion.wav` (filtered white-noise boom), `sfx_civilian_alert.wav` (double warning klaxon), `sfx_rig_dock.wav` (triumphant 4-note spy chime), `sfx_tire_screech.wav` (bandpass squeal), `sfx_ui_tap.wav` (crisp Option A click).
- **Managed Loops (`-4.0 dB` peak, stopped on `PAUSED` / `LEVEL_COMPLETE` / `GAME_OVER` / `onPause()`):**
  - `sfx_engine_loop.wav` (smooth 16-bit V8 purr, pitch-shifted `0.78x..1.42x` by `forwardSpeed`; cross-switched to `sfx_boat_loop.wav` in Hydrofoil mode).

---

## 5. Portrait Touch Ergonomics, Option A Dark-First UI & Accessibility

### 5.1 Safe Area Insets, Density Touch Floor & Option A Palette
All UI geometry consumes `SafeInsets` (`top`, `bottom`, `left`, `right`) and `dpToWorldUnits(dp)` derived from `viewport` + `PlatformBridge` so HUD headers clear Android display cutouts / iPhone Dynamic Island, controls clear gesture bars, and every interactive button satisfies **`size >= max(72f, dpToWorldUnits(48f))`** (`>= 48 dp` physical size across 360-412 dp phones and 4:3 iPads, with `>= 12 u` / `>= 8 dp` gaps):
- `bg_canvas`: `#0B1020` | `surface_hud`: `#11182C` (`95%` alpha) | `surface_card`: `#11182C` (`96%` alpha) | `surface_elevated`: `#18223D` | `border_subtle`: `#2B3A5C` (`1-2 u`) | `scrim_modal`: `#070B16` (`72%` alpha)
- `text_primary`: `#F8FAFC` | `text_secondary`: `#94A3B8` | `accent_primary`: `#22D3EE` (Cipher Cyan) | `accent_warn`: `#F59E0B` (Oil/Alert/Combo) | `accent_danger`: `#FB7185` (Armor Critical/Boss/Bombs) | `accent_success`: `#34D399` (Rig Dock/New Best/Stars)

### 5.2 Edge-Anchored Portrait Control Layout (`ExtendViewport(540f, 960f)`)
- **Top Safe HUD Bar (`y = worldHeight - safeTop - 76 u`, height `72 u`, spanning `safeLeft + 12..worldWidth - safeRight - 12 u`):**
  - Left: **Armor Pips** (3-4 crisp cyan/rose segments) + **Mode/Gear Badge** (`LOW` / `CRUISE` / `TURBO` or `HYDROFOIL`)
  - Center: Tabular **`SCORE`** + **`COMBO xN`** pill (flashes **`NO POINTS!`** in `#F59E0B` during `4.0 s` civilian penalty)
  - Right: **`PAUSE`** button (`72 x 72 u` hit area, `48 x 48 u` visual pill centered inside)
- **Lower Steering Deck (`y = safeBottom + 12..256 u`):**
  - Relative horizontal drag + vertical throttle zone occupying `(safeLeft + 12)..(gadgetColLeft - 14)`: subtle translucent radar-grid outline + vertical throttle bar (`LOW` / `CRUISE` / `OVERDRIVE`). Lifting the finger eases speed smoothly back toward `Cruise (480 u/s)`.
  - Outer Edge Gadget Column anchored to `worldWidth - safeRight - 96 u` (or `safeLeft + 12 u` when **"Left-Handed HUD"** is enabled):
    - **`GADGET A` (`84 x 84 u`)**: Primary Offensive Gadget with ammo badge + radial cooldown arc.
    - **`GADGET B` (`76 x 76 u`, `14 u` vertical gap above `A`)**: Secondary Utility Gadget with ammo badge + radial cooldown arc.
    - Optional **`FIRE` (`76 x 76 u`)** button positioned `14 u` beside `GADGET A` **only when Auto-Fire is toggled `OFF`** in Settings.
- **Hardware Input Parity (Keyboard / Gamepad):** `A/D` or `Left/Right` = Steer, `W/S` or `Up/Down` = Overdrive/Brake, `Space` = Cannon, `1` / `J` = Gadget A, `2` / `K` = Gadget B, `P` / `Esc` = Pause.

### 5.3 Complete Screen & Modal Inventory (All Modal Cards Clamped to `card_max_w = 420 u`)
1. **System Splash -> In-Game Happy Puppy Intro (`1.1 s`, tap-to-skip):**
   - `StartupSplashController` renders `assets/images/happy_puppy_logo.png`, `"HAPPY PUPPY APPS PRESENTS"`, and the **Cipher Pursuit** emblem over `#0B1020`, honoring Reduced Motion and blocking underlying clicks until dismissed.
2. **Title Screen (`TITLE`):**
   - Full-bleed cover-aspect `bg_title_highway.png`, **CIPHER PURSUIT** emblem, high-score badge, and `>= 72 u` tall Option A CTA buttons: **`CONTRACTS`**, **`ENDLESS PURSUIT`**, **`GARAGE & LOADOUT`**, **`HIGH SCORES`**, **`SETTINGS`**.
3. **Contract Select & Garage (`CONTRACT_SELECT` / `GARAGE`):**
   - 12-card biome-grouped Contract grid (`Stars 0-3` + objective summary), plus Spy Chassis selector (`Cipher-7`, `Kestrel-GT`, `Bastion-R8`) and `Slot A / Slot B` gadget loadout selector.
4. **High Scores Board (`HIGH_SCORES`):**
   - Displays Top 5 local Endless Pursuit scores (Score, Biome reached, Spy Chassis), total Contract Stars (`N / 36`), and a **`RESET SCORES`** action guarded by a confirmation modal defaulting safely to **`CANCEL`**.
5. **Weapons Rig Bay Banner (In-Gameplay Overlay, Non-Blocking Steering):**
   - During `1.2 s` docking, displays `"BAY DOCKED - ARMOR RESTORED"` + quick-tap gadget swap chips (`76 x 72 u` touch targets).
6. **Pause Modal (`PAUSED`):**
   - `72%` dark scrim blocking all gameplay touch passthrough; **`RESUME`**, **`RESTART`** (confirmation modal defaulting to **`STAY`**), **`SETTINGS`**, **`MAIN MENU`** (confirmation modal defaulting to **`STAY`** when mid-run).
7. **Level Complete / Game Over Modal (`LEVEL_COMPLETE` / `GAME_OVER`):**
   - Displays Final Score, `"NEW BEST!"` pill if beaten, Star breakdown (Contract mode), Enemies Takedowns, Civilian Penalties count, **`NEXT SECTOR` / `PLAY AGAIN`**, and **`MAIN MENU`**.
8. **Grouped Settings & Dedicated About Modal (`SETTINGS` / `ABOUT`):**
   - **Audio & Feedback:** `Sound Effects`, `Spy Music`, `Haptics` (every toggle live-wired to `PursuitAudioController` & `PlatformBridge`).
   - **Controls & Gameplay:** `Auto-Fire Cannon` (`ON`/`OFF`), `Left-Handed HUD` (`OFF`/`ON`), `Steering Sensitivity` (`0.7x / 1.0x / 1.3x / 1.6x`), `Difficulty` (`Rookie / Agent / Veteran`).
   - **Accessibility:** `Reduced Motion` (OR'd with OS `ANIMATOR_DURATION_SCALE == 0` / iOS `isReduceMotionEnabled`, disabling camera shake and strobe flashes).
   - **Support & About:** Dynamic `versionName (versionCode)`, `"Offline-first - No data collected"` trust pill, Privacy Policy link (`PlatformBridge.privacyPolicyUrl`), Rate on Store link (`market://` / Play URL on Android; `SKStoreReviewController.requestReview()` fallback on iOS), and `"HappyPuppyApps"`.

---

## 6. Cross-Platform Module Architecture & Exact File Layout

```text
/Users/guy/dev/android/games/cipher-pursuit/
├── AGENTS.md                                  # Repo instructions (links games/AGENTS.md & STANDARDS.md)
├── CLAUDE.md -> AGENTS.md                     # Symlink for Claude/agent auto-discovery
├── LICENSE                                    # MIT License (Copyright (c) 2026 guyguy2)
├── README.md                                  # Project overview, architecture, controls, [MIT](LICENSE)
├── build.gradle.kts                           # AGP 9.5.2, Kotlin 2.2.10, GPP 4.1.2, RoboVM 3.0.2 (apply false)
├── settings.gradle.kts                        # pluginManagement RoboVM mapping; include(":core", ":app", ":ios")
├── gradle.properties                          # JVM args, AndroidX, nonTransitiveRClass
├── gradle/
│   ├── gradle-daemon-jvm.properties           # Pinned JDK 21 toolchain
│   └── wrapper/gradle-wrapper.properties      # Gradle 9.9.2
├── scripts/
│   ├── process_sprites.py                     # #FF00FF BFS alpha-cut, interior cutout, despill, contact sheet
│   ├── generate_font.py                       # Offline Pillow BMFont generator for arcade_ui.fnt/.png
│   └── generate_audio.py                      # 22050 Hz 16-bit PCM WAV spy music & SFX synthesizer
├── core/
│   ├── build.gradle.kts                       # java-library + kotlin.jvm (JVM 11), gdx:1.14.2, junit:4.13.2
│   └── src/
│       ├── main/kotlin/com/happypuppy/cipherpursuit/
│       │   ├── CipherPursuitGdxGame.kt        # Thin ApplicationAdapter (ExtendViewport 540x960, BACK catch, dispose)
│       │   ├── platform/
│       │   │   ├── PlatformBridge.kt          # SafeInsets, dpToPx, haptics, reducedMotion, version, store/privacy URLs
│       │   │   └── PreferencesStore.kt        # Pure-Kotlin persistence interface (+ GdxPreferencesStore adapter)
│       │   ├── sim/                           # 100% PURE KOTLIN (ZERO android.* / com.badlogic.gdx.* IMPORTS)
│       │   │   ├── PursuitModels.kt           # GamePhase, ChassisSpec, GadgetType, EnemyKind, Biome, ContractSpec
│       │   │   ├── DeterministicRng.kt        # Pure SplitMix64 PRNG
│       │   │   ├── RoadTrack.kt               # Continuous spline road, forks, ice sheets, boathouse water transitions
│       │   │   ├── VehiclePhysics.kt          # Lateral steering, gear speed, drift/ice traction, armor & rig docking
│       │   │   ├── EnemyDirector.kt           # Pooled AI (Rammer, Blade, MineVan, Gunship, Barge, Skiff, Bosses)
│       │   │   ├── ContractCatalog.kt         # 12 authored Sector Contracts + Endless Threat Level scaling
│       │   │   ├── PursuitEngine.kt           # FixedTimestepDriver (60 Hz), collisions, gadgets, combo & scoring
│       │   │   └── PursuitSaveCodec.kt        # Corruption-safe high score, stars, loadout & settings serializer
│       │   ├── input/
│       │   │   └── PursuitControls.kt         # Multi-touch pointer-isolated drag deck, >= 48dp gadget pads & keys
│       │   ├── render/
│       │   │   ├── PursuitSprites.kt          # Asset texture loader & unified Disposable holder
│       │   │   ├── RoadRenderer.kt            # Zero-alloc biome road/water/fork/ice/boathouse renderer
│       │   │   └── PursuitWorldRenderer.kt    # Painter's order vehicle, helicopter, rig, projectile & FX renderer
│       │   ├── audio/
│       │   │   └── PursuitAudioController.kt  # Cooldown-throttled SFX, speed-pitched engine/boat loops, trauma shake
│       │   └── ui/
│       │       ├── ScreenRoute.kt             # UI screen & modal route state machine (separate from sim GamePhase)
│       │       ├── GameUiPrimitives.kt        # Option A dark palette, GL_BLEND restore, card_max_w=420u helpers
│       │       ├── StartupSplashController.kt # 1.1 s tap-to-skip Happy Puppy intro controller
│       │       └── PursuitUiOverlay.kt        # HUD, Title, Contracts, Garage, High Scores, Rig Banner, Pause, Settings, About
│       └── test/kotlin/com/happypuppy/cipherpursuit/
│           ├── sim/
│           │   ├── FixedTimestepAndRngTest.kt     # Determinism, dt clamp, SplitMix64 reproducibility
│           │   ├── RoadTrackAndForksTest.kt       # Fork merge/split continuity, divider deflection, biome & water morphs
│           │   ├── VehiclePhysicsTest.kt          # Ice traction, cruise decay, overdrive, Rig cab nudge & ramp docking
│           │   ├── EnemyAndGadgetTest.kt          # Enemy counters, Gunship retreat, SAM/EMP/Oil/Smoke/Nitro Shield
│           │   ├── ScoringAndCivilianTest.kt      # Combo streaks, 4s NO POINTS penalty, Nitro deflection, stars
│           │   └── PursuitSaveCodecTest.kt        # Round-trip, locked-chassis clamp & corrupt-payload fallback
│           └── ui/
│               └── UiLayoutAndTouchTargetTest.kt  # >= 48dp hit targets & <= 420u card bounds on Pixel_10 & iPad 4:3
├── app/
│   ├── build.gradle.kts                       # Android app (JVM 17, compileSdk/targetSdk 36, minSdk 26, copyAndroidNatives)
│   ├── proguard-rules.pro                     # Minimal JNI-only R8 rules + SourceFile/LineNumberTable
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml            # Portrait orientation, zero INTERNET permission, Android 12 splash theme
│       │   ├── assets/                        # Shared asset root (sprites/, images/, fonts/, music/, sfx/)
│       │   ├── jniLibs/                       # Extracted 16 KB aligned arm64-v8a & x86_64 libgdx.so (git-ignored)
│       │   ├── java/com/happypuppy/cipherpursuit/
│       │   │   ├── AndroidLauncher.kt         # installSplashScreen() + 1200ms safety hold, edge-to-edge, bridge
│       │   │   └── AndroidPlatformBridge.kt   # WindowInsets safe area, Vibrator, AnimatorScale, Play Store/Prefs
│       │   └── res/
│       │       ├── drawable/ic_splash.xml     # Splash center emblem within 2/3 safe circle
│       │       ├── drawable-xxxhdpi/splash_branding_happy_puppy.webp
│       │       ├── drawable-night-xxxhdpi/splash_branding_happy_puppy.webp
│       │       ├── mipmap-anydpi-v26/ic_launcher*.xml
│       │       ├── values/colors.xml          # game_bg = #0B1020
│       │       ├── values/strings.xml         # Externalized app name & metadata
│       │       ├── values/styles.xml          # Base theme + API 26-27 bar colors
│       │       ├── values-v28/styles.xml      # windowLayoutInDisplayCutoutMode = shortEdges (API 28-34)
│       │       ├── values-v31/styles.xml      # Android 12+ system splash icon & branding
│       │       └── values-v35/styles.xml      # Edge-to-edge without deprecated bar attrs, cutout=always
│       └── test/java/com/happypuppy/cipherpursuit/
│           ├── R8AndEdgeToEdgeGuardTest.kt    # Manifest zero-INTERNET, ProGuard, values-v28/v35 & bridge checks
│           └── AndroidSplashContractTest.kt   # Splash theme, 1200ms safety cap & happy_puppy_logo asset checks
├── ios/
│   ├── build.gradle.kts                       # robovm 3.0.2, JVM 11, arm64
│   ├── robovm.properties                      # app.version, app.id, app.mainclass, app.executable, app.name
│   ├── robovm.xml                             # ../app/src/main/assets root, IOSSceneDelegate forceLinkClasses, frameworks
│   ├── Info.plist.xml                         # UIDeviceFamily [1, 2], UIApplicationSceneManifest, MinOS 16.0, non-exempt=false
│   ├── data/Assets.xcassets/                  # AppIcon + LaunchBackground (#0B1020)
│   └── src/main/kotlin/com/happypuppy/cipherpursuit/ios/
│       ├── IOSLauncher.kt                     # ObjCClass.getByType(IOSSceneDelegate), HdpiMode.Logical, safeInsets
│       ├── IOSSceneDelegate.kt                # Mandatory iOS 27 UIScene lifecycle delegate
│       └── IosPlatformBridge.kt               # UIImpactFeedbackGenerator, ReduceMotion, SKStoreReviewController
├── docs/
│   └── store-assets/                          # Gameplay + Title + Rig Dock + Hydrofoil screenshots for Play/App Store
└── screenshots/                               # Emulator verification captures
```

---

## 7. Phased Implementation & Deterministic Verification Plan

### Phase 1: Multi-Module Scaffold & Pure-Kotlin Simulation (`:core:test`)
1. Initialize `/Users/guy/dev/android/games/cipher-pursuit/` with `LICENSE`, `AGENTS.md`, `CLAUDE.md`, Gradle `9.9.2` wrapper, `settings.gradle.kts`, root `build.gradle.kts`, `:core`, `:app`, and `:ios` skeletons.
2. Implement the pure-Kotlin `sim/` package (`PursuitModels.kt`, `DeterministicRng.kt`, `RoadTrack.kt`, `VehiclePhysics.kt`, `EnemyDirector.kt`, `ContractCatalog.kt`, `PursuitEngine.kt`, `PursuitSaveCodec.kt`) plus `ScreenRoute` layout math.
3. Author **`>= 68` deterministic JVM unit tests** across 7 test classes verifying:
   - Fixed-timestep accumulation (`<= 0.05f` clamping) and `SplitMix64` seed determinism (`10` tests).
   - Road spline bounds, Contract re-merging forks vs. Endless biome forks, divider deflection, ice traction drop, and entry/exit Boathouse morphing (`12` tests).
   - Relative steering, smooth cruise speed decay on thumb lift, shoulder drag, barrier impact cooldowns, Rig cab push-out, and ramp docking (`12` tests).
   - All 7 enemy/water/boss behaviors, Skyhammer 2-pass retreat when unequipped, all 5 gadget counters, and cannon heat/auto-fire (`14` tests).
   - Combo streak scaling (`1x..8x`), `4.0 s` civilian `NO POINTS` freeze, Nitro Shield civilian deflection, and 12 Contract Star criteria (`10` tests).
   - Save codec round-trips, locked-chassis clamping, and corrupt/truncated payload fallback defaults (`6` tests).
   - UI geometry bounds (`>= 48 dp` physical touch targets and `card_max_w <= 420 u`) across `Pixel_10` (20:9) and iPad (4:3) viewports (`4` tests).
4. Gate: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew :core:test :ios:compileKotlin` passes `100%` in `< 3 s`.

### Phase 2: Custom 16-Bit Art & Synthesized Audio Pipeline
1. Launch parallel `image-generator` subagents using the unified 16-bit prefix to generate `9:16` `bg_title_highway` and all `#FF00FF` sprites (player chassis, hydrofoil, Vanguard Rig, syndicate vehicles, helicopter, watercraft, bosses, civilians, hazards).
2. Run `uv run --no-project --with pillow --with numpy python3 scripts/process_sprites.py` and visually inspect the dark-checkerboard contact sheet to verify zero magenta pockets or pink fringes.
3. Copy `images/happy_puppy_logo.png` and `splash_branding_happy_puppy.webp`, generate `arcade_ui.fnt/.png` bitmap font via `scripts/generate_font.py`, and create adaptive vector `ic_launcher` + `ic_splash`.
4. Run `scripts/generate_audio.py` to synthesize `pursuit_theme.wav`, `boss_alert.wav`, and all 14 SFX/loop `.wav` files; verify `-6.0 dB` music and `-0.7 dB` SFX peak levels with `ffmpeg -af volumedetect`.

### Phase 3: libGDX Renderer, Touch Ergonomics, Audio & Option A UI
1. Implement `PursuitSprites`, `RoadRenderer`, `PursuitWorldRenderer` (strict painter's order, zero per-frame allocations, `GL_BLEND` restoration), and `PursuitAudioController` (throttled SFX, pitch-modulated engine/boat loops, `reducedMotion` shake gating).
2. Implement `PursuitControls` (multi-touch pointer-isolated drag deck + density-floored `>= 48 dp` Gadget triggers + keyboard parity) and `PursuitUiOverlay` (safe-area HUD, Title, Contract Select, Garage, High Scores, Rig Bay Banner, Pause with confirmation modals, Level Complete/Game Over, grouped Settings, About).
3. Wire `:app` (`AndroidLauncher.kt`, `AndroidPlatformBridge.kt`, `AndroidManifest.xml` with zero `INTERNET` permission, `values-v28`, `values-v31`, `values-v35`, minimal R8 rules) alongside `R8AndEdgeToEdgeGuardTest.kt` and `AndroidSplashContractTest.kt`.

### Phase 4: Release Gate, 16 KB Check, CI/CD Onboarding & `Pixel_10` Verification
1. Run full Gradle suite:
   `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease`
2. Verify `16 KB` ELF alignment (`llvm-objdump -p` showing `align 2**14` or `2**16`) on `arm64-v8a` and `x86_64` `.so` libraries inside the built APK/AAB.
3. Verify `BUNDLE-METADATA/com.android.tools/r8.json` reports `noOptimizationPercentage < 15%` and `noShrinkingPercentage < 15%`.
4. Install `app-release.apk` explicitly on `-s emulator-5564` (`Pixel_10`, `emu64a16k`) and test cold launch, Title, Contract gameplay, road fork, Hydrofoil transition, Weapons Rig dock, Gadget triggers, Pause/Resume on `HOME` + `BACK`, High Scores + Settings persistence, and clean `logcat` (zero crashes/ANRs).
5. Capture active gameplay + menu screenshots into `docs/store-assets/` and `screenshots/`, author `README.md` with `[MIT](LICENSE)`, register `cipherpursuit` (`app_type: "game"`, `default_emulator_port: 5564`, iOS keys) in `/Users/guy/dev/android/cicd/apps.json`, provision its upload keystore, verify `cicd/scripts/local-ci.sh`, and commit verified changes locally on `main` (ready for `play-console-onboard.py --app cipherpursuit` and iOS port ticket `#158`).
