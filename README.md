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

## Online features (Supabase)

- **Anonymous auth**: on first online use the app signs in anonymously, so the
  player gets a profile immediately without typing email or password.
- **Random nickname**: Postgres creates a random unique name (e.g.
  `SalvajeTigre7536`) and a 6-character friend code on signup. In **Perfil**
  the player can change the nickname to a unique one (3-20 chars,
  `[A-Za-z0-9_]`).
- **Global ranking**: top 50 + the player's own position (`get_global_leaderboard`).
- **Friends ranking**: add/remove friends with their 6-character code and see
  the friends leaderboard (`get_friends_leaderboard`).
- **Server-side scoring**: the app sends normalized drawing points to the
  `submit-drawing` Edge Function, which runs the TypeScript port of
  `CircleAnalyzer`, saves the score with the service role and returns the
  player's rank. The client never sends a score. The parity test is in
  `supabase/tests/analyzer_test.ts` with `golden_vectors.json` generated from
  the Kotlin analyzer.
- **Security**: tables have RLS and no direct `anon`/`authenticated` grants;
  all access goes through security-definer RPCs. The publishable key is the
  only key shipped in the app (via `local.properties` → `BuildConfig`).

### Local configuration

Add these to `local.properties` (ignored by Git):

```properties
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_...
```

Deploying backend changes:

```bash
npx supabase db push --remote --yes
npx supabase functions deploy submit-drawing --use-api
npx tsx supabase/tests/analyzer_test.ts
```

> Anonymous sessions are stored on the device. Clearing app data or changing
> phone without linking an account starts a new anonymous player. The local
> best score always remains available offline; an online submission that fails
> shows an error and can be retried by playing again.

## Architecture

```text
app/src/main/java/com/jluqgon214/circlerush/
├── data/
│   ├── remote/         SupabaseApi (Auth + PostgREST RPC + Edge Function)
│   └── repository/     SharedPreferencesBestScoreRepository, SupabaseCircleRushRepository
├── di/                 AppContainer
├── domain/
│   ├── model/          DrawingPoint, PlayerProfile, LeaderboardEntry, SubmitDrawingOutcome
│   ├── repository/     BestScoreRepository, CircleRushRepository
│   └── scoring/        CircleAnalyzer, AnalysisError, result/metrics
└── ui/
    ├── components/     BrandBackdrop, BrandHeader, shared brand UI
    ├── game/           GameScreen, GameViewModel, CircleDrawingView
    ├── ranking/        RankingScreen (global + friends), RankingViewModel
    ├── profile/        ProfileScreen, ProfileViewModel
    ├── theme/          Pibardos Labs palette, fonts, Material 3 theme
    └── CircleRushApp  Bottom navigation (Play / Ranking / Profile)

supabase/
├── migrations/         profiles, friendships, scores, RLS RPCs, triggers
├── functions/submit-drawing/  Edge Function + analyzer.ts
└── tests/              Golden scoring parity vectors + test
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

## Possible next steps

1. Offline queue for pending score submissions (the local result is already kept).
2. Link the anonymous account to email/Google so the profile survives a phone change.
3. Rate limiting / abuse controls in the Edge Function and username moderation.
4. Achievements, daily challenge or weekly leaderboard.
