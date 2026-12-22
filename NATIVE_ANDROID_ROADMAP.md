# Abacus Kids — Native Android App

This branch develops a fully native Android application alongside the existing React PWA. It is not a WebView wrapper.

## Product direction

A premium-feeling, child-friendly Adventure Island experience: polished Material 3 surfaces, expressive but restrained illustration, warm color, clear hierarchy, delightful micro-interactions, and fast one-handed interactions. Premium visual quality does not mean adding ads, tracking, accounts, or dark patterns.

## Non-negotiable requirements

- Preserve the Junior and Senior learning tracks, curriculum sequence, lesson unlock rules, Soroban interactions, Flash/Rhythm/Listening practice, Mental practice, rewards, child profiles (up to six), parent area, and progress semantics.
- Offline-first: all core lessons and practice must work without a network connection.
- Local-first privacy: no account, ads, analytics/tracking, or external links.
- Port and verify the existing arithmetic, bead movement, hint, drill, reward, and progress rules; do not silently redesign the pedagogy.
- Accessibility: TalkBack semantics, scalable text, sufficient contrast, touch targets, keyboard/switch access where applicable, and reduced-motion-aware animation.
- Keep the PWA intact. Native Android work stays isolated in this branch until reviewed.
- Use Kotlin + Jetpack Compose + Material 3. No WebView and no unnecessary runtime dependencies.

## Milestones

| Milestone | Scope | Status |
|---|---|---|
| A0 — Native foundation | Android application module, Kotlin/Compose setup, app theme, navigation foundation, build configuration and CI-ready structure. | In progress |
| A1 — Adventure home | Premium native dashboard, child/profile switcher, progress overview, continue-learning action and bottom navigation. | Planned |
| A2 — Learning map | Junior/Senior tracks, curriculum journey, completed/current/locked states, existing unlock semantics. | Planned |
| A3 — Native Soroban | Touch-first bead interactions, place-value readout, finger-technique guidance and accessible alternatives. | Planned |
| A4 — Practice world | Flash, Rhythm, Listening and Mental modes with compact answer flows and reliable timers/audio. | Planned |
| A5 — Rewards | Stars, badges, treasure collection and celebrations using existing thresholds and persistence rules. | Planned |
| A6 — Parent dashboard | Parent gate, profiles, progress, time limits, lesson access, sound/accessibility settings and backup/restore. | Planned |
| A7 — Offline data and migration | Durable local persistence, schema/versioning, backup/restore, import/export compatibility strategy and offline verification. | Planned |
| A8 — Quality and release | Automated unit/UI tests, accessibility checks, small-phone/tablet layouts, performance, signed build and Play release readiness. | Planned |

## Architecture direction

- UI: Jetpack Compose, Material 3, Navigation Compose.
- State: screen-level ViewModels and immutable UI state; keep domain rules independent of Compose.
- Domain: Kotlin ports of the existing tested curriculum and learning engines, with parity tests against documented fixtures.
- Persistence: local database/preferences selected during A7; no cloud dependency.
- Audio: Android-native playback with bundled assets and lifecycle-safe audio focus handling.
- Testing: pure Kotlin domain tests, Compose UI tests, persistence/offline tests, and curriculum validation.

## Definition of done

A milestone is complete only when the relevant implementation and regression tests exist and the Android module builds. A milestone must not be marked complete based on source files alone. Preserve the existing PWA and its CI.

## Full feature-parity checklist (source of truth: current PWA)

The Android release is not feature-complete until every item below is implemented and covered by appropriate tests. A visually complete dashboard is not a substitute for functional parity.

### Learning tracks and curriculum
- [ ] Junior track: number recognition, bead counting, friends of 5 and 10, voice-guided learning.
- [ ] Senior track: two- and three-digit addition/subtraction, carry/borrow, introductory multiplication and division.
- [ ] Preserve every existing lesson, its sequence, content, difficulty, instructions, and completion criteria.
- [ ] Preserve completed/current/locked lesson states, prerequisites, unlock rules, and parent-authorized lesson unlocks.
- [ ] Preserve lesson resume/continue behavior and progress semantics.

### Soroban and lesson player
- [ ] Native interactive Soroban with correct bead movement and place-value representation.
- [ ] Preserve calculation correctness and the existing friends-of-5/friends-of-10, carry, and borrow hint logic.
- [ ] Preserve finger-technique guidance, step-by-step hints, feedback, and accessible non-touch alternatives.
- [ ] Handle rotations, small screens, TalkBack, and large text without hiding the abacus or essential actions.

