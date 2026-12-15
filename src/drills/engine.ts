import type { DrillItem, DrillKind } from './types';
import { MAX_LEVEL } from './types';
import { clampLevel } from './generate';

export function drillAnswer(item: DrillItem): number {
  return item.terms.reduce((sum, t) => sum + t, 0);
}

/** Value already on the abacus when the item starts. Rhythm presets the first term; others start empty. */
export function drillStartValue(kind: DrillKind, item: DrillItem): number {
  return kind === 'rhythm' ? item.terms[0] : 0;
}

/** "5 + 3 - 2" (or just "7" for a single term) */
export function drillText(item: DrillItem): string {
  return item.terms
    .map((t, i) => (i === 0 ? String(t) : t < 0 ? `- ${-t}` : `+ ${t}`))
    .join(' ');
}

/** What to say aloud for term `i` of a listening sequence. */
export function termSpeech(item: DrillItem, i: number): string {
  const t = item.terms[i];
  if (i === 0) return String(t);
  return t < 0 ? `minus ${-t}` : `plus ${t}`;
}

/** Metronome tempo and beats allowed per rhythm question, by level. */
export const RHYTHM_BPM = [50, 60, 70, 80, 90];
export const RHYTHM_BEATS = [8, 8, 6, 6, 5];

export function rhythmTiming(level: number) {
  const i = clampLevel(level) - 1;
  const bpm = RHYTHM_BPM[i];
  const beats = RHYTHM_BEATS[i];
  return { bpm, beats, beatMs: Math.round(60000 / bpm), secondsPerItem: (beats * 60) / bpm };
}

/**
 * Gentle adaptive difficulty: 4 right in a row moves up a level,
 * 3 wrong in a row moves down. `recent` is oldest to newest.
 */
export function nextLevel(level: number, recent: boolean[], upAfter = 4, downAfter = 3): number {
  const l = clampLevel(level);
  const lastUp = recent.slice(-upAfter);
  if (lastUp.length === upAfter && lastUp.every(Boolean)) return Math.min(MAX_LEVEL, l + 1);
  const lastDown = recent.slice(-downAfter);
  if (lastDown.length === downAfter && lastDown.every((r) => !r)) return Math.max(1, l - 1);
  return l;
}

/** The streak counters only look at answers since the last level change. */
export function streakSinceChange(recent: boolean[], changedAt: number): boolean[] {
  return recent.slice(changedAt);
}

export function starsFor(correct: number, total: number): number {
  if (total < 3) return 0;
  const ratio = correct / total;
  if (ratio >= 0.9) return 3;
  if (ratio >= 0.7) return 2;
  if (ratio >= 0.4) return 1;
  return 0;
}
