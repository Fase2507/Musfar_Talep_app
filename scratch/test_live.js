const path = require('path');
const { chromium } = require(path.resolve(__dirname, '../frontend/node_modules/@playwright/test'));
const fs = require('fs');

(async () => {
  console.log('Launching browser with host-rules...');
  const browser = await chromium.launch({
    headless: true,
    args: [
      '--host-rules=MAP www.geomorphosis.online 153.52.255.89, MAP geomorphosis.online 153.52.255.89'
    ]
  });
  const context = await browser.newContext({ viewport: { width: 1280, height: 800 } });
  const page = await context.newPage();

  page.on('console', msg => console.log('BROWSER LOG:', msg.text()));
  page.on('requestfailed', request => {
    console.log(`REQUEST FAILED: ${request.method()} ${request.url()} - ${request.failure()?.errorText}`);
  });

  console.log('Navigating to https://www.geomorphosis.online/giris...');
  try {
    const res = await page.goto('https://www.geomorphosis.online/giris', { timeout: 30000, waitUntil: 'domcontentloaded' });
    console.log('HTTP Status:', res?.status());
    await page.waitForTimeout(3000);
    console.log('Page title:', await page.title());
    const outDir = path.resolve(__dirname, '../docs/feedback/ekranlar/live');
    if (!fs.existsSync(outDir)) {
      fs.mkdirSync(outDir, { recursive: true });
    }
    await page.screenshot({ path: path.join(outDir, '00-test-giris.png') });
    console.log('Screenshot saved to docs/feedback/ekranlar/live/00-test-giris.png');

    const content = await page.content();
    console.log('HTML snippet:', content.substring(0, 300));
  } catch (err) {
    console.error('Error during navigation:', err);
  } finally {
    await browser.close();
  }
})();