### Practice modes
- [ ] Flash drills: existing prompts, timing, answer validation, levels, and saved progress.
- [ ] Rhythm drills: existing rhythm/timing behavior, audio cues, answer flow, and saved level.
- [ ] Listening drills: bundled/offline audio, replay behavior, answer validation, and saved progress.
- [ ] Mental arithmetic: progressive fading/visualization behavior, difficulty progression, and saved progress.
- [ ] Preserve session start, pause/resume where supported, completion, scoring, and feedback semantics for every mode.

### Profiles, rewards, and parent features
- [ ] Support up to six local child profiles, including create/select/switch/edit behavior and isolated per-child progress.
- [ ] Preserve stars, reward thresholds, earned rewards, badges, reward-map destinations, treasure, and celebration triggers.
- [ ] Preserve the parent multiplication gate and ensure child-facing navigation cannot bypass it.
- [ ] Parent dashboard: per-child progress, activity/learning overview, and current settings.
- [ ] Daily screen-time limit and its enforcement behavior.
- [ ] Parent-controlled lesson unlocking.
- [ ] Sound/audio and accessibility preferences, including persistence.
- [ ] Local backup and restore; validate malformed/incompatible backups and avoid accidental data loss.

### Offline, privacy, and platform behavior
- [ ] First-run and returning-user core learning flows work with airplane mode enabled; bundle curriculum, required illustrations, fonts, and audio.
- [ ] All progress, profiles, rewards, settings, and limits persist locally across process death and device restart.
- [ ] No login/account requirement, ads, analytics/tracking, cloud dependency, or external links.
- [ ] Clear data ownership and migration/versioning behavior; backup/export must be user-initiated and understandable.
- [ ] Handle app backgrounding, interruption, audio focus, process recreation, and device rotation safely.

### Accessibility and device coverage
- [ ] TalkBack labels, roles, state announcements, logical focus order, and meaningful error/success feedback.
- [ ] Dynamic font scaling, contrast, minimum touch targets, keyboard/switch support where applicable, and reduced-motion support.
- [ ] Verify compact phones, standard phones, tablets, portrait, and landscape; no clipped essential controls.

### Parity verification
- [ ] Inventory the PWA's actual routes, lesson/curriculum data, stores, domain functions, settings, and persistence before porting each feature; do not rely only on this summary checklist.
- [ ] Create shared golden fixtures for curriculum, arithmetic/hints, unlocks, scoring, rewards, and progress; compare Kotlin results against the PWA behavior.
- [ ] Add tests for each feature group, persistence/migrations, multi-profile isolation, parent-gate enforcement, and offline operation.
- [ ] Maintain a traceability table mapping every PWA feature/source module to its Android screen, domain implementation, and test. Mark an item complete only when all three are present.
- [ ] Run the Android build and test suite on CI. Keep the existing PWA build and tests green; do not modify PWA behavior as a shortcut.

If a PWA capability is discovered that is not listed here, add it to this checklist and roadmap before declaring parity. Any proposed omission or behavior change must be explicitly reviewed rather than silently dropped.
## End-to-end delivery plan

The order below is intentional. Domain parity and data safety come before screen-by-screen polish, so the native UI is built on verified behavior rather than guessed rules. Work is delivered as small, reviewable commits on this branch.

