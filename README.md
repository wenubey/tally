# Tally — Game Score Keeper

[![CI](https://github.com/wenubey/tally/actions/workflows/ci.yml/badge.svg)](https://github.com/wenubey/tally/actions/workflows/ci.yml)

A fast, friendly score keeper for card and board games, built with Kotlin and Jetpack Compose.
Offline, no account, no ads, no tracking.

<p>
  <img src="app/src/main/play/listings/en-US/graphics/phone-screenshots/2.png" width="200" alt="Scoreboard">
  <img src="app/src/main/play/listings/en-US/graphics/phone-screenshots/3.png" width="200" alt="Points keypad">
  <img src="app/src/main/play/listings/en-US/graphics/phone-screenshots/4.png" width="200" alt="Rounds table">
  <img src="app/src/main/play/listings/en-US/graphics/phone-screenshots/5.png" width="200" alt="Results">
</p>

## Features

- 2–8 players, each with their own colour; highest-wins or lowest-wins scoring
- Optional target score that offers to end the game when someone reaches it
- Tap −/+ for single points, **hold to keep counting** (one undo step per hold)
- Keypad with quick +5/+10/+20/+50 and negative points
- Round-by-round table; **tap any past round to correct it**
- Undo for every action, including moving to the next round
- Final standings with a celebration, then rematch with the same players in one tap
- Light/dark theme, keep-screen-on while playing, respects "remove animations"

## Tech

| Area | Choice |
|---|---|
| UI | Jetpack Compose, Material 3, type-safe Navigation Compose |
| Architecture | MVVM with unidirectional data flow; one immutable `UiState` per screen via `StateFlow` |
| Data | Room (games, players, score entries), DataStore (settings) |
| DI | Koin |
| Async | Coroutines + Flow; score writes serialised through a `Mutex` so rapid taps land in order |
| Release | R8 minification + resource shrinking, Play App Signing |

```
app/src/main/java/com/wenubey/tally
├── core/designsystem   theme, colours, Nunito type, player palette, confetti, shared components
├── data                Room entities/DAO/repository, DataStore settings
├── domain              Game model, standings (ranking, ties, targets, round rows)
├── feature             games list · new game · play (scoreboard, keypad, rounds, results) · settings
├── navigation          type-safe routes
└── di                  Koin modules
```

## Tests

```bash
./gradlew testDebugUnitTest          # domain logic and view models (JUnit, Truth, Turbine)
./gradlew connectedDebugAndroidTest  # Room repository and Compose UI tests on a device/emulator
```

## Releasing

Store listing, graphics and release notes live in [`app/src/main/play`](app/src/main/play)
([Gradle Play Publisher](https://github.com/Triple-T/gradle-play-publisher)).

```bash
git tag -a v1.2.3 -m "What changed for players" && git push origin v1.2.3
```

[`release.yml`](.github/workflows/release.yml) then runs the unit tests, builds a signed bundle
(versionName `1.2.3`, versionCode `10203`), uploads it to Play's internal track and creates a
GitHub release. Promotion to production waits for approval in the `production` environment.

### Building a release locally

The upload key is never committed. Create `keystore.properties` in the project root:

```properties
storeFile=/absolute/path/to/upload.jks
storePassword=…
keyAlias=upload
keyPassword=…
```

then run `./gradlew bundleRelease`. Without that file the release build is produced unsigned.

## Claude Code tooling

The repo ships its own [Claude Code](https://claude.com/claude-code) skills and agents in [`.claude/`](.claude):

| | Name | What it does |
|---|---|---|
| Skill | [`android-release`](.claude/skills/android-release/SKILL.md) | Checks main is green, proposes the next version and player-facing notes, tags after confirmation, watches the Play upload |
| Skill | [`play-store-assets`](.claude/skills/play-store-assets/SKILL.md) | Seeds demo data on an emulator, captures every screen in demo mode and frames captioned store screenshots |
| Agent | [`ci-doctor`](.claude/agents/ci-doctor.md) | Finds the root cause of a failed CI or release run, with log evidence and the smallest fix |
| Agent | [`play-policy-check`](.claude/agents/play-policy-check.md) | Audits target API, permissions, Data safety consistency, listing limits and graphics before a release |

## Privacy

Tally stores everything on the device and never connects to the internet.
[Privacy policy](https://wenubey.github.io/tally-privacy/).

## Credits

Nunito font © The Nunito Project Authors, licensed under the
[SIL Open Font License 1.1](third_party/nunito/OFL.txt).
