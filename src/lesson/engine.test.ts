import { describe, expect, it } from 'vitest';
import {
  evaluateSession,
  expectedAnswer,
  isCorrect,
  orderLessons,
  problemText,
  sessionProblems,
  startValue,
  unlockedIds
} from './engine';
import type { Lesson } from './types';

const lesson = (over: Partial<Lesson> = {}): Lesson => ({
  id: 'j-01',
  track: 'junior',
  title: 'Test',
  rods: 1,
  intro: { voice: 'Hi' },
  problems: Array.from({ length: 10 }, () => ({ type: 'add' as const, operands: [1, 2] })),
  mastery: { correct: 8, of: 10, maxSecondsEach: 12 },
  unlocks: 'j-02',
  ...over
});

describe('expectedAnswer', () => {
  it('handles every problem type', () => {
    expect(expectedAnswer({ type: 'set', operands: [7] })).toBe(7);
    expect(expectedAnswer({ type: 'add', operands: [3, 2] })).toBe(5);
    expect(expectedAnswer({ type: 'add', operands: [3, 2, 4] })).toBe(9);
    expect(expectedAnswer({ type: 'sub', operands: [9, 4] })).toBe(5);
    expect(expectedAnswer({ type: 'mul', operands: [6, 7] })).toBe(42);
    expect(expectedAnswer({ type: 'div', operands: [42, 6] })).toBe(7);
  });

  it('presets the first operand for add/sub only', () => {
    expect(startValue({ type: 'add', operands: [3, 2] })).toBe(3);
    expect(startValue({ type: 'sub', operands: [9, 4] })).toBe(9);
    expect(startValue({ type: 'mul', operands: [6, 7] })).toBe(0);
  });

  it('checks answers and builds prompt text', () => {
    expect(isCorrect({ type: 'add', operands: [3, 2] }, 5)).toBe(true);
    expect(isCorrect({ type: 'add', operands: [3, 2] }, 6)).toBe(false);
    expect(problemText({ type: 'sub', operands: [9, 4] })).toBe('9 - 4');
    expect(problemText({ type: 'mul', operands: [6, 7] })).toBe('6 × 7');
  });
});

describe('mastery', () => {
  it('masters with enough fast correct answers', () => {
    const attempts = Array.from({ length: 10 }, (_, i) => ({ correct: i < 9, seconds: 5 }));
    const r = evaluateSession(lesson(), attempts);
    expect(r.mastered).toBe(true);
    expect(r.stars).toBe(2);
  });

  it('gives 3 stars for a perfect run', () => {
    const attempts = Array.from({ length: 10 }, () => ({ correct: true, seconds: 3 }));
    expect(evaluateSession(lesson(), attempts).stars).toBe(3);
  });

  it('does not count slow answers towards mastery but still counts them as correct', () => {
    const attempts = Array.from({ length: 10 }, () => ({ correct: true, seconds: 30 }));
    const r = evaluateSession(lesson(), attempts);
    expect(r.mastered).toBe(false);
    expect(r.correctCount).toBe(10);
    expect(r.stars).toBe(1);
  });

  it('ignores the time limit when the lesson has none', () => {
    const l = lesson({ mastery: { correct: 8, of: 10 } });
    const attempts = Array.from({ length: 10 }, () => ({ correct: true, seconds: 99 }));
    expect(evaluateSession(l, attempts).mastered).toBe(true);
  });

  it('handles no attempts', () => {
    const r = evaluateSession(lesson(), []);
    expect(r).toMatchObject({ mastered: false, stars: 0, total: 0 });
  });

  it('uses only the first mastery.of problems in a session', () => {
    expect(sessionProblems(lesson({ mastery: { correct: 3, of: 4 } }))).toHaveLength(4);
  });
});

describe('unlocking', () => {
  const lessons = [
    lesson({ id: 'j-02', unlocks: 'j-03' }),
    lesson({ id: 'j-01', unlocks: 'j-02' }),
    lesson({ id: 'j-03', unlocks: null }),
    lesson({ id: 's-01', track: 'senior', unlocks: null })
  ];

  it('orders lessons per track', () => {
    expect(orderLessons(lessons, 'junior').map((l) => l.id)).toEqual(['j-01', 'j-02', 'j-03']);
  });

  it('opens the first lesson and whatever completed lessons unlock', () => {
    const ordered = orderLessons(lessons, 'junior');
    expect([...unlockedIds(ordered, [])]).toEqual(['j-01']);
    expect([...unlockedIds(ordered, ['j-01'])].sort()).toEqual(['j-01', 'j-02']);
    expect([...unlockedIds(ordered, ['j-01', 'j-02'])].sort()).toEqual(['j-01', 'j-02', 'j-03']);
  });
});
