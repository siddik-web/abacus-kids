/**
 * Pure bead math for a soroban (1 heaven bead worth 5, 4 earth beads worth 1 each, per rod).
 * Rod index 0 is the LEFTMOST rod (highest place value), matching how the abacus is read.
 */
export interface RodState {
  /** true when the heaven bead is pushed down against the beam (counts as 5) */
  heaven: boolean;
  /** number of earth beads pushed up against the beam, 0-4 */
  earth: number;
}

export const MAX_RODS = 13;

export function maxValue(rods: number): number {
  return 10 ** rods - 1;
}

export function rodDigit(rod: RodState): number {
  return (rod.heaven ? 5 : 0) + rod.earth;
}

export function emptyBeads(rods: number): RodState[] {
  return Array.from({ length: rods }, () => ({ heaven: false, earth: 0 }));
}

export function numberToBeads(value: number, rods: number): RodState[] {
  if (!Number.isInteger(rods) || rods < 1 || rods > MAX_RODS) {
    throw new RangeError(`rods must be an integer from 1 to ${MAX_RODS}`);
  }
  if (!Number.isInteger(value) || value < 0 || value > maxValue(rods)) {
    throw new RangeError(`value must be an integer from 0 to ${maxValue(rods)}`);
  }
  const digits = String(value).padStart(rods, '0').split('').map(Number);
  return digits.map((d) => ({ heaven: d >= 5, earth: d % 5 }));
}

export function beadsToNumber(state: RodState[]): number {
  return state.reduce((total, rod) => total * 10 + rodDigit(rod), 0);
}

/**
 * Rod state after the child taps earth bead `index` (1 = closest to the beam, 4 = farthest).
 * Tapping an inactive bead pulls it (and the ones before it) up; tapping an active bead pushes it down.
 */
export function tapEarth(rod: RodState, index: number): RodState {
  const earth = index <= rod.earth ? index - 1 : index;
  return { ...rod, earth };
}

export function tapHeaven(rod: RodState): RodState {
  return { ...rod, heaven: !rod.heaven };
}

/** Replace one rod immutably. */
export function setRod(state: RodState[], rodIndex: number, rod: RodState): RodState[] {
  return state.map((r, i) => (i === rodIndex ? rod : r));
}
