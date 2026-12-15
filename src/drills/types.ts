export type DrillKind = 'flash' | 'rhythm' | 'listening';

/** Signed terms, e.g. [5, 3, -2] means 5 + 3 - 2. A single term means "show this number". */
export interface DrillItem {
  terms: number[];
}

export interface DrillSummary {
  kind: DrillKind;
  total: number;
  correct: number;
  /** level the child finished on (1-5) */
  level: number;
  stars: number;
}

export const MAX_LEVEL = 5;
/** default session length in seconds (3 minutes) */
export const DEFAULT_DURATION = 180;
