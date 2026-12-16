import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import type { Track } from '../lesson/types';
import type { DrillSummary, PracticeKind } from '../drills/types';

export interface DrillRecord {
  sessions: number;
  bestCorrect: number;
  bestStars: number;
  /** level to start the next session at (adaptive, per track) */
  level: number;
}

const key = (track: Track, kind: PracticeKind) => `${track}:${kind}`;

interface ProgressState {
  track: Track;
  /** ids of lessons the child has mastered */
  completed: string[];
  /** best star count per lesson id */
  stars: Record<string, number>;
  /** drill records keyed by "track:kind" */
  drills: Record<string, DrillRecord>;
  setTrack: (track: Track) => void;
  recordResult: (lessonId: string, stars: number, mastered: boolean) => void;
  recordDrill: (track: Track, summary: DrillSummary) => void;
  reset: () => void;
}

export const drillRecord = (drills: Record<string, DrillRecord>, track: Track, kind: PracticeKind): DrillRecord =>
  drills[key(track, kind)] ?? { sessions: 0, bestCorrect: 0, bestStars: 0, level: 1 };

export const useProgress = create<ProgressState>()(
  persist(
    (set) => ({
      track: 'junior',
      completed: [],
      stars: {},
      drills: {},
      setTrack: (track) => set({ track }),
      recordResult: (lessonId, stars, mastered) =>
        set((s) => ({
          completed: mastered && !s.completed.includes(lessonId) ? [...s.completed, lessonId] : s.completed,
          stars: { ...s.stars, [lessonId]: Math.max(s.stars[lessonId] ?? 0, stars) }
        })),
      recordDrill: (track, summary) =>
        set((s) => {
          const prev = drillRecord(s.drills ?? {}, track, summary.kind);
          return {
            drills: {
              ...(s.drills ?? {}),
              [key(track, summary.kind)]: {
                sessions: prev.sessions + 1,
                bestCorrect: Math.max(prev.bestCorrect, summary.correct),
                bestStars: Math.max(prev.bestStars, summary.stars),
                level: summary.level
              }
            }
          };
        }),
      reset: () => set({ completed: [], stars: {}, drills: {} })
    }),
    { name: 'abacus-kids-progress' }
  )
);
