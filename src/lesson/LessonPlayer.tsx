import { useEffect, useMemo, useRef, useState } from 'react';
import { Soroban } from '../soroban/Soroban';
import { HintPlayer } from './HintPlayer';
import { buildHint } from './hint';
import { playSuccess, playTryAgain, speak } from '../audio';
import {
  evaluateSession,
  expectedAnswer,
  isCorrect,
  problemText,
  sessionProblems,
  spokenText,
  startValue
} from './engine';
import type { Attempt, Lesson } from './types';
import type { LessonResult } from '../store/profile';

const HINTS: Record<string, string> = {
  'use-heaven-bead': 'Not enough bottom beads? Use the top bead, then take some bottom beads away.',
  'give-back-heaven': 'Push the top bead away, then add the friend beads at the bottom.',
  'carry-to-tens': 'Add one bead on the tens rod, then take the friend away on the ones rod.',
  'borrow-from-tens': 'Take one bead from the tens rod, then add the friend on the ones rod.'
};

interface Props {
  lesson: Lesson;
  onFinish: (result: LessonResult) => void;
  onExit: () => void;
}

type Phase = 'intro' | 'problem' | 'feedback' | 'result';

export function LessonPlayer({ lesson, onFinish, onExit }: Props) {
  const [problems] = useState(() => sessionProblems(lesson));
  const [confirmStop, setConfirmStop] = useState(false);
  const [phase, setPhase] = useState<Phase>('intro');
  const [index, setIndex] = useState(0);
  const [value, setValue] = useState(0);
  const [attempts, setAttempts] = useState<Attempt[]>([]);
  const [lastCorrect, setLastCorrect] = useState(true);
  const [showHint, setShowHint] = useState(false);
  const startedAt = useRef(0);

  const problem = problems[index];
  const hint = useMemo(() => buildHint(problem, lesson.rods), [problem, lesson.rods]);

  useEffect(() => {
    if (phase === 'intro') speak(lesson.intro.voice);
  }, [phase, lesson]);

  const begin = () => {
    setIndex(0);
    setAttempts([]);
    nextProblem(0);
  };

  const nextProblem = (i: number) => {
    setConfirmStop(false);
    setValue(startValue(problems[i]));
    setShowHint(false);
    startedAt.current = Date.now();
    setPhase('problem');
    speak(spokenText(problemText(problems[i])));
  };

  const check = () => {
    const ok = isCorrect(problem, value);
    const seconds = (Date.now() - startedAt.current) / 1000;
    setAttempts((a) => [...a, { correct: ok, seconds }]);
    setLastCorrect(ok);
    if (ok) playSuccess();
    else playTryAgain();
    setPhase('feedback');
    speak(ok ? 'Great job!' : `Nice try! The answer is ${expectedAnswer(problem)}`);
  };

  const next = () => {
    if (index + 1 < problems.length) {
      setIndex(index + 1);
      nextProblem(index + 1);
    } else {
      const result = evaluateSession(lesson, attempts);
      setPhase('result');
      onFinish({ stars: result.stars, mastered: result.mastered, correct: result.correctCount, total: result.total });
    }
  };

  if (phase === 'intro') {
    return (
      <section className="card center">
        <h2>{lesson.title}</h2>
        <p className="big">{lesson.intro.voice}</p>
        <button className="btn big-btn" onClick={begin}>
          Start ▶
        </button>
        <button className="btn ghost" onClick={() => speak(lesson.intro.voice)}>
          🔊 Hear again
        </button>
        <button className="btn ghost" onClick={onExit}>
          Back
        </button>
      </section>
    );
  }

  if (phase === 'result') {
    const r = evaluateSession(lesson, attempts);
    return (
      <section className="card center result-card lesson-md">
        <h2>{r.mastered ? 'You did it! 🎉' : 'Good practice! 💪'}</h2>
        <div className="stars" role="img" aria-label={`${r.stars} stars`}>
          {[1, 2, 3].map((n) => (
            <span key={n} className={n <= r.stars ? 'star on' : 'star'}>
              ★
            </span>
          ))}
        </div>
        <p className="big">
          {r.correctCount} of {r.total} correct
        </p>
        <p>
          {r.mastered
            ? 'The next lesson is open!'
            : r.correctCount >= lesson.mastery.correct
              ? 'So many right answers! Try again a little faster to open the next lesson.'
              : 'Practice again to open the next lesson.'}
        </p>
        <button className="btn big-btn" onClick={onExit}>
          Continue
        </button>
      </section>
    );
  }

  return (
    <section className="card activity-card lesson-md">
      <div className="md-top-bar">
        <button
          className={confirmStop ? 'md-icon-btn confirm' : 'md-icon-btn'}
          aria-label={confirmStop ? 'Tap again to stop' : 'Stop'}
          onClick={() => (confirmStop ? onExit() : setConfirmStop(true))}
        >
          {confirmStop ? 'Stop?' : '✕'}
        </button>
        <div
          className="progress"
          role="progressbar"
          aria-label="Lesson progress"
          aria-valuemin={0}
          aria-valuemax={problems.length}
          aria-valuenow={index}
          aria-valuetext={`Question ${index + 1} of ${problems.length}`}
        >
          <div className="progress-bar" style={{ width: `${(index / problems.length) * 100}%` }} />
        </div>
        <button className="md-icon-btn" aria-label="Hear the question again" onClick={() => speak(spokenText(problemText(problem)))}>
          🔊
        </button>
      </div>
      <p className="problem" aria-live="polite">
        {problemText(problem)}
        {problem.type !== 'set' && ' = ?'}
      </p>

      {showHint && hint && phase === 'problem' ? (
        <HintPlayer key={index} problem={problem} rods={lesson.rods} onDone={() => setShowHint(false)} />
      ) : (
        <Soroban rods={lesson.rods} value={value} onChange={setValue} readOnly={phase === 'feedback'} />
      )}

      {phase === 'problem' && !(showHint && hint) && (
        <div className="row activity-actions">
          {(hint || problem.hint) && (
            <button className="btn ghost" onClick={() => setShowHint(true)}>
              💡 Hint
            </button>
          )}
          <button className="btn big-btn" onClick={check}>
            Check ✓
          </button>
        </div>
      )}
      {showHint && !hint && problem.hint && phase === 'problem' && <p className="hint">{HINTS[problem.hint] ?? 'Look at the beads carefully.'}</p>}

      {phase === 'feedback' && (
        <div className={lastCorrect ? 'feedback good answer-bar' : 'feedback soft answer-bar'} role="status">
          <p className="big">{lastCorrect ? 'Great job! ⭐' : `Nice try! The answer is ${expectedAnswer(problem)}`}</p>
          <button className="btn big-btn" onClick={next}>
            {index + 1 < problems.length ? 'Next ▶' : 'Finish'}
          </button>
        </div>
      )}
    </section>
  );
}
