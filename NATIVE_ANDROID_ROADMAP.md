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
