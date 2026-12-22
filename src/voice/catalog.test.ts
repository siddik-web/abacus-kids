import { describe, expect, it } from 'vitest';
import { buildCatalog, PHRASE_TO_ID } from './catalog';
import { clipIds, numberParts, slug } from './clips';
import { drillText, termSpeech } from '../drills/engine';
import { makeItem, mulberry32 } from '../drills/generate';
import { spokenText } from '../lesson/engine';

const catalog = buildCatalog();
const covered = (text: string) => clipIds(text, PHRASE_TO_ID).every((id) => catalog.has(id));

describe('voice clips', () => {
  it('splits big numbers', () => {
    expect(numberParts(347)).toEqual([300, 47]);
    expect(numberParts(300)).toEqual([300]);
    expect(clipIds('305 minus 7', PHRASE_TO_ID)).toEqual(['300', '5', 'minus', '7']);
  });

  it('gives different sentences different file names', () => {
    const ids = [...catalog.values()].map(slug);
    expect(new Set(ids).size).toBe(ids.length);
  });

  it('covers everything the drills can say', () => {
    const rng = mulberry32(1);
    for (const track of ['junior', 'senior'] as const) {
      for (let level = 1; level <= 5; level++) {
        for (const kind of ['flash', 'rhythm', 'listening'] as const) {
          for (let i = 0; i < 300; i++) {
            const item = makeItem(kind, track, level, rng);
            expect(covered(spokenText(drillText(item)))).toBe(true);
            item.terms.forEach((_, t) => expect(covered(termSpeech(item, t))).toBe(true));
          }
        }
      }
    }
  });
});
