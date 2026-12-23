#!/usr/bin/env node
/**
 * Records every missing voice clip with Gemini TTS into public/voice/<voice>/<id>.mp3.
 * Safe to stop and run again: clips that already exist are skipped.
 *
 *   GEMINI_API_KEY=... npm run voice             # Kore
 *   npm run voice -- --voice=Puck
 *   npm run voice -- --dry-run                   # only list what is missing
 *
 * Needs ffmpeg on the PATH.
 */
import { execFileSync } from 'node:child_process';
import { existsSync, mkdirSync, renameSync, rmSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { createServer } from 'vite';

const arg = (name, fallback) => process.argv.find((a) => a.startsWith(`--${name}=`))?.split('=')[1] ?? fallback;
const voice = arg('voice', 'Kore');
const model = arg('model', 'gemini-3.8-flash-tts');
const delayMs = Number(arg('delay', '6500'));
const dryRun = process.argv.includes('--dry-run');
const key = process.env.GEMINI_API_KEY;

const vite = await createServer({ server: { middlewareMode: true, hmr: false, ws: false }, appType: 'custom', logLevel: 'error' });
const { buildCatalog } = await vite.ssrLoadModule('/src/voice/catalog.ts');
const catalog = buildCatalog();
await vite.close();

const dir = join('public', 'voice', voice);
mkdirSync(dir, { recursive: true });
const missing = [...catalog].filter(([id]) => !existsSync(join(dir, `${id}.mp3`)));
console.log(`${voice}: ${catalog.size} clips needed, ${missing.length} missing`);
if (dryRun) {
  for (const [id, text] of missing) console.log(`${id}\t${text}`);
  process.exit(0);
}
if (!missing.length) process.exit(0);
if (!key) throw new Error('Set the GEMINI_API_KEY environment variable first.');
execFileSync('ffmpeg', ['-version'], { stdio: 'ignore' }); // fail before spending quota

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

async function record(text) {
  for (let attempt = 1; ; attempt++) {
    const res = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent`, {
      method: 'POST',
      headers: { 'x-goog-api-key': key, 'Content-Type': 'application/json' },
      body: JSON.stringify({
        contents: [{ role: 'user', parts: [{ text, speech_metadata: { style: 'warm, clear and cheerful, teaching a young child' } }] }],
        generationConfig: { responseModalities: ['AUDIO'], speechConfig: { voiceConfig: { voice } } }
      })
    });
    if (res.ok) {
      const data = (await res.json()).candidates?.[0]?.content?.parts?.[0]?.inlineData?.data;
      if (data) return Buffer.from(data, 'base64');
    } else {
      const body = await res.text();
      if (res.status !== 429 && res.status < 500) throw new Error(`${res.status} ${body}`);
      // say which limit was hit; waiting does not help with a daily one
      const limits = [...body.matchAll(/"(quotaId|quotaValue|retryDelay)":\s*"([^"]+)"/g)].map((m) => `${m[1]}=${m[2]}`);
      console.log(`  ${res.status} ${limits.join(' ') || body.slice(0, 300)}`);
      if (limits.some((l) => /quotaId=.*PerDay/.test(l))) throw new Error('Daily limit reached. Run again tomorrow to continue.');
    }
    if (attempt === 5) throw new Error('Gave up after 5 tries (rate or daily limit?). Run again later to continue.');
    console.log(`  waiting before retry (${res.status})`);
    await sleep(attempt * 30000);
  }
}

// cut the silence at both ends so stitched numbers flow
const trim = 'silenceremove=start_periods=1:start_threshold=-45dB';
const filter = `${trim},areverse,${trim},areverse`;

for (const [i, [id, text]] of missing.entries()) {
  const audio = await record(text);
  const input = join(dir, `${id}.tmp.wav`);
  const output = join(dir, `${id}.tmp.mp3`);
  writeFileSync(input, audio);
  execFileSync('ffmpeg', ['-v', 'error', '-y', '-i', input, '-af', filter, '-ac', '1', '-b:a', '48k', output]);
  renameSync(output, join(dir, `${id}.mp3`));
  rmSync(input);
  console.log(`[${i + 1}/${missing.length}] ${id}`);
  await sleep(delayMs);
}
