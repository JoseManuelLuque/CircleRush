# AGENTS.md

# CircleRush

CircleRush is an Android casual skill game where the player draws a circle with one finger and receives a score based on how accurately the drawing resembles a perfect circle.

The application also includes a global leaderboard where players can compete using their highest valid score.

---

# 1. Product Vision

The core gameplay loop is:

```text
Open CircleRush
      ↓
Play
      ↓
Draw a circle
      ↓
Analyze the drawing
      ↓
Receive a score
      ↓
Beat your personal best
      ↓
Compete on the global leaderboard
```

The application should be:

- Simple.
- Fast.
- Competitive.
- Visually polished.
- Easy to understand.
- Lightweight.
- Suitable for casual short sessions.

The core interaction must remain the focus of the application.

Do not add unnecessary features to the MVP.

---

# 2. Main Features

The MVP must contain:

1. Home screen.
2. Circle drawing game.
3. Circle analysis and scoring.
4. Result screen.
5. Personal best score.
6. Global leaderboard.
7. User profile.
8. Username management.
9. Authentication.
10. Basic error handling.
11. Basic analytics and crash reporting.
12. Google Play production requirements.

Possible future features:

- Daily challenges.
- Weekly leaderboard.
- Friends leaderboard.
- Achievements.
- Statistics.
- Score sharing.
- Multiple game modes.
- Different shapes.
- Themes.
- Seasonal events.

Do not implement future features unless explicitly requested.

---

# 3. Technology Stack

## Android

- Kotlin
- Jetpack Compose
- Material 3
- MVVM
- Coroutines
- StateFlow
- Navigation Compose

## Backend

- Supabase
- PostgreSQL
- Supabase Auth
- Supabase Edge Functions
- Row Level Security (RLS)

## Development

- Android Studio
- Gradle Kotlin DSL
- Git
- GitHub

Use stable versions of dependencies whenever possible.

Do not introduce dependencies unnecessarily.

Before adding a new dependency, verify whether the functionality can be implemented using existing Android/Kotlin APIs or existing project dependencies.

---

# 4. Architecture

Use an MVVM-oriented architecture with clear separation of responsibilities.

Recommended structure:

```text
app/
└── src/main/java/com/circlerush/
    ├── data/
    │   ├── local/
    │   ├── remote/
    │   ├── model/
    │   └── repository/
    │
    ├── domain/
    │   ├── model/
    │   ├── repository/
    │   └── scoring/
    │
    ├── ui/
    │   ├── home/
    │   ├── game/
    │   ├── result/
    │   ├── leaderboard/
    │   ├── profile/
    │   ├── components/
    │   └── navigation/
    │
    ├── di/
    └── MainActivity.kt
```

The exact package structure may evolve as the project grows, but responsibilities must remain separated.

---

# 5. MVVM Rules

## Composables

Composables should primarily:

- Render UI.
- Observe UI state.
- Emit user actions.
- Handle UI-specific interactions.

Do not put business logic inside Composables.

Avoid direct database or network access from Composables.

---

## ViewModels

ViewModels should:

- Manage UI state.
- Process user actions.
- Call repositories.
- Coordinate application operations.
- Expose immutable `StateFlow`.

Example:

```kotlin
data class GameUiState(
    val isDrawing: Boolean = false,
    val points: List<DrawingPoint> = emptyList(),
    val score: Double? = null,
    val isSubmitting: Boolean = false,
    val error: String? = null
)
```

Prefer:

```kotlin
StateFlow<GameUiState>
```

over mutable state exposed directly to the UI.

---

## Repositories

Repositories must abstract data sources.

UI and ViewModels should not depend directly on Supabase implementation details.

Example:

```text
ViewModel
    ↓
Repository
    ↓
Supabase
```

---

# 6. Game Mechanics

The main game consists of drawing one continuous circle using one finger.

The application captures the user's pointer coordinates while drawing.

Represent points using:

```kotlin
data class DrawingPoint(
    val x: Float,
    val y: Float
)
```

A drawing should contain enough information to analyze:

- Pointer coordinates.
- Start timestamp.
- End timestamp.
- Drawing bounds.
- Number of points.

