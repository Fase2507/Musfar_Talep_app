import { chromium } from 'playwright';

const base = 'http://localhost:3000';
const out = 'C:/Users/User/Desktop/dosya/musfar/docs/feedback/ux';
const ts = Date.now();

(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 900 } });
  await page.goto(base + '/giris', { waitUntil: 'networkidle' });
  await page.fill('input[type="email"], input[name="eposta"], input[placeholder*="posta"], input[placeholder*="mail"]', 'zeynep@musfar.local').catch(()=>{});
  const inputs = await page.$$('input');
  if (inputs.length >= 2) { await inputs[0].fill('zeynep@musfar.local'); await inputs[1].fill('1234'); }
  await page.click('button[type="submit"], button:has-text("Giriş"), button:has-text("Giris")').catch(()=>{});
  await page.waitForTimeout(2500);
  await page.screenshot({ path: `${out}/ek-giris-zeynep-${ts}.png`, fullPage: true });
  await page.goto(base + '/satin-alma/pazar-arastirma', { waitUntil: 'networkidle' });
  await page.waitForTimeout(2000);
  await page.screenshot({ path: `${out}/ek-pazar-liste-${ts}.png`, fullPage: true });
  const rows = await page.$$eval('table tbody tr', trs => trs.map(tr => tr.innerText.replace(/\s+/g,' ').trim()).slice(0,12));
  const buttons = await page.$$eval('button', bs => bs.map(b=>b.innerText.trim()).filter(Boolean).slice(0,40));
  console.log(JSON.stringify({url: page.url(), rows, buttons}, null, 2));
  await browser.close();
})().catch(e=>{console.error(e); process.exit(1);});
