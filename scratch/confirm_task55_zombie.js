const path = require('path');
const { chromium } = require(path.resolve(__dirname, '../frontend/node_modules/@playwright/test'));

(async () => {
  const browser = await chromium.launch({
    headless: true,
    args: ['--host-rules=MAP www.geomorphosis.online 153.52.255.89, MAP geomorphosis.online 153.52.255.89']
  });
  const context = await browser.newContext({ viewport: { width: 1400, height: 900 } });
  const page = await context.newPage();

  page.on('console', msg => console.log('PAGE CONSOLE:', msg.type(), msg.text()));

  page.on('response', res => {
    if (res.url().includes('/api/satin-alma/kuyruk')) {
      console.log(`<< KUYRUK RES: ${res.status()} ${res.url()}`);
    }
  });

  console.log('1. Logging in as zeynep@musfar.local on live site...');
  await page.goto('https://www.geomorphosis.online/giris', { waitUntil: 'domcontentloaded' });
  await page.fill('input[type="email"]', 'zeynep@musfar.local');
  await page.fill('input[type="password"]', '1234');
  await page.click('button[type="submit"]');
  await page.waitForTimeout(2000);

  console.log('Initial Storage:');
  const storage1 = await page.evaluate(() => ({
    user: localStorage.getItem('musfar.kullanici'),
    token: localStorage.getItem('musfar.token') ? 'PRESENT' : 'NULL'
  }));
  console.log(storage1);

  console.log('\n2. Invalidating token in localStorage...');
  await page.evaluate(() => {
    localStorage.setItem('musfar.token', 'tampered_invalid_token');
  });

  console.log('3. Triggering app background polling yukle() or calling in-app kuyrukListele...');
  // Trigger in-app kuyrukListele through the page context using Vite bundle
  const callResult = await page.evaluate(async () => {
    // Dispatch a talep-degisimi event which UstBar listens to!
    window.dispatchEvent(new CustomEvent('musfar:talep-degisimi', { detail: { tur: 'onay', ids: [1] } }));
  });

  // Wait 3 seconds for UstBar effect to fire and receive 401
  await page.waitForTimeout(3000);

  console.log('\n4. Checking storage and React state after 401:');
  const afterCheck = await page.evaluate(() => {
    return {
      storageUser: localStorage.getItem('musfar.kullanici'), // Will be NULL because api.ts removed it!
      storageToken: localStorage.getItem('musfar.token'), // Will be NULL because api.ts removed it!
      screenUserName: document.querySelector('.kullanici-bilgi strong')?.textContent, // STILL VISIBLE ON SCREEN!
      currentUrl: window.location.href, // STILL ON DASHBOARD!
      isUstBarVisible: !!document.querySelector('.ustbar') // STILL RENDERED!
    };
  });
  console.log(afterCheck);

  if (afterCheck.storageUser === null && afterCheck.screenUserName === 'Zeynep Kaya') {
    console.log('\n>>> BUG CONFIRMED! <<<');
    console.log('localStorage was cleared by 401, but React state was NOT updated!');
    console.log('User remains stuck on the screen in a "ZOMBIE SESSION" state!');
  }

  await browser.close();
})();
