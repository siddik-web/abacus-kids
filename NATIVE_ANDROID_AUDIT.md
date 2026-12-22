# Native Android — PWA Source Audit and Traceability

Audit baseline: `main` at the time of this audit. This is a source-level inventory, not a claim that Android parity is implemented.

## Existing product baseline

- Web app: React 19, TypeScript, Vite, Zustand 5, installable/offline PWA.
- Curriculum is data-driven JSON, discovered at build time.
- Two tracks with 8 lessons each (16 total).
- Device-local progress supports up to six children.
- No account, ads, analytics/tracking, cloud dependency or external links are part of the product direction.
- Existing automated checks: Vitest + Testing Library, curriculum validation script, TypeScript check and Vite production build.
- Existing Android branch is a native Compose scaffold only. The current home screen contains placeholder stats and navigation state; it is not connected to the learning engine or persistent data.

## Source-to-native traceability

| PWA capability | Current source of truth | Existing tests / validation | Native destination | Required parity evidence |
|---|---|---|---|---|
| App routing and home navigation | `src/App.tsx` | `src/App.test.tsx`, `src/polish.test.tsx` | Compose app shell + Navigation Compose | Route and back-stack UI tests |
| Junior/Senior track selection and curriculum order | `src/curriculum/index.ts`, `src/lesson/engine.ts`, `src/curriculum/{junior,senior}/*.json` | `src/curriculum/curriculum.test.ts`, curriculum validation script | Bundled Android curriculum repository + learning map | All 16 lesson IDs/order/content and unlock fixtures |
| Lesson data contract | `src/lesson/types.ts`, 16 JSON lesson files | Curriculum validation | Pure Kotlin lesson models + bundled JSON | Schema/answer/rod/unlock validation |
| Lesson flow, answers, mastery and stars | `src/lesson/engine.ts`, `src/lesson/LessonPlayer.tsx` | `src/lesson/engine.test.ts`, `src/lesson/LessonPlayer.test.tsx` | Lesson domain use cases + lesson player ViewModel/Compose screens | Same answers, mastery counts, result and stars for fixtures |
| Soroban bead math and interactions | `src/soroban/beads.ts`, `src/soroban/Soroban.tsx` | `src/soroban/beads.test.ts`, `src/soroban/Soroban.test.tsx` | Pure Kotlin bead model + native interactive Soroban | Exhaustive digit/tap and multi-rod conversion parity |
| Finger-technique hints | `src/lesson/hint.ts`, `src/lesson/HintPlayer.tsx` | `src/lesson/hint.test.ts`, `src/lesson/HintPlayer.test.tsx` | Hint generator + step-by-step Compose demo | Every emitted move is legal and final value equals answer |
| Flash/Rhythm/Listening generators and scoring | `src/drills/generate.ts`, `src/drills/engine.ts`, `src/drills/DrillPlayer.tsx` | `src/drills/drills.test.ts`, `src/drills/DrillPlayer.test.tsx` | Pure Kotlin drill engine + three native practice flows | Deterministic seeded fixtures, timing, levels and stars |
| Mental arithmetic and progressive fading | `src/mental/engine.ts`, `src/mental/MentalPlayer.tsx`, `src/mental/NumberPad.tsx` | `src/mental/mental.test.ts`, `src/mental/MentalPlayer.test.tsx` | Mental engine + four-stage native practice flow | Stage transition, every-third visualization turn, pad input |
| Profiles and profile lifecycle | `src/store/profile.ts`, `src/store/progress.ts` | `src/store/profile.test.ts` | Room-backed profile repository + profile ViewModels/screens | Six-profile cap, rename/remove/switch and isolated progress |
| Progress, streak, daily play time and limits | `src/store/profile.ts`, `src/store/progress.ts`, `src/usePlayTimer.ts`, `src/App.tsx` | `src/store/progress.test.ts`, app tests | Room-backed progress + lifecycle-aware timer + rest screen | Local-date, 60-day history, 10-second session minimum and limit behavior |
| Rewards and reward map | `src/rewards/map.ts`, `src/rewards/RewardMap.tsx` | `src/rewards/rewards.test.ts` | Rewards domain + native reward map/celebrations | Exact 10 stop thresholds and newly-reached behavior |
| Parent gate | `src/parent/gate.ts`, `src/parent/ParentGate.tsx` | Gate covered by app/parent tests where applicable | Native parent gate | Deterministic gate tests; clearly documented as child-proofing, not security |
| Parent dashboard and controls | `src/parent/ParentArea.tsx`, `src/store/profile.ts`, `src/store/progress.ts` | `src/App.test.tsx`, `src/store/progress.test.ts` | Parent Compose screens and ViewModels | Child management, progress, weak spots, limits, overrides and resets |
| Backup export/import and sanitization | `src/store/exportData.ts`, `src/store/progress.ts` | `src/store/exportData.test.ts` | Versioned Android backup codec + Storage Access Framework | PWA v2 import, Android export, malformed input safety and round-trip |
| Sound, voice and reduced motion settings | `src/store/settings.ts`, `src/audio.ts`, `src/useReducedMotion.ts` | App/polish tests | DataStore settings + Android audio and motion preferences | Persistence, mute/voice relationship, lifecycle and reduced-motion tests |
| Recorded and generated voice | `public/voice/Kore/*.wav`, `src/voice-phrases.json`, `src/audio.ts` | Audio behavior exercised in player tests as available | Bundled raw audio assets + Android audio player/TTS fallback | All referenced clips resolve offline; audio interruption/replay tests |
| PWA install/update and offline cache | `vite.config.ts`, `src/useInstallPrompt.ts`, `public/*` | Production build and documented offline checks | Android install package and bundled assets (not a service worker) | Clean-install airplane-mode test; no runtime network needed |
| Accessibility and responsive behavior | Components across `src/`, `src/styles.css`, `src/useReducedMotion.ts` | `src/polish.test.tsx`, documented axe/manual checks | Compose semantics, scalable layout, focus, motion preferences | TalkBack, font scale, contrast, touch target and device matrix |

