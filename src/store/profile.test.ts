import { describe, expect, it } from 'vitest';
import {
  MIN_SESSION_SECONDS,
  addDays,
  addTime,
  applyDrill,
  applyLesson,
  avgSessionSeconds,
  getDrill,
  lastDays,
  limitReached,
  localDate,
  newProfile,
  openLessons,
  todaySeconds,
  updateStreak,
  visibleStreak,
  weakSpots
} from './profile';
import type { Lesson } from '../lesson/types';

const p0 = () => newProfile('a', 'Mia', '🐼');
const T = '2026-12-16';

describe('dates', () => {
  it('formats local dates and steps over month and year ends', () => {
    expect(localDate(new Date(2026, 0, 5))).toBe('2026-01-05');
    expect(addDays('2026-12-31', 1)).toBe('2027-01-01');
    expect(addDays('2026-03-01', -1)).toBe('2026-02-28');
    expect(addDays('2028-03-01', -1)).toBe('2028-02-29');
    expect(addDays(T, 0)).toBe(T);
  });
});

describe('streak', () => {
  it('starts at 1, grows on consecutive days and ignores a second session on the same day', () => {
    let s = updateStreak({ current: 0, best: 0, last: null }, '2026-12-14');
    expect(s).toEqual({ current: 1, best: 1, last: '2026-12-14' });
    s = updateStreak(s, '2026-12-15');
    s = updateStreak(s, '2026-12-15');
    expect(s.current).toBe(2);
    s = updateStreak(s, T);
    expect(s).toEqual({ current: 3, best: 3, last: T });
  });

  it('quietly starts again after a break but keeps the best streak', () => {
    const s = updateStreak({ current: 5, best: 5, last: '2026-12-10' }, T);
    expect(s).toEqual({ current: 1, best: 5, last: T });
  });

  it('shows the streak only while it is alive (today or yesterday)', () => {
    const s = { current: 4, best: 4, last: '2026-12-15' };
    expect(visibleStreak(s, T)).toBe(4);
    expect(visibleStreak({ ...s, last: T }, T)).toBe(4);
    expect(visibleStreak({ ...s, last: '2026-12-13' }, T)).toBe(0);
    expect(visibleStreak({ current: 0, best: 0, last: null }, T)).toBe(0);
  });
});

describe('results', () => {
  it('a lesson result keeps best stars, adds all earned stars, counts answers and updates the streak', () => {
    let p = applyLesson(p0(), 'j-01', { stars: 2, mastered: true, correct: 9, total: 10 }, T);
    p = applyLesson(p, 'j-01', { stars: 1, mastered: false, correct: 5, total: 10 }, T);
    expect(p.completed).toEqual(['j-01']);
    expect(p.stars['j-01']).toBe(2);
    expect(p.starsEarned).toBe(3);
    expect(p.lessonStats['j-01']).toEqual({ correct: 14, total: 20, sessions: 2 });
    expect(p.streak.current).toBe(1);
  });

  it('does not duplicate a completed lesson', () => {
    let p = applyLesson(p0(), 'j-01', { stars: 3, mastered: true, correct: 10, total: 10 }, T);
    p = applyLesson(p, 'j-01', { stars: 3, mastered: true, correct: 10, total: 10 }, T);
    expect(p.completed).toEqual(['j-01']);
  });

  it('a drill result keeps bests per track and kind and totals answers', () => {
    let p = applyDrill(p0(), 'junior', { kind: 'flash', total: 10, correct: 7, level: 2, stars: 2 }, T);
    p = applyDrill(p, 'junior', { kind: 'flash', total: 10, correct: 5, level: 1, stars: 1 }, T);
    p = applyDrill(p, 'senior', { kind: 'flash', total: 4, correct: 4, level: 3, stars: 3 }, T);
    expect(getDrill(p, 'junior', 'flash')).toEqual({
      sessions: 2,
      bestCorrect: 7,
      bestStars: 2,
      level: 1,
      totalCorrect: 12,
      totalAnswered: 20
    });
    expect(getDrill(p, 'senior', 'flash').level).toBe(3);
    expect(getDrill(p, 'junior', 'mental').sessions).toBe(0);
    expect(p.starsEarned).toBe(6);
  });

  it('never mutates the profile it was given', () => {
    const p = p0();
    const copy = JSON.stringify(p);
    applyLesson(p, 'j-01', { stars: 3, mastered: true, correct: 10, total: 10 }, T);
    applyDrill(p, 'junior', { kind: 'flash', total: 1, correct: 1, level: 1, stars: 0 }, T);
    addTime(p, T, 100);
    expect(JSON.stringify(p)).toBe(copy);
  });
});

