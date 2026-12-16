import { appendDigit, backspace, entryValue } from './engine';
import { playClick } from '../audio';

interface Props {
  entry: string;
  maxDigits: number;
  onChange: (entry: string) => void;
  onSubmit: () => void;
  disabled?: boolean;
}

/** Big, kid-sized number pad for typing an answer. */
export function NumberPad({ entry, maxDigits, onChange, onSubmit, disabled = false }: Props) {
  const press = (next: string) => {
    if (disabled) return;
    playClick();
    onChange(next);
  };

  return (
    <div className="pad" role="group" aria-label="Number pad">
      <output className="pad-display" aria-live="polite">
        {entry === '' ? '?' : entry}
      </output>
      <div className="pad-keys">
        {[1, 2, 3, 4, 5, 6, 7, 8, 9].map((d) => (
          <button key={d} className="pad-key" disabled={disabled} onClick={() => press(appendDigit(entry, d, maxDigits))}>
            {d}
          </button>
        ))}
        <button className="pad-key alt" disabled={disabled} aria-label="Delete" onClick={() => press(backspace(entry))}>
          ⌫
        </button>
        <button className="pad-key" disabled={disabled} onClick={() => press(appendDigit(entry, 0, maxDigits))}>
          0
        </button>
        <button className="pad-key ok" disabled={disabled || entryValue(entry) === null} aria-label="Check answer" onClick={onSubmit}>
          ✓
        </button>
      </div>
    </div>
  );
}
