// Regenerates the PNG icons from the SVG sources in public/.
// Needs Playwright installed somewhere Node can find it (it is not a project dependency).
import { createRequire } from 'node:module';
import fs from 'node:fs';

const { chromium } = createRequire(import.meta.url)('playwright');

const jobs = [
  { src: 'public/icon.svg', out: 'public/icon-192.png', size: 192, transparent: true },
  { src: 'public/icon.svg', out: 'public/icon-512.png', size: 512, transparent: true },
  { src: 'public/icon-maskable.svg', out: 'public/icon-maskable-512.png', size: 512 },
  { src: 'public/icon-maskable.svg', out: 'public/apple-touch-icon.png', size: 180 }
];

const browser = await chromium.launch();
for (const { src, out, size, transparent } of jobs) {
  const page = await browser.newPage({ viewport: { width: size, height: size }, deviceScaleFactor: 1 });
  const svg = fs.readFileSync(src, 'utf8');
  await page.setContent(`<html><body style="margin:0;background:transparent"><div style="width:${size}px;height:${size}px">${svg.replace('<svg ', `<svg width="${size}" height="${size}" `)}</div></body></html>`);
  await page.screenshot({ path: out, omitBackground: !!transparent, clip: { x: 0, y: 0, width: size, height: size } });
  await page.close();
  console.log('wrote', out);
}
await browser.close();
