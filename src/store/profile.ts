/**
 * Pure logic for a child's profile: results, streak, play time, limits, weak spots.
 * Nothing here touches storage or the clock; dates are passed in as local "YYYY-MM-DD" strings.
 */
import type { Lesson, Track } from '../lesson/types';
import { unlockedIds } from '../lesson/engine';
import type { DrillSummary, PracticeKind } from '../drills/types';

export interface DrillRecord {
  sessions: number;
  bestCorrect: number;
  bestStars: number;
  /** level (or mental stage) to start the next session at */
  level: number;
  /** lifetime answers, used to find weak spots */
  totalCorrect: number;
  totalAnswered: number;
}

export interface LessonStat {
  correct: number;
  total: number;
  sessions: number;
}

export interface Streak {
  current: number;
  best: number;
  /** local date of the last day the child practised */
  last: string | null;
}

export interface DayTime {
  seconds: number;
  sessions: number;
}

export interface ChildProfile {
  id: string;
  name: string;
  avatar: string;
  track: Track;
  completed: string[];
  /** best stars per lesson */
  stars: Record<string, number>;
  lessonStats: Record<string, LessonStat>;
  /** keyed "track:kind" */
  drills: Record<string, DrillRecord>;
  /** every star ever earned (only goes up); drives the reward map */
  starsEarned: number;
  /** lesson ids a parent has opened by hand */
  unlockedOverride: string[];
  streak: Streak;
  /** play time per local date */
  time: Record<string, DayTime>;
  /** daily limit in minutes, or null for no limit */
  dailyLimitMin: number | null;
}

export const AVATARS = ['🦊', '🐼', '🐯', '🐸', '🦄', '🐙', '🐵', '🦁'];
export const LIMIT_OPTIONS = [10, 15, 20, 30, 45, 60];
/** days of play time kept */
export const KEEP_DAYS = 60;
/** sessions shorter than this are ignored (accidental taps) */
export const MIN_SESSION_SECONDS = 10;

export function newProfile(id: string, name: string, avatar = AVATARS[0]): ChildProfile {
  return {
    id,
    name: name.trim().slice(0, 20) || 'Explorer',
    avatar,
    track: 'junior',
    completed: [],
    stars: {},
    lessonStats: {},
    drills: {},
    starsEarned: 0,
    unlockedOverride: [],
    streak: { current: 0, best: 0, last: null },
    time: {},
    dailyLimitMin: null
  };
}

/* dates */

const pad = (n: number) => String(n).padStart(2, '0');

