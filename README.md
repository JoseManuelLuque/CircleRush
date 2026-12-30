# CircleRush

CircleRush is an Android casual skill game built with Kotlin and Jetpack Compose.
Draw a single closed circle with one finger and get a 0.00% - 100.00% score based
on how closely the stroke matches a perfect circle.

## Current features

- Single-stroke circle drawing with one-finger tracking (extra fingers are ignored).
- Normalized, device-independent scoring in `domain/scoring/`.
- Local personal best persisted with `SharedPreferences`.
- Game modes: **Normal**, **No guide** and **Speed** (4 second limit).
- Animated score, S/A/B/C/D grade, confetti on a new best, share result action.
- Local history and stats (average, best 90%+ streak, last 10 games chart).
- Notifications-free first-run tutorial and optional sound effects with a toggle.
- Achievements derived from stats, modes, friends and ranking.
- Global, weekly and friends leaderboards.
- Anonymous profile with random unique nickname, editable nickname and friend code.
- Offline queue for score submissions (retried on next app start).
- Single AdMob anchored banner on the Play screen instead of the old retry button.
- Result feedback, validation errors and localized strings (English / Spanish).
- Unit tests for the analyzer, game ViewModel and history stats.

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
- **Global ranking**: top 50 all-time + the player's own position (`get_global_leaderboard`).
- **Weekly ranking**: best scores since Monday (`get_weekly_leaderboard`).
- **Friends ranking**: add/remove friends with their 6-character code and see
  the friends leaderboard (`get_friends_leaderboard`).
- **Per-mode rankings**: global, weekly and friends boards are filtered by
  Normal / No guide / Speed mode, each with its own per-mode best and rank.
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
# Optional: real AdMob IDs. Without them the banner uses Google test ads.
ADMOB_APP_ID=ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy
ADMOB_BANNER_UNIT_ID=ca-app-pub-xxxxxxxxxxxxxxxx/zzzzzzzzzz
```

Deploying backend changes:

```bash
npx supabase db push --remote --yes
npx supabase functions deploy submit-drawing --use-api
npx tsx supabase/tests/analyzer_test.ts
```

> Anonymous sessions are stored on the device. Clearing app data or changing
> phone without linking an account starts a new anonymous player. The local
> best score always remains available offline; failed submissions are queued
> locally (idempotent via `client_id`) and retried on the next app start.
>
> The Play screen includes a single AdMob banner. Debug builds always use
> Google test ads and show them immediately; release builds use the real
> `ADMOB_APP_ID` / `ADMOB_BANNER_UNIT_ID` from `local.properties` and require
> a published UMP consent message in AdMob (Privacy & messaging).

## Architecture

```text
app/src/main/java/com/pibardoslabs/circlerush/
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

## Deployment and legal

- **Package:** `com.pibardoslabs.circlerush`
- **Legal pages** (ready for GitHub Pages from `/docs`):
  - `docs/privacy-policy.html`
  - `docs/terms.html`
  - `docs/delete-account.html`
- **Play Store kit:** `docs/play-store/` with Spanish listing, data-safety answers,
  release checklist, 512px icon and 1024×500 feature graphic.
- **Release signing:** create a local `keystore.properties` (ignored by Git) with
  `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. The release build
  uses it automatically when present.
- **Release build:** `./gradlew bundleRelease` produces the signed, R8-minified
  AAB at `app/build/outputs/bundle/release/app-release.aab`.
- **Ads consent:** Google UMP (`com.google.android.ump:user-messaging-platform`)
  gathers consent on every launch; the banner only loads when ads are allowed.
  `local.properties` accepts `ADMOB_APP_ID` and `ADMOB_BANNER_UNIT_ID`.
- **Account deletion:** `delete-account` Edge Function permanently removes the
  authenticated user; available in Perfil and documented on the web page.

## Possible next steps

1. Offline queue for pending score submissions (the local result is already kept).
2. Link the anonymous account to email/Google so the profile survives a phone change.
3. Rate limiting / abuse controls in the Edge Function and username moderation.
4. Achievements, daily challenge or weekly leaderboard.