The game should reject obviously invalid drawings.

Examples:

- Too few points.
- Extremely short drawing.
- Invalid coordinates.
- Drawing that does not form a meaningful closed loop.
- Invalid or impossible input.

---

# 7. Circle Analysis

Circle analysis is core business logic and must not depend on Jetpack Compose.

Recommended package:

```text
domain/scoring/
```

Recommended components:

```text
DrawingValidator
CircleAnalyzer
CircleFit
ScoreCalculator
```

The scoring system should consider multiple characteristics.

At minimum:

1. Radius consistency.
2. Distance of points from the fitted circle.
3. Closure of the drawing.
4. Angular coverage.
5. Drawing smoothness.

The final score must be normalized to:

```text
0.00% - 100.00%
```

Never allow a score below `0.00` or above `100.00`.

---

# 8. Scoring Requirements

The scoring algorithm must be deterministic.

The same valid drawing data must produce the same score.

The algorithm should not depend on:

- Device model.
- Screen resolution.
- Frame rate.
- Network conditions.
- Random values.

Where possible, normalize coordinates so that the scoring algorithm is independent of device dimensions.

Do not calculate the final score directly from raw pixel distances without normalization.

---

# 9. Drawing Validation

The application should validate the drawing before calculating the score.

Validation should consider:

- Minimum number of points.
- Minimum drawing size.
- Maximum drawing size.
- Approximate closure.
- Angular coverage.
- Invalid coordinate values.
- Unrealistic input.

Invalid drawings should produce a user-friendly error instead of crashing.

---

# 10. Performance During Drawing

Drawing must feel immediate.

Do not perform expensive mathematical analysis on every pointer event unless there is a clear reason to do so.

Preferred flow:

```text
Pointer events
      ↓
Collect points
      ↓
Render path
      ↓
User finishes
      ↓
Analyze drawing
      ↓
Calculate score
```

Avoid unnecessary recompositions.

Avoid allocating large numbers of temporary objects during pointer movement.

---

# 11. Backend Architecture

The client must never be considered authoritative for leaderboard scores.

Preferred flow:

```text
User draws
     ↓
Android collects points
     ↓
Drawing submitted to backend
     ↓
Backend validates drawing
     ↓
Backend calculates score
     ↓
Backend determines personal best
     ↓
Leaderboard updated
```

Do not trust a client-provided final score.

The backend should calculate or validate the final score used for competitive ranking.

---

# 12. Supabase

Supabase is the initial backend.

Use:

- PostgreSQL.
- Supabase Auth.
- Edge Functions.
- Row Level Security.

Never expose privileged credentials inside the Android application.

Never place the Supabase service-role key in:

- Kotlin source files.
- `local.properties`.
- Build configuration distributed with the application.
- Git.
- Public repositories.

Only client-safe credentials may be included in the Android application.

---

# 13. Database

Keep the initial database schema simple.

## profiles

```text
id
username
best_score
games_played
created_at
updated_at
```

## scores

```text
id
user_id
score
created_at
```

Additional tables should only be introduced when required by a feature.

---

# 14. Database Security

Use Row Level Security.

Users must only be able to modify records they are authorized to modify.

Leaderboard information may be publicly readable where appropriate.

Users must not be able to arbitrarily modify:

```text
best_score
score
user_id
```

Competitive scores must be validated server-side.

---

# 15. Authentication

Use Supabase Auth.

Authentication should remain simple.

Do not request unnecessary personal information.

The application should clearly distinguish between:

- Authenticated users.
- Unauthenticated users.

Game functionality should remain usable without authentication where practical.

If authentication is required to submit a score, clearly communicate this to the user.

---

# 16. Usernames

Usernames must:

- Not be empty.
- Have a defined maximum length.
- Reject invalid characters.
- Be sanitized before display.
- Be unique if required by the product.
- Never be used as authentication credentials.

Do not collect unnecessary personal information.

---

# 17. Leaderboard

The leaderboard should display at minimum:

```text
Rank
Username
Best Score
```

Example:

```text
#1   Alex       99.82%
#2   Daniel     99.61%
#3   Chemi      99.42%
```

