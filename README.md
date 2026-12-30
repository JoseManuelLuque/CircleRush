# CircleRush

CircleRush is an Android casual skill game built with Kotlin and Jetpack Compose.
Draw a single closed circle with one finger and get a 0.00% - 100.00% score based
on how closely the stroke matches a perfect circle.

## Current features

- Single-stroke circle drawing with one-finger tracking (extra fingers are ignored).
- Normalized, device-independent scoring in `domain/scoring/`.
- Local personal best persisted with `SharedPreferences`.
- Result feedback, validation errors and localized strings (English / Spanish).
- Unit tests for the analyzer and the game ViewModel.

## Scoring

`CircleAnalyzer` expects coordinates normalized to the shortest side of the
drawing surface, so scores do not depend on screen size, density or resolution.

The score is a weighted combination of:

| Component | Weight | What it measures |
| --- | --- | --- |
| Radial accuracy | 40% | Mean distance of points from the least-squares fitted circle |
| Closure | 20% | Distance between the end and the starting point |
| Coverage | 15% | Total angular sweep around the fitted center |
| Roundness | 15% | Radial isotropy: min/max distance from the fitted center (rotation invariant; catches squares and ellipses) |
| Smoothness | 10% | Backtracking and sharp turns along the stroke |

Invalid drawings are rejected with an `AnalysisError` instead of producing a
score: too few points, too small/large, non-finite coordinates, not circular,
incomplete, open, multiple loops or unstable strokes.

> The `CircleAnalysisResult` includes optional `CircleAnalysisMetrics` for
> debugging/analytics. A future backend leaderboard must re-run the same
> algorithm server-side and never trust a client-provided score.

## Brand

CircleRush follows the [Pibardos Labs identity](https://josemanuelluque.github.io/PibardosLabsWebsite/marca.html):

- **Orange Pibardos** `#E85D04`, bright `#FF7A1A`, soft `#FFC38A`, deep `#B8410A`, amber `#FFD166`.
- **Ink** `#0B0C10`, surfaces `#141821` / `#1B202B`, cream `#F3EFE4`, muted `#A9AEB8`.
- **Chakra Petch** (headings, scores), **DM Sans** (body), **JetBrains Mono** (labels), bundled
  as `res/font` resources under the SIL Open Font License 1.1.
- Dark grid + orange glow backdrop, warm rounded cards, dotted circle guides, orange offset
  shadows and pill buttons.

## Architecture

```text
app/src/main/java/com/jluqgon214/circlerush/
├── data/
│   └── repository/     SharedPreferencesBestScoreRepository
├── domain/
│   ├── model/          DrawingPoint
│   ├── repository/     BestScoreRepository
│   └── scoring/        CircleAnalyzer, AnalysisError, result/metrics
└── ui/
    ├── game/           GameScreen, GameViewModel, CircleDrawingView
    └── theme/          Material 3 dark theme
```

`CircleDrawingView` owns the live stroke for performance; the ViewModel only
receives the completed normalized stroke. State is exposed as immutable
`StateFlow<GameUiState>`.

## Build and test

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew bundleRelease
```

Minimum SDK is 26 (required by the adaptive launcher icons). Compile SDK is
37.1 (minor API level 1, required by Compose 1.13) and target SDK is 37.
Toolchain: Gradle 9.9.4, Android Gradle Plugin 9.5.3, Kotlin 2.5.0 and
Compose BOM 2026.12.00.

## Next steps (rankings)

1. Supabase Auth + `profiles` and `scores` tables with RLS.
2. Backend scoring endpoint (Edge Function) mirroring `CircleAnalyzer`.
3. Submit normalized drawing points, calculate/validate the score server-side,
   update the personal best and leaderboard, and show global rank.
4. Offline queue for pending submissions without losing local results.
