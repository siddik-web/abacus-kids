import { useCallback, useEffect, useRef, useState } from 'react';
import { Soroban } from '../soroban/Soroban';
import { playSuccess, playTick, playTryAgain, speak } from '../audio';
import type { Track } from '../lesson/types';
import { drillAnswer, drillStartValue, drillText, nextLevel, rhythmTiming, starsFor, streakSinceChange, termSpeech } from './engine';
import { levelSpec, makeItem, mulberry32 } from './generate';
import type { Rng } from './generate';
import { DEFAULT_DURATION } from './types';
import type { DrillItem, DrillKind, DrillSummary } from './types';

export const DRILL_INFO: Record<DrillKind, { icon: string; title: string; blurb: string }> = {
  flash: { icon: '⚡', title: 'Flash', blurb: 'A number appears. Show it on the abacus as fast as you can!' },
  rhythm: { icon: '🥁', title: 'Rhythm', blurb: 'Do the sum to the beat. Answer before the beats run out!' },
  listening: { icon: '👂', title: 'Listening', blurb: 'Listen to the numbers and keep the total on your abacus.' }
};

interface Props {
  kind: DrillKind;
  track: Track;
  startLevel: number;
  /** session length in seconds */
  duration?: number;
  onFinish: (summary: DrillSummary) => void;
  onExit: () => void;
}

type Phase = 'ready' | 'play' | 'feedback' | 'done';

const FEEDBACK_MS = 1100;

