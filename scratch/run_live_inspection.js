const path = require('path');
const fs = require('fs');
const { chromium } = require(path.resolve(__dirname, '../frontend/node_modules/@playwright/test'));

const BASE_URL = 'https://www.geomorphosis.online';
const OUT_DIR = path.resolve(__dirname, '../docs/feedback/ekranlar/live');

if (!fs.existsSync(OUT_DIR)) {
  fs.mkdirSync(OUT_DIR, { recursive: true });
}

// Highlight helper
async function highlight(page, selector, text = '') {
  try {
    await page.evaluate(({ sel, msg }) => {
      const el = document.querySelector(sel);
      if (el) {
        el.style.outline = '3px solid #e11d48';
        el.style.outlineOffset = '2px';
        el.style.backgroundColor = 'rgba(225, 29, 72, 0.08)';
        el.style.position = 'relative';
        if (msg) {
          const tag = document.createElement('div');
          tag.innerText = msg;
          tag.style.position = 'absolute';
          tag.style.top = '-28px';
          tag.style.left = '0';
          tag.style.backgroundColor = '#e11d48';
          tag.style.color = '#fff';
          tag.style.fontSize = '12px';
          tag.style.fontWeight = 'bold';
          tag.style.padding = '4px 8px';
          tag.style.borderRadius = '4px';
          tag.style.boxShadow = '0 2px 8px rgba(0,0,0,0.2)';
          tag.style.zIndex = '999999';
          tag.className = 'ux-highlight-tag';
          el.appendChild(tag);
        }
      }
    }, { sel: selector, msg: text });
  } catch (e) {
    console.error(`Highlight failed on ${selector}:`, e.message);
  }
}

async function clearHighlights(page) {
  try {
    await page.evaluate(() => {
      document.querySelectorAll('.ux-highlight-tag').forEach(e => e.remove());
      document.querySelectorAll('*').forEach(el => {
        if (el.style.outline?.includes('#e11d48') || el.style.outline?.includes('rgb(225, 29, 72)')) {
          el.style.outline = '';
          el.style.outlineOffset = '';
        }
        if (el.style.backgroundColor?.includes('225, 29, 72')) el.style.backgroundColor = '';
      });
    });
  } catch (e) {}
}

async function loginAs(page, email, pass = '1234') {
  console.log(`\nLogging in as ${email}...`);
  await page.goto(`${BASE_URL}/giris`, { waitUntil: 'domcontentloaded' });
  await page.waitForTimeout(1000);
  await page.fill('input[type="email"]', email);
  await page.fill('input[type="password"]', pass);
  await page.click('button[type="submit"]');
  await page.waitForTimeout(2500);
}

async function logout(page) {
  console.log('Logging out...');
  try {
    const logoutBtn = page.locator('button.dugme.kucuk.ikincil:has-text("Çıkış"), button:has-text("Çıkış")').first();
    if (await logoutBtn.isVisible()) {
      await logoutBtn.click();
      await page.waitForTimeout(1500);
    }
  } catch (e) {
    console.log('Logout error:', e.message);
  }
}

