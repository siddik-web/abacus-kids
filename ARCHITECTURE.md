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
    hint.ts           finger-technique step generator for add and subtract (pure, brute-force tested)
    HintPlayer.tsx    shows those steps on a copy of the abacus, one move at a time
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
  rewards/
    map.ts            the reward map ("Abacus Island"): stops, progress, newly reached stops (pure)
    RewardMap.tsx     rewards tab and the celebration banner
  parent/
    gate.ts           times-table question for the grown-ups check (pure)
    ParentGate.tsx    the check screen, reuses the number pad
    ParentArea.tsx    children, progress, weak spots, daily limit, lesson unlocks, backup and reset
  store/
    profile.ts        a child's data and all the logic on it: results, streak, play time, limits, weak spots (pure)
    exportData.ts     backup file: build, parse and sanitize untrusted input (pure)
    progress.ts       Zustand store of children, persisted to localStorage (version 2)
    settings.ts       device settings: sound, voice, reduce motion (persisted)
  usePlayTimer.ts     counts visible play seconds while a lesson or drill is open
  useReducedMotion.ts device setting or parent setting, whichever asks for less motion
  useInstallPrompt.ts "add to home screen" support
  ErrorBoundary.tsx   friendly screen instead of a blank page if something breaks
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
- **Storage** is `localStorage` via Zustand persist (small data, synchronous, simple). IndexedDB was considered and not needed at this size.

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

## Children, rewards and the parent area

- **Children:** up to 6 profiles, each with their own track, lessons, stars, streak, practice records and play time. The store keeps `profiles` and `activeId`. Data saved by the old single-child versions is migrated into the first child (store version 2).
- **Stars and the reward map:** every star a session earns is added to `starsEarned`, which only goes up, so reward stops never lock again. Ten stops from 0 to 150 stars. A banner celebrates newly reached stops.
- **Streak:** counts consecutive days with at least one session. It is gentle: it only counts up, a missed day quietly starts again at 1 with no warning or loss message, and the best streak is kept. Dates are local `YYYY-MM-DD` strings passed into pure functions, so it is fully testable.
- **Play time:** `usePlayTimer` counts seconds only while the page is visible, and `addTime` stores seconds and session counts per day (last 60 days). Sessions under 10 seconds are ignored.
- **Daily limit:** parents choose 10 to 60 minutes. When the day's time is used up, the home screen is replaced by a friendly rest screen. A question or lesson in progress is never cut off.
- **Parent gate:** a times-table question (6 to 9 times 6 to 9) answered on the number pad. A wrong answer asks a new question. It is a guard against small children, not security.
- **Parent area:** per-child progress, a 7-day play time chart, average session length, weak spots (under 70% correct after at least 5 answers), lesson unlock overrides, daily limit, add, rename and remove children, backup export and import, reset one child or everything. Destructive actions ask for confirmation in the page.
- **Backup file:** JSON with `app`, `version` and `profiles`. Import treats the file as untrusted: unknown fields are dropped, numbers are clamped, bad dates and ids are repaired, and a failed import leaves the current data untouched.

## Finger-technique hints

`buildHint(problem, rods)` works out the exact bead moves for add and subtract problems with any number of terms and digits, working left to right like a real soroban:

- direct moves: thumb pulls bottom beads up; index finger pushes them down
- friend of 5: add the top bead and take away the friend, or the reverse for subtraction
- friend of 10: carry 1 to the next rod then take away the friend, or borrow 1 then add the friend; carries and borrows can chain across rods (99 + 1, 100 - 1)

Each step records the rod, the move, the finger, the abacus value before and after, and an optional note ("Friend of 5", "Carry", "Borrow"). The generator checks its own result against the real answer and returns `null` when it cannot make a useful hint (more than 14 steps, numbers that do not fit, multiplication or division). Tests replay every hint for all two-rod additions and subtractions, plus thousands of random three-rod and three-term cases, validating every step as a legal bead move.

In a lesson, the Hint button swaps the child's abacus for the demo, which plays automatically and can be stepped through with buttons; "My turn!" brings back the child's own beads exactly as they left them. With reduced motion on, nothing plays by itself.

## Settings, accessibility and offline

- **Settings** (sounds, spoken instructions, reduce motion) are per device and remembered. Muting sound also silences speech. Reduce motion follows the device setting too, and sets a `data-reduce-motion` attribute that switches off every CSS transition and animation.
- **Accessibility:** every screen was scanned with axe (see README). Notable choices: real headings on every screen, progress bars with roles and names, star and timer displays with roles, a visible focus outline, 44px or larger touch targets, and no information carried by colour alone.
- **Touch:** double-tap zoom, pull-to-refresh and text selection are switched off on the play screens so a child's taps do not trigger them.
- **Offline:** the service worker precaches the whole app, so it works after a single visit. `registerType: 'autoUpdate'` installs new versions in the background.
- **Errors:** an error boundary shows a friendly screen with a Try again button; progress lives on the device and is not lost.

## Known gaps (planned)
- Hint demos show a moving abacus and finger icons, not an animated hand
- Parent gate is a child-proofing check only; there is no PIN or account
- Recorded voice (speech synthesis is used for now)
