import { chromium } from 'playwright';
import fs from 'fs';

const base = 'http://localhost:3000';
const out = 'C:/Users/User/Desktop/dosya/musfar/docs/feedback/ux';
const ts = '2026-11-14-ek2';
const results = [];

async function login(page) {
  await page.goto(base + '/giris', { waitUntil: 'networkidle' });
  const inputs = await page.$$('input');
  if (inputs.length >= 2) { await inputs[0].fill('zeynep@musfar.local'); await inputs[1].fill('1234'); }
  await Promise.all([
    page.click('button[type="submit"]').catch(()=>{}),
    page.waitForTimeout(2500)
  ]);
}

async function startTrial(page, rowIndex, label) {
  await page.goto(base + '/satin-alma/pazar-arastirma', { waitUntil: 'networkidle' });
  await page.waitForTimeout(1500);
  const rows = page.locator('table tbody tr');
  const row = rows.nth(rowIndex);
  const text = (await row.innerText()).replace(/\s+/g,' ').trim();
  const btn = row.locator('button:has-text("Pazar Araştırması Başlat")');
  const visible = await btn.isVisible().catch(()=>false);
  const r = {label, rowIndex, rowText:text, modalOpened:false, supplierCount:0, selected:[], startResult:'not-attempted', statusAfter:null, toast:null, errors:[]};
  if (!visible) { r.startResult='no-button'; return r; }
  await btn.click();
  await page.waitForTimeout(1200);
  const modal = page.locator('[role="dialog"], .modal, .MuiModal-root, div:has(> h2:has-text("Pazar"))').first();
  r.modalOpened = await modal.isVisible().catch(()=>false);
  await page.screenshot({ path: `${out}/ek2-${label}-modal-${ts}.png`, fullPage: true });
  // supplier checkboxes
  const checkboxes = await page.locator('input[type="checkbox"]').all();
  r.supplierCount = checkboxes.length;
  // try search if exists
  const search = page.locator('input[placeholder*="Ara"], input[placeholder*="ara"], input[type="search"]').first();
  if (await search.isVisible().catch(()=>false)) { await search.fill('a').catch(()=>{}); await page.waitForTimeout(400); await page.screenshot({ path: `${out}/ek2-${label}-arama-${ts}.png`, fullPage: true }); await search.fill('').catch(()=>{}); }
  // select up to 2 suppliers
  const toSelect = Math.min(2, checkboxes.length);
  for (let i=0;i<toSelect;i++) {
    try { await checkboxes[i].check({force:true}); } catch(e){ r.errors.push('check:'+e.message); }
  }
  // capture selected names nearby
  r.selected = await page.evaluate(() => Array.from(document.querySelectorAll('input[type="checkbox"]:checked')).slice(0,3).map(c=> (c.closest('label')||c.parentElement||{}).innerText?.replace(/\s+/g,' ').trim()||'checked'));
  await page.screenshot({ path: `${out}/ek2-${label}-secim-${ts}.png`, fullPage: true });
  const startBtn = page.locator('button:has-text("Seç ve Başlat"), button:has-text("Sec ve Baslat")').first();
  if (await startBtn.isVisible().catch(()=>false)) {
    await startBtn.click();
    await page.waitForTimeout(2500);
    r.startResult='clicked';
  } else { r.startResult='no-start-button'; r.errors.push('start button missing'); }
  await page.screenshot({ path: `${out}/ek2-${label}-sonrasi-${ts}.png`, fullPage: true });
  r.toast = await page.evaluate(()=>Array.from(document.querySelectorAll('[role="alert"], .toast, .Toastify__toast, .MuiAlert-root, .notification')).map(e=>e.innerText.trim()).filter(Boolean).slice(0,5));
  r.urlAfter = page.url();
  // try to read row again by text snippet
  await page.goto(base + '/satin-alma/pazar-arastirma', { waitUntil: 'networkidle' });
  await page.waitForTimeout(1200);
  const key = text.split(' ').slice(0,3).join(' ');
  const rowsAfter = await page.$$eval('table tbody tr', trs => trs.map(tr => tr.innerText.replace(/\s+/g,' ').trim()));
  r.statusAfter = rowsAfter.find(t=>t.includes(key)) || 'not-found';
  await page.screenshot({ path: `${out}/ek2-${label}-liste-sonrasi-${ts}.png`, fullPage: true });
  return r;
}

(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 900 } });
  await login(page);
  // row indices 0-based in current view: 0 A4 (Kırtasiye/Muhasebe), 9 Yazıcı (Sarf Malzeme/Yönetim)
  const trials = [ [0,'a4-kirtasiye'], [9,'yazici-sarf'] ];
  for (const [idx,label] of trials) {
    try { results.push(await startTrial(page, idx, label)); } catch(e){ results.push({label, error:e.message}); }
  }
  // try 3rd - find another different one by scanning? use row 1 as 3rd attempt but note category same; better scroll/look for different category
  await page.goto(base + '/satin-alma/pazar-arastirma', { waitUntil: 'networkidle' });
  await page.waitForTimeout(1200);
  const all = await page.$$eval('table tbody tr', trs => trs.map((tr,i)=>({i, t: tr.innerText.replace(/\s+/g,' ').trim()})));
  fs.writeFileSync(`${out}/ek2-rows-${ts}.json`, JSON.stringify(all,null,2));
  console.log(JSON.stringify(results, null, 2));
  await browser.close();
})().catch(e=>{console.error(e); process.exit(1);});
