import { describe, expect, it } from 'vitest';
import { levelSpec, makeItem, makeTerms, mulberry32 } from './generate';
import {
  drillAnswer,
  drillStartValue,
  drillText,
  nextLevel,
  rhythmTiming,
  starsFor,
  streakSinceChange,
  termSpeech
} from './engine';
import type { DrillKind } from './types';
import type { Track } from '../lesson/types';

const kinds: DrillKind[] = ['flash', 'rhythm', 'listening'];
const tracks: Track[] = ['junior', 'senior'];

describe('generators', () => {
  it('are deterministic for a seed', () => {
    const a = makeItem('listening', 'senior', 3, mulberry32(42));
    const b = makeItem('listening', 'senior', 3, mulberry32(42));
    expect(a).toEqual(b);
  });

  it('always fit on the abacus: running total stays within 0 and capacity', () => {
    for (const track of tracks) {
      for (let level = 1; level <= 5; level++) {
        const spec = levelSpec(track, level);
        const cap = 10 ** spec.rods - 1;
        const rng = mulberry32(level * 7 + (track === 'junior' ? 1 : 2));
        for (const kind of kinds) {
          for (let n = 0; n < 300; n++) {
            const item = makeItem(kind, track, level, rng);
            let run = 0;
            for (const t of item.terms) {
              expect(Number.isInteger(t)).toBe(true);
              expect(t).not.toBe(0);
              expect(Math.abs(t)).toBeLessThanOrEqual(spec.max);
              run += t;
              expect(run).toBeGreaterThanOrEqual(0);
              expect(run).toBeLessThanOrEqual(cap);
            }
            expect(item.terms[0]).toBeGreaterThan(0);
          }
        }
      }
    }
  });

  it('flash items are a single number, rhythm has two terms, listening has 3 to 5', () => {
    const rng = mulberry32(1);
    expect(makeItem('flash', 'junior', 1, rng).terms).toHaveLength(1);
    expect(makeItem('rhythm', 'junior', 1, rng).terms).toHaveLength(2);
    for (let level = 1; level <= 5; level++) {
      const len = makeItem('listening', 'senior', level, rng).terms.length;
      expect(len).toBeGreaterThanOrEqual(3);
      expect(len).toBeLessThanOrEqual(5);
    }
  });

  it('flash numbers are two digits from level 3 on for junior', () => {
    const rng = mulberry32(5);
    for (let n = 0; n < 100; n++) {
      expect(makeItem('flash', 'junior', 1, rng).terms[0]).toBeLessThanOrEqual(9);
      expect(makeItem('flash', 'junior', 5, rng).terms[0]).toBeGreaterThanOrEqual(10);
    }
  });

  it('never needs impossible subtraction when the abacus is nearly full or empty', () => {
    const rng = mulberry32(9);
    const spec = { rods: 1, max: 9, terms: 5 };
    for (let n = 0; n < 500; n++) {
      let run = 0;
      for (const t of makeTerms(spec, 5, rng)) {
        run += t;
        expect(run).toBeGreaterThanOrEqual(0);
        expect(run).toBeLessThanOrEqual(9);
      }
    }
  });
});

describe('engine', () => {
  it('computes answers, text and start values', () => {
    const item = { terms: [5, 3, -2] };
    expect(drillAnswer(item)).toBe(6);
    expect(drillText(item)).toBe('5 + 3 - 2');
    expect(drillText({ terms: [7] })).toBe('7');
    expect(drillStartValue('rhythm', item)).toBe(5);
    expect(drillStartValue('listening', item)).toBe(0);
    expect(drillStartValue('flash', { terms: [7] })).toBe(0);
  });

  it('speaks sequence terms naturally', () => {
    const item = { terms: [5, 3, -2] };
    expect([0, 1, 2].map((i) => termSpeech(item, i))).toEqual(['5', 'plus 3', 'minus 2']);
  });

  it('rhythm gets faster with level', () => {
    expect(rhythmTiming(1).secondsPerItem).toBeGreaterThan(rhythmTiming(5).secondsPerItem);
    expect(rhythmTiming(1).beatMs).toBe(1200);
    expect(rhythmTiming(99).bpm).toBe(90);
  });

  it('moves up after 4 right in a row and down after 3 wrong in a row', () => {
    expect(nextLevel(2, [true, true, true, true])).toBe(3);
    expect(nextLevel(2, [true, true, false, true])).toBe(2);
    expect(nextLevel(5, [true, true, true, true])).toBe(5);
    expect(nextLevel(3, [true, false, false, false])).toBe(2);
    expect(nextLevel(1, [false, false, false])).toBe(1);
    expect(nextLevel(3, [false, false])).toBe(3);
  });

  it('streaks only look at answers since the last level change', () => {
    expect(streakSinceChange([true, true, true, true, false], 4)).toEqual([false]);
  });

  it('awards stars gently', () => {
    expect(starsFor(10, 10)).toBe(3);
    expect(starsFor(8, 10)).toBe(2);
    expect(starsFor(5, 10)).toBe(1);
    expect(starsFor(1, 10)).toBe(0);
    expect(starsFor(2, 2)).toBe(0);
  });
});
