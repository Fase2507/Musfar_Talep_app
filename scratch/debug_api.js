const path = require('path');
const { chromium } = require(path.resolve(__dirname, '../frontend/node_modules/@playwright/test'));
const fs = require('fs');

(async () => {
  const browser = await chromium.launch({
    headless: true,
    args: ['--host-rules=MAP www.geomorphosis.online 153.52.255.89, MAP geomorphosis.online 153.52.255.89']
  });
  const context = await browser.newContext({ viewport: { width: 1366, height: 850 } });
  const page = await context.newPage();

  page.on('request', req => {
    if (req.url().includes('/api/')) {
      console.log(`>> API REQ: ${req.method()} ${req.url()}`);
    }
  });

  page.on('response', async res => {
    if (res.url().includes('/api/')) {
      let body = '';
      try {
        body = (await res.text()).substring(0, 200);
      } catch (e) {}
      console.log(`<< API RES: ${res.status()} ${res.url()} | ${body}`);
    }
  });

  page.on('console', msg => console.log('PAGE LOG:', msg.text()));

  console.log('Navigating to login...');
  await page.goto('https://www.geomorphosis.online/giris', { waitUntil: 'domcontentloaded' });
  await page.waitForTimeout(1000);

  console.log('Filling login form...');
  await page.fill('input[type="email"]', 'elif@musfar.local');
  await page.fill('input[type="password"]', '1234');
  await page.click('button[type="submit"]');

  console.log('Waiting after login...');
  await page.waitForTimeout(5000);

  const outDir = path.resolve(__dirname, '../docs/feedback/ekranlar/live');
  await page.screenshot({ path: path.join(outDir, '01-debug-list.png') });
  console.log('Current URL:', page.url());

  await browser.close();
})();
