# Cipher Pursuit - AGENTS.md

Repo-specific contract for **Cipher Pursuit**. Workspace rules in [../AGENTS.md](../AGENTS.md) and [../common_ui/STANDARDS.md](../common_ui/STANDARDS.md) also apply.

## Identity
- **Package / Bundle ID:** `com.happypuppy.cipherpursuit` (`cicd/apps.json` alias: `cipherpursuit`)
- **Stack:** libGDX `1.14.2` (Kotlin); multi-module `:core` (JVM 11), `:app` (Android JVM 17, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`), `:ios` (MobiVM `3.0.2`, JVM 11); portrait `ExtendViewport(540f, 960f)`; zero `INTERNET` permission.

## Architecture & Invariants
- `core/src/main/kotlin/com/happypuppy/cipherpursuit/sim/` MUST contain **zero `android.*`, zero `androidx.*`, and zero `com.badlogic.gdx.*` imports** so `:core:test` runs deterministically on the JVM.
- `:core` outside `sim/` MUST contain **zero `android.*`, zero `androidx.*`, and zero `BuildConfig` references**, receiving platform capabilities via `PlatformBridge`.
- `:app:testDebugUnitTest` depends on `:core:test` so `./gradlew :app:testDebugUnitTest` and `cicd/scripts/local-ci.sh` execute all simulation and UI layout tests.
- Keep `render()` allocation-free, re-enable `GL_BLEND` after `SpriteBatch.end()` before blended `ShapeRenderer` draws, dispose all GPU/audio resources in `dispose()`, and stop engine/boat loops on `PAUSED`, `LEVEL_COMPLETE`, `GAME_OVER`, and `pause()`.
- Preserve minimal JNI-only R8 rules in `app/proguard-rules.pro` (`noOptimizationPercentage < 15%`, `noShrinkingPercentage < 15%`), `values-v28` / `values-v31` / `values-v35` edge-to-edge and splash contracts, and `16 KB` ELF alignment (`useLegacyPackaging = false`).

## Build & Verify
- Run tests & release artifacts with `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease`
- Target `Pixel_10` explicitly on `-s emulator-5564` (never bare `adb`, never touch physical devices).

## Workflow & Agent Execution
Follow [../AGENTS.md](../AGENTS.md) for feature/bug workflows, icons-over-text controls, agent execution, and prompting; local CI/CD: `/Users/guy/dev/android/cicd/scripts/local-ci.sh`.
