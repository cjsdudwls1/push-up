// Renders index.html into the listing's pictures: node render.js <out dir>
const { chromium } = require('playwright');
const path = require('path');
(async () => {
  const out = process.argv[2];
  const page0 = 'file://' + path.join(__dirname, 'index.html');
  const b = await chromium.launch();
  const shots = [['feature', 1024, 500, 'feature-graphic.png'], ...[1, 2, 3, 4, 5, 6].map((n) => [n, 1080, 1920, `screenshots/0${n}.png`])];
  for (const [shot, w, h, file] of shots) {
    const p = await b.newPage({ viewport: { width: w, height: h }, deviceScaleFactor: 1 });
    p.on('pageerror', (e) => { console.error(shot, e.message); process.exitCode = 1; });
    await p.goto(`${page0}?shot=${shot}`);
    await p.waitForSelector('body[data-ready="1"]', { timeout: 15000 });
    await p.screenshot({ path: path.join(out, file), clip: { x: 0, y: 0, width: w, height: h } });
    await p.close();
    console.log('wrote', file);
  }
  await b.close();
})();