| Phase | Milestone | Implementation work | Exit gate |
|---|---|---|---|
| P0 | Product and source audit | First-pass source inventory and source-to-Android traceability recorded in `NATIVE_ANDROID_AUDIT.md`; canonical rules and known limitations documented. Full review of every source/test and golden fixture capture remain. | In progress: complete detailed domain/test review and deterministic parity fixtures before closing P0. |
| P1 | Android foundation | Existing pinned AGP/Kotlin/Compose setup reviewed; Android CI workflow added at `.github/workflows/android.yml` (Gradle 8.13, JDK 17, SDK 36; lint, unit tests and debug assembly). Gradle wrapper, tests, release build and CI execution still required. | In progress: workflow must run successfully; add wrapper and initial automated smoke tests; verify debug/release variants and PWA regression. |
| P2 | Domain and curriculum parity | Port curriculum models and all 16 lesson JSON files; track/lesson ordering, prerequisites, unlock overrides, lesson mastery, answer validation, seeded drill generation, adaptive levels, mental stages, hint generation, stars/streak/time and reward map rules. Keep business logic pure Kotlin. | Golden parity tests match the PWA for curriculum, arithmetic, hints, unlocks, drill generation/scoring, mental progression, rewards and profile calculations. |
| P3 | Local data and profile foundation | **In progress:** Room v1 profile table/DAO/database, repository, up-to-six profile operations, DataStore device settings and active-profile preference, PWA v2-compatible backup codec, safe profile sanitization, and initial unit/instrumentation tests added. Remaining: committed Room schema baseline and migration tests, active-profile removal/restart lifecycle coverage, and a verified CI run. | Pending: Room schema is committed and migration tests, DataStore persistence tests, process-restart behavior, multi-profile isolation, and backup round-trip/invalid-file tests pass. No network required. |
| P4 | Native app shell and dashboard | **In progress:** Added a profile-backed AdventureHomeViewModel and connected the home dashboard to Room/DataStore. The dashboard now displays the selected child's name/avatar, real stars, current streak, today's recorded practice minutes, track completion progress and next unlocked lesson. Added child profile selection and creation (six-profile cap), plus a parent-tools route. Explore now opens the native learning map; Rewards remains an interim destination pending P8. | Pending: verify on Android CI/emulator; add onboarding and stronger UI tests; connect Explore to the learning map and Rewards to the reward map in later milestones. |
| P5 | Learning map and lesson player | **In progress:** Added a native Junior/Senior learning map using the bundled 16-lesson curriculum, persisted track selection, completed/current/locked states, parent unlock overrides, replay for completed lessons, lesson introduction, question/feedback/result flow and mastery-based progress recording. The first lesson session uses an accessible numeric answer field; native Soroban bead interaction remains P6. | Pending: successful Android CI, Compose UI tests for track/map/lesson flow, rotation/process-resume behavior, and verified mastery/unlock progression on emulator. |
| P6 | Soroban and hint experience | Port bead math and controlled value model; implement touch-first native bead board, accessible number entry/keyboard alternative, place-value labels, finger technique and step-by-step hint demo. | Exhaustive and randomized bead/hint parity tests pass; interaction, TalkBack and small-screen UI tests pass. |
| P7 | Practice world | **In progress:** Added the four-mode native Practice World, seeded drill generation, flash reveal/hide, rhythm metronome and beat deadline, spoken Listening sequence with replay, adaptive level/stage updates, pause/resume, foreground/background pause handling, and native Soroban input. Mental questions now use the PWA's Flash/Rhythm generators, with full/faint/ghost/hidden bead presentation, 3-second visualization turns, and bundled Kore stage/look/recall WAV clips under `android/app/src/main/res/raw`. Active play time, not wall-clock pause time, is saved. Remaining: exact speech-completion timing, full lifecycle/process-recovery tests, mode-specific Compose end-to-end tests, and offline verification. | Each mode has end-to-end session tests, timer/background/audio interruption tests and saved-progress parity. All modes work in airplane mode. |
| P8 | Rewards and parent area | Implement star totals, reward stops/badges/celebrations, streaks, parent multiplication gate, child management, progress/weak spots, 7-day play-time view, daily limits/rest screen, lesson unlock controls, sound/voice/reduced-motion settings, backup/restore and reset confirmations. | Parent gate and destructive actions are tested; settings and limits persist; reward thresholds and per-child statistics match PWA. |
| P9 | Hardening and release candidate | Full accessibility review, font scaling, TalkBack traversal, contrast/touch target audit, reduced motion, compact phones/tablets/landscape, performance/battery/audio focus, database migration and backup recovery, crash/error handling, privacy/data-safety review, signed AAB and Play listing assets. | Release checklist passes on physical Android devices; no critical/high defects; all automated suites and PWA regression checks pass. |
| P10 | Release and maintenance | Internal Play testing, staged rollout, crash/ANR review using platform-provided diagnostics without adding third-party tracking, release notes, support/backup guidance and a documented rollback plan. | Internal test sign-off, production release approval and a repeatable versioned release process. |

## Work packages and dependency rules

