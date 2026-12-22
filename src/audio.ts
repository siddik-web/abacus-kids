import voicePhrases from './voice-phrases.json';
import { DEFAULT_VOICE } from './store/settings';
import type { VoiceName } from './store/settings';

/**
 * Tiny sound + voice helpers. Fixed phrases use pre-generated Google AI Studio
 * (Gemini TTS) clips under /voice/<voice>/<id>.wav when present, falling back
 * to Web Speech synthesis for dynamic math/numbers or missing clips.
 */
let ctx: AudioContext | null = null;
let soundOn = true;
let voiceOn = true;
let activeVoice: VoiceName = DEFAULT_VOICE;
let currentAudio: HTMLAudioElement | null = null;
let speakSeq = 0;

const PHRASE_TO_ID = new Map<string, string>(
  Object.entries(voicePhrases).map(([id, text]) => [text, id])
);
const clipCache = new Map<string, HTMLAudioElement>();
const missingClips = new Set<string>();

function cancelSpeechSynthesis() {
  if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
    window.speechSynthesis.cancel();
  }
}

function stopVoice() {
  speakSeq += 1;
  if (currentAudio) {
    try {
      currentAudio.pause();
      currentAudio.currentTime = 0;
    } catch {
      /* ignore */
    }
    currentAudio = null;
  }
  cancelSpeechSynthesis();
}

export function setSoundEnabled(on: boolean) {
  soundOn = on;
  if (!on) stopVoice();
}

export function isSoundEnabled() {
  return soundOn;
}

/** Spoken instructions can be switched off on their own; muting sound also silences them. */
export function setVoiceEnabled(on: boolean) {
  voiceOn = on;
  if (!on) stopVoice();
}

export function setVoiceName(name: VoiceName) {
  activeVoice = name;
}

function tone(freq: number, duration: number, type: OscillatorType = 'sine', gain = 0.08, delay = 0) {
  if (!soundOn) return;
  try {
    const AC = window.AudioContext ?? (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    if (!AC) return;
    ctx ??= new AC();
    const t0 = ctx.currentTime + delay;
    const osc = ctx.createOscillator();
    const g = ctx.createGain();
    osc.type = type;
    osc.frequency.value = freq;
    g.gain.setValueAtTime(gain, t0);
    g.gain.exponentialRampToValueAtTime(0.0001, t0 + duration);
    osc.connect(g).connect(ctx.destination);
    osc.start(t0);
    osc.stop(t0 + duration);
  } catch {
    /* ignore */
  }
}

export function playClick() {
  tone(880, 0.05, 'square', 0.04);
  try {
    navigator.vibrate?.(8);
  } catch {
    /* ignore */
  }
}

/** Metronome tick for rhythm drills; the first beat of a question is accented. */
export function playTick(accent = false) {
  tone(accent ? 1200 : 800, 0.06, 'triangle', accent ? 0.09 : 0.05);
}

export function playSuccess() {
  tone(523, 0.15, 'triangle', 0.1);
  tone(659, 0.15, 'triangle', 0.1, 0.12);
  tone(784, 0.25, 'triangle', 0.1, 0.24);
}

export function playTryAgain() {
  tone(330, 0.18, 'sine', 0.07);
  tone(294, 0.25, 'sine', 0.07, 0.15);
}

function speakFallback(text: string) {
  if (!soundOn || !voiceOn || typeof window === 'undefined' || !('speechSynthesis' in window)) return;
  try {
    cancelSpeechSynthesis();
    const u = new SpeechSynthesisUtterance(text);
    u.rate = 0.9;
    u.pitch = 1.15;
    window.speechSynthesis.speak(u);
  } catch {
    /* ignore */
  }
}

export function speak(text: string) {
  if (!soundOn || !voiceOn) return;
  stopVoice();
  const seq = speakSeq;
  const phraseId = PHRASE_TO_ID.get(text);
  if (phraseId && typeof Audio !== 'undefined') {
    const url = `${import.meta.env.BASE_URL}voice/${activeVoice}/${phraseId}.wav`;
    if (!missingClips.has(url)) {
      try {
        let audio = clipCache.get(url);
        if (!audio) {
          audio = new Audio(url);
          audio.preload = 'auto';
          clipCache.set(url, audio);
        } else {
          audio.currentTime = 0;
        }
        currentAudio = audio;
        const onFail = () => {
          missingClips.add(url);
          clipCache.delete(url);
          if (currentAudio === audio) currentAudio = null;
          if (seq === speakSeq) speakFallback(text);
        };
        audio.onerror = onFail;
        const p = audio.play();
        if (p && typeof p.catch === 'function') {
          p.catch(onFail);
        }
        return;
      } catch {
        missingClips.add(url);
      }
    }
  }
  speakFallback(text);
}

/** Test helper to clear cached clip state between runs. */
export function resetVoiceCache() {
  stopVoice();
  clipCache.clear();
  missingClips.clear();
}
