import { useRef } from 'react';
import type { PointerEvent } from 'react';
import {
  MAX_RODS,
  beadsToNumber,
  maxValue,
  numberToBeads,
  setRod,
  tapEarth,
  tapHeaven
} from './beads';
import type { RodState } from './beads';
import { playClick } from '../audio';

export interface SorobanProps {
  /** number of rods, 1 to 13 */
  rods: number;
  /** current value shown on the beads */
  value: number;
  onChange?: (value: number) => void;
  readOnly?: boolean;
  /** show place-value labels (1, 10, 100...) under the rods */
  showLabels?: boolean;
  /** mental mode: beads are hidden and only a ghost outline is drawn */
  hideBeads?: boolean;
  /** place to highlight, 0 = ones rod, 1 = tens rod, ... */
  highlightRod?: number;
  /** 0 to 1; use a lower value for the faint-beads step of mental mode (default 1) */
  beadOpacity?: number;
}

const ROD_W = 64;
const PAD = 12;
const HEIGHT = 300;
const BEAM_Y = 100;
const BEAM_H = 12;
const RX = 28;
const RY = 14;
const PITCH = 30;

const heavenY = (active: boolean) => (active ? 84 : 46);
const earthY = (index: number, earth: number) =>
  index <= earth ? 128 + (index - 1) * PITCH : 264 - (4 - index) * PITCH;

function placeLabel(power: number): string {
  if (power < 3) return String(10 ** power);
  if (power < 6) return `${10 ** (power - 3)}K`;
  if (power < 9) return `${10 ** (power - 6)}M`;
  return `${10 ** (power - 9)}B`;
}

type DragRef = { kind: 'heaven' | 'earth'; rod: number; index: number; y: number; moved: boolean } | null;

