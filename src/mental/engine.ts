/**
 * Mental mode: the abacus fades away step by step until the child works with the
 * picture of the beads in their head.
 */
export type Fade = 'full' | 'faint' | 'ghost' | 'hidden';
export type InputMode = 'abacus' | 'pad';

export interface Stage {
  id: number;
  name: string;
  fade: Fade;
  input: InputMode;
  /** what the child is told at the start of the stage */
  voice: string;
}

export const STAGES: Stage[] = [
  { id: 1, name: 'Beads', fade: 'full', input: 'abacus', voice: 'Use the beads to find the answer.' },
  { id: 2, name: 'Faint beads', fade: 'faint', input: 'abacus', voice: 'The beads are fading. Try to picture them!' },
  { id: 3, name: 'Ghost beads', fade: 'ghost', input: 'pad', voice: 'The beads are gone. See them in your mind and type the answer.' },
  { id: 4, name: 'In your head', fade: 'hidden', input: 'pad', voice: 'Do it all in your head. You can do it!' }
];

export const MAX_STAGE = STAGES.length;

export function clampStage(n: number): number {
  return Math.min(MAX_STAGE, Math.max(1, Math.round(n)));
}

export function stageById(id: number): Stage {
  return STAGES[clampStage(id) - 1];
}

/** Which difficulty (drill level 1-3) the sums use at a stage. */
export function difficultyFor(stage: number): number {
  return Math.min(3, clampStage(stage));
}

/** Every third question is a "look, then recall" visualization question. */
export function isVisualizationTurn(index: number): boolean {
  return index % 3 === 2;
}

/** How long the beads stay visible before they disappear in a visualization question. */
export const LOOK_MS = 3000;

/**
 * Move up a stage after 5 right in a row, back one after 3 wrong in a row.
 * `recent` should only hold answers given since the last stage change.
 */
export function stageStep(stage: number, recent: boolean[], upAfter = 5, downAfter = 3): number {
  const s = clampStage(stage);
  const up = recent.slice(-upAfter);
  if (up.length === upAfter && up.every(Boolean)) return Math.min(MAX_STAGE, s + 1);
  const down = recent.slice(-downAfter);
  if (down.length === downAfter && down.every((r) => !r)) return Math.max(1, s - 1);
  return s;
}

/* number pad entry helpers (entry is a string of digits) */

export function appendDigit(entry: string, digit: number, maxDigits: number): string {
  if (!Number.isInteger(digit) || digit < 0 || digit > 9) return entry;
  if (entry === '0') return maxDigits >= 1 ? String(digit) : entry;
  if (entry.length >= maxDigits) return entry;
  return entry + String(digit);
}

export function backspace(entry: string): string {
  return entry.slice(0, -1);
}

/** The number typed so far, or null when nothing has been typed. */
export function entryValue(entry: string): number | null {
  return entry === '' ? null : Number(entry);
}
