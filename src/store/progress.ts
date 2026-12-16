import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import type { Track } from '../lesson/types';
import type { DrillSummary } from '../drills/types';
import { buildExport, parseExport, sanitizeProfile } from './exportData';
import type { ParseResult } from './exportData';
import {
  AVATARS,
  addTime,
  applyDrill,
  applyLesson,
  localDate,
  newProfile
} from './profile';
import type { ChildProfile, LessonResult } from './profile';

export type { ChildProfile, DrillRecord } from './profile';
export { getDrill } from './profile';

export const STORAGE_KEY = 'abacus-kids-progress';
export const MAX_CHILDREN = 6;

interface ProgressState {
  profiles: ChildProfile[];
  activeId: string;

  setActive: (id: string) => void;
  addProfile: (name: string, avatar?: string) => string | null;
  renameProfile: (id: string, name: string, avatar: string) => void;
  removeProfile: (id: string) => void;

  setTrack: (track: Track) => void;
  recordResult: (lessonId: string, result: LessonResult) => void;
  recordDrill: (track: Track, summary: DrillSummary) => void;
  logTime: (seconds: number) => void;

  setDailyLimit: (id: string, minutes: number | null) => void;
  toggleOverride: (id: string, lessonId: string) => void;
  openAll: (id: string, lessonIds: string[]) => void;
  resetProfile: (id: string) => void;
  resetAll: () => void;

  exportJson: () => string;
  importJson: (text: string) => ParseResult;
}

const today = () => localDate(new Date());
const makeId = () => `kid-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 6)}`;
const first = () => newProfile('kid-1', 'Explorer', AVATARS[0]);

/** Apply `fn` to one child. */
const mapProfile = (profiles: ChildProfile[], id: string, fn: (p: ChildProfile) => ChildProfile) =>
  profiles.map((p) => (p.id === id ? fn(p) : p));

export const useProgress = create<ProgressState>()(
  persist(
    (set, get) => ({
      profiles: [first()],
      activeId: 'kid-1',

      setActive: (id) => set((s) => (s.profiles.some((p) => p.id === id) ? { activeId: id } : s)),

      addProfile: (name, avatar) => {
        if (get().profiles.length >= MAX_CHILDREN) return null;
        const used = new Set(get().profiles.map((p) => p.avatar));
        const pick = avatar ?? AVATARS.find((a) => !used.has(a)) ?? AVATARS[0];
        const p = newProfile(makeId(), name, pick);
        set((s) => ({ profiles: [...s.profiles, p], activeId: p.id }));
        return p.id;
      },

      renameProfile: (id, name, avatar) =>
        set((s) => ({
          profiles: mapProfile(s.profiles, id, (p) => ({
            ...p,
            name: name.trim().slice(0, 20) || p.name,
            avatar: AVATARS.includes(avatar) ? avatar : p.avatar
          }))
        })),

      removeProfile: (id) =>
        set((s) => {
          if (s.profiles.length <= 1) return s; // always keep one child
          const profiles = s.profiles.filter((p) => p.id !== id);
          return { profiles, activeId: s.activeId === id ? profiles[0].id : s.activeId };
        }),

      setTrack: (track) => set((s) => ({ profiles: mapProfile(s.profiles, s.activeId, (p) => ({ ...p, track })) })),

      recordResult: (lessonId, result) =>
        set((s) => ({ profiles: mapProfile(s.profiles, s.activeId, (p) => applyLesson(p, lessonId, result, today())) })),

      recordDrill: (track, summary) =>
        set((s) => ({ profiles: mapProfile(s.profiles, s.activeId, (p) => applyDrill(p, track, summary, today())) })),

      logTime: (seconds) =>
        set((s) => ({ profiles: mapProfile(s.profiles, s.activeId, (p) => addTime(p, today(), seconds)) })),

      setDailyLimit: (id, minutes) =>
        set((s) => ({ profiles: mapProfile(s.profiles, id, (p) => ({ ...p, dailyLimitMin: minutes })) })),

      toggleOverride: (id, lessonId) =>
        set((s) => ({
          profiles: mapProfile(s.profiles, id, (p) => ({
            ...p,
            unlockedOverride: p.unlockedOverride.includes(lessonId)
              ? p.unlockedOverride.filter((l) => l !== lessonId)
              : [...p.unlockedOverride, lessonId]
          }))
        })),

      openAll: (id, lessonIds) =>
        set((s) => ({
          profiles: mapProfile(s.profiles, id, (p) => ({
            ...p,
            unlockedOverride: [...new Set([...p.unlockedOverride, ...lessonIds])]
          }))
        })),

      /** Wipes progress but keeps the child's name, picture and daily limit. */
      resetProfile: (id) =>
        set((s) => ({
          profiles: mapProfile(s.profiles, id, (p) => ({
            ...newProfile(p.id, p.name, p.avatar),
            track: p.track,
            dailyLimitMin: p.dailyLimitMin
          }))
        })),

      resetAll: () => set({ profiles: [first()], activeId: 'kid-1' }),

      exportJson: () => buildExport(get().profiles, get().activeId),

      importJson: (text) => {
        const result = parseExport(text);
        if (result.ok) set({ profiles: result.profiles, activeId: result.activeId });
        return result;
      }
    }),
    {
      name: STORAGE_KEY,
      version: 2,
      partialize: (s) => ({ profiles: s.profiles, activeId: s.activeId }),
      /** Version 1 stored one child's progress at the top level. Keep it as the first child. */
      migrate: (persisted, version) => {
        const old = persisted as Record<string, unknown>;
        if (version >= 2 && Array.isArray(old.profiles)) return old as unknown as ProgressState;
        const migrated = sanitizeProfile(
          { id: 'kid-1', name: 'Explorer', track: old.track, completed: old.completed, stars: old.stars, drills: old.drills },
          'kid-1'
        );
        return { profiles: [migrated ?? first()], activeId: 'kid-1' } as unknown as ProgressState;
      }
    }
  )
);

/** The child who is playing right now. */
export function useActive(): ChildProfile {
  return useProgress((s) => s.profiles.find((p) => p.id === s.activeId) ?? s.profiles[0]);
}
