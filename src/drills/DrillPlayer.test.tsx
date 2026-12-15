import { act, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { DrillPlayer } from './DrillPlayer';
import { rhythmTiming } from './engine';

const tap = (el: HTMLElement) => {
  fireEvent.pointerDown(el, { clientY: 100, pointerId: 1 });
  fireEvent.pointerUp(el, { clientY: 100, pointerId: 1 });
};

afterEach(() => {
  vi.useRealTimers();
});

describe('<DrillPlayer />', () => {
  it('flash: shows a number, accepts the right answer from the abacus, and praises', () => {
    const onFinish = vi.fn();
    const { container } = render(<DrillPlayer kind="flash" track="junior" startLevel={1} onFinish={onFinish} onExit={() => {}} />);
    fireEvent.click(screen.getByText(/Start/));

    const n = Number(container.querySelector('.problem')!.textContent);
    expect(n).toBeGreaterThanOrEqual(1);
    expect(n).toBeLessThanOrEqual(9);

    if (n >= 5) tap(screen.getByTestId('heaven-0'));
    if (n % 5 > 0) tap(screen.getByTestId(`earth-0-${n % 5}`));
    fireEvent.click(screen.getByText(/Check/));

    expect(screen.getByRole('status')).toHaveTextContent('Great job');
  });

  it('flash: a wrong answer gets a gentle message with the answer, never a harsh one', () => {
    const { container } = render(<DrillPlayer kind="flash" track="junior" startLevel={1} onFinish={() => {}} onExit={() => {}} />);
    fireEvent.click(screen.getByText(/Start/));
    const n = Number(container.querySelector('.problem')!.textContent);
    fireEvent.click(screen.getByText(/Check/)); // abacus still empty: wrong (n >= 1)
    expect(screen.getByRole('status')).toHaveTextContent(`Nice try! The answer is ${n}`);
  });

  it('rhythm: running out of beats counts as a gentle miss', () => {
    vi.useFakeTimers();
    render(<DrillPlayer kind="rhythm" track="junior" startLevel={1} onFinish={() => {}} onExit={() => {}} />);
    fireEvent.click(screen.getByText(/Start/));
    const t = rhythmTiming(1);
    act(() => {
      vi.advanceTimersByTime(t.beats * t.beatMs + 50);
    });
    expect(screen.getByRole('status')).toHaveTextContent('Nice try');
  });

  it('listening: Check stays disabled until the whole sequence has been read out', () => {
    vi.useFakeTimers();
    render(<DrillPlayer kind="listening" track="junior" startLevel={1} onFinish={() => {}} onExit={() => {}} />);
    fireEvent.click(screen.getByText(/Start/));
    expect(screen.getByText(/Check/).closest('button')).toBeDisabled();
    // 3 terms at level 1: advance one spoken term at a time so React renders (and schedules the next) in between
    for (const ms of [700, 1900, 1900]) {
      expect(screen.getByText(/Check/).closest('button')).toBeDisabled();
      act(() => {
        vi.advanceTimersByTime(ms + 10);
      });
    }
    expect(screen.getByText(/Check/).closest('button')).toBeEnabled();
  });

  it('ends the session when time is up and reports a summary', () => {
    vi.useFakeTimers();
    const onFinish = vi.fn();
    render(<DrillPlayer kind="flash" track="junior" startLevel={1} duration={5} onFinish={onFinish} onExit={() => {}} />);
    fireEvent.click(screen.getByText(/Start/));
    act(() => {
      vi.advanceTimersByTime(5200);
    });
    expect(onFinish).toHaveBeenCalledTimes(1);
    expect(onFinish.mock.calls[0][0]).toMatchObject({ kind: 'flash', total: 0, stars: 0 });
    expect(screen.getByText(/0 of 0 correct/)).toBeInTheDocument();
  });
});
