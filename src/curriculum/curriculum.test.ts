import { describe, expect, it } from 'vitest';
import { allLessons } from '.';
import { sessionProblems, spokenText } from '../lesson/engine';
import { buildHint } from '../lesson/hint';
import { mulberry32 } from '../drills/generate';

const byId = (prefix: string) => allLessons.find((l) => l.id.startsWith(prefix))!;
const notesOf = (prefix: string) => {
  const l = byId(prefix);
  return l.problems.map((p) => buildHint(p, l.rods)!.steps.map((s) => s.note));
};

describe('each lesson practises the skill in its title', () => {
  it.each([
    ['j-03', undefined],
    ['j-04', 'friend5'],
    ['j-05', 'friend5'],
    ['j-06', 'carry'],
    ['j-07', 'borrow']
  ])('%s', (id, note) => {
    for (const notes of notesOf(id)) expect(notes.every((n) => n === note)).toBe(true);
  });

  it('no-carry and no-borrow lessons never cross a rod', () => {
    for (const id of ['s-02', 's-04'])
      for (const notes of notesOf(id)) expect(notes).not.toContain(id === 's-02' ? 'carry' : 'borrow');
  });

  it('carry and borrow lessons always do', () => {
    for (const notes of notesOf('s-03')) expect(notes).toContain('carry');
    for (const notes of notesOf('s-05')) expect(notes).toContain('borrow');
  });
});

describe('sessions', () => {
  it('have the right length and never repeat a question back to back', () => {
    for (const lesson of allLessons) {
      for (let seed = 0; seed < 50; seed++) {
        const s = sessionProblems(lesson, mulberry32(seed));
        expect(s).toHaveLength(lesson.mastery.of);
        s.slice(1).forEach((p, i) => expect(p).not.toBe(s[i]));
        if (lesson.problems.length >= lesson.mastery.of) expect(new Set(s).size).toBe(s.length);
      }
    }
  });

  it('reads symbols as words', () => {
    expect(spokenText('7 - 3')).toBe('7 minus 3');
    expect(spokenText('5 + 2 - 1')).toBe('5 plus 2 minus 1');
    expect(spokenText('8 ÷ 2')).toBe('8 divided by 2');
  });
});
