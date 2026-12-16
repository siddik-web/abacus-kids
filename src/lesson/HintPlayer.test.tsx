import { act, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { HintPlayer } from './HintPlayer';
import { LessonPlayer } from './LessonPlayer';
import { useSettings } from '../store/settings';
import type { Lesson } from './types';

const tap = (el: HTMLElement) => {
  fireEvent.pointerDown(el, { clientY: 100, pointerId: 1 });
  fireEvent.pointerUp(el, { clientY: 100, pointerId: 1 });
};

const shown = () => Number(screen.getByRole('img').getAttribute('aria-label')!.replace(/\D/g, ''));

beforeEach(() => {
  useSettings.setState({ sound: true, voice: true, reduceMotion: false });
});

afterEach(() => {
  vi.useRealTimers();
});

describe('<HintPlayer />', () => {
  it('plays the finger technique step by step on its own', () => {
    vi.useFakeTimers();
    render(<HintPlayer problem={{ type: 'add', operands: [3, 4] }} rods={1} onDone={() => {}} />);
    expect(screen.getByText(/Start with/)).toHaveTextContent('Start with 3');
    expect(shown()).toBe(3);

    act(() => {
      vi.advanceTimersByTime(950);
    });
    expect(screen.getByText('Index finger: push the top bead down to the bar')).toBeInTheDocument();
    expect(screen.getByText('Friend of 5')).toBeInTheDocument();
    expect(shown()).toBe(8);

    act(() => {
      vi.advanceTimersByTime(2250);
    });
    expect(screen.getByText(/Index finger: push 1 bottom bead down/)).toBeInTheDocument();
    expect(shown()).toBe(7);
    expect(screen.getByText(/Now the abacus shows/)).toHaveTextContent('7');
  });

  it('does not play by itself when motion is reduced, but the buttons work', () => {
    vi.useFakeTimers();
    useSettings.setState({ reduceMotion: true });
    render(<HintPlayer problem={{ type: 'add', operands: [3, 4] }} rods={1} onDone={() => {}} />);
    act(() => {
      vi.advanceTimersByTime(20000);
    });
    expect(screen.getByText(/Start with/)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Next step' }));
    expect(shown()).toBe(8);
    fireEvent.click(screen.getByRole('button', { name: 'Next step' }));
    expect(shown()).toBe(7);
    expect(screen.getByRole('button', { name: 'Next step' })).toBeDisabled();
    fireEvent.click(screen.getByRole('button', { name: 'Previous step' }));
    expect(shown()).toBe(8);
    fireEvent.click(screen.getByRole('button', { name: 'Watch again' }));
    expect(shown()).toBe(3);
    expect(screen.getByRole('button', { name: 'Previous step' })).toBeDisabled();
  });

  it('names the rod for multi-rod carries', () => {
    useSettings.setState({ reduceMotion: true });
    render(<HintPlayer problem={{ type: 'add', operands: [7, 5] }} rods={2} onDone={() => {}} />);
    fireEvent.click(screen.getByRole('button', { name: 'Next step' }));
    expect(screen.getByText(/on the tens rod/)).toBeInTheDocument();
    expect(screen.getByText('Carry to the next rod')).toBeInTheDocument();
  });

  it('tells the parent component when the child is ready', () => {
    const onDone = vi.fn();
    render(<HintPlayer problem={{ type: 'add', operands: [1, 2] }} rods={1} onDone={onDone} />);
    fireEvent.click(screen.getByRole('button', { name: 'My turn!' }));
    expect(onDone).toHaveBeenCalled();
  });

  it('renders nothing for problems without a technique to show', () => {
    const { container } = render(<HintPlayer problem={{ type: 'set', operands: [5] }} rods={1} onDone={() => {}} />);
    expect(container).toBeEmptyDOMElement();
  });
});

describe('hints inside a lesson', () => {
  const lesson: Lesson = {
    id: 'j-t',
    track: 'junior',
    title: 'Test lesson',
    rods: 1,
    intro: { voice: 'Hi' },
    problems: Array.from({ length: 4 }, () => ({ type: 'add' as const, operands: [3, 4], hint: 'use-heaven-bead' })),
    mastery: { correct: 3, of: 4 },
    unlocks: null
  };

  it('swaps the abacus for the demo, then back, keeping what the child had done', () => {
    useSettings.setState({ reduceMotion: true });
    render(<LessonPlayer lesson={lesson} onFinish={() => {}} onExit={() => {}} />);
    fireEvent.click(screen.getByText(/Start/));
    expect(shown()).toBe(3); // the first term is already on the abacus
    tap(screen.getByTestId('earth-0-4')); // the child has started: now showing 4
    expect(shown()).toBe(4);

    fireEvent.click(screen.getByRole('button', { name: /Hint/ }));
    expect(screen.getByRole('group', { name: 'How to move the beads' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Check/ })).toBeNull();
    expect(shown()).toBe(3); // the demo starts from the first term

    fireEvent.click(screen.getByRole('button', { name: 'My turn!' }));
    expect(screen.queryByRole('group', { name: 'How to move the beads' })).toBeNull();
    expect(shown()).toBe(4); // the child's own beads are as they left them
    expect(screen.getByRole('button', { name: /Check/ })).toBeInTheDocument();
  });

  it('closes the demo when moving to the next question', () => {
    useSettings.setState({ reduceMotion: true });
    render(<LessonPlayer lesson={lesson} onFinish={() => {}} onExit={() => {}} />);
    fireEvent.click(screen.getByText(/Start/));
    fireEvent.click(screen.getByRole('button', { name: /Hint/ }));
    fireEvent.click(screen.getByRole('button', { name: 'My turn!' }));
    fireEvent.click(screen.getByRole('button', { name: /Check/ }));
    fireEvent.click(screen.getByRole('button', { name: /Next/ }));
    expect(screen.queryByRole('group', { name: 'How to move the beads' })).toBeNull();
    expect(screen.getByRole('button', { name: /Hint/ })).toBeInTheDocument();
  });

  it('keeps the plain text hint for problems with no finger demo', () => {
    const textOnly: Lesson = { ...lesson, problems: lesson.problems.map(() => ({ type: 'set' as const, operands: [7], hint: 'use-heaven-bead' })) };
    render(<LessonPlayer lesson={textOnly} onFinish={() => {}} onExit={() => {}} />);
    fireEvent.click(screen.getByText(/Start/));
    fireEvent.click(screen.getByRole('button', { name: /Hint/ }));
    expect(screen.getByText(/Not enough bottom beads/)).toBeInTheDocument();
    expect(screen.queryByRole('group', { name: 'How to move the beads' })).toBeNull();
  });

  it('shows no hint button when there is nothing to show', () => {
    const none: Lesson = { ...lesson, problems: lesson.problems.map(() => ({ type: 'set' as const, operands: [7] })) };
    render(<LessonPlayer lesson={none} onFinish={() => {}} onExit={() => {}} />);
    fireEvent.click(screen.getByText(/Start/));
    expect(screen.queryByRole('button', { name: /Hint/ })).toBeNull();
  });
});
