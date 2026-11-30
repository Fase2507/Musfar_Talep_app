const path = require('path');
const { chromium } = require(path.resolve(__dirname, '../frontend/node_modules/@playwright/test'));

(async () => {
  const browser = await chromium.launch({
    headless: true,
    args: ['--host-rules=MAP www.geomorphosis.online 153.52.255.89, MAP geomorphosis.online 153.52.255.89']
  });
  const context = await browser.newContext({ viewport: { width: 1400, height: 900 } });
  const page = await context.newPage();

  const networkHistory = [];
  page.on('request', req => {
    if (req.url().includes('/api/')) {
      const auth = req.headers()['authorization'];
      networkHistory.push({ time: new Date().toISOString(), method: req.method(), url: req.url(), auth: auth ? 'Bearer present' : 'NO_AUTH' });
      console.log(`[REQ] ${req.method()} ${req.url()} | Header: ${auth ? 'Bearer ...' : 'NO_AUTH'}`);
    }
  });

  page.on('response', res => {
    if (res.url().includes('/api/')) {
      console.log(`[RES] ${res.status()} ${res.url()}`);
    }
  });

  console.log('1. Logging in as zeynep@musfar.local on live site...');
  await page.goto('https://www.geomorphosis.online/giris', { waitUntil: 'domcontentloaded' });
  await page.fill('input[type="email"]', 'zeynep@musfar.local');
  await page.fill('input[type="password"]', '1234');
  await page.click('button[type="submit"]');
  await page.waitForTimeout(2000);

  console.log('\n2. User is on:', page.url());

  // Simulate token expiry by wiping token or altering it so API responds 401
  console.log('\n3. Corrupting token in localStorage...');
  await page.evaluate(() => {
    localStorage.setItem('musfar.token', 'expired_session_simulated_token');
  });

  // Now click on a filter in Talep Listesi to trigger the real in-app `istek()`
  console.log('4. Interacting with Talep Listesi dropdown to trigger app istek()...');
  const durumSelect = page.locator('.filtreler select').first();
  if (await durumSelect.isVisible()) {
    await durumSelect.selectOption({ index: 1 });
  } else {
    // Or navigate in-app to trigger istek
    await page.click('a[href="/"]');
  }

  await page.waitForTimeout(2000);

  // Check state:
  const stateCheck = await page.evaluate(() => {
    return {
      currentUrl: window.location.href,
      localStorageUser: localStorage.getItem('musfar.kullanici'),
      localStorageToken: localStorage.getItem('musfar.token'),
      userNameOnScreen: document.querySelector('.kullanici-bilgi strong')?.textContent,
      ustBarExists: !!document.querySelector('.ustbar')
    };
  });
  console.log('\n5. Application state after 401 from in-app istek():', stateCheck);

  // Take a screenshot of the live bug state
  const outPath = path.resolve(__dirname, '../docs/feedback/ekranlar/live/task55-401-stuck-session.png');
  await page.screenshot({ path: outPath });
  console.log(`Screenshot saved to: ${outPath}`);

  await browser.close();
})();
