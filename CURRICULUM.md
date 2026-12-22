# Curriculum guide

All lesson content lives in `src/curriculum/junior/*.json` and `src/curriculum/senior/*.json`. Files are picked up automatically; the file name must be `<id>.json`. Lessons play in order of `id` (use zero-padded numbers: `j-01-...`, `j-02-...`).

## Schema

```json
{
  "id": "j-04-friends-of-5",
  "track": "junior",
  "title": "Friends of 5: adding",
  "rods": 1,
  "intro": { "voice": "Five has friends!", "animation": "friends5-add" },
  "problems": [
    { "type": "add", "operands": [3, 2], "hint": "use-heaven-bead" }
  ],
  "mastery": { "correct": 8, "of": 10, "maxSecondsEach": 12 },
  "unlocks": "j-05-friends-of-5-subtract"
}
```

| Field | Meaning |
|-------|---------|
| `rods` | How many rods the abacus shows (1-13). Answers and first operands must fit. |
| `intro.voice` | Spoken and shown at the start. Keep it short and kid-friendly. |
| `intro.animation` | Optional id of a demo animation (not built yet). |
| `problems[].type` | `set`, `add`, `sub`, `mul`, `div` |
| `problems[].operands` | `set`: `[n]`. `add`/`sub`: `[a, b, ...]` and `a` is pre-set on the abacus. `mul`/`div`: `[a, b]`; the child shows the result. |
| `problems[].hint` | Optional hint id. Known ids: `use-heaven-bead`, `give-back-heaven`, `carry-to-tens`, `borrow-from-tens`. |
| `mastery` | Master the lesson by getting `correct` of `of` questions right (drawn at random from `problems`) (and under `maxSecondsEach` seconds, if set). |
| `unlocks` | Id of the next lesson, or `null` for the last one. The first lesson of a track is always open. |

## Adding or replacing lessons

1. Add a JSON file in the right track folder (or edit an existing one).
2. Provide at least 4 different problems (more gives more variety; duplicates are rejected). Every answer must be a whole number, not negative, and fit on `rods` rods.
3. Link the chain with `unlocks`.
4. Run `npm run validate:curriculum`.

## Seed curriculum (generic, standard progression)

Junior: numbers 1-4, heaven bead, add 1-4, friends of 5 (add, subtract), friends of 10 (add, subtract), review, numbers to 99, adding tens, three numbers, add and take away.
Senior: two-digit numbers, add without/with carry, subtract without/with borrow, three digits, multiplication intro, division intro, three numbers, times tables 6 to 9, bigger multiplication, bigger division.

This is a generic abacus progression written for this app. To follow a specific workbook, replace the seed files with lessons that mirror its topic order, using your own problems.
