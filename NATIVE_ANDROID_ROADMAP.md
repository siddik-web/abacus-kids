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
