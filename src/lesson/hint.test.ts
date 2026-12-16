import { describe, expect, it } from 'vitest';
import { MAX_STEPS, buildHint, stepText } from './hint';
import type { Hint, HintStep } from './hint';
import { beadsToNumber, numberToBeads } from '../soroban/beads';
import type { RodState } from '../soroban/beads';
import { mulberry32, randInt } from '../drills/generate';
import type { Problem } from './types';

/** Replay a hint on real beads, checking every step is a legal single-finger move. */
function replay(hint: Hint, rods: number) {
  let beads: RodState[] = numberToBeads(hint.start, rods);
  let prev = hint.start;
  for (const s of hint.steps) {
    expect(beadsToNumber(beads)).toBe(s.before);
    expect(s.before).toBe(prev);
    expect(s.count).toBeGreaterThan(0);
    expect(s.rod).toBe(rods - 1 - s.place);
    const r = beads[s.rod];
    let next = r;
    if (s.move === 'earth-up') next = { ...r, earth: r.earth + s.count };
    if (s.move === 'earth-down') next = { ...r, earth: r.earth - s.count };
    if (s.move === 'heaven-down') {
      expect(r.heaven).toBe(false);
      next = { ...r, heaven: true };
    }
    if (s.move === 'heaven-up') {
      expect(r.heaven).toBe(true);
      next = { ...r, heaven: false };
    }
    expect(next.earth).toBeGreaterThanOrEqual(0);
    expect(next.earth).toBeLessThanOrEqual(4);
    expect(s.finger).toBe(s.move === 'earth-up' ? 'thumb' : 'index');
    beads = beads.map((b, i) => (i === s.rod ? next : b));
    expect(beadsToNumber(beads)).toBe(s.after);
    prev = s.after;
  }
  expect(prev).toBe(hint.answer);
}

const add = (...operands: number[]): Problem => ({ type: 'add', operands });
const sub = (...operands: number[]): Problem => ({ type: 'sub', operands });

describe('known examples', () => {
  it('direct add uses the thumb', () => {
    const h = buildHint(add(1, 2), 1)!;
    expect(h.steps).toHaveLength(1);
    expect(h.steps[0]).toMatchObject({ move: 'earth-up', count: 2, finger: 'thumb', before: 1, after: 3 });
    expect(h.steps[0].note).toBeUndefined();
  });

  it('3 + 4 is a friend of 5: top bead down, take 1 bottom bead away', () => {
    const h = buildHint(add(3, 4), 1)!;
    expect(h.steps.map((s) => [s.move, s.count, s.note])).toEqual([
      ['heaven-down', 1, 'friend5'],
      ['earth-down', 1, 'friend5']
    ]);
    expect(h.answer).toBe(7);
  });

  it('adding 6 to 2 uses the top bead and one bottom bead', () => {
    const h = buildHint(add(2, 6), 1)!;
    expect(h.steps.map((s) => [s.move, s.count])).toEqual([
      ['heaven-down', 1],
      ['earth-up', 1]
    ]);
  });

  it('7 + 5 carries: add 1 on the tens rod, then take 5 away on the ones rod', () => {
    const h = buildHint(add(7, 5), 2)!;
    expect(h.steps[0]).toMatchObject({ rod: 0, place: 1, move: 'earth-up', count: 1, note: 'carry' });
    expect(h.steps.slice(1).every((s) => s.place === 0 && s.note === 'carry')).toBe(true);
    expect(h.answer).toBe(12);
    replay(h, 2);
  });

  it('subtracting with a friend of 5: 7 - 3', () => {
    const h = buildHint(sub(7, 3), 1)!;
    expect(h.steps.map((s) => [s.move, s.count, s.note])).toEqual([
      ['heaven-up', 1, 'friend5'],
      ['earth-up', 2, 'friend5']
    ]);
  });

  it('13 - 6 borrows from the tens rod', () => {
    const h = buildHint(sub(13, 6), 2)!;
    expect(h.steps[0]).toMatchObject({ place: 1, move: 'earth-down', count: 1, note: 'borrow' });
    expect(h.answer).toBe(7);
    replay(h, 2);
  });

  it('borrows across a zero: 100 - 1', () => {
    const h = buildHint(sub(100, 1), 3)!;
    expect(h.answer).toBe(99);
    replay(h, 3);
  });

  it('carries across nines: 99 + 1', () => {
    const h = buildHint(add(99, 1), 3)!;
    expect(h.answer).toBe(100);
    replay(h, 3);
  });

  it('handles several terms', () => {
    const h = buildHint(add(5, 3, 4), 2)!;
    expect(new Set(h.steps.map((s) => s.op))).toEqual(new Set(['+3', '+4']));
    expect(h.answer).toBe(12);
    replay(h, 2);
    const s = buildHint(sub(9, 4, 3), 1)!;
    expect(s.answer).toBe(2);
    replay(s, 1);
  });

  it('works left to right on multi-digit terms', () => {
    const h = buildHint(add(23, 48), 2)!;
    expect(h.steps[0].place).toBe(1); // tens first
    expect(h.answer).toBe(71);
    replay(h, 2);
  });
});

