const path = require('path');
const { chromium } = require(path.resolve(__dirname, '../frontend/node_modules/@playwright/test'));
const fs = require('fs');

const BASE_URL = 'https://www.geomorphosis.online';
const OUT_DIR = path.resolve(__dirname, '../docs/feedback/ekranlar/live');

if (!fs.existsSync(OUT_DIR)) {
  fs.mkdirSync(OUT_DIR, { recursive: true });
}

async function highlight(page, selector, text = '') {
  try {
    await page.evaluate(({ sel, msg }) => {
      const el = document.querySelector(sel);
      if (el) {
        el.style.outline = '3px solid #e11d48';
        el.style.backgroundColor = 'rgba(225, 29, 72, 0.08)';
        el.style.position = 'relative';
        if (msg) {
          const tag = document.createElement('div');
          tag.innerText = msg;
          tag.style.position = 'absolute';
          tag.style.top = '-26px';
          tag.style.left = '0';
          tag.style.backgroundColor = '#e11d48';
          tag.style.color = '#fff';
          tag.style.fontSize = '12px';
          tag.style.fontWeight = 'bold';
          tag.style.padding = '3px 8px';
          tag.style.borderRadius = '4px';
          tag.style.zIndex = '999999';
          tag.className = 'ux-highlight-tag';
          el.appendChild(tag);
        }
      }
    }, { sel: selector, msg: text });
  } catch (e) {
    console.error('Highlight error:', e);
  }
}

async function clearHighlights(page) {
  try {
    await page.evaluate(() => {
      document.querySelectorAll('.ux-highlight-tag').forEach(e => e.remove());
      document.querySelectorAll('*').forEach(el => {
        if (el.style.outline?.includes('#e11d48')) el.style.outline = '';
        if (el.style.backgroundColor?.includes('225, 29, 72')) el.style.backgroundColor = '';
      });
    });
  } catch (e) {}
}

async function loginAs(page, email, pass = '1234') {
  console.log(`Logging in as ${email}...`);
  await page.goto(`${BASE_URL}/giris`, { waitUntil: 'networkidle' });
  await page.fill('input[type="email"]', email);
  await page.fill('input[type="password"]', pass);
  await page.click('button[type="submit"]');
  await page.waitForLoadState('networkidle');
  await page.waitForTimeout(1000);
}

async function logout(page) {
  console.log('Logging out...');
  try {
    const logoutBtn = page.locator('button:has-text("Çıkış"), button:has-text("Çıkış Yap")').first();
    if (await logoutBtn.isVisible()) {
      await logoutBtn.click();
      await page.waitForLoadState('networkidle');
      await page.waitForTimeout(500);
    }
  } catch (e) {
    console.log('Logout failed or button not found:', e.message);
  }
}

