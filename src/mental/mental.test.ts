import { describe, expect, it } from 'vitest';
import {
  MAX_STAGE,
  STAGES,
  appendDigit,
  backspace,
  clampStage,
  difficultyFor,
  entryValue,
  isVisualizationTurn,
  stageById,
  stageStep
} from './engine';

describe('stages', () => {
  it('fade from full beads to nothing, switching to the number pad when the beads are gone', () => {
    expect(STAGES.map((s) => s.fade)).toEqual(['full', 'faint', 'ghost', 'hidden']);
    expect(STAGES.map((s) => s.input)).toEqual(['abacus', 'abacus', 'pad', 'pad']);
    expect(MAX_STAGE).toBe(4);
  });

  it('clamps and looks up stages', () => {
    expect(clampStage(0)).toBe(1);
    expect(clampStage(99)).toBe(4);
    expect(stageById(3).name).toBe('Ghost beads');
    expect(stageById(99).fade).toBe('hidden');
  });

  it('keeps difficulty between 1 and 3', () => {
    expect([1, 2, 3, 4].map(difficultyFor)).toEqual([1, 2, 3, 3]);
  });

  it('asks a visualization question every third turn', () => {
    expect([0, 1, 2, 3, 4, 5, 6, 7, 8].map(isVisualizationTurn)).toEqual([false, false, true, false, false, true, false, false, true]);
  });
});

describe('stageStep', () => {
  it('moves up after 5 right in a row', () => {
    expect(stageStep(1, [true, true, true, true, true])).toBe(2);
    expect(stageStep(1, [true, true, true, true])).toBe(1);
    expect(stageStep(1, [false, true, true, true, true, true])).toBe(2);
  });

  it('never goes past the last stage', () => {
    expect(stageStep(4, [true, true, true, true, true])).toBe(4);
  });

  it('moves back after 3 wrong in a row but not below stage 1', () => {
    expect(stageStep(3, [true, false, false, false])).toBe(2);
    expect(stageStep(1, [false, false, false])).toBe(1);
    expect(stageStep(3, [false, false])).toBe(3);
  });
});

describe('number pad entry', () => {
  it('appends digits up to the maximum', () => {
    expect(appendDigit('', 4, 2)).toBe('4');
    expect(appendDigit('4', 7, 2)).toBe('47');
    expect(appendDigit('47', 9, 2)).toBe('47');
  });

  it('does not build leading zeros', () => {
    expect(appendDigit('', 0, 2)).toBe('0');
    expect(appendDigit('0', 5, 2)).toBe('5');
    expect(entryValue(appendDigit('0', 0, 2))).toBe(0);
  });

  it('ignores invalid digits, deletes, and reads the value', () => {
    expect(appendDigit('1', 12, 3)).toBe('1');
    expect(backspace('47')).toBe('4');
    expect(backspace('')).toBe('');
    expect(entryValue('')).toBeNull();
    expect(entryValue('047')).toBe(47);
  });
});