The user should be able to see their own global position even if they are outside the visible top rankings.

Avoid loading the entire leaderboard when unnecessary.

Use pagination or limited queries for large datasets.

---

# 18. Navigation

The main application navigation should contain:

```text
Home
Game
Leaderboard
Profile
```

Prefer Material 3 navigation patterns.

The game screen should be easily accessible.

---

# 19. UI / UX

CircleRush should have a game-oriented but clean visual identity.

The interface should prioritize:

- Large drawing area.
- Clear instructions.
- Minimal distractions.
- Large score display.
- Clear feedback.
- Fast transitions.

The primary action should always be obvious.

Example home concept:

```text
CIRCLE RUSH

How round can you draw?

        97.42%

     #12,431 WORLD

       [ PLAY ]

Home    Play    Ranking    Profile
```

The exact design may evolve.

Do not overcomplicate the UI.

---

# 20. Result Screen

After a completed drawing, show:

- Final score.
- Personal best.
- Whether a new personal best was achieved.
- Global ranking if available.
- Retry action.

Example:

```text
98.73%

NEW PERSONAL BEST!

🌍 #8,431

[ TRY AGAIN ]
```

Avoid excessive animations that delay the ability to play again.

---

# 21. Offline Behavior

The game itself should remain functional without an internet connection where practical.

When offline:

- Allow the user to play.
- Calculate the local result.
- Clearly indicate when a score cannot be submitted.
- Retry submission when appropriate.

Never lose the user's local result because of a temporary network failure.

Do not fabricate leaderboard information while offline.

---

# 22. Error Handling

Network and backend errors must never crash the application.

Handle at minimum:

- No internet connection.
- Authentication errors.
- Backend errors.
- Leaderboard loading errors.
- Score submission errors.
- Username update errors.
- Invalid drawing errors.

Error messages should be understandable to normal users.

Do not expose stack traces or backend implementation details to users.

---

# 23. Testing

The scoring algorithm is critical and must have unit tests.

At minimum test:

```text
Perfect circle
Slightly irregular circle
Ellipse / oval
Open circle
Very small drawing
Very large drawing
Random scribble
Insufficient points
Invalid coordinates
Incomplete drawing
```

Also test:

- ViewModels.
- Repositories where practical.
- Authentication flows.
- Leaderboard queries.
- Score submission.

Tests must not depend on network access unless they are explicitly integration tests.

---

# 24. Security / Anti-Cheat

The leaderboard is competitive.

Assume that malicious users may attempt to manipulate scores.

Minimum protections:

- Server-side score validation.
- Server-side score calculation where practical.
- RLS.
- Input validation.
- Rate limiting where practical.
- Maximum drawing size.
- Maximum number of points.
- Reasonable drawing duration limits.
- Reject impossible input.

The system does not need to provide perfect anti-cheat protection for the MVP, but obvious client-side score manipulation must not be possible.

---

# 25. Dependencies

Before adding a dependency:

1. Check existing project dependencies.
2. Check whether Android/Kotlin already provides the required functionality.
3. Prefer official Android/Jetpack libraries.
4. Verify the dependency is actively maintained.
5. Avoid adding libraries for trivial functionality.

Keep the dependency graph small.

---

# 26. Git Rules

Use meaningful commits.

Examples:

```text
feat: add circle drawing canvas
feat: implement circle scoring algorithm
test: add circle scoring tests
feat: add result screen
feat: add Supabase authentication
feat: add global leaderboard
feat: add username management
fix: reject incomplete circles
refactor: extract circle analyzer
```

Do not make commits with vague messages such as:

```text
update
changes
stuff
fix
test
```

Never commit:

- Passwords.
- API secrets.
- Supabase service-role keys.
- Keystores.
- Signing credentials.
- Private certificates.
- Local machine configuration containing secrets.

---

# 27. Agent Rules

When working as a coding agent:

## Before changing code

1. Inspect the existing project.
2. Understand the current architecture.
3. Identify related files.
4. Reuse existing implementations when possible.
5. Check whether the requested functionality already exists.

Do not rewrite existing code unnecessarily.

---

## When implementing features

