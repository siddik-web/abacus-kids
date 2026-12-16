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
  drills/
    generate.ts       seeded item generators per track and level (flash, rhythm, listening)
    engine.ts         answers, rhythm timing, adaptive level, stars (pure, tested)
    DrillPlayer.tsx   timed 3-minute session UI with metronome and spoken sequences
  mental/
    engine.ts         fade stages, stage stepping, visualization turns, number pad entry (pure, tested)
    NumberPad.tsx     big kid-sized pad for typing answers
    MentalPlayer.tsx  timed session with fading beads and look-then-recall questions
  store/progress.ts   Zustand store (track, completed lessons, stars, drill records), persisted to localStorage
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

## Drills

- **Flash:** a number appears (and is spoken); the child sets it on the abacus.
- **Rhythm:** a two-term sum with the first term preset; a metronome ticks and a row of dots counts down the beats. Running out of beats is a gentle miss and the answer is shown. Tempo and beats per question get faster with level.
- **Listening:** 3 to 5 terms are spoken one at a time ("5, plus 3, minus 2"); the child keeps the running total on the abacus, and Check unlocks once the sequence has finished.
- **Adaptive difficulty:** 4 right in a row moves up a level, 3 wrong in a row moves down (levels 1-5). The level a session ends on is where the next one starts, stored per track and drill kind.
- Generated items always keep the running total between 0 and the rods' capacity, so they are always possible on the abacus. This is covered by tests.
- Sessions default to 3 minutes (`DEFAULT_DURATION`); the clock only runs while a question is active.

## Mental mode

Four stages, each a step further from the beads:

1. **Beads:** full abacus, answer set on the beads.
2. **Faint beads:** the abacus is drawn at 40% opacity (`beadOpacity`), answer still set on the beads.
3. **Ghost beads:** only a dashed outline is shown (`hideBeads`); the answer is typed on the number pad.
4. **In your head:** no abacus at all; number pad only.

- Questions are the same two-term sums as the rhythm drill, with difficulty 1 to 3 following the stage.
- Every third question is a **visualization question**: the beads show a number for 3 seconds, vanish, and the child types what they saw.
- 5 right in a row moves up a stage, 3 wrong in a row moves back one. The stage a session ends on is where the next one starts (stored under the `mental` practice kind).
- Wrong answers are always gentle ("Nice try! The answer is...").

## Known gaps (planned)
- Finger-technique hint animations (hints are text only today)
- Per-child profiles, parent gate and dashboard
- Recorded voice (speech synthesis is used for now)
