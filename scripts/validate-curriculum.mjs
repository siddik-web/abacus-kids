// Validates every lesson JSON under src/curriculum. Run: npm run validate:curriculum
import fs from 'node:fs';
import path from 'node:path';

const root = path.resolve('src/curriculum');
const TYPES = new Set(['set', 'add', 'sub', 'mul', 'div']);
const errors = [];
const lessons = [];

for (const track of ['junior', 'senior']) {
  const dir = path.join(root, track);
  if (!fs.existsSync(dir)) continue;
  for (const file of fs.readdirSync(dir).filter((f) => f.endsWith('.json')).sort()) {
    const where = `${track}/${file}`;
    let l;
    try {
      l = JSON.parse(fs.readFileSync(path.join(dir, file), 'utf8'));
    } catch (e) {
      errors.push(`${where}: invalid JSON (${e.message})`);
      continue;
    }
    lessons.push({ ...l, _where: where, _track: track, _file: file });
  }
}

const ids = new Set();
for (const l of lessons) {
  const err = (m) => errors.push(`${l._where}: ${m}`);
  for (const k of ['id', 'track', 'title', 'rods', 'intro', 'problems', 'mastery']) if (!(k in l)) err(`missing "${k}"`);
  if (l.id) {
    if (ids.has(l.id)) err(`duplicate id ${l.id}`);
    ids.add(l.id);
    if (l._file !== `${l.id}.json`) err(`file name should be ${l.id}.json`);
  }
  if (l.track !== l._track) err(`track "${l.track}" does not match folder "${l._track}"`);
  if (!Number.isInteger(l.rods) || l.rods < 1 || l.rods > 13) err('rods must be an integer 1-13');
  if (!l.intro || typeof l.intro.voice !== 'string' || !l.intro.voice) err('intro.voice is required');
  const m = l.mastery;
  if (!m || !Number.isInteger(m.correct) || !Number.isInteger(m.of) || m.correct > m.of || m.correct < 1) err('mastery.correct must be <= mastery.of');
  if (!Array.isArray(l.problems) || l.problems.length < 4) err('needs at least 4 problems');
  else if (new Set(l.problems.map((p) => JSON.stringify(p))).size !== l.problems.length) err('has duplicate problems');
  const max = 10 ** (l.rods ?? 1) - 1;
  (l.problems ?? []).forEach((p, i) => {
    const pe = (msg) => err(`problem ${i + 1}: ${msg}`);
    if (!TYPES.has(p.type)) return pe(`bad type "${p.type}"`);
    if (!Array.isArray(p.operands) || !p.operands.every((n) => Number.isInteger(n) && n >= 0)) return pe('operands must be non-negative integers');
    const [a, b = 0] = p.operands;
    let ans;
    if (p.type === 'set') ans = a;
    if (p.type === 'add') ans = p.operands.reduce((s, n) => s + n, 0);
    if (p.type === 'sub') ans = p.operands.slice(1).reduce((s, n) => s - n, a);
    if (p.type === 'mul') ans = a * b;
    if (p.type === 'div') ans = b === 0 ? NaN : a / b;
    if (!Number.isInteger(ans)) return pe(`answer ${ans} is not a whole number`);
    if (ans < 0) return pe(`answer ${ans} is negative`);
    if (ans > max) return pe(`answer ${ans} does not fit on ${l.rods} rods`);
    if (['add', 'sub'].includes(p.type) && a > max) pe(`first operand ${a} does not fit on ${l.rods} rods`);
  });
}
for (const l of lessons) {
  if (l.unlocks != null && !ids.has(l.unlocks)) errors.push(`${l._where}: unlocks unknown lesson "${l.unlocks}"`);
}

if (errors.length) {
  console.error(`Curriculum invalid (${errors.length} problem${errors.length === 1 ? '' : 's'}):`);
  errors.forEach((e) => console.error(' - ' + e));
  process.exit(1);
}
console.log(`Curriculum OK: ${lessons.length} lessons (${lessons.filter((l) => l._track === 'junior').length} junior, ${lessons.filter((l) => l._track === 'senior').length} senior).`);
