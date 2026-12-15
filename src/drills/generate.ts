import type { Track } from '../lesson/types';
import type { DrillItem, DrillKind } from './types';
import { MAX_LEVEL } from './types';

export type Rng = () => number;

/** Small seeded random generator so drills are reproducible in tests. */
export function mulberry32(seed: number): Rng {
  let a = seed >>> 0;
  return () => {
    a = (a + 0x6d2b79f5) >>> 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

export const randInt = (rng: Rng, lo: number, hi: number) => lo + Math.floor(rng() * (hi - lo + 1));

export interface LevelSpec {
  rods: number;
  /** largest single term */
  max: number;
  /** terms in a rhythm/listening sequence */
  terms: number;
}

const JUNIOR: LevelSpec[] = [
  { rods: 1, max: 9, terms: 2 },
  { rods: 1, max: 9, terms: 3 },
  { rods: 2, max: 9, terms: 2 },
  { rods: 2, max: 9, terms: 3 },
  { rods: 2, max: 99, terms: 2 }
];

const SENIOR: LevelSpec[] = [
  { rods: 2, max: 9, terms: 2 },
  { rods: 2, max: 99, terms: 2 },
  { rods: 3, max: 99, terms: 3 },
  { rods: 3, max: 999, terms: 2 },
  { rods: 3, max: 999, terms: 3 }
];

export function clampLevel(level: number): number {
  return Math.min(MAX_LEVEL, Math.max(1, Math.round(level)));
}

export function levelSpec(track: Track, level: number): LevelSpec {
  return (track === 'junior' ? JUNIOR : SENIOR)[clampLevel(level) - 1];
}

/** Signed terms whose running total always stays between 0 and the rods' capacity. */
export function makeTerms(spec: LevelSpec, length: number, rng: Rng): number[] {
  const cap = 10 ** spec.rods - 1;
  const first = randInt(rng, 1, Math.min(spec.max, cap));
  const terms = [first];
  let run = first;
  for (let k = 1; k < length; k++) {
    const canAdd = cap - run >= 1;
    const canSub = run >= 1;
    const add = canAdd && (!canSub || rng() < 0.5);
    if (add) {
      const b = randInt(rng, 1, Math.min(spec.max, cap - run));
      terms.push(b);
      run += b;
    } else {
      const b = randInt(rng, 1, Math.min(spec.max, run));
      terms.push(-b);
      run -= b;
    }
  }
  return terms;
}

export function makeItem(kind: DrillKind, track: Track, level: number, rng: Rng): DrillItem {
  const spec = levelSpec(track, level);
  if (kind === 'flash') {
    const min = spec.max >= 10 ? 10 : 1;
    return { terms: [randInt(rng, min, Math.min(spec.max, 10 ** spec.rods - 1))] };
  }
  if (kind === 'rhythm') return { terms: makeTerms(spec, 2, rng) };
  // listening: a short spoken sequence, 3 terms at lower levels and up to 5 at the top
  return { terms: makeTerms(spec, Math.min(5, 3 + Math.floor((clampLevel(level) - 1) / 2)), rng) };
}
