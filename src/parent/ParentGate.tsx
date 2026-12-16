import { useState } from 'react';
import { NumberPad } from '../mental/NumberPad';
import { entryValue } from '../mental/engine';
import { mulberry32 } from '../drills/generate';
import { checkGate, makeGate } from './gate';

interface Props {
  onPass: () => void;
  onCancel: () => void;
}

const newGate = () => makeGate(mulberry32((Date.now() ^ (Math.random() * 1e9)) >>> 0));

/** A quick grown-ups-only check before the parent area opens. */
export function ParentGate({ onPass, onCancel }: Props) {
  const [gate, setGate] = useState(newGate);
  const [entry, setEntry] = useState('');
  const [missed, setMissed] = useState(false);

  const submit = () => {
    if (checkGate(gate, entryValue(entry))) {
      onPass();
    } else {
      setMissed(true);
      setEntry('');
      setGate(newGate());
    }
  };

  return (
    <section className="card center" aria-labelledby="gate-title">
      <h1 id="gate-title" className="page-title">🔒 Grown-ups only</h1>
      <p>Please answer to continue.</p>
      <p className="problem">{gate.question}</p>
      {missed && (
        <p className="soft-note" role="status">
          Not quite. Here is a new question.
        </p>
      )}
      <NumberPad entry={entry} maxDigits={3} onChange={setEntry} onSubmit={submit} />
      <button className="btn ghost" onClick={onCancel}>
        Back
      </button>
    </section>
  );
}
