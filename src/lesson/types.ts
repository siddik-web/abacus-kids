export type Track = 'junior' | 'senior';
export type ProblemType = 'set' | 'add' | 'sub' | 'mul' | 'div';

export interface Problem {
  type: ProblemType;
  /** set: [n]; add/sub/mul/div: [a, b] (a is pre-set on the abacus for add/sub) */
  operands: number[];
  /** optional id of a hint animation/text, e.g. "use-heaven-bead" */
  hint?: string;
}

export interface Lesson {
  id: string;
  track: Track;
  title: string;
  /** number of rods to show for this lesson */
  rods: number;
  intro: { voice: string; animation?: string };
  problems: Problem[];
  mastery: { correct: number; of: number; maxSecondsEach?: number };
  /** id of the lesson this one unlocks, or null for the last lesson */
  unlocks: string | null;
}

export interface Attempt {
  correct: boolean;
  seconds: number;
}