1. **Audit before porting:** inspect the real PWA implementation and tests, not just this roadmap. Record exact inputs/outputs and edge cases for each domain module.
2. **Domain before UI:** port and test calculations, curriculum, hints, scoring, unlocks and rewards as pure Kotlin. Compose screens must call these shared domain rules rather than reimplement them.
3. **Persistence before broad feature rollout:** define stable profile/progress/settings models and schema migrations before connecting every screen. Avoid temporary in-memory progress.
4. **Vertical slices:** after the foundation, each feature should include domain logic, repository persistence, ViewModel state, Compose UI, accessibility semantics and tests before moving on.
5. **Parity fixtures:** keep fixtures generated from the existing PWA behavior and compare Kotlin outputs. Where exact random sequences differ, inject deterministic seeds and compare the same generated inputs.
6. **PWA backup compatibility:** Android cannot silently read the PWA browser's localStorage. Provide explicit export from PWA and import into Android using the existing abacus-kids JSON backup format, with validation and a non-destructive preview/confirmation.
7. **No feature shortcuts:** do not replace listening with text-only prompts, rhythm with a static quiz, mental mode with ordinary sums, parent tools with placeholders, or the Soroban with a decorative image.
8. **No premature completion labels:** a milestone is done only after code, tests, CI build and its exit gate are all complete. UI screenshots or a successful Kotlin compile alone are insufficient.

## Technical decisions to validate in P0/P1

- Kotlin + Jetpack Compose + Material 3; native navigation and screen-level ViewModels.
- Pure Kotlin domain module/package with no Android or Compose dependencies.
- Room for structured child/progress/session data; DataStore for device preferences. Confirm schema from the PWA data model before freezing entities.
- Repository interfaces so UI state does not depend directly on database implementation.
- Bundled JSON curriculum and audio assets; no runtime network dependency for learning.
- Android-native audio player with lifecycle-safe release, audio focus and replay controls.
- Gradle wrapper, dependency locking/version catalog and CI tasks for unit tests, lint, debug build and release build.
- Minimum Android API 26; target SDK updated to the current supported Play requirement at release time.

## Definition of project completion

The project is complete only when:
- Every item in the feature-parity checklist is implemented and traceable to a PWA source feature.
- All 16 current lessons and all four practice modes work end-to-end.
- Profiles, progress, settings, rewards and parent controls persist correctly.
- PWA v2 backup can be safely imported into Android and Android data can be exported/restored.
- Core app functionality works offline from a clean install after bundled content is installed; no sign-in or server is required.
- Domain parity, persistence, Compose UI, accessibility and offline tests pass in CI.
- A release AAB installs and runs on representative physical devices, with manual accessibility and offline checks recorded.
- The existing PWA source, behavior and deployment pipeline remain unchanged and green.

## Progress reporting format

For each milestone, report: **implemented**, **tests added**, **commands/checks run**, **results**, **known limitations**, **remaining work**, and the exact commit/branch. Do not describe unexecuted checks as passed. The first deliverable is P0's traceability audit and P1's buildable Android foundation—not another static dashboard mockup.

## Execution log

- **2026-12-22 — Started P0/P1.** Added `NATIVE_ANDROID_AUDIT.md` with a first-pass source-to-native traceability inventory, current PWA domain rules, data/backup contracts, assets and known limitations. Added `.github/workflows/android.yml` to run Android lint, unit tests and debug assembly using JDK 17, Gradle 8.13 and Android SDK 36. These checks have not yet been observed running; no Android build is claimed as passing. P0 audit remains open pending detailed source/test review and golden fixtures. P1 remains open pending wrapper, tests and successful CI execution.
- **2026-12-22 — P1 follow-up.** Added an initial Compose home-screen smoke test at `android/app/src/androidTest/java/com/rockscoder/abacuskids/AdventureHomeTest.kt` and wired emulator execution into the Android workflow. The first workflow attempt failed during the Android SDK setup step before Gradle ran; it did not establish whether the app compiles. Updated SDK setup to install/accept packages in the setup action and corrected the workflow. The revised run has not yet been confirmed. The smoke test currently verifies only the prototype shell and is not feature-parity coverage.

- **2026-12-22 — P2 first domain slice.** Added `domain/Soroban.kt` and `domain/LessonEngine.kt` as Android-independent Kotlin domain code, plus JUnit tests covering bead conversion/taps, invalid input, lesson problem arithmetic, mastery timing/stars, seeded session selection and prerequisite unlocking. CI workflows were triggered by these commits and were still running at the time of this update; compile/test status is not yet confirmed.


- **2026-12-22 — Android CI failure diagnosed and first compile fix committed.** The first actual Android workflow reached Kotlin compilation and failed in the prototype `MainActivity.kt`: an invalid explicit import of the `Modifier.weight` scope extension and an unescaped line break in a string literal. Both were corrected in commit `5e00903f46b7ba167b6075f813574751dfde9465`. The previous green run was the repository's existing PWA CI workflow, not the Android workflow; it must not be counted as Android validation.

