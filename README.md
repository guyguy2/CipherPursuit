# Cipher Pursuit

A 16-bit SNES/Neo-Geo spiritual successor to *Spy Hunter* built with **libGDX 1.14.2 (Kotlin)** for Android and iOS.

## Features
- **Pure-Kotlin Simulation (`:core` `sim/`):** Fixed-timestep `60 Hz` deterministic loop (`SplitMix64` PRNG), zero `android.*` or `com.badlogic.gdx.*` imports.
- **Four Biomes & Dynamic Transitions:** Metro Expressway, Canyon Switchbacks (rockfalls), Alpine Ice Pass (black-ice throttle control), and Coastal Causeway (entry/exit Boathouse morphs between Supercar and Hydrofoil Skimmer).
- **Road Forks:** Contract re-merging tactical forks and Endless Pursuit biome-locking forks.
- **Vanguard Weapons Rig:** Mid-chase ramp docking repairs `+2` armor, refills both gadget slots, and lets you swap gadgets on the fly.
- **Asymmetric Syndicate Roster & Bosses:** Vandal Side-Rammer, Razorback Blade-Wheel, Sapper Mine-Dropper (rear-armored), Skyhammer Gunship, Barrel Barge, Torpedo Skiff, plus **Goliath APC** and **Typhoon Gunboat** Sector Bosses.
- **Five Gadgets & Three Spy Chassis:** Oil Slick / Fiery Wake, Smoke Screen, Homing SAM Rockets, EMP Burst, Nitro Shield across **Cipher-7**, **Kestrel-GT**, and **Bastion-R8**.
- **Offline-First & Accessible:** Zero `INTERNET` permission, zero analytics/ads, local Top-5 Endless leaderboard + 12 Contract Missions (`36` Stars), Option A dark-first HUD (`>= 48dp` targets), Left-Handed HUD option, Auto-Fire toggle, and Reduced Motion support.

## Architecture
- `:core` (`JVM 11`): Pure-Kotlin simulation (`sim/`), `PlatformBridge`, multi-touch `PursuitControls`, zero-alloc `RoadRenderer` & `PursuitWorldRenderer`, audio controller, and Option A UI overlay.
- `:app` (`JVM 17`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`): Android launcher, `core-splashscreen` 1.2.0, edge-to-edge API 26-36 styles, `16 KB` ELF `.so` packaging, minimal JNI-only R8 rules.
- `:ios` (`JVM 11`, MobiVM `3.0.2`): Universal iPhone + iPad launcher (`IOSSceneDelegate`, `HdpiMode.Logical`, `UIWindow.safeAreaInsets`).

## Controls
- **Touch:** Drag horizontally in the lower steering deck to steer, drag vertically to modulate `Low` / `Cruise` / `Overdrive` throttle (releasing eases smoothly to `Cruise`), tap edge-anchored **Gadget A** / **Gadget B** triggers (and optional **Fire** when Auto-Fire is `OFF`).
- **Keyboard:** `A`/`D` or `Left`/`Right` to steer, `W`/`S` or `Up`/`Down` for throttle, `Space` to fire, `1`/`J` for Gadget A, `2`/`K` for Gadget B, `P`/`Esc` to pause.

## Build & Verify
```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease
```

## Privacy & License
- **Privacy Policy:** [https://guyguy2.github.io/CipherPursuit/privacy.html](https://guyguy2.github.io/CipherPursuit/privacy.html) (100% offline, zero data collection, zero ads)
- **License:** Licensed under the [MIT](LICENSE) License (`Copyright (c) 2026 guyguy2`).
