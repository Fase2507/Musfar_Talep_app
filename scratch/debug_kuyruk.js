const path = require('path');
const { chromium } = require(path.resolve(__dirname, '../frontend/node_modules/@playwright/test'));

(async () => {
  const browser = await chromium.launch({
    headless: true,
    args: ['--host-rules=MAP www.geomorphosis.online 153.52.255.89, MAP geomorphosis.online 153.52.255.89']
  });
  const context = await browser.newContext({ viewport: { width: 1400, height: 900 } });
  const page = await context.newPage();

  page.on('request', req => {
    if (req.url().includes('/api/')) console.log('>> REQ:', req.method(), req.url());
  });

  page.on('response', async res => {
    if (res.url().includes('/api/')) {
      console.log('<< RES:', res.status(), res.url());
      if (res.status() >= 400) {
        let b = '';
        try { b = (await res.text()).substring(0, 200); } catch (e) {}
        console.log('   ERR BODY:', b);
      }
    }
  });

  page.on('console', msg => console.log('PAGE CONSOLE:', msg.type(), msg.text()));

  await page.goto('https://www.geomorphosis.online/giris', { waitUntil: 'domcontentloaded' });
  await page.fill('input[type="email"]', 'zeynep@musfar.local');
  await page.fill('input[type="password"]', '1234');
  await page.click('button[type="submit"]');
  await page.waitForTimeout(2000);

  console.log('\nNavigating to /satin-alma/kuyruk...');
  await page.goto('https://www.geomorphosis.online/satin-alma/kuyruk', { waitUntil: 'domcontentloaded' });
  await page.waitForTimeout(4000);

  await browser.close();
})();
