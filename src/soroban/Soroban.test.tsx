import { fireEvent, render, screen, within } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { Soroban } from './Soroban';

const tap = (el: HTMLElement) => {
  fireEvent.pointerDown(el, { clientY: 100, pointerId: 1 });
  fireEvent.pointerUp(el, { clientY: 100, pointerId: 1 });
};

const drag = (el: HTMLElement, dy: number) => {
  fireEvent.pointerDown(el, { clientY: 100, pointerId: 1 });
  fireEvent.pointerMove(el, { clientY: 100 + dy, pointerId: 1 });
  fireEvent.pointerUp(el, { clientY: 100 + dy, pointerId: 1 });
};

describe('<Soroban />', () => {
  it('describes its value for screen readers', () => {
    render(<Soroban rods={2} value={42} />);
    expect(screen.getByRole('img')).toHaveAttribute('aria-label', 'Abacus showing 42');
  });

  it('supports native keyboard activation through accessible bead buttons', () => {
    const onChange = vi.fn();
    render(<Soroban rods={1} value={0} onChange={onChange} />);
    const controls = screen.getByRole('group', { name: 'Keyboard bead controls' });
    const earth = within(controls).getByRole('button', { name: 'Earth bead 2, worth 1, rod 1, inactive' });
    earth.focus();
    expect(earth).toHaveFocus();
    fireEvent.click(earth); // Native Enter/Space activation dispatches click on a focused button.
    expect(onChange).toHaveBeenCalledTimes(1);
    expect(onChange).toHaveBeenCalledWith(2);
  });

  it('exposes bead controls as a named group and activates a bead once', () => {
    const onChange = vi.fn();
    render(<Soroban rods={1} value={0} onChange={onChange} />);
    const controls = screen.getByRole('group', { name: 'Keyboard bead controls' });
    const earth = within(controls).getByRole('button', { name: 'Earth bead 2, worth 1, rod 1, inactive' });
    earth.focus();
    fireEvent.click(earth);
    expect(onChange).toHaveBeenCalledTimes(1);
    expect(onChange).toHaveBeenCalledWith(2);
  });

  it('tapping an earth bead sets the value', () => {
    const onChange = vi.fn();
    render(<Soroban rods={1} value={0} onChange={onChange} />);
    tap(screen.getByTestId('earth-0-3'));
    expect(onChange).toHaveBeenCalledWith(3);
  });

  it('tapping the heaven bead adds 5', () => {
    const onChange = vi.fn();
    render(<Soroban rods={1} value={2} onChange={onChange} />);
    tap(screen.getByTestId('heaven-0'));
    expect(onChange).toHaveBeenCalledWith(7);
  });

  it('changes the right rod on multi-rod abacus', () => {
    const onChange = vi.fn();
    render(<Soroban rods={2} value={0} onChange={onChange} />);
    tap(screen.getByTestId('earth-0-2')); // tens rod is the left one
    expect(onChange).toHaveBeenCalledWith(20);
  });

  it('dragging an earth bead up pulls it to the beam, down pushes it away', () => {
    const onChange = vi.fn();
    const { rerender } = render(<Soroban rods={1} value={0} onChange={onChange} />);
    drag(screen.getByTestId('earth-0-2'), -40);
    expect(onChange).toHaveBeenLastCalledWith(2);
    rerender(<Soroban rods={1} value={4} onChange={onChange} />);
    drag(screen.getByTestId('earth-0-2'), 40);
    expect(onChange).toHaveBeenLastCalledWith(1);
  });

  it('dragging the heaven bead down counts it, up removes it', () => {
    const onChange = vi.fn();
    const { rerender } = render(<Soroban rods={1} value={0} onChange={onChange} />);
    drag(screen.getByTestId('heaven-0'), 40);
    expect(onChange).toHaveBeenLastCalledWith(5);
    rerender(<Soroban rods={1} value={8} onChange={onChange} />);
    drag(screen.getByTestId('heaven-0'), -40);
    expect(onChange).toHaveBeenLastCalledWith(3);
  });

  it('does nothing when read only', () => {
    const onChange = vi.fn();
    render(<Soroban rods={1} value={0} onChange={onChange} readOnly />);
    tap(screen.getByTestId('earth-0-1'));
    expect(onChange).not.toHaveBeenCalled();
  });

  it('hides beads in mental mode and is not interactive', () => {
    const onChange = vi.fn();
    render(<Soroban rods={2} value={36} onChange={onChange} hideBeads />);
    expect(screen.queryByTestId('earth-0-1')).toBeNull();
    expect(screen.getByRole('img')).toHaveAttribute('aria-label', 'Hidden abacus');
  });

  it('survives out-of-range values and rod counts', () => {
    render(<Soroban rods={99} value={-5} />);
    expect(screen.getByRole('img')).toHaveAttribute('aria-label', 'Abacus showing 0');
  });
});
