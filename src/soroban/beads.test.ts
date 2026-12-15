import { describe, expect, it } from 'vitest';
import {
  beadsToNumber,
  emptyBeads,
  maxValue,
  numberToBeads,
  setRod,
  tapEarth,
  tapHeaven
} from './beads';

describe('numberToBeads / beadsToNumber', () => {
  it('round-trips every value on 3 rods', () => {
    for (let v = 0; v <= maxValue(3); v++) {
      expect(beadsToNumber(numberToBeads(v, 3))).toBe(v);
    }
  });

  it('encodes digits with heaven and earth beads', () => {
    expect(numberToBeads(7, 1)).toEqual([{ heaven: true, earth: 2 }]);
    expect(numberToBeads(40, 2)).toEqual([
      { heaven: false, earth: 4 },
      { heaven: false, earth: 0 }
    ]);
    expect(numberToBeads(5, 1)).toEqual([{ heaven: true, earth: 0 }]);
  });

  it('pads with empty rods on the left', () => {
    expect(numberToBeads(3, 3)[0]).toEqual({ heaven: false, earth: 0 });
    expect(beadsToNumber(emptyBeads(5))).toBe(0);
  });

  it('supports 13 rods', () => {
    expect(beadsToNumber(numberToBeads(9999999999999, 13))).toBe(9999999999999);
  });

  it('rejects invalid input', () => {
    expect(() => numberToBeads(10, 1)).toThrow(RangeError);
    expect(() => numberToBeads(-1, 2)).toThrow(RangeError);
    expect(() => numberToBeads(1.5, 2)).toThrow(RangeError);
    expect(() => numberToBeads(1, 0)).toThrow(RangeError);
    expect(() => numberToBeads(1, 14)).toThrow(RangeError);
  });
});

describe('taps', () => {
  it('tapping an inactive earth bead pulls it and the ones before it up', () => {
    expect(tapEarth({ heaven: false, earth: 0 }, 3).earth).toBe(3);
    expect(tapEarth({ heaven: false, earth: 1 }, 4).earth).toBe(4);
  });

  it('tapping an active earth bead pushes it and the ones after it down', () => {
    expect(tapEarth({ heaven: false, earth: 4 }, 2).earth).toBe(1);
    expect(tapEarth({ heaven: false, earth: 1 }, 1).earth).toBe(0);
  });

  it('toggles the heaven bead', () => {
    expect(tapHeaven({ heaven: false, earth: 2 })).toEqual({ heaven: true, earth: 2 });
    expect(tapHeaven({ heaven: true, earth: 2 })).toEqual({ heaven: false, earth: 2 });
  });

  it('setRod replaces only one rod', () => {
    const next = setRod(emptyBeads(3), 1, { heaven: true, earth: 1 });
    expect(beadsToNumber(next)).toBe(60);
  });
});
