/**
 * Maps a spoken string to the recorded clips that say it.
 *
 * Sums and numbers are stitched from small clips ("47", "plus", "300"), because drills are random
 * and recording every sum is not practical. Everything else is one clip per sentence.
 */
export function slug(text: string): string {
  return text
    .toLowerCase()
    .replace(/×/g, ' times ')
    .replace(/÷/g, ' divided by ')
    .replace(/[-−]/g, ' minus ')
    .replace(/\+/g, ' plus ')
    .replace(/'/g, '')
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-|-$/g, '');
}

/** 347 is said as "300" then "47", so only 0-99 and the round hundreds need recording. */
export function numberParts(n: number): number[] {
  if (n < 100 || n > 999 || n % 100 === 0) return [n];
  return [n - (n % 100), n % 100];
}

const SUM = /^(?:(?:plus|minus) )?\d+(?: (?:plus|minus) \d+)*$/;

export function clipIds(text: string, fixed: ReadonlyMap<string, string>): string[] {
  const id = fixed.get(text);
  if (id) return [id];
  if (!SUM.test(text)) return [slug(text)];
  return text.split(' ').flatMap((w) => (/^\d+$/.test(w) ? numberParts(Number(w)).map(String) : [w]));
}
