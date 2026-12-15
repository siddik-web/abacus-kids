# Abacus Kids

An offline-first PWA that teaches soroban (abacus) and mental arithmetic to children aged 4-8, using a bead-first, small-steps method with finger technique, rhythm drills and mental visualization.

Two tracks:

- **Junior** (about ages 4-6): number recognition, bead counting, friends of 5 and 10, voice-guided.
- **Senior** (about ages 7-8+): two- and three-digit add/subtract with carry and borrow, intro multiplication and division.

No accounts, no ads, no tracking, no external links. Progress is stored on the device.

## Run it

```bash
npm install
npm run dev        # http://localhost:5173
npm test           # unit + component tests
npm run validate:curriculum
npm run build      # typecheck + production build (generates the service worker)
npm run preview
```

## Status

| Phase | What | State |
|-------|------|-------|
| 0 | Docs and scaffold, PWA, tests | done |
| 1 | Soroban component and bead math | done |
| 2 | Lesson engine and player (basic) | done, hint animations still to do |
| 3 | Drills (flash, rhythm, listening) | next |
| 4 | Mental mode (progressive fading) | planned; `hideBeads` prop already exists |
| 5 | Rewards and parent area | planned |
| 6 | Polish, Lighthouse, deploy | planned |

See `ARCHITECTURE.md` for how it is put together and `CURRICULUM.md` for adding lessons.

Do not use any third-party brand names, logos or proprietary workbook content in the app.