## Canonical product rules captured from source

### Curriculum and lesson engine
- Junior topics: numbers 1–4, heaven bead, addition 1–4, friends of 5 add/subtract, friends of 10 add/subtract, review.
- Senior topics: two-digit numbers, addition without/with carry, subtraction without/with borrow, three digits, multiplication intro, division intro.
- Lesson content lives in JSON, not UI components.
- Lesson order and unlock chain are driven by lesson IDs and the lesson engine. Parent overrides may open lessons.
- Mastery counts correct answers only when within `maxSecondsEach` if the lesson defines a time limit. Slow-but-correct answers remain positively acknowledged.
- Lesson result awards 0–3 stars; preserve exact formula from `evaluateSession` and its tests.

### Soroban and hints
- Each rod has one heaven bead worth 5 and four earth beads worth 1.
- Rod index 0 is the leftmost/highest place; maximum is 13 rods.
- Earth bead taps move the selected bead and all beads closer to the beam as defined by `tapEarth`.
- Hints support direct moves, friends of 5, friends of 10, carry and borrow across rods; hints over 14 steps or unsupported problems are not shown.
- Finger assignments: thumb for earth-up; index for earth-down and heaven bead movement.

### Practice
- Drill levels are 1–5; four correct in a row raises level, three wrong in a row lowers it.
- Rhythm BPM by level: 50, 60, 70, 80, 90. Allowed beats: 8, 8, 6, 6, 5.
- Listening speaks terms in sequence and permits checking after the sequence is complete.
- Practice sessions default to three minutes; timers run only while an active question is in play.
- Mental mode has four stages: full beads, faint beads, ghost beads, hidden; every third question is a 3-second look-then-recall visualization; five correct raises a stage and three wrong lowers it.

### Profiles, rewards and parent area
- Maximum six profiles; each profile has its own track, lesson completion/stars/stats, drill records, lifetime stars, unlock overrides, streak, daily time and limit.
- Streak uses local YYYY-MM-DD dates; a missed day quietly resets current streak while preserving best streak.
- Play-time history keeps 60 days; sessions shorter than 10 seconds are ignored.
- Daily limit options: 10, 15, 20, 30, 45 or 60 minutes; a running question/lesson is not interrupted.
- Reward map has 10 stops at 0, 3, 8, 15, 25, 40, 60, 85, 115 and 150 lifetime stars; earned stops never relock.
- Parent gate is explicitly a child-proofing check, not security. Current source uses a two-digit multiplication question (12–19 × 6–9).
- Parent area includes child management, progress, 7-day play-time chart, average session, weak spots (below 70% after at least five answers), unlock overrides, limits, backup/import, and reset actions.

### Persistence and backup
- PWA progress key: `abacus-kids-progress`; Zustand persist schema version 2.
- PWA device settings key: `abacus-kids-settings`; settings include sound, voice, voiceName and reduceMotion.
- Backup format uses `app: "abacus-kids"`, `version: 2`, `activeId` and `profiles`.
- Import sanitizes untrusted JSON, drops unknown fields, clamps values, repairs IDs/dates and must leave existing data untouched on failure.
- Android must offer explicit user-initiated file export/import; it cannot directly access browser localStorage. The PWA remains the export source for migration.

## Known PWA limitations to preserve honestly (not silently invent)
- Parent multiplication gate is a child-proofing barrier, not an account/PIN security system.
- Hint demo animates bead moves and finger icons; it does not animate a realistic hand.
- Recorded audio clips currently ship for Kore; dynamic prompts may fall back to speech synthesis.
- Lesson intro animation identifiers exist in data but a general lesson-intro animation system is not yet implemented.
- PWA install prompt and service-worker update mechanics do not map one-to-one to Android; Android uses its package/update channel.

## Audit limitations and next verification
- This is a first-pass static source audit. P0 remains open until each domain source and its test file are reviewed in full and deterministic golden fixtures are committed.
- Confirm all lesson JSON IDs, counts, schema and assets programmatically in CI.
- Review all settings/audio edge cases and complete parent area action inventory before freezing the Android acceptance checklist.
- The initial Compose screen is a static visual prototype; its stats and nav selections are placeholder state and must be replaced with real repositories/ViewModels in the dashboard milestone.
