export type DrillKind = 'flash' | 'rhythm' | 'listening';

/** Signed terms, e.g. [5, 3, -2] means 5 + 3 - 2. A single term means "show this number". */
export interface DrillItem {
  terms: number[];
}

/** Practice activities that keep a record: the three drills plus mental mode. */
export type PracticeKind = DrillKind | 'mental';

export interface DrillSummary {
  kind: PracticeKind;
  total: number;
  correct: number;
  /** level the child finished on (1-5); for mental mode this is the fade stage (1-4) */
  level: number;
  stars: number;
}

export const MAX_LEVEL = 5;
/** default session length in seconds (3 minutes) */
export const DEFAULT_DURATION = 180;
