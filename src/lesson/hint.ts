/**
 * Finger-technique hints for add and subtract problems.
 *
 * Works out the exact bead moves a child should make, using the standard two-finger soroban
 * technique: the THUMB pulls bottom beads up to the bar, the INDEX finger pushes bottom beads
 * down and moves the top bead. Handles direct moves, friends of 5, and carrying/borrowing
 * (friends of 10) across rods, for any number of terms. Pure and fully tested.
 */
import { beadsToNumber, numberToBeads, rodDigit } from '../soroban/beads';
import type { RodState } from '../soroban/beads';
import { expectedAnswer } from './engine';
import type { Problem } from './types';

export type Finger = 'thumb' | 'index';
export type MoveKind = 'earth-up' | 'earth-down' | 'heaven-down' | 'heaven-up';
export type Note = 'friend5' | 'carry' | 'borrow';

export interface HintStep {
  /** which term this step belongs to, such as "+4" */
  op: string;
  /** rod index counted from the left */
  rod: number;
  /** place value of the rod, 0 = ones */
  place: number;
  move: MoveKind;
  count: number;
  finger: Finger;
  note?: Note;
  /** value on the abacus before and after this step */
  before: number;
  after: number;
}

export interface Hint {
  start: number;
  answer: number;
  steps: HintStep[];
}

/** Hints longer than this are not shown (they stop helping and start overwhelming). */
export const MAX_STEPS = 14;

class Unsupported extends Error {}

interface Ctx {
  rods: RodState[];
  steps: HintStep[];
  op: string;
}

const total = (c: Ctx) => beadsToNumber(c.rods);

function move(c: Ctx, rod: number, kind: MoveKind, count: number, note?: Note) {
  const before = total(c);
  const r = c.rods[rod];
  let next: RodState;
  if (kind === 'earth-up') next = { ...r, earth: r.earth + count };
  else if (kind === 'earth-down') next = { ...r, earth: r.earth - count };
  else if (kind === 'heaven-down') next = { ...r, heaven: true };
  else next = { ...r, heaven: false };
  if (next.earth < 0 || next.earth > 4 || (kind === 'heaven-down' && r.heaven) || (kind === 'heaven-up' && !r.heaven)) {
    throw new Unsupported('impossible bead move');
  }
  c.rods[rod] = next;
  c.steps.push({
    op: c.op,
    rod,
    place: c.rods.length - 1 - rod,
    move: kind,
    count,
    finger: kind === 'earth-up' ? 'thumb' : 'index',
    note,
    before,
    after: total(c)
  });
}

function addDigit(c: Ctx, idx: number, d: number, note?: Note) {
  if (d === 0) return;
  if (idx < 0) throw new Unsupported('no rod');
  const r = c.rods[idx];
  if (rodDigit(r) + d >= 10) {
    // friend of 10: carry one to the next rod, then take away the friend here
    if (idx === 0) throw new Unsupported('no rod to carry to');
    addDigit(c, idx - 1, 1, 'carry');
    subDigit(c, idx, 10 - d, 'carry');
    return;
  }
  if (d <= 4) {
    if (r.earth + d <= 4) move(c, idx, 'earth-up', d, note);
    else {
      // friend of 5: add the top bead, take away the friend
      move(c, idx, 'heaven-down', 1, note ?? 'friend5');
      move(c, idx, 'earth-down', 5 - d, note ?? 'friend5');
    }
  } else {
    move(c, idx, 'heaven-down', 1, note);
    if (d > 5) move(c, idx, 'earth-up', d - 5, note);
  }
}

function subDigit(c: Ctx, idx: number, d: number, note?: Note) {
  if (d === 0) return;
  if (idx < 0) throw new Unsupported('no rod');
  const r = c.rods[idx];
  if (rodDigit(r) < d) {
    // borrow one from the next rod, then add the friend of 10 here
    if (idx === 0) throw new Unsupported('nothing to borrow from');
    subDigit(c, idx - 1, 1, 'borrow');
    addDigit(c, idx, 10 - d, 'borrow');
    return;
  }
  if (d <= 4) {
    if (r.earth >= d) move(c, idx, 'earth-down', d, note);
    else {
      // friend of 5: lift the top bead, add the friend
      move(c, idx, 'heaven-up', 1, note ?? 'friend5');
      move(c, idx, 'earth-up', 5 - d, note ?? 'friend5');
    }
  } else {
    move(c, idx, 'heaven-up', 1, note);
    if (d > 5) move(c, idx, 'earth-down', d - 5, note);
  }
}

/** The bead moves for an add or subtract problem, or null when no useful hint can be made. */
export function buildHint(problem: Problem, rods: number): Hint | null {
  if (problem.type !== 'add' && problem.type !== 'sub') return null;
  const [first, ...rest] = problem.operands;
  if (rest.length === 0) return null;
  try {
    const c: Ctx = { rods: numberToBeads(first, rods), steps: [], op: '' };
    for (const b of rest) {
      c.op = `${problem.type === 'add' ? '+' : '−'}${b}`;
      const digits = String(b).split('').map(Number); // work from the highest place down
      digits.forEach((digit, i) => {
        const idx = rods - 1 - (digits.length - 1 - i);
        if (idx < 0) throw new Unsupported('operand too big');
        (problem.type === 'add' ? addDigit : subDigit)(c, idx, digit);
      });
    }
    const answer = expectedAnswer(problem);
    if (total(c) !== answer || c.steps.length === 0 || c.steps.length > MAX_STEPS) return null;
    return { start: first, answer, steps: c.steps };
  } catch (e) {
    if (e instanceof Unsupported || e instanceof RangeError) return null;
    throw e;
  }
}

/* wording */

const PLACES = ['ones', 'tens', 'hundreds', 'thousands'];
const beads = (n: number) => (n === 1 ? 'bead' : 'beads');

export const FINGER_ICON: Record<Finger, string> = { thumb: '👍', index: '👆' };
export const NOTE_TEXT: Record<Note, string> = {
  friend5: 'Friend of 5',
  carry: 'Carry to the next rod',
  borrow: 'Borrow from the next rod'
};

/** Kid-friendly instruction for one step. `rods` decides whether to name the rod. */
export function stepText(s: HintStep, rods: number): string {
  const where = rods > 1 ? ` on the ${PLACES[s.place] ?? 'next'} rod` : '';
  switch (s.move) {
    case 'earth-up':
      return `Thumb: pull ${s.count} bottom ${beads(s.count)} up to the bar${where}`;
    case 'earth-down':
      return `Index finger: push ${s.count} bottom ${beads(s.count)} down, away from the bar${where}`;
    case 'heaven-down':
      return `Index finger: push the top bead down to the bar${where}`;
    case 'heaven-up':
      return `Index finger: lift the top bead up, away from the bar${where}`;
  }
}