Prefer small, incremental changes.

Do not modify unrelated files.

Do not change architecture without a concrete reason.

Do not replace an existing library or framework without explicit justification.

Do not introduce new technologies simply because they are available.

---

## When modifying dependencies

Do not add or upgrade dependencies automatically unless required.

If a dependency change is necessary:

1. Explain why it is needed.
2. Use a stable version.
3. Verify compatibility with the current Android project.

---

## When modifying the database

Never silently change production database structure.

Database schema changes must be represented as migrations.

Never manually modify production data as part of normal feature development.

---

## When modifying Supabase

Keep database migrations and Edge Functions inside the repository.

Never hardcode privileged credentials.

Respect existing RLS policies.

---

## When implementing scoring

Do not modify scoring weights or scoring behavior casually.

Any change to the scoring algorithm should:

1. Explain the reason.
2. Update relevant unit tests.
3. Verify existing test cases.
4. Consider whether old scores remain comparable.

Changing the scoring algorithm can invalidate the global leaderboard.

---

## When fixing bugs

First identify the root cause.

Avoid masking bugs with arbitrary delays, retries or state resets.

Prefer a minimal fix.

Add a regression test when appropriate.

---

# 28. Code Quality

Prefer:

- Small functions.
- Descriptive names.
- Immutable state.
- Explicit data models.
- Single responsibility.
- Kotlin idioms.
- `StateFlow`.
- Coroutines.
- Dependency injection where useful.

Avoid:

- God classes.
- Global mutable state.
- Business logic inside Composables.
- Magic numbers.
- Duplicate logic.
- Unnecessary abstractions.
- Premature optimization.

---

# 29. Configuration

Keep environment-specific configuration outside source control.

Use appropriate Android configuration mechanisms for:

- Supabase URL.
- Public client key.
- Build variants.
- Debug configuration.
- Release configuration.

Never treat the public client key as a secret, but never expose privileged credentials.

---

# 30. Build Requirements

The project must produce a signed Android App Bundle (`.aab`) for Google Play.

Before release:

- Build must succeed.
- Unit tests must pass.
- Release build must be tested on a physical Android device.
- No debug credentials may be included.
- No obvious crashes may remain.
- ProGuard/R8 configuration must be verified if enabled.

Use the current Google Play target SDK requirements at the time of release.

---

# 31. MVP Definition

The MVP is complete when a new user can:

```text
Install CircleRush
       ↓
Open the app
       ↓
Start a game
       ↓
Draw a circle
       ↓
Receive a score
       ↓
See their personal best
       ↓
Create/login to an account
       ↓
Choose a username
       ↓
Submit a valid score
       ↓
See the global leaderboard
       ↓
See their global position
```

The application must be stable enough for closed testing before production preparation begins.

---

# 32. Future Development

Potential future features include:

```text
Daily Challenge
Weekly Ranking
Friends
Achievements
Statistics
Score Sharing
Multiple Shapes
Game Modes
Seasonal Events
Cosmetics
Themes
```

Do not implement these features as part of the MVP.

The core circle game and leaderboard take priority.

---

# 33. Definition of Done

A feature is considered complete when:

- It works on a physical Android device.
- It follows the existing architecture.
- Relevant unit tests pass.
- Error states are handled.
- No secrets are exposed.
- No unrelated code was modified.
- No unnecessary dependencies were introduced.
- Performance is acceptable.
- The UI follows the existing CircleRush design.
- Git history contains a meaningful commit.
- Documentation is updated when necessary.

---

# 34. Agent Priority

When requirements conflict, prioritize them in this order:

1. Security.
2. Data integrity.
3. Correct gameplay/scoring.
4. Stability.
5. Existing architecture.
6. Performance.
7. UX.
8. Code simplicity.
9. New features.

Never sacrifice security or leaderboard integrity to implement a feature faster.

---

# 35. Project Principle

CircleRush should remain a simple game with a deep competitive loop.

The player should understand the game within seconds:

```text
DRAW
   ↓
SCORE
   ↓
BEAT YOUR RECORD
   ↓
CLIMB THE RANKING
```

Every technical and design decision should support this core experience.