import { useCallback, useEffect, useRef, useState } from 'react';
import { Soroban } from '../soroban/Soroban';
import { NumberPad } from './NumberPad';
import { playSuccess, playTryAgain, speak } from '../audio';
import type { Track } from '../lesson/types';
import { spokenText } from '../lesson/engine';
import { drillAnswer, drillStartValue, drillText, starsFor, streakSinceChange } from '../drills/engine';
import { levelSpec, makeItem, mulberry32 } from '../drills/generate';
import type { Rng } from '../drills/generate';
import { DEFAULT_DURATION } from '../drills/types';
import type { DrillItem, DrillSummary } from '../drills/types';
import { LOOK_MS, MAX_STAGE, clampStage, difficultyFor, entryValue, isVisualizationTurn, stageById, stageStep } from './engine';

interface Props {
  track: Track;
  /** stage (1-4) to start the session at */
  startStage: number;
  duration?: number;
  onFinish: (summary: DrillSummary) => void;
  onExit: () => void;
}

type Phase = 'ready' | 'look' | 'ask' | 'feedback' | 'done';
type Question = 'sum' | 'see';

const FEEDBACK_MS = 1100;

export function MentalPlayer({ track, startStage, duration = DEFAULT_DURATION, onFinish, onExit }: Props) {
  const rng = useRef<Rng>(mulberry32((Date.now() ^ (Math.random() * 1e9)) >>> 0));
  const [stage, setStage] = useState(clampStage(startStage));
  const [phase, setPhase] = useState<Phase>('ready');
  const [question, setQuestion] = useState<Question>('sum');
  const [item, setItem] = useState<DrillItem>({ terms: [1] });
  const [value, setValue] = useState(0);
  const [entry, setEntry] = useState('');
  const [answers, setAnswers] = useState<boolean[]>([]);
  const [changedAt, setChangedAt] = useState(0);
  const [secondsLeft, setSecondsLeft] = useState(duration);
  const [lastOk, setLastOk] = useState(true);
  const [summary, setSummary] = useState<DrillSummary | null>(null);

  const answersRef = useRef<boolean[]>([]);
  const stageRef = useRef(clampStage(startStage));
  const finished = useRef(false);
  const nextTimer = useRef<ReturnType<typeof setTimeout>>(undefined);
  useEffect(() => () => clearTimeout(nextTimer.current), []);

  const cfg = stageById(stage);
  const spec = levelSpec(track, difficultyFor(stage));

  const startQuestion = useCallback(
    (index: number, st: number) => {
      const diff = difficultyFor(st);
      const see = isVisualizationTurn(index);
      setEntry('');
      setQuestion(see ? 'see' : 'sum');
      if (see) {
        const next = makeItem('flash', track, diff, rng.current);
        setItem(next);
        setValue(next.terms[0]);
        setPhase('look');
        speak('Look at the beads!');
      } else {
        const next = makeItem('rhythm', track, diff, rng.current);
        setItem(next);
        setValue(drillStartValue('rhythm', next));
        setPhase('ask');
        speak(spokenText(drillText(next)));
      }
    },
    [track]
  );

  const finish = useCallback(() => {
    if (finished.current) return;
    finished.current = true;
    const total = answersRef.current.length;
    const correct = answersRef.current.filter(Boolean).length;
    const s: DrillSummary = { kind: 'mental', total, correct, level: stageRef.current, stars: starsFor(correct, total) };
    setSummary(s);
    setPhase('done');
    onFinish(s);
  }, [onFinish]);

  const begin = () => {
    finished.current = false;
    answersRef.current = [];
    stageRef.current = clampStage(startStage);
    setAnswers([]);
    setChangedAt(0);
    setStage(stageRef.current);
    setSecondsLeft(duration);
    speak(stageById(startStage).voice);
    startQuestion(0, stageRef.current);
  };

  // session clock
  useEffect(() => {
    if (phase === 'ready' || phase === 'done') return;
    const id = setInterval(() => setSecondsLeft((s) => s - 1), 1000);
    return () => clearInterval(id);
  }, [phase]);

  useEffect(() => {
    if (secondsLeft <= 0 && phase !== 'ready' && phase !== 'done') finish();
  }, [secondsLeft, phase, finish]);

  // beads disappear after a short look in visualization questions
  useEffect(() => {
    if (phase !== 'look') return;
    const id = setTimeout(() => {
      setValue(0);
      setPhase('ask');
      speak('What number did you see?');
    }, LOOK_MS);
    return () => clearTimeout(id);
  }, [phase]);

  const answer = useCallback(
    (ok: boolean) => {
      const all = [...answersRef.current, ok];
      answersRef.current = all;
      setAnswers(all);
      setLastOk(ok);
      const next = stageStep(stageRef.current, streakSinceChange(all, changedAt));
      if (next !== stageRef.current) setChangedAt(all.length);
      stageRef.current = next;
      setStage(next);
      if (ok) playSuccess();
      else playTryAgain();
      setPhase('feedback');
      nextTimer.current = setTimeout(() => {
        if (!finished.current) startQuestion(all.length, next);
      }, FEEDBACK_MS);
    },
    [changedAt, startQuestion]
  );

  const usesAbacus = question === 'sum' && cfg.input === 'abacus';
  const check = () => {
    const typed = entryValue(entry);
    const given = usesAbacus ? value : typed;
    answer(given !== null && given === drillAnswer(item));
  };

  const mins = Math.floor(Math.max(0, secondsLeft) / 60);
  const secs = String(Math.max(0, secondsLeft) % 60).padStart(2, '0');

  if (phase === 'ready') {
    const first = stageById(startStage);
    return (
      <section className="card center">
        <h2>🧠 Mental</h2>
        <p className="big">The beads fade away, and you see them in your mind!</p>
        <p>
          Stage {first.id} of {MAX_STAGE}: <strong>{first.name}</strong>. {first.voice}
        </p>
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
        <h2>{summary.stars >= 2 ? 'Amazing mind! 🎉' : 'Good practice! 💪'}</h2>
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
        <p>
          Stage reached: {stageById(summary.level).name}
        </p>
        <button className="btn big-btn" onClick={onExit}>
          Continue
        </button>
      </section>
    );
  }

  const looking = phase === 'look';
  const feedback = phase === 'feedback';
  // the abacus is shown while looking (visualization questions), and in sum questions
  // everywhere except the last stage (full, faint, or just a ghost outline)
  const showAbacus = question === 'see' ? looking : cfg.fade !== 'hidden';
  const abacusFade = question === 'see' ? 'full' : cfg.fade;
  const needsPad = !looking && !usesAbacus;
  const maxDigits = spec.rods;

  return (
    <section className="card activity-card">
      <div className="drill-bar">
        <span className="chip">{cfg.name}</span>
        <span className="chip" role="timer" aria-label="time left">
          ⏱ {mins}:{secs}
        </span>
        <span className="chip">✓ {answers.filter(Boolean).length}</span>
      </div>

      {question === 'sum' ? (
        <p className="problem">{drillText(item)} = ?</p>
      ) : (
        <p className="problem" aria-live="polite">
          {looking ? '👀 Look at the beads!' : 'What number did you see?'}
        </p>
      )}

      {showAbacus && (
        <Soroban
          rods={spec.rods}
          value={value}
          onChange={setValue}
          readOnly={looking || feedback || !usesAbacus}
          hideBeads={abacusFade === 'ghost'}
          beadOpacity={abacusFade === 'faint' ? 0.4 : 1}
        />
      )}

      {phase === 'ask' && usesAbacus && (
        <div className="row activity-actions">
          <button className="btn big-btn" onClick={check}>
            Check ✓
          </button>
        </div>
      )}

      {needsPad && phase === 'ask' && <NumberPad entry={entry} maxDigits={maxDigits} onChange={setEntry} onSubmit={check} />}

      {phase !== 'feedback' && (
        <div className="row">
          {phase === 'ask' && question === 'sum' && (
            <button className="btn ghost" onClick={() => speak(spokenText(drillText(item)))}>
              🔊 Hear again
            </button>
          )}
          <button className="btn ghost" onClick={() => (answers.length === 0 ? onExit() : finish())}>
            Finish
          </button>
        </div>
      )}

      {feedback && (
        <div className={lastOk ? 'feedback good' : 'feedback soft'} role="status">
          <p className="big">{lastOk ? 'Great job! ⭐' : `Nice try! The answer is ${drillAnswer(item)}`}</p>
        </div>
      )}
    </section>
  );
}