- **2026-12-22 — P2 hint and drill domain ports added.** Added a Kotlin port of the PWA two-finger hint algorithm, including friend-of-5, carry, borrow, step wording and the 14-step cap, with unit tests. Added Flash/Rhythm/Listening generation and scoring rules, level specifications, Mulberry32 seeded RNG, rhythm timing, answer/prompt/speech helpers, adaptive levels and star thresholds, with unit tests. Commits: `5b0e549b1b8fa1bb0a02024c65cdb06396bf17af`, `88e9431ecc42562e17e5ea0d19def12875970ae0`, `c493156fc36496a99c3e1f96b9fece1f4656ea54`, `5248c94ac0929dcf6d565ba5cb233dcaa3ad3b13`.

- **2026-12-22 — Android workflow serialization.** Added branch-scoped concurrency cancellation to `.github/workflows/android.yml` in commit `72bcf6efe84584b70fee826074b13609e41b7683` to prevent redundant native builds from accumulating. Android workflow run `51107584082` is confirmed failed at Kotlin compilation; the fixed-source build and new domain tests are queued/running in later runs and are not yet declared green.

- **2026-12-22 — P2 Mental arithmetic domain port added.** Added all four fade stages (full/faint/ghost/hidden), stage-specific input modes and voice prompts, three-second look-then-recall turns every third question, difficulty mapping, five-correct/three-wrong stage adaptation, and number-pad entry helpers. Added unit tests for stage transitions, visualization visibility, fade/input parity, and keypad behavior. Commits: `8b25edbe1cdeab45f1dfbadf76f84ff22b849f9a`, `66a9c64d5f2ee8a0a48e5720fa6139abf1e474cf`.


- **2026-12-22 — Full offline curriculum bundled.** Imported all 16 lesson definitions directly from the PWA JSON source (8 Junior, 8 Senior), preserving lesson IDs, order, titles, rods, intro voice/animation metadata, every problem and operand, mastery thresholds/time limits, and unlock links. Added curriculum lookup/track helpers and parity tests for count, ordering, unlocks, metadata, advanced operations and answer bounds. Commits: `71723c48fb31313e76d56dc7ad2c06f77215d29a`, `afc2364cf9f0e1f9d415760cacbefd2c8a24f21e`, `7a64e7362e50b2769ac90f384511890013ad9eda`.


- **2026-12-22 — P3 local persistence foundation started.** Added Room 2.8.4 profile entity/DAO/database (schema v1), a repository with profile CRUD and six-child cap, DataStore preferences for sound/voice/reduced motion/voice choice/active profile, profile domain rules for streaks, lesson/drill summaries, play-time retention, limits and weak spots, and a validated PWA v2 backup codec. A shared Gson adapter writes `track` as lowercase (`junior`/`senior`) so exported JSON remains compatible with the PWA format. Added JVM profile/backup tests and emulator-backed Room repository tests; Android CI now includes an emulator job for instrumented tests. Commits include `a708bd3f914dc945fac091ab365823dc2504f84a`, `9160df8db0c85e0efdb542ddc62ce6b060dabcf2`, `46a94a986eaa3c9e3e7aaa97cd51a153411fab6b`, `58ac42ac97caf387fd56133dc0476155a127a8c1`, `e371b7d2776b8c22d3c7f6b0663cbfd9cd8436c6`, `b5472a96d11e316fca1a4f87ef5b063372753633`, `e9a26611a00517bb0eca62797f178199c56938ef`, `52d38b99814bc60218ad0f87914c660d1280c771`, and `64d4046fbe713c367b59df879a270952047b23bf`.



- **2026-12-22 — P3 persistence test expansion and CI dependency repair.** Added emulator instrumentation coverage for DataStore settings persistence across repository instances and validation of unsupported voice/blank profile IDs in `SettingsRepositoryTest.kt`, plus Room database close/reopen persistence coverage in `ProfileRepositoryRestartTest.kt`. The previous Android run `51111036537` reached Gradle but failed before project compilation because the configured KSP plugin version `2.2.21-2.0.4` could not be resolved. Updated KSP to the published KSP2 release `2.3.16` (compatible with Kotlin Gradle Plugin 2.2.21) in commit `4f2ce310cbb5b213ac492e3b703e05db22699b24`; the settings tests were added in `8c8606940a5d2839e2d5826588469308b1a2f23d`. The PWA regression run `51111525836` passed. Android run `51111525935` was superseded/cancelled by the subsequent test commit; the current Android run is `51111681015` and was still in progress when this entry was written. Native validation is not yet counted as passing.

