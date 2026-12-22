/** Every clip the app can ask for. Used by scripts/generate-voice.mjs and the tests. */
import voicePhrases from '../voice-phrases.json';
import { buildHint, stepText } from '../lesson/hint';
import { expectedAnswer, problemText, spokenText } from '../lesson/engine';
import type { Lesson } from '../lesson/types';
import { clipIds } from './clips';

const files = import.meta.glob<Lesson>('../curriculum/*/*.json', { eager: true, import: 'default' });

export const PHRASE_TO_ID: ReadonlyMap<string, string> = new Map(
  Object.entries(voicePhrases).map(([id, text]) => [text, id])
);

export const wrongAnswerText = (answer: number) => `Nice try! The answer is ${answer}`;

/** clip id -> words to record */
export function buildCatalog(lessons: Lesson[] = Object.values(files)): Map<string, string> {
  const out = new Map<string, string>(Object.entries(voicePhrases));
  const add = (text: string) => {
    const ids = clipIds(text, PHRASE_TO_ID);
    if (ids.length === 1 && !out.has(ids[0])) out.set(ids[0], text);
  };

  // parts that sums and drill numbers are stitched from
  for (let n = 0; n <= 99; n++) add(String(n));
  for (let n = 100; n <= 900; n += 100) add(String(n));
  out.set('plus', 'plus');
  out.set('minus', 'minus');

  for (const lesson of lessons) {
    for (const problem of lesson.problems) {
      const prompt = spokenText(problemText(problem));
      // add and subtract prompts are stitched from the parts above
      if (problem.type !== 'add' && problem.type !== 'sub') add(prompt);
      add(wrongAnswerText(expectedAnswer(problem)));
      for (const step of buildHint(problem, lesson.rods)?.steps ?? []) add(stepText(step, lesson.rods));
    }
  }
  return out;
}
