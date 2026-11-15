# Görev 14 - UX Prova Düzeltmeleri (Pazar Araştırması + Tedarikçi Yönetimi)

## Amaç
UX prova raporunda (`docs/feedback/ux/2026-11-14-ux-pazar-arastirma.md`) tespit edilen kritik ve yüksek öncelikli arayüz hatalarını düzeltmek.

## Kaynak rapor
`docs/feedback/ux/2026-11-14-ux-pazar-arastirma.md` (ekran görüntüleri aynı klasörde).

## Düzeltilecek bulgular

### 1. [KRİTİK] "Pazar Araştırması Başlat" butonu görünmüyor — `SatinAlmaPazarArastirma.tsx`
- Onaylanan (`ONAYLANDI`) her talep satırında "Pazar Araştırması Başlat" butonu görünür ve tıklanabilir olmalı.
- Tıklama sonrası `TedarikciSecimModal` açılmalı.
- Mevcut kodda buton görünürlük koşulu (eylemGorunur 'baslat' → anaDurum === 'ONAYLANDI') çalışmıyor; düzeltilecek.

### 2. [YÜKSEK] Tedarikçi Yönetimi tablo ve işlem-butonları render sorunu — `TedarikciYonetimi.tsx`
- 5173 (Vite) ve 3000 (Docker/nginx) ikisinde de tablo, "Yeni Tedarikçi Ekle", "Düzenle", "Sil" butonları stabil görünmüyor.
- Tablo kolonları (Ad, Sektör, Yetkili Kişi, İletişim, Aktif/Pasif, İşlemler) düzgün render edilmeli.

### 3. [ORTA] i18n dil seçici 5173'de yok — `App.tsx`, `i18n.ts`, `locales/`
- 3000'de var gibi, 5173'de dil seçici bulunamıyor. TR/EN geçişi her iki ortamda da aynı şekilde çalışmalı.

### 4. [ORTA] Mobil 375px uyumluluğu — `styles.css`, `SatinAlmaPazarArastirma.tsx`, `TedarikciYonetimi.tsx`
- 375px genişlikte tablolar kaydırılabilir veya katıştırılabilir olmalı.
- Önemli eylem butonları (Başlat, Yeni Ekle, Düzenle, Sil) erişilebilir olmalı.

## Bağımlılık
- Görev 13 (Pazar Araştırması) ve görev 13-satinalma-pazar-arastirma2.md (Tedarikçi Yönetimi) tamamlanmış.
- Mevcut testler (89 test) bozulmamalı.

## Teknik kurallar (dev.md)
- Kod yorumu ekleme.
- Yeni Flyway migration'e gerek yok (veri modeli değişmiyor; yalnızca UI düzeltme).
- `mvn -f backend -q -DskipTests package` ve `npm --prefix frontend run build` hatasız olmalı.
- `mvn -f backend test` mevcut testleri bozmamalı (hedef: 89+/89+ PASS).
- TR/EN i18n, 375px mobil.
- Kod içinde sabit kullanıcı metni kalmayacak; tüm metinler `tr.json` / `en.json`.

## Değişecek dosyalar (plan)
- `frontend/src/pages/SatinAlmaPazarArastirma.tsx` (Başlat butonu görünürlük + modal açma)
- `frontend/src/pages/TedarikciYonetimi.tsx` (tablo + işlem-butonları stabil render)
- `frontend/src/App.tsx` (dil seçici 5173'de)
- `frontend/src/i18n.ts` (dil yapılandırması, gerekirse)
- `frontend/src/styles.css` (375px mobil tablo/buton stilleri)
- `frontend/src/locales/tr.json`, `en.json` (gerekirse)

## Kabul kriterleri (AC)
- **AC-1** `/satin-alma/pazar-arastirma` sayfasında, onaylanan (ONAYLANDI) her talep satırında "Pazar Araştırması Başlat" butonu görünür ve tıklanabilir; tıklandığında `TedarikciSecimModal` açılır.
- **AC-2** `/tedarikciler` sayfasında tablo ve "Yeni Tedarikçi Ekle" / "Düzenle" / "Sil" butonları hem 3000'de hem 5173'de stabil render edilir.
- **AC-3** TR/EN dil seçici hem 3000'de hem 5173'de mevcut ve çalışır.
- **AC-4** 375px mobilde tablolar kaydırılabilir/katıştırılabilir; eylem butonları erişilebilir.
- **AC-5** `mvn test` 89+/89+ PASS, `mvn package` + `npm run build` hatasız.
- **AC-6** Mevcut Playwright 62 testi 5173 ve 3000'de bozulmaz.

## Doğrulama komutları
```powershell
mvn -f backend -q -DskipTests package
npm --prefix frontend run build
mvn -f backend test
```

## Rapor formatı (sonunda)
```
TAMAM / KISMİ / BLOKE
Değişen dosyalar:
Çalıştırılan komutlar + sonuç:
Riskler / notlar:
```

Kısa ve net yaz. İş bitince bana rapor döndür.