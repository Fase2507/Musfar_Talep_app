import { chromium } from 'playwright';
import fs from 'fs';

const base = 'http://localhost:3000';
const out = 'C:/Users/User/Desktop/dosya/musfar/docs/feedback/ux';
const ts = '2026-11-14-ek3';
const results = [];

async function login(page) {
  await page.goto(base + '/giris', { waitUntil: 'networkidle' });
  const inputs = await page.$$('input');
  if (inputs.length >= 2) { await inputs[0].fill('zeynep@musfar.local'); await inputs[1].fill('1234'); }
  await page.click('button[type="submit"]').catch(()=>{});
  await page.waitForTimeout(2500);
}

async function doStart(page, rowIndex, label) {
  await page.goto(base + '/satin-alma/pazar-arastirma', { waitUntil: 'networkidle' });
  await page.waitForTimeout(1500);
  const row = page.locator('table tbody tr').nth(rowIndex);
  const text = (await row.innerText()).replace(/\s+/g,' ').trim();
  const r = {label, rowText:text, modalOpened:false, supplierCount:0, selected:[], startResult:'not-attempted', statusAfter:null, toast:[], errors:[]};
  await row.locator('button:has-text("Pazar Araştırması Başlat")').click();
  await page.waitForTimeout(1500);
  const dialog = page.locator('[role="dialog"]');
  r.modalOpened = await dialog.isVisible().catch(()=>false);
  await page.screenshot({ path: `${out}/ek3-${label}-modal.png`, fullPage: false });
  const checks = dialog.locator('input[type="checkbox"]');
  r.supplierCount = await checks.count();
  const n = Math.min(2, r.supplierCount);
  for(let i=0;i<n;i++){ await checks.nth(i).scrollIntoViewIfNeeded().catch(()=>{}); await checks.nth(i).check({force:true}).catch(e=>r.errors.push('check:'+e.message)); }
  r.selected = await page.evaluate(()=>Array.from(document.querySelectorAll('[role="dialog"] input[type="checkbox"]:checked')).map(c=> (c.closest('label')||c.parentElement||{}).innerText?.replace(/\s+/g,' ').trim()).filter(Boolean).slice(0,3));
  await page.screenshot({ path: `${out}/ek3-${label}-secim.png`, fullPage: false });
  const startBtn = dialog.locator('button:has-text("Seç ve Başlat")').first();
  await startBtn.scrollIntoViewIfNeeded().catch(()=>{});
  // try normal click then JS click fallback
  try { await startBtn.click({timeout:5000}); r.startResult='clicked'; }
  catch(e){ r.errors.push('click:'+e.message); try { await startBtn.evaluate(b=>b.click()); r.startResult='js-click'; } catch(e2){ r.errors.push('js:'+e2.message); r.startResult='failed'; } }
  await page.waitForTimeout(3000);
  r.toast = await page.evaluate(()=>Array.from(document.querySelectorAll('[role="alert"], .toast, .Toastify__toast, .MuiAlert-root')).map(e=>e.innerText.trim()).filter(Boolean).slice(0,5));
  await page.screenshot({ path: `${out}/ek3-${label}-sonrasi.png`, fullPage: false });
  const key = text.split(' ').slice(0,3).join(' ');
  await page.goto(base + '/satin-alma/pazar-arastirma', { waitUntil: 'networkidle' });
  await page.waitForTimeout(1200);
  const rowsAfter = await page.$$eval('table tbody tr', trs => trs.map(tr => tr.innerText.replace(/\s+/g,' ').trim()));
  r.statusAfter = rowsAfter.find(t=>t.includes(key)) || 'not-found';
  await page.screenshot({ path: `${out}/ek3-${label}-liste-sonrasi.png`, fullPage: true });
  return r;
}

(async()=>{
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport:{width:1280,height:900} });
  await login(page);
  for (const [idx,label] of [[0,'d1-kirtasiye-a4'],[9,'d2-sarf-yazici'],[5,'d3-kirtasiye-onayprova']]) {
    try { results.push(await doStart(page, idx, label)); } catch(e){ results.push({label,error:e.message, stack:(e.stack||'').split('\n').slice(0,3).join(' | ')}); }
  }
  console.log(JSON.stringify(results,null,2));
  fs.writeFileSync(`${out}/ek3-sonuc.json`, JSON.stringify(results,null,2));
  await browser.close();
})().catch(e=>{console.error(e); process.exit(1);});