export function localDate(d: Date): string {
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

function parseDate(date: string): Date {
  const [y, m, d] = date.split('-').map(Number);
  return new Date(y, m - 1, d);
}

export function addDays(date: string, days: number): string {
  const d = parseDate(date);
  d.setDate(d.getDate() + days);
  return localDate(d);
}

/* streak: gentle, it only ever counts up, and starts again quietly after a break */

export function updateStreak(streak: Streak, today: string): Streak {
  if (streak.last === today) return streak;
  const current = streak.last === addDays(today, -1) ? streak.current + 1 : 1;
  return { current, best: Math.max(streak.best, current), last: today };
}

/** The streak to show: still alive if the child played today or yesterday. */
export function visibleStreak(streak: Streak, today: string): number {
  if (streak.last === today || streak.last === addDays(today, -1)) return streak.current;
  return 0;
}

/* results */

export const drillKey = (track: Track, kind: PracticeKind) => `${track}:${kind}`;

export function getDrill(p: ChildProfile, track: Track, kind: PracticeKind): DrillRecord {
  return (
    p.drills[drillKey(track, kind)] ?? {
      sessions: 0,
      bestCorrect: 0,
      bestStars: 0,
      level: 1,
      totalCorrect: 0,
      totalAnswered: 0
    }
  );
}

export interface LessonResult {
  stars: number;
  mastered: boolean;
  correct: number;
  total: number;
}

export function applyLesson(p: ChildProfile, lessonId: string, r: LessonResult, today: string): ChildProfile {
  const prev = p.lessonStats[lessonId] ?? { correct: 0, total: 0, sessions: 0 };
  return {
    ...p,
    completed: r.mastered && !p.completed.includes(lessonId) ? [...p.completed, lessonId] : p.completed,
    stars: { ...p.stars, [lessonId]: Math.max(p.stars[lessonId] ?? 0, r.stars) },
    lessonStats: {
      ...p.lessonStats,
      [lessonId]: { correct: prev.correct + r.correct, total: prev.total + r.total, sessions: prev.sessions + 1 }
    },
    starsEarned: p.starsEarned + r.stars,
    streak: updateStreak(p.streak, today)
  };
}

export function applyDrill(p: ChildProfile, track: Track, s: DrillSummary, today: string): ChildProfile {
  const prev = getDrill(p, track, s.kind);
  return {
    ...p,
    drills: {
      ...p.drills,
      [drillKey(track, s.kind)]: {
        sessions: prev.sessions + 1,
        bestCorrect: Math.max(prev.bestCorrect, s.correct),
        bestStars: Math.max(prev.bestStars, s.stars),
        level: s.level,
        totalCorrect: prev.totalCorrect + s.correct,
        totalAnswered: prev.totalAnswered + s.total
      }
    },
    starsEarned: p.starsEarned + s.stars,
    streak: updateStreak(p.streak, today)
  };
}

/* play time and limits */

export function addTime(p: ChildProfile, date: string, seconds: number): ChildProfile {
  const secs = Math.round(seconds);
  if (!Number.isFinite(secs) || secs < MIN_SESSION_SECONDS) return p;
  const day = p.time[date] ?? { seconds: 0, sessions: 0 };
  const time = { ...p.time, [date]: { seconds: day.seconds + secs, sessions: day.sessions + 1 } };
  const keep = Object.keys(time).sort().slice(-KEEP_DAYS);
  return { ...p, time: Object.fromEntries(keep.map((d) => [d, time[d]])) };
}

export const todaySeconds = (p: ChildProfile, date: string) => p.time[date]?.seconds ?? 0;

export function limitReached(p: ChildProfile, date: string): boolean {
  return p.dailyLimitMin !== null && todaySeconds(p, date) >= p.dailyLimitMin * 60;
}

/** The last `n` days ending today, oldest first, for the small chart in the parent area. */
export function lastDays(p: ChildProfile, today: string, n = 7): { date: string; seconds: number }[] {
  return Array.from({ length: n }, (_, i) => {
    const date = addDays(today, i - (n - 1));
    return { date, seconds: todaySeconds(p, date) };
  });
}

export function avgSessionSeconds(p: ChildProfile): number {
  const days = Object.values(p.time);
  const sessions = days.reduce((s, d) => s + d.sessions, 0);
  return sessions === 0 ? 0 : Math.round(days.reduce((s, d) => s + d.seconds, 0) / sessions);
}

/* lessons */

/** Lessons open to the child: the normal unlock chain plus anything a parent opened. */
export function openLessons(lessons: Lesson[], p: ChildProfile): Set<string> {
  const open = unlockedIds(lessons, p.completed);
  for (const id of p.unlockedOverride) open.add(id);
  return open;
}

export interface WeakSpot {
  kind: 'lesson' | 'practice';
  /** lesson id, or "track:kind" for practice */
  id: string;
  accuracy: number;
  answered: number;
}

export const WEAK_BELOW = 0.7;
export const WEAK_MIN_ANSWERS = 5;

/** Lessons and practice areas the child gets wrong most often, weakest first. */
export function weakSpots(p: ChildProfile): WeakSpot[] {
  const spots: WeakSpot[] = [];
  for (const [id, s] of Object.entries(p.lessonStats)) {
    if (s.total >= WEAK_MIN_ANSWERS && s.correct / s.total < WEAK_BELOW) {
      spots.push({ kind: 'lesson', id, accuracy: s.correct / s.total, answered: s.total });
    }
  }
  for (const [id, d] of Object.entries(p.drills)) {
    if (d.totalAnswered >= WEAK_MIN_ANSWERS && d.totalCorrect / d.totalAnswered < WEAK_BELOW) {
      spots.push({ kind: 'practice', id, accuracy: d.totalCorrect / d.totalAnswered, answered: d.totalAnswered });
    }
  }
  return spots.sort((a, b) => a.accuracy - b.accuracy);
}
