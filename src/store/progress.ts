import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import type { Track } from '../lesson/types';

interface ProgressState {
  track: Track;
  /** ids of lessons the child has mastered */
  completed: string[];
  /** best star count per lesson id */
  stars: Record<string, number>;
  setTrack: (track: Track) => void;
  recordResult: (lessonId: string, stars: number, mastered: boolean) => void;
  reset: () => void;
}

export const useProgress = create<ProgressState>()(
  persist(
    (set) => ({
      track: 'junior',
      completed: [],
      stars: {},
      setTrack: (track) => set({ track }),
      recordResult: (lessonId, stars, mastered) =>
        set((s) => ({
          completed: mastered && !s.completed.includes(lessonId) ? [...s.completed, lessonId] : s.completed,
          stars: { ...s.stars, [lessonId]: Math.max(s.stars[lessonId] ?? 0, stars) }
        })),
      reset: () => set({ completed: [], stars: {} })
    }),
    { name: 'abacus-kids-progress' }
  )
);
