# FreeCell Solitaire (Android)

Classic **FreeCell Solitaire** for Android, built with Kotlin and Jetpack Compose in a modern **Material You (Material 3)** aesthetic with dynamic themes, fluid card animations, One UI–inspired reachability on the home screen, and XP/level progression modeled after Microsoft Solitaire.

## Key Features

- **Authentic FreeCell Rules**:
  - 4 Free Cells, 4 Foundation piles (locked once cards are placed, reversible via Undo), and 8 Tableau columns (`7-7-7-7-6-6-6-6` layout).
  - Full *supermove* capacity enforcement using `(1 + freeCells) * 2^(emptyColumns)` with accurate adjustment when moving onto an empty column.
  - Smooth 1:1 **drag & drop** with animated pickup, sliding landing, and animated snap-back on invalid drops.
  - Smart two-tap selection: the first tap highlights movable card sequences in blue (automatically capped to the current *supermove* limit), and a second tap on the selection animates the move to the best valid destination.
  - Auto-move for safe foundation cards and two-tap smart move are enabled by default (optional Auto-Complete button can be enabled in Settings).
  - Hints (`+2:00` time penalty), animated Undo history, Restart Deal, no-more-moves detection, and automatic session persistence.
- **Material You, 5 Curated Themes, Zen Mode & Predictive Back**:
  - 5 complete themes styling the table, card faces, patterns, and UI chrome: **Material You** (Android 12+ wallpaper dynamic colors, default), **Classic Emerald**, **Midnight Ocean**, **Warm Sand**, and **AMOLED Minimal**, each supporting System (default), Light, and Dark modes.
  - Crisp cards featuring system suit emojis, soft elevation shadows, outward golden foundation glow, and illustrated royal court artwork for Jacks, Queens, and Kings.
  - **Zen Mode** hides the timer, score, menus, and bottom bar for a distraction-free board.
  - Native Android **Predictive Back Gesture** animations between screens and out of Zen Mode.
- **4 Calibrated Difficulty Levels**:
  - **Easy** (`50 base XP`), **Medium** (`100 base XP`), **Hard** (`175 base XP`), and **Expert** (`300 base XP`) — generated from natural shuffles and verified solvable by an internal search solver.
- **XP, Win Streaks, Tiers & Classic Victory Waterfall**:
  - Consecutive wins grow the XP multiplier: `1.0x`, `1.25x`, `1.5x`, `1.75x`, `2.0x`, then `+0.1x` per win up to `3.0x`.
  - Classic Solitaire bouncing card trail from King to Ace on victory with confetti/fireworks and tap-to-skip.
- **Detailed Statistics & Localization**:
  - Per-difficulty and overall stats with System (default), English, and Polish language support.

## Requirements & Building

- Android SDK (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)
- JDK 21 (Gradle 8.13)

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
