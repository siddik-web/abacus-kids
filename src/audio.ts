/**
 * Tiny sound + voice helpers. Everything is optional and fails silently
 * (no audio device, autoplay rules, unsupported browsers).
 */
let ctx: AudioContext | null = null;
let soundOn = true;
let voiceOn = true;

export function setSoundEnabled(on: boolean) {
  soundOn = on;
  if (!on && 'speechSynthesis' in window) window.speechSynthesis.cancel();
}

export function isSoundEnabled() {
  return soundOn;
}

/** Spoken instructions can be switched off on their own; muting sound also silences them. */
export function setVoiceEnabled(on: boolean) {
  voiceOn = on;
  if (!on && 'speechSynthesis' in window) window.speechSynthesis.cancel();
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

export function speak(text: string) {
  if (!soundOn || !voiceOn || !('speechSynthesis' in window)) return;
  try {
    window.speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    u.rate = 0.9;
    u.pitch = 1.15;
    window.speechSynthesis.speak(u);
  } catch {
    /* ignore */
  }
}
