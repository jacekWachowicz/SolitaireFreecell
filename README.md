# FreeCell Solitaire (Android)

Modern open-source **FreeCell Solitaire** for Android, built with Kotlin and Jetpack Compose in a **Material 3 Expressive** aesthetic featuring dynamic Material You theming, fluid physics-driven card animations, synthesized sound & haptic feedback, native Predictive Back gestures, and an infinite progression system modeled after classic solitaire.

<p align="center">
  <img src="docs/screenshot_startpage.png" width="300" alt="FreeCell Solitaire start page screenshot" />
  <img src="docs/screenshot_gameplay.png" width="300" alt="FreeCell Solitaire gameplay screenshot" />
</p>

## Key Features

### Authentic FreeCell Gameplay
- **Complete Rule Set**: 4 Free Cells, 4 Foundation piles (locked once cards are placed, reversible via Undo), and 8 Tableau columns (`7-7-7-7-6-6-6-6` layout).
- **Accurate Supermoves**: Enforces movable sequence capacity using `(1 + freeCells) * 2^(emptyColumns)` with automatic adjustment when targeting an empty column.
- **Fluid Controls**:
  - 1:1 **drag & drop** with smooth pickup, sliding placement, valid-target highlighting, and animated snap-back on invalid drops.
  - **Double-tap smart move** (enabled by default): the first tap selects movable sequences in blue (capped to the current supermove limit), and tapping the selection again launches an animated move to the best destination.
  - **Auto-move safe cards** enabled by default, plus optional **Auto-Complete** button and animated **Undo** history, **Restart Deal**, solver-assisted **Hints** (`+2:00` time penalty), no-more-moves detection, and automatic session persistence.
- **Interactive Deal Shuffling**: Live animated riffle-and-deal transition on the board during deal generation.
- **How to Play Tutorial**: Built-in illustrated walkthrough accessible from the start screen and Settings.

### Material 3 Expressive UI, Themes & Predictive Back
- **Material 3 Expressive**: Spring physics, shape-morphing active chips/toggles, tactile press compression, and One UI–inspired start screen reachability with an orbiting card halo and miniature board preview inside the Continue card.
- **5 Curated Themes**: **Material You** (Android 12+ wallpaper dynamic colors, default), **Classic Emerald**, **Midnight Ocean**, **Warm Sand**, and **AMOLED Minimal** — paired with independent Light/Dark/System modes for both app chrome and card faces.
- **Responsive & Accessible Layouts**:
  - **Accessibility Mode** for oversized, high-visibility card ranks and suit icons.
  - **Zen Mode** hiding timer, score, menus, and the Android status bar for distraction-free play.
  - Dynamic whole-board scaling in **landscape** and adaptive layout support in **split-screen** multi-window mode.
- **Native Predictive Back Gesture**: Smooth edge-aware back previews matching device display corner radii across screens, Zen Mode HUD reveal, and modal pop-up dialogs (Settings, How to Play, Levels & Ranks, Stats dialogs).

### Sound Effects, Haptics & Power Save Awareness
- **Synthesized `SoundPool` Audio**: Procedural low-latency sound effects for card placement, double-tap smart moves, riffle ticks synchronized to the shuffle animation, foundation notes, undo, invalid moves, and victory chimes — toggleable in Settings.
- **Tactile Haptic Feedback**: Differentiated vibrations for card drag, valid drop hover, double-tap smart move, auto-move cascade, shuffle riffle, and UI buttons — toggleable in Settings and automatically throttled alongside decorative animations in Android Power Save Mode.

### Difficulty Calibration, Progression & Victory Celebrations
- **4 Calibrated Difficulties**: **Easy** (`50 base XP`), **Medium** (`100 base XP`), **Hard** (`175 base XP`), and **Expert** (`300 base XP`), generated from natural shuffles, calibrated by Ace exposure and burial depth, and verified solvable by an internal search solver.
- **Per-Difficulty Win Streaks**: Independent win streaks per difficulty grow your XP multiplier from `1.0x` up to `3.0x` (`1.25x`, `1.5x`, `1.75x`, `2.0x`, then `+0.1x` per consecutive win).
- **Infinite Levels & 6 Custom Rank Tiers**: Endless level curve (`100 + (level - 1) * 50` XP per level) spanning **Bronze** (Lv 1), **Silver** (Lv 10), **Gold** (Lv 25), **Platinum** (Lv 45), **Diamond** (Lv 70), and **Legend** (Lv 100+), each with a unique progressively ornate decorative badge frame and an interactive **Levels & Ranks** roadmap.
- **Detailed Statistics & Personal Bests**: Overall and per-difficulty win rates, streaks, total play time, average solve time, best time, fewest moves, and bonus XP when beating personal records.
- **3 Randomized Victory Animations**: **Classic Waterfall** (King-to-Ace bouncing card trails), **Fireworks**, and **Butterflies** — with tap-to-skip straight to the summary.

### Developer & Build Infrastructure
- **Hidden Debug Options**: Tap the app version **7 times** in Settings to toggle Debug Options (adjust XP to preview levels/ranks or trigger an animated auto-solve during gameplay).
- **Automated Versioning & CI/CD**: `versionCode` is computed automatically from `git rev-list --count HEAD` (`versionName = 1.1.0`), and GitHub Actions runs unit tests and debug APK builds on every push or pull request targeting `main`.

## Requirements & Building

- **Android SDK**: `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`
- **JDK 21** (required by Gradle 8.13 / AGP; newer JDKs such as JDK 25 are not supported by Gradle 8.13)

```bash
# Run all unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Install directly onto a connected device
./gradlew installDebug
```

If your system default Java is not JDK 21, specify `JAVA_HOME`:

```bash
JAVA_HOME=/path/to/jdk-21 ./gradlew assembleDebug
```
