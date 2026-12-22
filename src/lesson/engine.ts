import type { Attempt, Lesson, Problem } from './types';

/** The correct final value the child should leave on the abacus. */
export function expectedAnswer(problem: Problem): number {
  const [a, b = 0] = problem.operands;
  switch (problem.type) {
    case 'set':
      return a;
    case 'add':
      return problem.operands.reduce((sum, n) => sum + n, 0);
    case 'sub':
      return problem.operands.slice(1).reduce((acc, n) => acc - n, a);
    case 'mul':
      return a * b;
    case 'div':
      return b === 0 ? NaN : a / b;
  }
}

/** Value that should already be on the abacus when the problem starts. */
export function startValue(problem: Problem): number {
  return problem.type === 'add' || problem.type === 'sub' ? problem.operands[0] : 0;
}

/** Human/voice friendly prompt, e.g. "3 + 2". */
export function problemText(problem: Problem): string {
  const [a, ...rest] = problem.operands;
  switch (problem.type) {
    case 'set':
      return `Show ${a}`;
    case 'add':
      return [a, ...rest].join(' + ');
    case 'sub':
      return [a, ...rest].join(' - ');
    case 'mul':
      return `${a} × ${rest[0]}`;
    case 'div':
      return `${a} ÷ ${rest[0]}`;
  }
}

export function isCorrect(problem: Problem, value: number): boolean {
  return value === expectedAnswer(problem);
}

/**
 * A correct answer only counts towards mastery when it is also fast enough
 * (if the lesson sets maxSecondsEach). Slow-but-correct answers still get praise in the UI.
 */
export function countsForMastery(lesson: Lesson, attempt: Attempt): boolean {
  const limit = lesson.mastery.maxSecondsEach;
  return attempt.correct && (limit === undefined || attempt.seconds <= limit);
}

export interface SessionResult {
  mastered: boolean;
  masteredCount: number;
  correctCount: number;
  total: number;
  /** 0 to 3 stars, for gentle rewards */
  stars: number;
}

export function evaluateSession(lesson: Lesson, attempts: Attempt[]): SessionResult {
  const window = attempts.slice(0, lesson.mastery.of);
  const masteredCount = window.filter((a) => countsForMastery(lesson, a)).length;
  const correctCount = window.filter((a) => a.correct).length;
  const mastered = masteredCount >= lesson.mastery.correct;
  const ratio = window.length === 0 ? 0 : correctCount / window.length;
  const stars = mastered ? (ratio >= 0.95 ? 3 : 2) : ratio >= 0.5 ? 1 : 0;
  return { mastered, masteredCount, correctCount, total: window.length, stars };
}

/**
 * The problems for one session: `mastery.of` questions drawn from the lesson's pool in random
 * order. A small pool is reshuffled and reused, never showing the same question twice in a row.
 */
export function sessionProblems(lesson: Lesson, rng: () => number = Math.random): Problem[] {
  const out: Problem[] = [];
  while (out.length < lesson.mastery.of && lesson.problems.length > 0) {
    const bag = [...lesson.problems];
    for (let i = bag.length - 1; i > 0; i--) {
      const j = Math.floor(rng() * (i + 1));
      [bag[i], bag[j]] = [bag[j], bag[i]];
    }
    if (bag.length > 1 && bag[0] === out[out.length - 1]) bag.push(bag.shift()!);
    out.push(...bag);
  }
  return out.slice(0, lesson.mastery.of);
}

/** A prompt the voice can read correctly: symbols become words. */
export function spokenText(prompt: string): string {
  return prompt
    .replace(/ [-−] /g, ' minus ')
    .replace(/ \+ /g, ' plus ')
    .replace(/ × /g, ' times ')
    .replace(/ ÷ /g, ' divided by ');
}

/** Lessons in play order for a track (ids are zero padded so string sort works). */
export function orderLessons(lessons: Lesson[], track: Lesson['track']): Lesson[] {
  return lessons.filter((l) => l.track === track).sort((a, b) => a.id.localeCompare(b.id));
}

/** First lesson is always open; others open when the previous one unlocks them. */
export function unlockedIds(lessons: Lesson[], completed: string[]): Set<string> {
  const open = new Set<string>();
  if (lessons.length > 0) open.add(lessons[0].id);
  for (const lesson of lessons) {
    if (completed.includes(lesson.id) && lesson.unlocks) open.add(lesson.unlocks);
  }
  return open;
}
