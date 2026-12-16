import { describe, expect, it } from 'vitest';
import { buildExport, parseExport, sanitizeProfile } from './exportData';
import { addTime, applyDrill, applyLesson, newProfile } from './profile';

const richProfile = () => {
  let p = newProfile('kid-1', 'Mia', '🐼');
  p = applyLesson(p, 'j-01', { stars: 3, mastered: true, correct: 10, total: 10 }, '2026-12-16');
  p = applyDrill(p, 'senior', { kind: 'mental', total: 8, correct: 6, level: 3, stars: 2 }, '2026-12-16');
  p = addTime(p, '2026-12-16', 400);
  return { ...p, track: 'senior' as const, dailyLimitMin: 20, unlockedOverride: ['s-05'] };
};

describe('export and import', () => {
  it('round-trips profiles exactly', () => {
    const p = richProfile();
    const text = buildExport([p, newProfile('kid-2', 'Leo', '🦊')], 'kid-1', new Date('2026-12-16T10:00:00Z'));
    const r = parseExport(text);
    expect(r.ok).toBe(true);
    if (!r.ok) return;
    expect(r.profiles[0]).toEqual(p);
    expect(r.profiles).toHaveLength(2);
    expect(r.activeId).toBe('kid-1');
  });

  it('rejects things that are not a backup', () => {
    expect(parseExport('not json')).toMatchObject({ ok: false, error: expect.stringContaining('valid JSON') });
    expect(parseExport('[1,2]')).toMatchObject({ ok: false });
    expect(parseExport('{"app":"other","version":2,"profiles":[{}]}')).toMatchObject({ ok: false, error: expect.stringContaining('Abacus Kids') });
    expect(parseExport('{"app":"abacus-kids","version":99,"profiles":[{}]}')).toMatchObject({ ok: false, error: expect.stringContaining('newer') });
    expect(parseExport('{"app":"abacus-kids","version":2,"profiles":[]}')).toMatchObject({ ok: false });
    expect(parseExport('{"app":"abacus-kids","version":2,"profiles":[5,"x",null]}')).toMatchObject({ ok: false });
  });

  it('cleans bad values instead of trusting them', () => {
    const dirty = {
      id: 'x',
      name: '  ',
      avatar: '<script>',
      track: 'expert',
      completed: ['j-01', 5, null],
      stars: { 'j-01': 99, bad: 'three' },
      starsEarned: -50,
      dailyLimitMin: 7,
      streak: { current: 'many', best: 3, last: 'yesterday' },
      time: { '2026-12-16': { seconds: 999999, sessions: 2 }, 'not-a-date': { seconds: 5, sessions: 1 } },
      drills: { 'junior:flash': { level: 40, bestStars: 9 } },
      evil: { __proto__: { polluted: true } }
    };
    const p = sanitizeProfile(dirty, 'fallback')!;
    expect(p.name).toBe('Explorer');
    expect(p.avatar).toBe('🦊');
    expect(p.track).toBe('junior');
    expect(p.completed).toEqual(['j-01']);
    expect(p.stars).toEqual({ 'j-01': 3 });
    expect(p.starsEarned).toBe(0);
    expect(p.dailyLimitMin).toBeNull();
    expect(p.streak).toEqual({ current: 0, best: 3, last: null });
    expect(p.time).toEqual({ '2026-12-16': { seconds: 86400, sessions: 2 } });
    expect(p.drills['junior:flash']).toMatchObject({ level: 5, bestStars: 3 });
    expect(Object.keys(p)).not.toContain('evil');
    expect(({} as Record<string, unknown>).polluted).toBeUndefined();
  });

  it('gives duplicate ids unique ids and falls back to the first child when the active one is missing', () => {
    const a = newProfile('same', 'A');
    const b = newProfile('same', 'B');
    const r = parseExport(buildExport([a, b], 'nobody'));
    expect(r.ok).toBe(true);
    if (!r.ok) return;
    expect(new Set(r.profiles.map((p) => p.id)).size).toBe(2);
    expect(r.activeId).toBe(r.profiles[0].id);
  });
});
