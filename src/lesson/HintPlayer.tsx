import { useEffect, useMemo, useState } from 'react';
import { Soroban } from '../soroban/Soroban';
import { useReducedMotion } from '../useReducedMotion';
import { speak } from '../audio';
import { FINGER_ICON, NOTE_TEXT, buildHint, stepText } from './hint';
import type { Problem } from './types';

interface Props {
  problem: Problem;
  rods: number;
  /** called when the child is ready to try it themselves */
  onDone: () => void;
}

const START_MS = 900;
const STEP_MS = 2200;

/**
 * Shows the finger technique for one problem, one bead move at a time, on a copy of the abacus.
 * Plays by itself unless the device asks for reduced motion; the buttons always work.
 */
export function HintPlayer({ problem, rods, onDone }: Props) {
  const hint = useMemo(() => buildHint(problem, rods), [problem, rods]);
  const reduceMotion = useReducedMotion();
  const [index, setIndex] = useState(-1); // -1 = the starting position
  const [auto, setAuto] = useState(!reduceMotion);

  const last = hint ? hint.steps.length - 1 : -1;
  const step = hint && index >= 0 ? hint.steps[index] : null;

  useEffect(() => {
    if (!hint || !auto || index >= last) return;
    const id = setTimeout(() => setIndex((i) => i + 1), index < 0 ? START_MS : STEP_MS);
    return () => clearTimeout(id);
  }, [hint, auto, index, last]);

  useEffect(() => {
    if (hint && step) speak(stepText(step, rods));
  }, [hint, step, rods]);

  if (!hint) return null;

  const value = step ? step.after : hint.start;
  const manual = (fn: () => void) => () => {
    setAuto(false);
    fn();
  };

  return (
    <div className="hint-player" role="group" aria-label="How to move the beads">
      <p className="hint-title">👀 Watch how!</p>
      <Soroban rods={rods} value={value} readOnly showLabels={rods > 1} highlightRod={step ? step.place : undefined} />

      <div className="hint-caption" aria-live="polite">
        {step === null ? (
          <p>
            Start with <strong>{hint.start}</strong> on the abacus.
          </p>
        ) : (
          <>
            <p className="hint-op">
              <span className="hint-finger" aria-hidden="true">
                {FINGER_ICON[step.finger]}
              </span>{' '}
              <strong>{step.op}</strong>
            </p>
            <p>{stepText(step, rods)}</p>
            {step.note && <p className="hint-note">{NOTE_TEXT[step.note]}</p>}
            {index === last && (
              <p className="hint-done">
                Now the abacus shows <strong>{hint.answer}</strong>! ⭐
              </p>
            )}
          </>
        )}
      </div>

      <div className="row">
        <button className="btn ghost" onClick={manual(() => setIndex((i) => Math.max(-1, i - 1)))} disabled={index < 0} aria-label="Previous step">
          ◀
        </button>
        <button className="btn ghost" onClick={() => { setIndex(-1); setAuto(!reduceMotion); }} aria-label="Watch again">
          ↻
        </button>
        <button className="btn ghost" onClick={manual(() => setIndex((i) => Math.min(last, i + 1)))} disabled={index >= last} aria-label="Next step">
          ▶
        </button>
      </div>
      <div className="row">
        <button className="btn big-btn" onClick={onDone}>
          My turn!
        </button>
      </div>
    </div>
  );
}
