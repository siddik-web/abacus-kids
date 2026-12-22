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

## Adventure Island UI/UX redesign roadmap

The existing learning engine, curriculum, rewards, parent controls, and offline-first PWA are the functional foundation. The redesign focuses on making the experience more inviting and easier for children to navigate without removing or weakening existing capabilities.

### Product-wide requirements

Every milestone must:
- Preserve existing learning, practice, reward, profile, parent-control, and progress functionality.
- Preserve local-first data storage, installability, and offline lesson/practice use.
- Keep lesson order, curriculum content, and unlock rules authoritative; do not create a parallel progress model.
- Meet accessibility expectations: keyboard access, clear focus, semantic labels, readable contrast, reduced-motion support, and touch-friendly controls.
- Keep the app responsive on small phones, tablets, and desktop.
- Add or update automated tests for changed behavior and run the full validation suite before the milestone is considered complete.
- Avoid new runtime dependencies unless there is a clear, justified need.

### Milestones

| Milestone | Scope and expected outcome | Status |
|---|---|---|
| **M1 — Adventure Island dashboard** | Establish the visual direction and redesign the home screen with a welcoming adventure theme, child-friendly progress summary, clear primary action, and improved navigation. Preserve existing entry points and profile behavior. | Implemented on `feat/adventure-ui-redesign`; included in draft PR #3 |
| **M2 — Adventure Learning Map** | Present the existing curriculum as a visual journey. Clearly distinguish completed, next available, and locked lessons; show overall progress; launch the existing lesson player from an available stop. Reuse existing progress and unlock logic. | Implemented on `feat/adventure-ui-redesign`; CI passed (186 tests, curriculum validation, production build) |
| **M3 — Interactive Soroban experience** | Refine the abacus/soroban learning surface: make bead interactions, finger-technique guidance, place value, and arithmetic feedback easier for children to understand. Improve visual feedback and interaction affordances without changing calculation correctness or lesson content. | Implemented on `feat/adventure-ui-redesign`; CI passed (keyboard bead controls, accessible labels, value readout; 186 tests, curriculum validation, production build) |
| **M4 — Practice Game World** | Give Flash, Rhythm, Listening, and Mental practice a cohesive game-world presentation. Improve activity discovery, instructions, difficulty/level feedback, session flow, and completion feedback while preserving each drill's existing engine and saved level. | Implemented on `feat/adventure-ui-redesign`; CI passed (tests, curriculum validation, production build) |
| **M5 — Reward Experience** | Make stars, reward-map destinations, badges, treasure chests, and celebrations feel meaningful and consistent. Improve reward discovery and progress feedback while preserving existing reward thresholds, earned rewards, and persistence. | Implemented on `feat/adventure-ui-redesign`; CI passed (tests, curriculum validation, production build) |
| **M6 — Parent Dashboard** | Refresh the parent gate and parent area with clearer information hierarchy and safer, more understandable controls. Improve child/profile progress visibility, daily time-limit controls, lesson unlocks, and backup/restore flows without weakening the parent gate or changing data semantics. | Implemented on `feat/adventure-ui-redesign`; CI passed (tests, curriculum validation, production build) |
| **M7 — Final polish and release validation** | Complete responsive and small-screen polish; verify keyboard/screen-reader behavior, contrast, reduced motion, performance, and offline/PWA behavior; resolve visual inconsistencies; run regression, curriculum, production-build, and release checks. | UI/accessibility polish implemented on `feat/adventure-ui-redesign`; CI passed (193 tests, curriculum validation, production build); manual device, offline and Lighthouse checks remain |

### Completion and release criteria

A milestone is complete only when its UI changes are implemented, existing behavior remains intact, relevant regression tests are added or updated, and the applicable checks pass:

```bash
npm ci
npm test
npm run validate:curriculum
npm run build
```

The redesign is developed incrementally on `feat/adventure-ui-redesign`. Changes are reviewed through the draft pull request before they are merged; the roadmap in this README tracks the overall redesign, not a claim that planned milestones are already shipped.

See `ARCHITECTURE.md` for how it is put together and `CURRICULUM.md` for adding lessons.

Do not use any third-party brand names, logos or proprietary workbook content in the app.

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
