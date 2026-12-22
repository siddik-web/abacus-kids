import { describe, expect, it } from 'vitest';
import { STOPS, newlyReached, rewardMap } from './map';
import { checkGate, makeGate } from '../parent/gate';
import { mulberry32 } from '../drills/generate';

describe('reward map', () => {
  it('starts on the beach with the next stop ahead', () => {
    const m = rewardMap(0);
    expect(m.reachedCount).toBe(1);
    expect(m.next?.id).toBe('shell');
    expect(m.starsToNext).toBe(3);
    expect(m.fractionToNext).toBe(0);
  });

  it('reaches a stop exactly at its star count', () => {
    expect(rewardMap(2).reachedCount).toBe(1);
    expect(rewardMap(3).reachedCount).toBe(2);
    expect(rewardMap(3).next?.id).toBe('crab');
  });

  it('reports progress between stops', () => {
    const m = rewardMap(5); // between 3 and 8
    expect(m.fractionToNext).toBeCloseTo(0.4);
    expect(m.starsToNext).toBe(3);
  });

  it('ends cleanly at the last stop', () => {
    const m = rewardMap(9999);
    expect(m.reachedCount).toBe(STOPS.length);
    expect(m.next).toBeNull();
    expect(m.starsToNext).toBe(0);
    expect(m.fractionToNext).toBe(1);
  });

  it('copes with odd input', () => {
    expect(rewardMap(-4).reachedCount).toBe(1);
    expect(rewardMap(NaN).reachedCount).toBe(1);
    expect(rewardMap(3.9).reachedCount).toBe(2);
  });

  it('has strictly increasing thresholds starting at 0', () => {
    expect(STOPS[0].stars).toBe(0);
    for (let i = 1; i < STOPS.length; i++) expect(STOPS[i].stars).toBeGreaterThan(STOPS[i - 1].stars);
  });

  it('lists stops newly reached by a session', () => {
    expect(newlyReached(2, 3).map((s) => s.id)).toEqual(['shell']);
    expect(newlyReached(2, 9).map((s) => s.id)).toEqual(['shell', 'crab']);
    expect(newlyReached(4, 6)).toEqual([]);
  });
});

describe('parent gate', () => {
  it('asks a two-digit by one-digit times question and checks the answer', () => {
    for (let seed = 1; seed <= 100; seed++) {
      const g = makeGate(mulberry32(seed));
      const m = g.question.match(/What is (\d+) × (\d)\?/)!;
      expect(m).not.toBeNull();
      expect(g.answer).toBe(Number(m[1]) * Number(m[2]));
      expect(g.answer).toBeGreaterThanOrEqual(72);
      expect(checkGate(g, g.answer)).toBe(true);
      expect(checkGate(g, g.answer + 1)).toBe(false);
      expect(checkGate(g, null)).toBe(false);
    }
  });
});