(async () => {
  const browser = await chromium.launch({
    headless: true,
    args: ['--host-rules=MAP www.geomorphosis.online 153.52.255.89, MAP geomorphosis.online 153.52.255.89']
  });
  const context = await browser.newContext({ viewport: { width: 1400, height: 900 } });
  const page = await context.newPage();

  const logs = [];
  page.on('console', msg => logs.push(`[${msg.type()}] ${msg.text()}`));
  page.on('requestfailed', req => logs.push(`[FAILED REQ] ${req.method()} ${req.url()} - ${req.failure()?.errorText}`));

  let createdTalepId = null;

  try {
    // =========================================================================
    // 1. ROL: ÇALIŞAN (ELİF YILMAZ)
    // =========================================================================
    console.log('\n========================================');
    console.log('1. ROL: ÇALIŞAN (ELİF YILMAZ)');
    console.log('========================================');
    await loginAs(page, 'elif@musfar.local');

    // 1.1 Talep Listesi & Hata Tespiti
    console.log('Elif Talep Listesi inceleniyor...');
    await page.waitForSelector('.talep-karti, .bos-durum, .filtreler', { timeout: 10000 });
    
    // Highlight bug: "Onaylı talep taşınamaz" appears even for rejected requests!
    const rejectedCardNote = page.locator('.talep-karti .tasinamayan-notu:has-text("Onaylı talep taşınamaz"), .talep-karti:has(.durum-reddedildi) .tasinamayan-notu').first();
    if (await rejectedCardNote.isVisible()) {
      await highlight(page, '.talep-karti:has(.durum-reddedildi) .tasinamayan-notu', 'UX HATASI: Reddedilen talepte "Onaylı talep taşınamaz" yazıyor!');
    }
    await page.screenshot({ path: path.join(OUT_DIR, '01-elif-talep-listesi-ve-tasima-hatasi.png') });
    await clearHighlights(page);

    // 1.2 Yeni Talep Formuna Geçiş
    console.log('Yeni Talep formuna gidiliyor...');
    await page.click('a[href="/yeni"]');
    await page.waitForSelector('form.kart-form', { timeout: 10000 });
    await page.screenshot({ path: path.join(OUT_DIR, '02-elif-yeni-talep-bos.png') });

    // 1.3 Form Doğrulama (Validation) Testi
    console.log('Boş form gönderilerek validasyon deneniyor...');
    await page.click('button[type="submit"]');
    await page.waitForTimeout(500);
    await highlight(page, 'form.kart-form span.hata', 'Validasyon Hataları');
    await page.screenshot({ path: path.join(OUT_DIR, '03-elif-yeni-talep-validasyon-hatalari.png') });
    await clearHighlights(page);

    // 1.4 Formu Doldur (5000 TL Üzeri - İkinci Onay tetiklemek için)
    console.log('Form dolduruluyor (7.500 TL > 5.000 TL)...');
    const talepBaslik = `Laboratuvar Kalibrasyon Kiti (${Date.now().toString().slice(-4)})`;
    await page.locator('label.alan:has(span:has-text("Başlık")) input').fill(talepBaslik);
    await page.locator('label.alan:has(span:has-text("Açıklama")) textarea').fill('Kalite kontrol birimi ölçüm hassasiyeti için dijital kumpas ve kalibrasyon mastar seti gereklidir.');
    
    // Kategori
    await page.locator('label.alan:has(span:has-text("Kategori")) select').selectOption({ label: 'IT Ekipmanı' }).catch(async () => {
      await page.locator('label.alan:has(span:has-text("Kategori")) select').selectOption({ index: 1 });
    });

    // Miktar
    await page.locator('label.alan:has(span:has-text("Miktar")) input').fill('2');

    // Aciliyet
    await page.locator('label.alan:has(span:has-text("Aciliyet")) select').selectOption({ label: 'Yüksek' }).catch(async () => {
      await page.locator('label.alan:has(span:has-text("Aciliyet")) select').selectOption({ index: 3 });
    });

    // Tahmini Tutar (7500 TL)
    await page.locator('label.alan:has(span:has-text("Tahmini Tutar")) input').fill('7500');

    // Tedarikçi / Bütçe
    await page.locator('label.alan:has(span:has-text("Tedarikçi")) input').fill('Mitutoyo Kalibrasyon Ltd.');

    // Yorum / Eksik Bilgi
    await page.locator('label.alan:has(span:has-text("Yorum")) textarea').fill('Yıllık ISO denetimi öncesi acil temin edilmesi önerilmektedir.');

    await page.screenshot({ path: path.join(OUT_DIR, '04-elif-yeni-talep-dolu.png') });

    // Gönder
    console.log('Form gönderiliyor...');
    await page.click('button[type="submit"]');
    await page.waitForTimeout(3000);

    // URL'den oluşturulan talep id'sini al
    const currentUrl = page.url();
    const matchId = currentUrl.match(/\/talep\/(\d+)/);
    if (matchId) {
      createdTalepId = Number(matchId[1]);
      console.log(`Yeni talep başarıyla oluşturuldu! ID: ${createdTalepId}`);
    } else {
      console.log('URL /talep/:id formatında değil, güncel URL:', currentUrl);
    }

    await page.screenshot({ path: path.join(OUT_DIR, '05-elif-talep-detay.png') });

    // 1.5 Düzenleme Modalını Dene
    const duzenleBtn = page.locator('button:has-text("Düzenle")');
    if (await duzenleBtn.isVisible()) {
      console.log('Düzenleme modalı açılıyor...');
      await duzenleBtn.click();
      await page.waitForSelector('.talep-duzenleme-dialog', { timeout: 5000 });
      await page.screenshot({ path: path.join(OUT_DIR, '06-elif-talep-duzenle-modal.png') });
      // Modal vazgeç
      await page.click('.talep-duzenleme-dialog button:has-text("Vazgeç")');
      await page.waitForTimeout(500);
    }

    await logout(page);

    // =========================================================================
    // 2. ROL: BİRİM AMİRİ (MURAT DEMİR)
    // =========================================================================
    console.log('\n========================================');
    console.log('2. ROL: BİRİM AMİRİ (MURAT DEMİR)');
    console.log('========================================');
    await loginAs(page, 'murat@musfar.local');

    // 2.1 Amir Listesi ve Rozet
    console.log('Amir listesi inceleniyor...');
    await page.waitForSelector('.ustbar, .filtreler', { timeout: 10000 });
    
    // Highlight menu badge
    const amirBadge = page.locator('.menu-rozet');
    if (await amirBadge.isVisible()) {
      await highlight(page, '.menu-rozet', 'Karar Bekleyen Sayacı');
    }
    await page.screenshot({ path: path.join(OUT_DIR, '07-murat-amir-listesi-badge.png') });
    await clearHighlights(page);

    // 2.2 Oluşturulan Talebe Git
    if (createdTalepId) {
      console.log(`Amir talep detayına gidiyor: /talep/${createdTalepId}`);
      await page.goto(`${BASE_URL}/talep/${createdTalepId}`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#karar-paneli', { timeout: 10000 });
      
      // Highlight karar paneli
      await highlight(page, '#karar-paneli', 'Birim Amiri Karar Paneli');
      await page.screenshot({ path: path.join(OUT_DIR, '08-murat-karar-paneli.png') });
      await clearHighlights(page);

      // 2.3 Red Validasyon Testi (5 karakterden kısa gerekçe)
      console.log('Kısa red gerekçesi test ediliyor...');
      const redTextarea = page.locator('#karar-paneli label:has(span:has-text("Red")) textarea');
      await redTextarea.fill('Yok');
      await page.click('#karar-paneli button:has-text("Reddet")');
      await page.waitForTimeout(500);
      
      // Hata uyarısını highlight et
      await highlight(page, '.uyari-hata', 'Gerekçe < 5 Karakter Uyarısı');
      await page.screenshot({ path: path.join(OUT_DIR, '09-murat-red-validasyon-hatasi.png') });
      await clearHighlights(page);

      // 2.4 Onaylama Akışı
      console.log('Onay notu girilip onay penceresi açılıyor...');
      await redTextarea.fill('');
      const onayTextarea = page.locator('#karar-paneli label:has(span:has-text("Onay")) textarea');
      await onayTextarea.fill('İdari İşler amiri olarak bütçeye uygun bulundu ve onaylandı.');
      await page.click('#karar-paneli button:has-text("Onayla")');
      await page.waitForSelector('.silme-dialog, [role="dialog"]', { timeout: 5000 });
      
      await highlight(page, '.silme-dialog, [role="dialog"]', 'Kritik Onay Doğrulama Penceresi');
      await page.screenshot({ path: path.join(OUT_DIR, '10-murat-onay-onay-dialog.png') });
      await clearHighlights(page);

      // Onayla butonuna bas
      console.log('Modalda onayla tıklanıyor...');
      await page.click('.silme-dialog-aksiyonlari button.dugme:not(.ikincil), .silme-dialog button:has-text("Onayla")');
      await page.waitForTimeout(2500);
      await page.screenshot({ path: path.join(OUT_DIR, '11-murat-talep-onaylandi-detay.png') });
    }

    // 2.5 Form Onay & Yazışmalar Sayfası
    console.log('Amir /form-onaylar sayfasını kontrol ediyor...');
    await page.click('a[href="/form-onaylar"]');
    await page.waitForTimeout(2000);
    await page.screenshot({ path: path.join(OUT_DIR, '12-murat-form-onaylar-sayfasi.png') });

    await logout(page);

    // =========================================================================
    // 3. ROL: SATIN ALMA (ZEYNEP KAYA)
    // =========================================================================
    console.log('\n========================================');
    console.log('3. ROL: SATIN ALMA (ZEYNEP KAYA)');
    console.log('========================================');
    await loginAs(page, 'zeynep@musfar.local');

    // 3.1 Üst Menüde Satın Alma Kuyruğu EKSİKLİĞİ (Kritik UX Hatası)
    console.log('Satın Alma menüsü inceleniyor (Kuyruk bağlantısı kontrolü)...');
    await page.waitForSelector('.ustbar nav.menu', { timeout: 10000 });
    
    // Highlight menü barı: /satin-alma/kuyruk linki yok!
    await highlight(page, '.ustbar nav.menu', 'KRİTİK UX EKSİĞİ: "Satın Alma Kuyruğu" (/satin-alma/kuyruk) menüde YOK!');
    await page.screenshot({ path: path.join(OUT_DIR, '13-zeynep-menu-kuyruk-eksik.png') });
    await clearHighlights(page);

    // 3.2 Satın Alma Kuyruğu Sayfası
    console.log('Satın Alma Kuyruğu doğrudan ziyaret ediliyor (/satin-alma/kuyruk)...');
    await page.goto(`${BASE_URL}/satin-alma/kuyruk`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('.kuyruk-tablo, .bos-durum', { timeout: 10000 });
    
    // 7.500 TL'lik talep ikinci onay beklediği için kuyrukta nasıl görünüyor?
    if (createdTalepId) {
      const kuyrukSatiri = page.locator(`tr:has(a[href="/talep/${createdTalepId}"])`);
      if (await kuyrukSatiri.isVisible()) {
        await highlight(page, `tr:has(a[href="/talep/${createdTalepId}"])`, '₺7.500 Talep: İkinci Onay Bekleniyor Durumu');
      }
    }
    await page.screenshot({ path: path.join(OUT_DIR, '14-zeynep-kuyruk-ikinci-onay-durumu.png') });
    await clearHighlights(page);

    // 3.3 Pazar Araştırması Sayfası
    console.log('Pazar Araştırması sayfası açılıyor (/satin-alma/pazar-arastirma)...');
    await page.goto(`${BASE_URL}/satin-alma/pazar-arastirma`, { waitUntil: 'domcontentloaded' });
    await page.waitForTimeout(2000);
    await page.screenshot({ path: path.join(OUT_DIR, '15-zeynep-pazar-arastirma-liste.png') });

    // Pazar araştırması başlat butonu
    const pazarBaslatBtn = page.locator('button:has-text("Pazar Araştırması Başlat")').first();
    if (await pazarBaslatBtn.isVisible()) {
      console.log('Pazar araştırması başlat tıklanıyor...');
      await pazarBaslatBtn.click();
      await page.waitForSelector('.tedarikci-secim-modal, [role="dialog"]', { timeout: 5000 });
      await highlight(page, '.tedarikci-secim-modal, [role="dialog"]', 'Tedarikçi Seçim Modalı');
      await page.screenshot({ path: path.join(OUT_DIR, '16-zeynep-tedarikci-secim-modal.png') });
      await clearHighlights(page);
      
      // Kapat
      const modalKapat = page.locator('button:has-text("Vazgeç"), button:has-text("Kapat")').first();
      if (await modalKapat.isVisible()) await modalKapat.click();
      await page.waitForTimeout(500);
    }

    // 3.4 Tedarikçi Yönetimi Ekranı
    console.log('Tedarikçi Yönetimi açılıyor (/tedarikciler)...');
    await page.goto(`${BASE_URL}/tedarikciler`, { waitUntil: 'domcontentloaded' });
    await page.waitForTimeout(2000);
    await page.screenshot({ path: path.join(OUT_DIR, '17-zeynep-tedarikci-yonetimi.png') });

    await logout(page);

    // =========================================================================
    // 4. ROL: ADMİN (SELİN KOÇ)
    // =========================================================================
    console.log('\n========================================');
    console.log('4. ROL: ADMİN (SELİN KOÇ)');
    console.log('========================================');
    await loginAs(page, 'selin@musfar.local');

    // 4.1 İkinci Onay Paneli (7.500 TL Talep İçin)
    if (createdTalepId) {
      console.log(`Admin talep detayında ikinci onay kontrolü yapıyor: /talep/${createdTalepId}`);
      await page.goto(`${BASE_URL}/talep/${createdTalepId}`, { waitUntil: 'domcontentloaded' });
      await page.waitForSelector('#ikinci-onay-paneli', { timeout: 10000 });
      
      // Highlight ikinci onay paneli
      await highlight(page, '#ikinci-onay-paneli', 'Admin İkinci Onay Paneli (≥ ₺5.000)');
      await page.screenshot({ path: path.join(OUT_DIR, '18-selin-ikinci-onay-paneli.png') });
      await clearHighlights(page);

      // İkinci onayı ver
      console.log('İkinci onay veriliyor...');
      await page.locator('#ikinci-onay-paneli textarea').fill('Genel Müdürlük ve Admin bütçe onayı verilmiştir.');
      await page.click('#ikinci-onay-paneli button:has-text("İkinci Onay Ver")');
      await page.waitForSelector('.silme-dialog, [role="dialog"]', { timeout: 5000 });
      await page.click('.silme-dialog-aksiyonlari button.dugme:not(.ikincil), .silme-dialog button:has-text("İkinci Onay Ver"), .silme-dialog button:has-text("Onayla")');
      await page.waitForTimeout(2500);
      
      await highlight(page, '.detay-kart:has(h2:has-text("Karar Bilgisi"))', 'İki Aşamalı Onay Bilgileri');
      await page.screenshot({ path: path.join(OUT_DIR, '19-selin-ikinci-onay-tamamlandi.png') });
      await clearHighlights(page);
    }

    // 4.2 Kuyruk Kontrolü (İkinci Onay Sonrası)
    console.log('Admin Satın Alma Kuyruğunu kontrol ediyor...');
    await page.goto(`${BASE_URL}/satin-alma/kuyruk`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('.kuyruk-tablo', { timeout: 10000 });
    if (createdTalepId) {
      const kuyrukSatiri = page.locator(`tr:has(a[href="/talep/${createdTalepId}"])`);
      if (await kuyrukSatiri.isVisible()) {
        await highlight(page, `tr:has(a[href="/talep/${createdTalepId}"])`, 'İkinci Onay Tamamlandı -> Satın Alınabilir');
      }
    }
    await page.screenshot({ path: path.join(OUT_DIR, '20-selin-kuyruk-onay-tamam.png') });
    await clearHighlights(page);

    // 4.3 Kullanıcı Yönetimi
    console.log('Admin Kullanıcılar sayfasını inceliyor (/yonetim/kullanicilar)...');
    await page.goto(`${BASE_URL}/yonetim/kullanicilar`, { waitUntil: 'domcontentloaded' });
    await page.waitForTimeout(2000);
    await page.screenshot({ path: path.join(OUT_DIR, '21-selin-kullanici-yonetimi.png') });

    // 4.4 Çöp Kutusu ve Güvenlik/UX İncelemesi
    console.log('Admin Çöp Kutusunu inceliyor (/cop-kutusu)...');
    await page.goto(`${BASE_URL}/cop-kutusu`, { waitUntil: 'domcontentloaded' });
    await page.waitForTimeout(2000);
    
    // Check if "Hepsini Kalıcı Sil" exists and highlight dangerous placement
    const hepsiSilBtn = page.locator('button:has-text("Tümünü"), button:has-text("Kalıcı")').first();
    if (await hepsiSilBtn.isVisible()) {
      await highlight(page, 'button:has-text("Tümünü"), button:has-text("Kalıcı")', 'DİKKAT: Tehlikeli Toplu Silme Butonu');
    }
    await page.screenshot({ path: path.join(OUT_DIR, '22-selin-cop-kutusu.png') });
    await clearHighlights(page);

    console.log('\n========================================');
    console.log('TÜM 4 ROLÜN CANLI SİSTEM İNCELEMESİ TAMAMLANDI!');
    console.log('========================================');

  } catch (err) {
    console.error('Hata oluştu:', err);
    await page.screenshot({ path: path.join(OUT_DIR, 'hata-ekrani.png') });
  } finally {
    fs.writeFileSync(path.join(OUT_DIR, 'console-logs.txt'), logs.join('\n'));
    await browser.close();
  }
})();
