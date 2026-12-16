import { beforeEach, describe, expect, it } from 'vitest';
import { STORAGE_KEY, MAX_CHILDREN, useProgress } from './progress';
import { getDrill } from './profile';

const fresh = () => {
  localStorage.clear();
  useProgress.getState().resetAll();
};

const active = () => {
  const s = useProgress.getState();
  return s.profiles.find((p) => p.id === s.activeId)!;
};

beforeEach(fresh);

describe('profiles', () => {
  it('starts with one child', () => {
    expect(useProgress.getState().profiles).toHaveLength(1);
    expect(active().name).toBe('Explorer');
  });

  it('adds children, switches to the new one and gives each their own picture', () => {
    const id = useProgress.getState().addProfile('Leo')!;
    const s = useProgress.getState();
    expect(s.activeId).toBe(id);
    expect(s.profiles.map((p) => p.avatar)).toEqual(['🦊', '🐼']);
  });

  it('limits the number of children', () => {
    for (let i = 1; i < MAX_CHILDREN; i++) expect(useProgress.getState().addProfile(`K${i}`)).not.toBeNull();
    expect(useProgress.getState().addProfile('Too many')).toBeNull();
    expect(useProgress.getState().profiles).toHaveLength(MAX_CHILDREN);
  });

  it('keeps progress separate for each child', () => {
    const s = useProgress.getState();
    s.recordResult('j-01', { stars: 3, mastered: true, correct: 10, total: 10 });
    const second = s.addProfile('Leo')!;
    expect(active().id).toBe(second);
    expect(active().completed).toEqual([]);
    useProgress.getState().recordResult('j-01', { stars: 1, mastered: false, correct: 5, total: 10 });
    useProgress.getState().setActive('kid-1');
    expect(active().completed).toEqual(['j-01']);
    expect(active().stars['j-01']).toBe(3);
  });

  it('removes a child but always keeps one, and moves the active child when needed', () => {
    const second = useProgress.getState().addProfile('Leo')!;
    useProgress.getState().removeProfile(second);
    expect(useProgress.getState().profiles).toHaveLength(1);
    expect(useProgress.getState().activeId).toBe('kid-1');
    useProgress.getState().removeProfile('kid-1');
    expect(useProgress.getState().profiles).toHaveLength(1);
  });

  it('renames a child and ignores unknown pictures and empty names', () => {
    useProgress.getState().renameProfile('kid-1', '  Mia ', '🐼');
    expect(active()).toMatchObject({ name: 'Mia', avatar: '🐼' });
    useProgress.getState().renameProfile('kid-1', '   ', 'nope');
    expect(active()).toMatchObject({ name: 'Mia', avatar: '🐼' });
  });
});

describe('recording', () => {
  it('records lessons, drills and time for the active child', () => {
    const s = useProgress.getState();
    s.setTrack('senior');
    s.recordDrill('senior', { kind: 'mental', total: 8, correct: 6, level: 2, stars: 2 });
    s.logTime(300);
    const p = active();
    expect(p.track).toBe('senior');
    expect(getDrill(p, 'senior', 'mental').level).toBe(2);
    expect(p.starsEarned).toBe(2);
    expect(p.streak.current).toBe(1);
    expect(Object.values(p.time)[0]).toEqual({ seconds: 300, sessions: 1 });
  });
});

describe('parent controls', () => {
  it('sets limits and lesson overrides, and opens everything at once', () => {
    const s = useProgress.getState();
    s.setDailyLimit('kid-1', 20);
    s.toggleOverride('kid-1', 'j-03');
    expect(active().dailyLimitMin).toBe(20);
    expect(active().unlockedOverride).toEqual(['j-03']);
    useProgress.getState().toggleOverride('kid-1', 'j-03');
    expect(active().unlockedOverride).toEqual([]);
    useProgress.getState().openAll('kid-1', ['j-02', 'j-03']);
    useProgress.getState().openAll('kid-1', ['j-03', 'j-04']);
    expect(active().unlockedOverride).toEqual(['j-02', 'j-03', 'j-04']);
  });

  it('resetting a child clears progress but keeps name, picture, track and limit', () => {
    const s = useProgress.getState();
    s.renameProfile('kid-1', 'Mia', '🐼');
    s.setTrack('senior');
    s.setDailyLimit('kid-1', 30);
    s.recordResult('s-01', { stars: 3, mastered: true, correct: 10, total: 10 });
    useProgress.getState().resetProfile('kid-1');
    expect(active()).toMatchObject({ name: 'Mia', avatar: '🐼', track: 'senior', dailyLimitMin: 30, completed: [], starsEarned: 0 });
  });

  it('reset all goes back to one fresh child', () => {
    useProgress.getState().addProfile('Leo');
    useProgress.getState().resetAll();
    expect(useProgress.getState().profiles).toHaveLength(1);
    expect(active().name).toBe('Explorer');
  });
});

describe('backup', () => {
  it('exports and imports everything', () => {
    const s = useProgress.getState();
    s.recordResult('j-01', { stars: 2, mastered: true, correct: 9, total: 10 });
    s.addProfile('Leo');
    const text = useProgress.getState().exportJson();
    useProgress.getState().resetAll();
    expect(useProgress.getState().importJson(text).ok).toBe(true);
    expect(useProgress.getState().profiles.map((p) => p.name)).toEqual(['Explorer', 'Leo']);
    expect(useProgress.getState().profiles[0].completed).toEqual(['j-01']);
  });

  it('keeps the current data when an import fails', () => {
    useProgress.getState().recordResult('j-01', { stars: 2, mastered: true, correct: 9, total: 10 });
    const r = useProgress.getState().importJson('{"nonsense":true}');
    expect(r.ok).toBe(false);
    expect(active().completed).toEqual(['j-01']);
  });
});

describe('storage', () => {
  it('saves in the new format', () => {
    useProgress.getState().recordResult('j-01', { stars: 2, mastered: true, correct: 9, total: 10 });
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY)!);
    expect(saved.version).toBe(2);
    expect(saved.state.profiles[0].completed).toEqual(['j-01']);
    expect(saved.state.setTrack).toBeUndefined(); // functions are not stored
  });

  it('upgrades data saved by the old single-child version', async () => {
    localStorage.setItem(
      STORAGE_KEY,
      JSON.stringify({
        state: {
          track: 'senior',
          completed: ['s-01', 's-02'],
          stars: { 's-01': 3, 's-02': 2 },
          drills: { 'senior:flash': { sessions: 2, bestCorrect: 7, bestStars: 2, level: 3 } }
        },
        version: 0
      })
    );
    await useProgress.persist.rehydrate();
    const p = active();
    expect(useProgress.getState().profiles).toHaveLength(1);
    expect(p).toMatchObject({ id: 'kid-1', track: 'senior', completed: ['s-01', 's-02'] });
    expect(p.stars).toEqual({ 's-01': 3, 's-02': 2 });
    expect(getDrill(p, 'senior', 'flash')).toMatchObject({ sessions: 2, bestCorrect: 7, level: 3, totalAnswered: 0 });
  });
});
