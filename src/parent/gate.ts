import { randInt } from '../drills/generate';
import type { Rng } from '../drills/generate';

export interface Gate {
  question: string;
  answer: number;
}

/**
 * A grown-up check: a times-table question that a 4 to 8 year old is unlikely to answer,
 * for example "14 × 7". A two-digit number (12 to 19) times 6 to 9, well beyond the lessons here.
 */
export function makeGate(rng: Rng): Gate {
  const a = randInt(rng, 12, 19);
  const b = randInt(rng, 6, 9);
  return { question: `What is ${a} × ${b}?`, answer: a * b };
}

export function checkGate(gate: Gate, typed: number | null): boolean {
  return typed !== null && typed === gate.answer;
}