describe('play time and limits', () => {
  it('adds seconds per day and counts sessions', () => {
    let p = addTime(p0(), T, 120);
    p = addTime(p, T, 60.4);
    p = addTime(p, '2026-12-15', 300);
    expect(p.time[T]).toEqual({ seconds: 180, sessions: 2 });
    expect(todaySeconds(p, T)).toBe(180);
    expect(todaySeconds(p, '2026-01-01')).toBe(0);
    expect(avgSessionSeconds(p)).toBe(160);
  });

  it('ignores very short or invalid sessions', () => {
    const p = p0();
    expect(addTime(p, T, MIN_SESSION_SECONDS - 1)).toBe(p);
    expect(addTime(p, T, NaN)).toBe(p);
    expect(avgSessionSeconds(p)).toBe(0);
  });

  it('keeps only the last 60 days', () => {
    let p = p0();
    for (let i = 0; i < 70; i++) p = addTime(p, addDays('2026-01-01', i), 60);
    expect(Object.keys(p.time)).toHaveLength(60);
    expect(p.time['2026-01-01']).toBeUndefined();
    expect(p.time[addDays('2026-01-01', 69)]).toBeDefined();
  });

  it('reports the limit as reached only when one is set and used up', () => {
    let p = addTime(p0(), T, 600);
    expect(limitReached(p, T)).toBe(false); // no limit
    p = { ...p, dailyLimitMin: 10 };
    expect(limitReached(p, T)).toBe(true);
    expect(limitReached({ ...p, dailyLimitMin: 15 }, T)).toBe(false);
    expect(limitReached(p, addDays(T, 1))).toBe(false); // a new day starts fresh
  });

  it('lists the last days oldest first', () => {
    const p = addTime(p0(), T, 90);
    const days = lastDays(p, T, 7);
    expect(days).toHaveLength(7);
    expect(days[6]).toEqual({ date: T, seconds: 90 });
    expect(days[0].date).toBe('2026-12-10');
  });
});

describe('lessons and weak spots', () => {
  const lesson = (id: string, unlocks: string | null): Lesson => ({
    id,
    track: 'junior',
    title: id,
    rods: 1,
    intro: { voice: '' },
    problems: [],
    mastery: { correct: 1, of: 1 },
    unlocks
  });
  const lessons = [lesson('j-01', 'j-02'), lesson('j-02', 'j-03'), lesson('j-03', null)];

  it('opens the chain plus anything a parent opened by hand', () => {
    const p = { ...p0(), unlockedOverride: ['j-03'] };
    expect([...openLessons(lessons, p)].sort()).toEqual(['j-01', 'j-03']);
    expect([...openLessons(lessons, { ...p, completed: ['j-01'] })].sort()).toEqual(['j-01', 'j-02', 'j-03']);
  });

  it('finds weak spots: enough answers and under 70 percent, weakest first', () => {
    let p = p0();
    p = applyLesson(p, 'j-04', { stars: 0, mastered: false, correct: 3, total: 10 }, T); // 30%
    p = applyLesson(p, 'j-05', { stars: 1, mastered: false, correct: 6, total: 10 }, T); // 60%
    p = applyLesson(p, 'j-06', { stars: 3, mastered: true, correct: 9, total: 10 }, T); // fine
    p = applyLesson(p, 'j-07', { stars: 0, mastered: false, correct: 0, total: 3 }, T); // too few answers
    p = applyDrill(p, 'junior', { kind: 'rhythm', total: 10, correct: 4, level: 1, stars: 1 }, T); // 40%
    const spots = weakSpots(p);
    expect(spots.map((s) => s.id)).toEqual(['j-04', 'junior:rhythm', 'j-05']);
    expect(spots[0]).toMatchObject({ kind: 'lesson', answered: 10 });
    expect(spots[1].kind).toBe('practice');
  });

  it('has no weak spots for a new child', () => {
    expect(weakSpots(p0())).toEqual([]);
  });
});

describe('newProfile', () => {
  it('trims and limits the name, with a friendly default', () => {
    expect(newProfile('x', '  Sam  ').name).toBe('Sam');
    expect(newProfile('x', '').name).toBe('Explorer');
    expect(newProfile('x', 'a'.repeat(50)).name).toHaveLength(20);
  });
});
