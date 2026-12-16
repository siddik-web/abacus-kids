import { act, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { MentalPlayer } from './MentalPlayer';
import { LOOK_MS } from './engine';

const tap = (el: HTMLElement) => {
  fireEvent.pointerDown(el, { clientY: 100, pointerId: 1 });
  fireEvent.pointerUp(el, { clientY: 100, pointerId: 1 });
};

const typeNumber = (n: number) => {
  for (const ch of String(n)) fireEvent.click(screen.getByRole('button', { name: ch }));
  fireEvent.click(screen.getByRole('button', { name: 'Check answer' }));
};

/** Read "a + b = ?" or "a - b = ?" from the screen and work out the answer. */
const solveShownSum = (container: HTMLElement) => {
  const text = container.querySelector('.problem')!.textContent!;
  const m = text.match(/(\d+)\s*([+-])\s*(\d+)/);
  if (!m) throw new Error(`no sum in "${text}"`);
  return m[2] === '+' ? Number(m[1]) + Number(m[3]) : Number(m[1]) - Number(m[3]);
};

const renderPlayer = (startStage: number, extra: Partial<React.ComponentProps<typeof MentalPlayer>> = {}) =>
  render(<MentalPlayer track="junior" startStage={startStage} onFinish={() => {}} onExit={() => {}} {...extra} />);

afterEach(() => {
  vi.useRealTimers();
});

describe('<MentalPlayer /> stages', () => {
  it('stage 1: shows the beads and checks the answer from the abacus', () => {
    const { container } = renderPlayer(1);
    fireEvent.click(screen.getByText(/Start/));
    expect(screen.getByRole('img')).toHaveAttribute('aria-label', expect.stringMatching(/^Abacus showing/));
    expect(screen.queryByRole('group', { name: 'Number pad' })).toBeNull();

    const answer = solveShownSum(container);
    // junior stage 1 uses one rod, so the answer is a single digit
    const current = Number(screen.getByRole('img').getAttribute('aria-label')!.replace(/\D/g, ''));
    // move the abacus from its preset value to the answer by rebuilding it from zero
    if (current >= 5) tap(screen.getByTestId('heaven-0'));
    if (current % 5 > 0) tap(screen.getByTestId('earth-0-1')); // tapping the first active bead pushes all earth beads away
    if (answer >= 5) tap(screen.getByTestId('heaven-0'));
    if (answer % 5 > 0) tap(screen.getByTestId(`earth-0-${answer % 5}`));
    fireEvent.click(screen.getByText(/Check/));
    expect(screen.getByRole('status')).toHaveTextContent('Great job');
  });

  it('stage 3: only a ghost outline of the abacus, answer typed on the pad', () => {
    renderPlayer(3);
    fireEvent.click(screen.getByText(/Start/));
    expect(screen.getByRole('img')).toHaveAttribute('aria-label', 'Hidden abacus');
    expect(screen.getByRole('group', { name: 'Number pad' })).toBeInTheDocument();
  });

  it('stage 4: no abacus at all, answer typed on the pad', () => {
    const { container } = renderPlayer(4);
    fireEvent.click(screen.getByText(/Start/));
    expect(screen.queryByRole('img')).toBeNull();
    typeNumber(solveShownSum(container));
    expect(screen.getByRole('status')).toHaveTextContent('Great job');
  });

  it('a wrong answer gets a gentle message with the answer', () => {
    const { container } = renderPlayer(4);
    fireEvent.click(screen.getByText(/Start/));
    const right = solveShownSum(container);
    typeNumber(right === 0 ? 1 : 0);
    expect(screen.getByRole('status')).toHaveTextContent(`Nice try! The answer is ${right}`);
  });

  it('the pad cannot submit an empty answer', () => {
    renderPlayer(4);
    fireEvent.click(screen.getByText(/Start/));
    expect(screen.getByRole('button', { name: 'Check answer' })).toBeDisabled();
  });
});

describe('<MentalPlayer /> visualization question', () => {
  it('every third question shows the beads briefly, hides them, then asks what number was shown', () => {
    vi.useFakeTimers();
    const { container } = renderPlayer(4);
    fireEvent.click(screen.getByText(/Start/));

    // two ordinary sums first (answered correctly), each followed by the feedback pause
    for (let i = 0; i < 2; i++) {
      typeNumber(solveShownSum(container));
      expect(screen.getByRole('status')).toHaveTextContent('Great job');
      act(() => {
        vi.advanceTimersByTime(1200);
      });
    }

    // third question: look, then recall
    expect(container.querySelector('.problem')).toHaveTextContent('Look at the beads');
    const shown = Number(screen.getByRole('img').getAttribute('aria-label')!.replace(/\D/g, ''));
    expect(screen.queryByRole('group', { name: 'Number pad' })).toBeNull();

    act(() => {
      vi.advanceTimersByTime(LOOK_MS + 50);
    });
    expect(screen.queryByRole('img')).toBeNull(); // beads are gone
    expect(container.querySelector('.problem')).toHaveTextContent('What number did you see?');

    typeNumber(shown);
    expect(screen.getByRole('status')).toHaveTextContent('Great job');
  });
});

describe('<MentalPlayer /> session', () => {
  it('ends when time is up, reports a mental summary and shows the stage reached', () => {
    vi.useFakeTimers();
    const onFinish = vi.fn();
    renderPlayer(2, { duration: 5, onFinish });
    fireEvent.click(screen.getByText(/Start/));
    act(() => {
      vi.advanceTimersByTime(5200);
    });
    expect(onFinish).toHaveBeenCalledTimes(1);
    expect(onFinish.mock.calls[0][0]).toMatchObject({ kind: 'mental', total: 0, level: 2, stars: 0 });
    expect(screen.getByText(/Stage reached: Faint beads/)).toBeInTheDocument();
  });

  it('moves up a stage after five right answers in a row', () => {
    vi.useFakeTimers();
    const { container } = renderPlayer(3);
    fireEvent.click(screen.getByText(/Start/));
    expect(screen.getByText('Ghost beads')).toBeInTheDocument();

    for (let i = 0; i < 5; i++) {
      const problem = container.querySelector('.problem')!.textContent!;
      if (problem.includes('Look at the beads')) {
        const shown = Number(screen.getByRole('img').getAttribute('aria-label')!.replace(/\D/g, ''));
        act(() => {
          vi.advanceTimersByTime(LOOK_MS + 50);
        });
        typeNumber(shown);
      } else {
        typeNumber(solveShownSum(container));
      }
      expect(screen.getByRole('status')).toHaveTextContent('Great job');
      act(() => {
        vi.advanceTimersByTime(1200);
      });
    }

    expect(screen.getByText('In your head')).toBeInTheDocument();
    // the sixth question is a look-and-recall one: beads show briefly, then disappear
    act(() => {
      vi.advanceTimersByTime(LOOK_MS + 50);
    });
    expect(screen.queryByRole('img')).toBeNull();
  });

  it('moves back a stage after three wrong answers in a row', () => {
    vi.useFakeTimers();
    const { container } = renderPlayer(4);
    fireEvent.click(screen.getByText(/Start/));
    expect(screen.getByText('In your head')).toBeInTheDocument();

    for (let i = 0; i < 3; i++) {
      const problem = container.querySelector('.problem')!.textContent!;
      if (problem.includes('Look at the beads')) {
        const shown = Number(screen.getByRole('img').getAttribute('aria-label')!.replace(/\D/g, ''));
        act(() => {
          vi.advanceTimersByTime(LOOK_MS + 50);
        });
        typeNumber(shown === 0 ? 1 : 0); // wrong on purpose (a shown 0 is impossible but guard anyway)
      } else {
        const right = solveShownSum(container);
        typeNumber(right === 0 ? 1 : 0);
      }
      act(() => {
        vi.advanceTimersByTime(1200);
      });
    }

    expect(screen.getByText('Ghost beads')).toBeInTheDocument();
  });
});
