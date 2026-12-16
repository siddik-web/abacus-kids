import type { ChildProfile, DrillRecord } from './profile';
import { AVATARS, KEEP_DAYS, LIMIT_OPTIONS, newProfile } from './profile';

export const EXPORT_APP = 'abacus-kids';
export const EXPORT_VERSION = 2;

export interface ExportFile {
  app: typeof EXPORT_APP;
  version: number;
  exportedAt: string;
  activeId: string;
  profiles: ChildProfile[];
}

export function buildExport(profiles: ChildProfile[], activeId: string, now = new Date()): string {
  const file: ExportFile = { app: EXPORT_APP, version: EXPORT_VERSION, exportedAt: now.toISOString(), activeId, profiles };
  return JSON.stringify(file, null, 2);
}

const isObj = (v: unknown): v is Record<string, unknown> => typeof v === 'object' && v !== null && !Array.isArray(v);
const num = (v: unknown, fallback = 0, min = 0, max = 1e7) =>
  typeof v === 'number' && Number.isFinite(v) ? Math.min(max, Math.max(min, Math.round(v))) : fallback;
const str = (v: unknown, fallback: string, max = 80) => (typeof v === 'string' && v.trim() ? v.trim().slice(0, max) : fallback);
const strList = (v: unknown, max = 500) => (Array.isArray(v) ? v.filter((x): x is string => typeof x === 'string').slice(0, max) : []);
const DATE = /^\d{4}-\d{2}-\d{2}$/;

function mapOf<T>(v: unknown, clean: (x: unknown) => T | null, maxKeys = 500): Record<string, T> {
  const out: Record<string, T> = {};
  if (!isObj(v)) return out;
  for (const [k, raw] of Object.entries(v).slice(0, maxKeys)) {
    const val = clean(raw);
    if (val !== null) out[k] = val;
  }
  return out;
}

/** Rebuild a profile from untrusted data: unknown fields are dropped, bad values fall back to defaults. */
export function sanitizeProfile(raw: unknown, fallbackId: string): ChildProfile | null {
  if (!isObj(raw)) return null;
  const base = newProfile(str(raw.id, fallbackId, 40), str(raw.name, 'Explorer', 20), AVATARS.includes(raw.avatar as string) ? (raw.avatar as string) : AVATARS[0]);
  const streak = isObj(raw.streak) ? raw.streak : {};
  const last = typeof streak.last === 'string' && DATE.test(streak.last) ? streak.last : null;
  const limit = typeof raw.dailyLimitMin === 'number' && LIMIT_OPTIONS.includes(raw.dailyLimitMin) ? raw.dailyLimitMin : null;
  const time = mapOf(raw.time, (x) => (isObj(x) ? { seconds: num(x.seconds, 0, 0, 86400), sessions: num(x.sessions, 0, 0, 1000) } : null), KEEP_DAYS * 2);
  for (const d of Object.keys(time)) if (!DATE.test(d)) delete time[d];

  return {
    ...base,
    track: raw.track === 'senior' ? 'senior' : 'junior',
    completed: strList(raw.completed),
    stars: mapOf(raw.stars, (x) => (typeof x === 'number' ? num(x, 0, 0, 3) : null)),
    lessonStats: mapOf(raw.lessonStats, (x) =>
      isObj(x) ? { correct: num(x.correct), total: num(x.total), sessions: num(x.sessions) } : null
    ),
    drills: mapOf(raw.drills, (x): DrillRecord | null =>
      isObj(x)
        ? {
            sessions: num(x.sessions),
            bestCorrect: num(x.bestCorrect),
            bestStars: num(x.bestStars, 0, 0, 3),
            level: num(x.level, 1, 1, 5),
            totalCorrect: num(x.totalCorrect),
            totalAnswered: num(x.totalAnswered)
          }
        : null
    ),
    starsEarned: num(raw.starsEarned),
    unlockedOverride: strList(raw.unlockedOverride),
    streak: { current: num(streak.current), best: num(streak.best), last },
    time,
    dailyLimitMin: limit
  };
}

export type ParseResult = { ok: true; profiles: ChildProfile[]; activeId: string } | { ok: false; error: string };

export function parseExport(text: string): ParseResult {
  let data: unknown;
  try {
    data = JSON.parse(text);
  } catch {
    return { ok: false, error: 'This file is not valid JSON.' };
  }
  if (!isObj(data) || data.app !== EXPORT_APP) return { ok: false, error: 'This is not an Abacus Kids backup file.' };
  if (typeof data.version !== 'number' || data.version > EXPORT_VERSION) {
    return { ok: false, error: 'This backup was made by a newer version of the app.' };
  }
  if (!Array.isArray(data.profiles) || data.profiles.length === 0) return { ok: false, error: 'The backup has no children in it.' };

  const profiles: ChildProfile[] = [];
  const seen = new Set<string>();
  for (const [i, raw] of data.profiles.slice(0, 12).entries()) {
    const p = sanitizeProfile(raw, `child-${i + 1}`);
    if (!p) continue;
    let id = p.id;
    while (seen.has(id)) id = `${id}-${i + 1}`;
    seen.add(id);
    profiles.push({ ...p, id });
  }
  if (profiles.length === 0) return { ok: false, error: 'The backup has no readable children in it.' };
  const activeId = profiles.some((p) => p.id === data.activeId) ? (data.activeId as string) : profiles[0].id;
  return { ok: true, profiles, activeId };
}