export function Soroban({
  rods,
  value,
  onChange,
  readOnly = false,
  showLabels = true,
  hideBeads = false,
  highlightRod,
  beadOpacity = 1
}: SorobanProps) {
  const safeRods = Math.min(MAX_RODS, Math.max(1, Math.floor(rods)));
  const safeValue = Number.isInteger(value) && value >= 0 && value <= maxValue(safeRods) ? value : 0;
  const beads: RodState[] = numberToBeads(safeValue, safeRods);
  const drag = useRef<DragRef>(null);

  const width = safeRods * ROD_W + PAD * 2;
  const height = HEIGHT + (showLabels ? 26 : 0);
  const interactive = !readOnly && !hideBeads && !!onChange;

  const commit = (rodIndex: number, next: RodState) => {
    const current = beads[rodIndex];
    if (current.heaven === next.heaven && current.earth === next.earth) return;
    playClick();
    onChange?.(beadsToNumber(setRod(beads, rodIndex, next)));
  };

  const onDown = (kind: 'heaven' | 'earth', rod: number, index: number) => (e: PointerEvent) => {
    if (!interactive) return;
    (e.currentTarget as Element).setPointerCapture?.(e.pointerId);
    drag.current = { kind, rod, index, y: e.clientY, moved: false };
  };

  const onMove = (e: PointerEvent) => {
    const d = drag.current;
    if (!d || d.moved) return;
    const dy = e.clientY - d.y;
    if (Math.abs(dy) < 10) return;
    d.moved = true;
    const rod = beads[d.rod];
    if (d.kind === 'heaven') {
      commit(d.rod, { ...rod, heaven: dy > 0 }); // down = toward the beam = counted
    } else if (dy < 0) {
      commit(d.rod, { ...rod, earth: Math.max(rod.earth, d.index) }); // up = toward the beam
    } else {
      commit(d.rod, { ...rod, earth: Math.min(rod.earth, d.index - 1) });
    }
  };

  const onUp = () => {
    const d = drag.current;
    drag.current = null;
    if (!d || d.moved) return;
    const rod = beads[d.rod];
    commit(d.rod, d.kind === 'heaven' ? tapHeaven(rod) : tapEarth(rod, d.index));
  };

  const hi = highlightRod === undefined ? -1 : safeRods - 1 - highlightRod;

  return (
    <div className="soroban-stage">
      <div className="soroban-toolbar">
        <span className="soroban-value-label">CURRENT NUMBER</span>
        <strong className="soroban-value" aria-live="polite">{safeValue}</strong>
        <span className="soroban-instruction">Tap a bead or drag it towards the beam</span>
      </div>
    <svg
      className="soroban"
      viewBox={`0 0 ${width} ${height}`}
      role="img"
      aria-label={hideBeads ? 'Hidden abacus' : `Abacus showing ${safeValue}`}
      style={{ width: '100%', maxWidth: width * 1.4, touchAction: 'none', userSelect: 'none' }}
    >
      <rect x={4} y={4} width={width - 8} height={HEIGHT - 10} rx={18} fill="#f4d9a8" stroke="#8d5a2b" strokeWidth={6} />

      {hi >= 0 && hi < safeRods && (
        <rect x={PAD + hi * ROD_W + 2} y={10} width={ROD_W - 4} height={HEIGHT - 22} rx={12} fill="#ffe066" opacity={0.7} />
      )}

      {beads.map((_, r) => {
        const cx = PAD + r * ROD_W + ROD_W / 2;
        return (
          <g key={r}>
            <line x1={cx} y1={12} x2={cx} y2={HEIGHT - 18} stroke="#8d5a2b" strokeWidth={5} strokeLinecap="round" />
            {showLabels && (
              <text x={cx} y={HEIGHT + 14} textAnchor="middle" fontSize={15} fontWeight={700} fill="#6b4423">
                {placeLabel(safeRods - 1 - r)}
              </text>
            )}
          </g>
        );
      })}

      <rect x={8} y={BEAM_Y} width={width - 16} height={BEAM_H} rx={4} fill="#8d5a2b" />

      {beads.map((rod, r) => {
        const cx = PAD + r * ROD_W + ROD_W / 2;

        if (hideBeads) {
          return (
            <g key={r} opacity={0.35}>
              <ellipse cx={cx} cy={heavenY(false)} rx={RX} ry={RY} fill="none" stroke="#8d5a2b" strokeWidth={3} strokeDasharray="6 5" />
              {[1, 2, 3, 4].map((i) => (
                <ellipse key={i} cx={cx} cy={earthY(i, 0)} rx={RX} ry={RY} fill="none" stroke="#8d5a2b" strokeWidth={3} strokeDasharray="6 5" />
              ))}
            </g>
          );
        }

        return (
          <g key={r} opacity={Math.min(1, Math.max(0.1, beadOpacity))}>
            <g
              className="bead"
              data-testid={`heaven-${r}`}
              style={{ transform: `translate(${cx}px, ${heavenY(rod.heaven)}px)`, cursor: interactive ? 'pointer' : 'default' }}
              onPointerDown={onDown('heaven', r, 0)}
              onPointerMove={onMove}
              onPointerUp={onUp}
              onPointerCancel={() => (drag.current = null)}
            >
              <rect x={-ROD_W / 2} y={-PITCH / 2 - 4} width={ROD_W} height={PITCH + 8} fill="transparent" />
              <ellipse rx={RX} ry={RY} fill="#e63946" stroke="#9d1c28" strokeWidth={3} />
              <ellipse rx={RX - 12} ry={RY - 8} cy={-3} fill="#ff8a94" opacity={0.6} />
            </g>
            {[1, 2, 3, 4].map((i) => (
              <g
                key={i}
                className="bead"
                data-testid={`earth-${r}-${i}`}
                style={{ transform: `translate(${cx}px, ${earthY(i, rod.earth)}px)`, cursor: interactive ? 'pointer' : 'default' }}
                onPointerDown={onDown('earth', r, i)}
                onPointerMove={onMove}
                onPointerUp={onUp}
                onPointerCancel={() => (drag.current = null)}
              >
                <rect x={-ROD_W / 2} y={-PITCH / 2} width={ROD_W} height={PITCH} fill="transparent" />
                <ellipse rx={RX} ry={RY} fill="#2a9d8f" stroke="#17695f" strokeWidth={3} />
                <ellipse rx={RX - 12} ry={RY - 8} cy={-3} fill="#7fd6cc" opacity={0.6} />
              </g>
            ))}
          </g>
        );
      })}
    </svg>
      <div className="soroban-access-controls" aria-label="Keyboard bead controls">
        {beads.map((rod, r) => (
          <div key={r}>
            <button
              type="button"
              className="soroban-sr-only"
              disabled={!interactive}
              aria-pressed={rod.heaven}
              aria-label={`Heaven bead, worth 5, rod ${safeRods - r}, ${rod.heaven ? 'active' : 'inactive'}`}
              onKeyDown={(event) => {
                if (event.key === 'Enter' || event.key === ' ') {
                  event.preventDefault();
                  commit(r, tapHeaven(rod));
                }
              }}
              onClick={() => commit(r, tapHeaven(rod))}
            />
            {[1, 2, 3, 4].map((i) => (
              <button
                key={i}
                type="button"
                className="soroban-sr-only"
                disabled={!interactive}
                aria-pressed={i <= rod.earth}
                aria-label={`Earth bead ${i}, worth 1, rod ${safeRods - r}, ${i <= rod.earth ? 'active' : 'inactive'}`}
                onKeyDown={(event) => {
                  if (event.key === 'Enter' || event.key === ' ') {
                    event.preventDefault();
                    commit(r, tapEarth(rod, i));
                  }
                }}
                onClick={() => commit(r, tapEarth(rod, i))}
              />
            ))}
          </div>
        ))}
      </div>
    </div>
  );
}