export function DrillPlayer({ kind, track, startLevel, duration = DEFAULT_DURATION, onFinish, onExit }: Props) {
  const rng = useRef<Rng>(mulberry32((Date.now() ^ (Math.random() * 1e9)) >>> 0));
  const [level, setLevel] = useState(startLevel);
  const [item, setItem] = useState<DrillItem>({ terms: [1] });
  const [value, setValue] = useState(0);
  const [phase, setPhase] = useState<Phase>('ready');
  const [answers, setAnswers] = useState<boolean[]>([]);
  const [changedAt, setChangedAt] = useState(0);
  const [secondsLeft, setSecondsLeft] = useState(duration);
  const [beat, setBeat] = useState(0);
  const [heard, setHeard] = useState(0);
  const [lastOk, setLastOk] = useState(true);
  const [summary, setSummary] = useState<DrillSummary | null>(null);

  const answersRef = useRef<boolean[]>([]);
  const levelRef = useRef(startLevel);
  const finished = useRef(false);
  const nextTimer = useRef<ReturnType<typeof setTimeout>>(undefined);
  useEffect(() => () => clearTimeout(nextTimer.current), []);

  const spec = levelSpec(track, level);
  const timing = rhythmTiming(level);

  const startItem = useCallback(
    (lvl: number) => {
      const next = makeItem(kind, track, lvl, rng.current);
      setItem(next);
      setValue(drillStartValue(kind, next));
      setBeat(0);
      setHeard(0);
      setPhase('play');
      if (kind === 'flash') speak(String(next.terms[0]));
    },
    [kind, track]
  );

  const finish = useCallback(() => {
    if (finished.current) return;
    finished.current = true;
    const total = answersRef.current.length;
    const correct = answersRef.current.filter(Boolean).length;
    const s: DrillSummary = { kind, total, correct, level: levelRef.current, stars: starsFor(correct, total) };
    setSummary(s);
    setPhase('done');
    onFinish(s);
  }, [kind, onFinish]);

  const begin = () => {
    finished.current = false;
    answersRef.current = [];
    levelRef.current = startLevel;
    setAnswers([]);
    setChangedAt(0);
    setLevel(startLevel);
    setSecondsLeft(duration);
    startItem(startLevel);
  };

  // session clock
  useEffect(() => {
    if (phase !== 'play' && phase !== 'feedback') return;
    const id = setInterval(() => setSecondsLeft((s) => s - 1), 1000);
    return () => clearInterval(id);
  }, [phase]);

  useEffect(() => {
    if (secondsLeft <= 0 && (phase === 'play' || phase === 'feedback')) finish();
  }, [secondsLeft, phase, finish]);

  const answer = useCallback(
    (ok: boolean) => {
      const all = [...answersRef.current, ok];
      answersRef.current = all;
      setAnswers(all);
      setLastOk(ok);
      const streak = streakSinceChange(all, changedAt);
      const lvl = nextLevel(levelRef.current, streak);
      if (lvl !== levelRef.current) setChangedAt(all.length);
      levelRef.current = lvl;
      setLevel(lvl);
      if (ok) playSuccess();
      else playTryAgain();
      setPhase('feedback');
      nextTimer.current = setTimeout(() => {
        if (!finished.current) startItem(lvl);
      }, FEEDBACK_MS);
    },
    [changedAt, startItem]
  );

  const check = () => answer(value === drillAnswer(item));

  // metronome for rhythm questions
  useEffect(() => {
    if (kind !== 'rhythm' || phase !== 'play') return;
    playTick(true);
    const id = setInterval(() => setBeat((b) => b + 1), timing.beatMs);
    return () => clearInterval(id);
  }, [kind, phase, item, timing.beatMs]);

  useEffect(() => {
    if (kind !== 'rhythm' || phase !== 'play' || beat === 0) return;
    if (beat >= timing.beats) answer(false); // out of beats: gentle miss, answer is shown
    else playTick(false);
  }, [beat, kind, phase, timing.beats, answer]);

  // spoken sequence for listening questions
  useEffect(() => {
    if (kind !== 'listening' || phase !== 'play' || heard >= item.terms.length) return;
    const id = setTimeout(
      () => {
        speak(termSpeech(item, heard));
        setHeard((h) => h + 1);
      },
      heard === 0 ? 700 : 1900
    );
    return () => clearTimeout(id);
  }, [kind, phase, item, heard]);

  const info = DRILL_INFO[kind];
  const mins = Math.floor(Math.max(0, secondsLeft) / 60);
  const secs = String(Math.max(0, secondsLeft) % 60).padStart(2, '0');

  if (phase === 'ready') {
    return (
      <section className="card center">
        <h2>
          {info.icon} {info.title}
        </h2>
        <p className="big">{info.blurb}</p>
        <p>{Math.round(duration / 60)} minutes of practice. Go at your own pace!</p>
        <button className="btn big-btn" onClick={begin}>
          Start ▶
        </button>
        <button className="btn ghost" onClick={onExit}>
          Back
        </button>
      </section>
    );
  }

  if (phase === 'done' && summary) {
    return (
      <section className="card center">
        <h2>{summary.stars >= 2 ? 'Fantastic! 🎉' : 'Good practice! 💪'}</h2>
        <div className="stars" role="img" aria-label={`${summary.stars} stars`}>
          {[1, 2, 3].map((n) => (
            <span key={n} className={n <= summary.stars ? 'star on' : 'star'}>
              ★
            </span>
          ))}
        </div>
        <p className="big">
          {summary.correct} of {summary.total} correct
        </p>
        <p>Level reached: {summary.level}</p>
        <button className="btn big-btn" onClick={onExit}>
          Continue
        </button>
      </section>
    );
  }

  const listeningDone = heard >= item.terms.length;
  const canCheck = phase === 'play' && (kind !== 'listening' || listeningDone);
  const shownTerm = kind === 'listening' && heard > 0 ? item.terms[heard - 1] : null;

  return (
    <section className="card activity-card">
      <div className="drill-bar">
        <span className="chip">
          Level {level}
        </span>
        <span className="chip" role="timer" aria-label="time left">
          ⏱ {mins}:{secs}
        </span>
        <span className="chip">
          ✓ {answers.filter(Boolean).length}
        </span>
      </div>

      {kind === 'flash' && <p className="problem">{item.terms[0]}</p>}
      {kind === 'rhythm' && (
        <>
          <p className="problem">{drillText(item)} = ?</p>
          <div className="beats" aria-hidden="true">
            {Array.from({ length: timing.beats }, (_, i) => (
              <span key={i} className={i < timing.beats - beat ? 'beat on' : 'beat'} />
            ))}
          </div>
        </>
      )}
      {kind === 'listening' && (
        <p className="problem" aria-live="polite">
          {heard === 0 ? '👂 Get ready…' : listeningDone ? 'What is the total?' : shownTerm !== null && heard > 1 ? (shownTerm < 0 ? `− ${-shownTerm}` : `+ ${shownTerm}`) : shownTerm}
        </p>
      )}

      {kind !== 'rhythm' && phase === 'play' && (kind === 'flash' || listeningDone) && (
        <div className="row">
          <button className="btn ghost" onClick={() => (kind === 'flash' ? speak(String(item.terms[0])) : setHeard(0))}>
            🔊 Hear again
          </button>
        </div>
      )}

      <Soroban rods={spec.rods} value={value} onChange={setValue} readOnly={phase === 'feedback'} />

      {phase === 'play' && (
        <div className="row activity-actions">
          <button className="btn ghost" onClick={finish}>
            Finish
          </button>
          <button className="btn big-btn" onClick={check} disabled={!canCheck}>
            Check ✓
          </button>
        </div>
      )}

      {phase === 'feedback' && (
        <div className={lastOk ? 'feedback good' : 'feedback soft'} role="status">
          <p className="big">{lastOk ? 'Great job! ⭐' : `Nice try! The answer is ${drillAnswer(item)}`}</p>
        </div>
      )}
    </section>
  );
}