- **2026-12-22 — P3 lifecycle hardening and build-tool correction.** CI run `51116544927` failed before source compilation because the KSP plugin marker for version `2.3.16` could not be resolved. Replaced KSP with Kotlin KAPT `2.2.21` for the Room compiler and retained Room schema export arguments; this avoids relying on the unresolved plugin marker. Added an explicit `AppContainer.removeProfile` operation that refuses to delete the last/unknown profile and selects a remaining child when the active child is removed. Added instrumentation coverage for active-child deletion/fallback and last-child protection. Reviewed the actual PWA `src/store/exportData.ts` contract: `app`, `version`, `exportedAt`, `activeId`, and `profiles`; Android codec uses the same v2 envelope and lowercase track values. The KAPT build, Room schema generation and new emulator tests still require a successful CI run; no native build is claimed green.


- **2026-12-22 — P3 backup file workflow and P4 live dashboard slice.** Added a native Android Parent Tools screen using the Storage Access Framework to export the active family's profiles as the PWA-compatible v2 JSON backup and restore a validated backup transactionally. Registered the screen and linked it from Parents navigation. Added `AdventureHomeViewModel` to observe Room profiles and DataStore active-profile settings, derive the next unlocked lesson from the bundled curriculum, and calculate the current child's visible streak, today's practice minutes and track completion. Replaced hard-coded dashboard stats with persisted values and added profile switching/creation with the six-child limit. Explore and Rewards remain interim destinations; the learning map, actual lesson launch, and reward-map screens are not implemented yet. Android run `51119584670` was cancelled by later commits before build/test completion. Latest Android run `51120763375` is queued for commit `881440c453ce601f78cb2169f51634ab724f565a`; do not treat the new screen as verified until it completes. P3 remains open pending schema/migration coverage and successful CI verification.


- **2026-12-22 — P5 first vertical slice.** Replaced the Explore placeholder with a profile-backed Junior/Senior learning map. Lesson states are derived from the existing Kotlin unlock engine, completed IDs, and parent unlock overrides; completed lessons can be replayed. Added track switching persisted to the active Room profile, a lesson intro and question/feedback/result flow using the existing session generator, answer checker, timing/mastery/star engine, and persistence through ProfileRules.applyLesson. Added unit coverage for initial unlock, progression, parent overrides, replay, and the 8+8 track split. The numeric answer entry is a temporary P5 interaction; interactive Soroban beads and hint demonstrations are explicitly P6. Android CI is being rerun for this code batch; no result is claimed until lint, unit, build and emulator tests finish.


- **2026-12-22 — P7 practice-world parity slice.** Expanded the native Practice World beyond its initial screen: Flash now hides its prompt after a timed reveal; Rhythm uses the level BPM/beat count with a native tone metronome and misses on deadline; Listening auto-plays and can restart its spoken sequence; all modes accept the Soroban where appropriate. Mental arithmetic now generates its questions through the same Flash/Rhythm domain generators used by the PWA, preserves every-third-question visualization and stage progression, renders faint/ghost/hidden states without exposing the numeric readout, and plays six bundled Kore voice prompts offline (four stage introductions plus look-at-beads and recall prompts). Practice audio and timers pause when the app leaves the foreground; saved duration excludes paused time. Added a Compose regression test for ghost-board accessibility and hidden numeric readout. P7 remains in progress: CI and emulator validation are still required, as are robust process recreation, speech-completion synchronization and full end-to-end mode tests.


- **2026-12-22 — P7 Practice World UI regression coverage.** Added emulator Compose tests that verify all four practice modes are discoverable and that Flash, Listening, and Mental sessions expose their core question, replay/answer, stage, and pause/finish controls. These tests complement the pure Kotlin seeded-generation, timing, scoring and mental-progression tests; they do not yet prove full three-minute session completion, audio focus behavior, process-death recovery, or airplane-mode playback. Android CI for the preceding offline-voice commit is still running; the new tests will be included in the next Android workflow run.


- **2026-12-23 — P7 practice session reliability.** Practice mode, stage/level, question index, score, answer entry, Soroban value, feedback, timer, pause state and result-save guard now use saveable Compose state scoped to the active child. The countdown uses monotonic elapsed time so delayed UI frames do not accumulate timer drift. Backgrounding pauses the session and stops speech/metronome playback; disposable resources are released with the screen. Result submission is guarded against repeat taps. Added a Compose state-restoration regression test for a paused Flash session. Process-death restoration of the complete audio playback position is not supported; speech/audio restarts from a safe point after the user resumes.
