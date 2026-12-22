import { create } from 'zustand';
import { persist } from 'zustand/middleware';

export const VOICE_OPTIONS = [
  { id: 'Kore', label: 'Kore (Warm & clear)' },
  { id: 'Puck', label: 'Puck (Upbeat & playful)' },
  { id: 'Zephyr', label: 'Zephyr (Bright & friendly)' },
  { id: 'Aoede', label: 'Aoede (Gentle & calm)' }
] as const;

export type VoiceName = (typeof VOICE_OPTIONS)[number]['id'];
export const DEFAULT_VOICE: VoiceName = 'Kore';

/** Device settings (not per child): remembered between visits. */
interface SettingsState {
  /** all sounds, including the voice */
  sound: boolean;
  /** spoken instructions */
  voice: boolean;
  /** preferred prebuilt Gemini TTS voice */
  voiceName: VoiceName;
  /** turn off animations even if the device does not ask for it */
  reduceMotion: boolean;
  setSound: (on: boolean) => void;
  setVoice: (on: boolean) => void;
  setVoiceName: (voiceName: VoiceName) => void;
  setReduceMotion: (on: boolean) => void;
}

export const SETTINGS_KEY = 'abacus-kids-settings';

export const useSettings = create<SettingsState>()(
  persist(
    (set) => ({
      sound: true,
      voice: true,
      voiceName: DEFAULT_VOICE,
      reduceMotion: false,
      setSound: (sound) => set({ sound }),
      setVoice: (voice) => set({ voice }),
      setVoiceName: (voiceName) => set({ voiceName }),
      setReduceMotion: (reduceMotion) => set({ reduceMotion })
    }),
    {
      name: SETTINGS_KEY,
      version: 1,
      partialize: (s) => ({ sound: s.sound, voice: s.voice, voiceName: s.voiceName, reduceMotion: s.reduceMotion })
    }
  )
);
