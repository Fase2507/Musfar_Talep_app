const path = require('path');
const { chromium } = require(path.resolve(__dirname, '../frontend/node_modules/@playwright/test'));

(async () => {
  const browser = await chromium.launch({
    headless: true,
    args: ['--host-rules=MAP www.geomorphosis.online 153.52.255.89, MAP geomorphosis.online 153.52.255.89']
  });
  const context = await browser.newContext({ viewport: { width: 1400, height: 900 } });
  const page = await context.newPage();

  await page.goto('https://www.geomorphosis.online/giris', { waitUntil: 'domcontentloaded' });
  await page.fill('input[type="email"]', 'zeynep@musfar.local');
  await page.fill('input[type="password"]', '1234');
  await page.click('button[type="submit"]');
  await page.waitForTimeout(2000);

  await page.goto('https://www.geomorphosis.online/satin-alma/kuyruk', { waitUntil: 'domcontentloaded' });
  // Wait for rows to appear in table
  await page.waitForSelector('.kuyruk-tablo tbody tr', { timeout: 10000 });
  await page.waitForTimeout(1000);

  const outDir = path.resolve(__dirname, '../docs/feedback/ekranlar/live');
  await page.screenshot({ path: path.join(outDir, '14-zeynep-kuyruk-tam-tablo.png') });
  console.log('14-zeynep-kuyruk-tam-tablo.png captured!');

  await browser.close();
})();
