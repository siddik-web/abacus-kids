/** The reward map: a path of stops on "Abacus Island". Stars only ever add up, so stops never lock again. */
export interface Stop {
  id: string;
  icon: string;
  name: string;
  /** total stars earned needed to reach this stop */
  stars: number;
}

export const STOPS: Stop[] = [
  { id: 'start', icon: '🏖️', name: 'Sandy Beach', stars: 0 },
  { id: 'shell', icon: '🐚', name: 'Shiny Shell', stars: 3 },
  { id: 'crab', icon: '🦀', name: 'Crabby Cove', stars: 8 },
  { id: 'fish', icon: '🐠', name: 'Fish Reef', stars: 15 },
  { id: 'boat', icon: '⛵', name: 'Sailboat Bay', stars: 25 },
  { id: 'palm', icon: '🌴', name: 'Palm Jungle', stars: 40 },
  { id: 'dolphin', icon: '🐬', name: 'Dolphin Lagoon', stars: 60 },
  { id: 'volcano', icon: '🌋', name: 'Volcano Peak', stars: 85 },
  { id: 'rainbow', icon: '🌈', name: 'Rainbow Falls', stars: 115 },
  { id: 'treasure', icon: '👑', name: 'Treasure Island', stars: 150 }
];

export interface MapState {
  stops: (Stop & { reached: boolean })[];
  reachedCount: number;
  /** the next stop to reach, or null at the end of the map */
  next: Stop | null;
  starsToNext: number;
  /** 0 to 1 progress between the last reached stop and the next one */
  fractionToNext: number;
}

export function rewardMap(starsEarned: number): MapState {
  const earned = Math.max(0, Math.floor(Number.isFinite(starsEarned) ? starsEarned : 0));
  const stops = STOPS.map((s) => ({ ...s, reached: earned >= s.stars }));
  const reachedCount = stops.filter((s) => s.reached).length;
  const next = STOPS.find((s) => earned < s.stars) ?? null;
  const last = STOPS[reachedCount - 1];
  const fractionToNext = next ? (earned - last.stars) / (next.stars - last.stars) : 1;
  return { stops, reachedCount, next, starsToNext: next ? next.stars - earned : 0, fractionToNext };
}

/** Stops newly reached when the star total goes from `before` to `after` (for a little celebration). */
export function newlyReached(before: number, after: number): Stop[] {
  return STOPS.filter((s) => before < s.stars && after >= s.stars);
}