describe('no hint when there is nothing useful to show', () => {
  it('returns null for set, mul, div and single-term problems', () => {
    expect(buildHint({ type: 'set', operands: [5] }, 1)).toBeNull();
    expect(buildHint({ type: 'mul', operands: [6, 7] }, 2)).toBeNull();
    expect(buildHint({ type: 'div', operands: [42, 6] }, 2)).toBeNull();
    expect(buildHint({ type: 'add', operands: [5] }, 1)).toBeNull();
  });

  it('returns null when adding zero, or when the numbers do not fit', () => {
    expect(buildHint(add(5, 0), 1)).toBeNull();
    expect(buildHint(add(9, 9), 1)).toBeNull(); // 18 needs a second rod
    expect(buildHint(add(12, 1), 1)).toBeNull(); // 12 does not fit on one rod
    expect(buildHint(sub(3, 5), 1)).toBeNull(); // negative
  });
});

describe('brute force: every hint is legal and lands on the right answer', () => {
  it('all additions on 2 rods', () => {
    let made = 0;
    for (let a = 0; a <= 99; a++) {
      for (let b = 1; a + b <= 99; b++) {
        const h = buildHint(add(a, b), 2);
        expect(h, `${a}+${b}`).not.toBeNull();
        replay(h!, 2);
        expect(h!.steps.length).toBeLessThanOrEqual(MAX_STEPS);
        made++;
      }
    }
    expect(made).toBeGreaterThan(4000);
  });

  it('all subtractions on 2 rods', () => {
    for (let a = 1; a <= 99; a++) {
      for (let b = 1; b <= a; b++) {
        const h = buildHint(sub(a, b), 2);
        expect(h, `${a}-${b}`).not.toBeNull();
        replay(h!, 2);
      }
    }
  });

  it('random problems on 3 rods, including long carry and borrow chains', () => {
    const rng = mulberry32(2026);
    for (let n = 0; n < 6000; n++) {
      const a = randInt(rng, 0, 999);
      if (rng() < 0.5) {
        const b = randInt(rng, 1, 999 - a || 1);
        if (a + b > 999) continue;
        const h = buildHint(add(a, b), 3);
        expect(h, `${a}+${b}`).not.toBeNull();
        replay(h!, 3);
      } else {
        const b = randInt(rng, 1, Math.max(1, a));
        if (b > a) continue;
        const h = buildHint(sub(a, b), 3);
        expect(h, `${a}-${b}`).not.toBeNull();
        replay(h!, 3);
      }
    }
  });

  it('chains of three terms', () => {
    const rng = mulberry32(7);
    let made = 0;
    for (let n = 0; n < 3000; n++) {
      if (rng() < 0.5) {
        const a = randInt(rng, 1, 60);
        const b = randInt(rng, 1, 99 - a - 1);
        const c = randInt(rng, 1, 99 - a - b);
        const h = buildHint(add(a, b, c), 2);
        expect(h, `${a}+${b}+${c}`).not.toBeNull();
        replay(h!, 2);
        made++;
      } else {
        const a = randInt(rng, 3, 99);
        const b = randInt(rng, 1, a - 1);
        const c = randInt(rng, 1, a - b);
        const h = buildHint(sub(a, b, c), 2);
        expect(h, `${a}-${b}-${c}`).not.toBeNull();
        replay(h!, 2);
        made++;
      }
    }
    expect(made).toBe(3000);
  });
});

describe('wording', () => {
  const step = (over: Partial<HintStep>): HintStep => ({
    op: '+4',
    rod: 0,
    place: 0,
    move: 'earth-up',
    count: 2,
    finger: 'thumb',
    before: 0,
    after: 2,
    ...over
  });

  it('names the finger and the beads', () => {
    expect(stepText(step({}), 1)).toBe('Thumb: pull 2 bottom beads up to the bar');
    expect(stepText(step({ count: 1 }), 1)).toBe('Thumb: pull 1 bottom bead up to the bar');
    expect(stepText(step({ move: 'earth-down', finger: 'index' }), 1)).toContain('Index finger: push 2 bottom beads down');
    expect(stepText(step({ move: 'heaven-down', finger: 'index' }), 1)).toBe('Index finger: push the top bead down to the bar');
    expect(stepText(step({ move: 'heaven-up', finger: 'index' }), 1)).toBe('Index finger: lift the top bead up, away from the bar');
  });

  it('names the rod only when there is more than one', () => {
    expect(stepText(step({ place: 1 }), 2)).toContain('on the tens rod');
    expect(stepText(step({ place: 0 }), 2)).toContain('on the ones rod');
    expect(stepText(step({ place: 0 }), 1)).not.toContain('rod');
  });
});
