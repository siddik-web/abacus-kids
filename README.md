# Abacus Kids

An offline-first PWA that teaches soroban (abacus) and mental arithmetic to children aged 4-8, using a bead-first, small-steps method with finger technique, rhythm drills and mental visualization.

Two tracks:

- **Junior** (about ages 4-6): number recognition, bead counting, friends of 5 and 10, voice-guided.
- **Senior** (about ages 7-8+): two- and three-digit add/subtract with carry and borrow, intro multiplication and division.

No accounts, no ads, no tracking, no external links. Progress is stored on the device, for up to 6 children. A parent area (behind a two-digit multiplication check) shows progress, sets a daily time limit, unlocks lessons and makes backups.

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
| 2 | Lesson engine and player | done, with finger-technique hints |
| 3 | Drills (flash, rhythm, listening) | done |
| 4 | Mental mode (progressive fading) | done |
| 5 | Rewards and parent area | done |
| 6 | Polish, offline, accessibility, release checks | done; deploy config ready (`vercel.json`) |

See `ARCHITECTURE.md` for how it is put together and `CURRICULUM.md` for adding lessons.

Do not use any third-party brand names, logos or proprietary workbook content in the app.

## Voice clips

The voice is pre-recorded with Gemini TTS; anything not yet recorded uses the browser's voice. Record the missing clips (needs ffmpeg and a Gemini API key), then commit them:

```bash
GEMINI_API_KEY=your-key npm run voice              # PowerShell: $env:GEMINI_API_KEY="your-key"; npm run voice
npm run voice -- --dry-run                         # list what is missing
npm run voice -- --voice=Puck                      # another voice; then add it to SHIPPED_VOICES
```

It skips clips that exist, so run it again if a rate limit stops it. Run it after adding lessons too.

## Deploy (Vercel)

The app is a static Vite build, so it deploys with no server.

1. In Vercel, choose **Add New, Project**, and import `siddik-web/abacus-kids`.
2. Leave the defaults (Framework: Vite, build command `npm run build`, output folder `dist`).
3. Deploy. Every push to `main` then redeploys automatically.

`vercel.json` adds security headers (a strict content security policy, no framing, no referrer) and sets caching so that new versions reach devices quickly: the service worker and page are always revalidated, hashed assets are cached for a year. The app updates itself in the background when a new version is deployed.

## Release checks (done before the first deploy)

Run against the production build, served with the same headers as `vercel.json`, in a real Chromium:

- Lighthouse (mobile): Performance 100, Accessibility 100, Best Practices 100, SEO 100.
- axe accessibility scan of 22 screens (home, lessons, practice, rewards, lesson, hint demo, all drills, mental mode, parent gate, parent area, confirm dialog, rest screen): no violations.
- Offline: after one visit the app loads and plays with the network switched off (service worker controls the page; 11 files precached).
- No console errors or content security policy violations; no sideways scrolling or clipped elements at 320, 390, 768, 844x390 (landscape) and 1280 pixel widths.
- 171 automated tests, including a brute-force check that every add and subtract hint is legal and ends on the right answer.

## Finger technique

Hints use the standard two-finger soroban method: the **thumb** pulls bottom beads up to the bar; the **index finger** pushes bottom beads down and moves the top bead. If your instructor teaches the finger movements differently, adjust `FINGER_ICON`, the finger choice in `move()` and the wording in `stepText()` in `src/lesson/hint.ts`; the bead moves themselves (friends of 5, carrying, borrowing) are standard.

## Icons

PNG icons are generated from `public/icon.svg` and `public/icon-maskable.svg` with `node scripts/generate-icons.mjs` (needs Playwright installed; it is not a project dependency).
