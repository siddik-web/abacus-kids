import { create } from 'zustand';
import { persist } from 'zustand/middleware';

/** Device settings (not per child): remembered between visits. */
interface SettingsState {
  /** all sounds, including the voice */
  sound: boolean;
  /** spoken instructions */
  voice: boolean;
  /** turn off animations even if the device does not ask for it */
  reduceMotion: boolean;
  setSound: (on: boolean) => void;
  setVoice: (on: boolean) => void;
  setReduceMotion: (on: boolean) => void;
}

export const SETTINGS_KEY = 'abacus-kids-settings';

export const useSettings = create<SettingsState>()(
  persist(
    (set) => ({
      sound: true,
      voice: true,
      reduceMotion: false,
      setSound: (sound) => set({ sound }),
      setVoice: (voice) => set({ voice }),
      setReduceMotion: (reduceMotion) => set({ reduceMotion })
    }),
    {
      name: SETTINGS_KEY,
      version: 1,
      partialize: (s) => ({ sound: s.sound, voice: s.voice, reduceMotion: s.reduceMotion })
    }
  )
);
