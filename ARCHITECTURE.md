# Architecture

## Stack
React 19 + TypeScript + Vite, `vite-plugin-pwa` (installable, offline), Zustand for state, Vitest + Testing Library for tests.

## Layout

```
src/
  soroban/
    beads.ts          pure bead math: numberToBeads, beadsToNumber, tapEarth, tapHeaven
    Soroban.tsx       SVG abacus: rods, value, onChange, readOnly, showLabels, hideBeads, highlightRod
  lesson/
    types.ts          Lesson, Problem, Attempt
    engine.ts         expectedAnswer, mastery, unlocking (pure, fully tested)
    LessonPlayer.tsx  intro -> problems -> feedback -> result
  curriculum/
    junior/*.json     lesson content (data only)
    senior/*.json
    index.ts          loads all lesson JSON at build time
  store/progress.ts   Zustand store (track, completed lessons, stars), persisted to localStorage
  audio.ts            tiny WebAudio sounds, vibration, speech synthesis (all optional, fail silently)
scripts/
  validate-curriculum.mjs   schema + answer-fits-on-rods + unlock-chain checks
```

## Key decisions

- **The soroban is a controlled component.** The value is the single source of truth; the beads are derived from it with `numberToBeads`. Rod index 0 is the leftmost (highest place).
- **Answers are read from the abacus.** The child leaves the answer on the beads; `isCorrect` compares the number they show with `expectedAnswer`.
- **Lessons are data.** Components never contain lesson content. The validator keeps the JSON honest.
- **Mastery** counts a correct answer only if it was also fast enough (when `maxSecondsEach` is set). Slow-but-correct answers still get praise, never a negative message.
- **Dragging and tapping** both work. Touch targets are at least 64px wide.
- **Sound** uses a small WebAudio helper instead of an audio library for now (no assets to cache). Swap in Howler later if recorded sounds are wanted.
- **Storage** is `localStorage` via Zustand persist for now. Planned: move to IndexedDB (Dexie) when the parent area and per-child profiles arrive in Phase 5.

## Known gaps (planned)
- Finger-technique hint animations (hints are text only today)
- Per-child profiles, parent gate and dashboard
- Drills and mental mode screens
- Recorded voice (speech synthesis is used for now)