(async () => {
  const browser = await chromium.launch({
    headless: true,
    args: ['--host-rules=MAP www.geomorphosis.online 153.52.255.89, MAP geomorphosis.online 153.52.255.89']
  });
  const context = await browser.newContext({ viewport: { width: 1366, height: 850 } });
  const page = await context.newPage();

  const logs = [];
  page.on('console', msg => logs.push(`[${msg.type()}] ${msg.text()}`));
  page.on('requestfailed', req => logs.push(`[FAILED REQ] ${req.method()} ${req.url()} - ${req.failure()?.errorText}`));

  try {
    // ==========================================
    // 1. ROL: ÇALIŞAN (ELİF YILMAZ)
    // ==========================================
    console.log('--- 1. ROL: ÇALIŞAN (ELİF YILMAZ) ---');
    await loginAs(page, 'elif@musfar.local');

    // Talep Listesi
    console.log('Inspecting Elif Talep Listesi...');
    await page.screenshot({ path: path.join(OUT_DIR, '01-elif-talep-listesi.png') });

    // Yeni Talep Formu
    console.log('Opening Yeni Talep form...');
    await page.goto(`${BASE_URL}/yeni-talep`, { waitUntil: 'networkidle' });
    await page.screenshot({ path: path.join(OUT_DIR, '02-elif-yeni-talep-bos.png') });

    // Formu doldur
    console.log('Filling form...');
    const talepBaslik = `Canlı Test - Monitör & Çift Ekran Kablosu (${Date.now().toString().slice(-4)})`;
    await page.fill('input#baslik, input[name="baslik"]', talepBaslik).catch(async () => {
      await page.locator('input').first().fill(talepBaslik);
    });
    
    // Açıklama
    const descInput = page.locator('textarea#aciklama, textarea[name="aciklama"]').first();
    if (await descInput.isVisible()) {
      await descInput.fill('Muhasebe ve idari işler raporlaması için 27 inç monitör ve DisplayPort kablosu talep edilmektedir.');
    }

    // Kategori seçimi
    const kategoriSelect = page.locator('select#kategori, select[name="kategori"]').first();
    if (await kategoriSelect.isVisible()) {
      await kategoriSelect.selectOption({ index: 2 }); // IT_EKIPMAN
    }

    // Miktar
    const miktarInput = page.locator('input#miktar, input[name="miktar"]').first();
    if (await miktarInput.isVisible()) {
      await miktarInput.fill('2');
    }

    // Aciliyet
    const aciliyetSelect = page.locator('select#aciliyet, select[name="aciliyet"]').first();
    if (await aciliyetSelect.isVisible()) {
      await aciliyetSelect.selectOption({ label: 'Yüksek' }).catch(async () => {
        await aciliyetSelect.selectOption({ index: 1 });
      });
    }

    // Tutar tahmini
    const tutarInput = page.locator('input#tutarTahmini, input[name="tutarTahmini"]').first();
    if (await tutarInput.isVisible()) {
      await tutarInput.fill('6200'); // > 5000 TL for testing second approval later!
    }

    // Tedarikçi / bütçe
    const tedarikciButceInput = page.locator('input#tedarikciButce, input[name="tedarikciButce"]').first();
    if (await tedarikciButceInput.isVisible()) {
      await tedarikciButceInput.fill('Hepsiburada / IT Departman Bütçesi');
    }

    // Yorum
    const yorumInput = page.locator('textarea#yorumEksikBilgi, textarea[name="yorumEksikBilgi"]').first();
    if (await yorumInput.isVisible()) {
      await yorumInput.fill('Ekran kartsız mini PC ile uyumlu HDMI/DP dönüştürücü gerekebilir.');
    }

    await page.screenshot({ path: path.join(OUT_DIR, '03-elif-yeni-talep-dolu.png') });

    // Gönder butonu
    const submitBtn = page.locator('button[type="submit"]').first();
    await submitBtn.click();
    await page.waitForTimeout(2000);
    await page.screenshot({ path: path.join(OUT_DIR, '04-elif-talep-gonderildi.png') });

    // Detaya git
    console.log('Navigating to first request detail...');
    const firstTalepCard = page.locator('.talep-karti, [class*="kart"], table tbody tr').first();
    if (await firstTalepCard.isVisible()) {
      await firstTalepCard.click();
      await page.waitForTimeout(1500);
      await page.screenshot({ path: path.join(OUT_DIR, '05-elif-talep-detay.png') });
    }

    await logout(page);

    // ==========================================
    // 2. ROL: BİRİM AMİRİ (MURAT DEMİR)
    // ==========================================
    console.log('--- 2. ROL: BİRİM AMİRİ (MURAT DEMİR) ---');
    await loginAs(page, 'murat@musfar.local');

    console.log('Inspecting Murat Talep Listesi / Karar Bekleyenler...');
    await page.screenshot({ path: path.join(OUT_DIR, '06-murat-amir-listesi.png') });

    // Karar Bekleyen talep detayı
    const amirFirstTalep = page.locator('.talep-karti, [class*="kart"]').first();
    if (await amirFirstTalep.isVisible()) {
      await amirFirstTalep.click();
      await page.waitForTimeout(1500);
      await page.screenshot({ path: path.join(OUT_DIR, '07-murat-talep-detay-karar-oncesi.png') });

      // Onay formu alanları
      const onayNotuInput = page.locator('textarea#onayNotu, textarea[name="not"], textarea').first();
      if (await onayNotuInput.isVisible()) {
        await onayNotuInput.fill('İdari işler bütçesinden onaylandı. Satın almaya iletildi.');
      }
      
      const onaylaBtn = page.locator('button:has-text("Onayla")').first();
      if (await onaylaBtn.isVisible()) {
        await onaylaBtn.click();
        await page.waitForTimeout(2000);
        await page.screenshot({ path: path.join(OUT_DIR, '08-murat-talep-onaylandi.png') });
      }
    }

    // Form Onaylar sayfası (/form-onaylar)
    console.log('Checking /form-onaylar as Murat...');
    await page.goto(`${BASE_URL}/form-onaylar`, { waitUntil: 'networkidle' }).catch(() => {});
    await page.waitForTimeout(1500);
    await page.screenshot({ path: path.join(OUT_DIR, '09-murat-form-onaylar.png') });

    await logout(page);

    // ==========================================
    // 3. ROL: SATIN ALMA (ZEYNEP KAYA)
    // ==========================================
    console.log('--- 3. ROL: SATIN ALMA (ZEYNEP KAYA) ---');
    await loginAs(page, 'zeynep@musfar.local');

    console.log('Inspecting Satın Alma Kuyruğu...');
    await page.goto(`${BASE_URL}/satin-alma`, { waitUntil: 'networkidle' });
    await page.screenshot({ path: path.join(OUT_DIR, '10-zeynep-satin-alma-kuyrugu.png') });

    // Pazar Araştırması ekranı
    console.log('Inspecting Pazar Araştırması...');
    await page.goto(`${BASE_URL}/satin-alma/pazar-arastirma`, { waitUntil: 'networkidle' });
    await page.screenshot({ path: path.join(OUT_DIR, '11-zeynep-pazar-arastirma-tablo.png') });

    // Pazar araştırması başlatma / modal açma
    const pazarBaslatBtn = page.locator('button:has-text("Pazar Araştırması Başlat"), button:has-text("Formu E-posta ile Gönder")').first();
    if (await pazarBaslatBtn.isVisible()) {
      await pazarBaslatBtn.click();
      await page.waitForTimeout(1000);
      await page.screenshot({ path: path.join(OUT_DIR, '12-zeynep-tedarikci-modal.png') });
      
      // Kapat butonu
      const closeBtn = page.locator('button:has-text("Kapat"), button:has-text("Vazgeç"), [aria-label="Close"]').first();
      if (await closeBtn.isVisible()) {
        await closeBtn.click();
      }
    }

    // Tedarikçi Yönetimi ekranı
    console.log('Inspecting Tedarikçi Yönetimi...');
    await page.goto(`${BASE_URL}/tedarikciler`, { waitUntil: 'networkidle' });
    await page.screenshot({ path: path.join(OUT_DIR, '13-zeynep-tedarikci-yonetimi.png') });

    await logout(page);

    // ==========================================
    // 4. ROL: ADMİN (SELİN KOÇ)
    // ==========================================
    console.log('--- 4. ROL: ADMİN (SELİN KOÇ) ---');
    await loginAs(page, 'selin@musfar.local');

    console.log('Inspecting Admin Talep Listesi...');
    await page.screenshot({ path: path.join(OUT_DIR, '14-selin-admin-talep-listesi.png') });

    // Kullanıcılar sayfası
    console.log('Inspecting Kullanıcılar...');
    await page.goto(`${BASE_URL}/kullanicilar`, { waitUntil: 'networkidle' });
    await page.screenshot({ path: path.join(OUT_DIR, '15-selin-kullanicilar.png') });

    // Çöp Kutusu
    console.log('Inspecting Çöp Kutusu...');
    await page.goto(`${BASE_URL}/cop-kutusu`, { waitUntil: 'networkidle' });
    await page.screenshot({ path: path.join(OUT_DIR, '16-selin-cop-kutusu.png') });

    // 5000 TL+ İkinci Onay kontrolü (Kuyruk / Onaylı talep detayı)
    console.log('Checking second approval...');
    await page.goto(`${BASE_URL}/satin-alma`, { waitUntil: 'networkidle' });
    await page.screenshot({ path: path.join(OUT_DIR, '17-selin-satin-alma-ikinci-onay-bakis.png') });

    console.log('--- ALL TOURS COMPLETED SUCCESSFULLY ---');
  } catch (err) {
    console.error('Test execution error:', err);
  } finally {
    fs.writeFileSync(path.join(OUT_DIR, 'console-logs.txt'), logs.join('\n'));
    await browser.close();
  }
})();
