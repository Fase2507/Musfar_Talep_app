const path = require('path');
const { chromium } = require(path.resolve(__dirname, '../frontend/node_modules/@playwright/test'));

(async () => {
  const browser = await chromium.launch({
    headless: true,
    args: ['--host-rules=MAP www.geomorphosis.online 153.52.255.89, MAP geomorphosis.online 153.52.255.89']
  });
  const context = await browser.newContext({ viewport: { width: 1400, height: 900 } });
  const page = await context.newPage();

  const requests = [];
  page.on('request', req => {
    if (req.url().includes('/api/')) {
      const auth = req.headers()['authorization'];
      requests.push({ time: Date.now(), method: req.method(), url: req.url(), hasAuth: !!auth, authVal: auth ? auth.substring(0, 25) + '...' : 'none' });
      console.log(`>> REQ: ${req.method()} ${req.url()} | Auth: ${auth ? 'Bearer ...' : 'NONE'}`);
    }
  });

  page.on('response', async res => {
    if (res.url().includes('/api/')) {
      console.log(`<< RES: ${res.status()} ${res.url()}`);
    }
  });

  page.on('console', msg => console.log('PAGE CONSOLE:', msg.type(), msg.text()));

  console.log('1. Logging in as zeynep@musfar.local...');
  await page.goto('https://www.geomorphosis.online/giris', { waitUntil: 'domcontentloaded' });
  await page.fill('input[type="email"]', 'zeynep@musfar.local');
  await page.fill('input[type="password"]', '1234');
  await page.click('button[type="submit"]');
  await page.waitForTimeout(2000);

  console.log('Current URL after login:', page.url());

  // Check localStorage and React state
  const authState = await page.evaluate(() => {
    return {
      token: localStorage.getItem('musfar.token'),
      kullanici: localStorage.getItem('musfar.kullanici')
    };
  });
  console.log('LocalStorage state:', { hasToken: !!authState.token, hasUser: !!authState.kullanici });

  console.log('\n2. Simulating 401 / expired token scenario...');
  // Corrupt the token in localStorage so next request receives 401
  await page.evaluate(() => {
    localStorage.setItem('musfar.token', 'expired_or_corrupted_token_123');
  });

  // Now trigger an API call to /api/satin-alma/kuyruk
  console.log('Invoking API request with corrupted token...');
  const fetchResult = await page.evaluate(async () => {
    try {
      const res = await fetch('/api/satin-alma/kuyruk', {
        headers: { 'Authorization': 'Bearer ' + localStorage.getItem('musfar.token') }
      });
      return { status: res.status, text: await res.text() };
    } catch (e) {
      return { error: e.message };
    }
  });
  console.log('Fetch result:', fetchResult);

  // Check what happened to localStorage
  const afterFetchStorage = await page.evaluate(() => {
    return {
      token: localStorage.getItem('musfar.token'),
      kullanici: localStorage.getItem('musfar.kullanici')
    };
  });
  console.log('LocalStorage after 401 fetch:', afterFetchStorage);

  // Wait 10 seconds to observe if:
  // 1. Page redirects to /giris
  // 2. React state still thinks user is logged in
  // 3. UstBar or other interval keeps firing requests with no token
  console.log('\n3. Observing application behavior for 10 seconds...');
  for (let i = 1; i <= 5; i++) {
    await page.waitForTimeout(2000);
    const stateCheck = await page.evaluate(() => {
      return {
        url: window.location.href,
        hasUstBar: !!document.querySelector('.ustbar'),
        userNameOnScreen: document.querySelector('.kullanici-bilgi strong')?.textContent,
        tokenInStorage: localStorage.getItem('musfar.token')
      };
    });
    console.log(`[T+${i*2}s]`, stateCheck);
  }

  // Check if an event listener exists for 'musfar:oturum-suresi-doldu'
  const hasEventListener = await page.evaluate(() => {
    // Dispatch event and see if anything handles it
    let caught = false;
    window.addEventListener('musfar:oturum-suresi-doldu', () => { caught = true; }, { once: true });
    window.dispatchEvent(new Event('musfar:oturum-suresi-doldu'));
    return { dispatched: true, url: window.location.href };
  });
  console.log('Event dispatch test:', hasEventListener);

  await browser.close();
})();
