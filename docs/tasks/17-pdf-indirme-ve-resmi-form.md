# Görev 17 - PDF İndirme Akışı ve Resmi Satın Alma Formu

## Amaç
Satın alma formu PDF'inin canlı ortamda indirilebilmesini sağlamak ve karşı kuruma gönderilebilir, resmi/estetik bir form şablonu üretmek.

## Kaynaklar
- `docs/feedback/ux/2026-11-15-pdf-form-dev-raporu.md` (öncelikli)
- `docs/feedback/ux/2026-11-15-ux-gorev16-dogrulama.md`
- `docs/tasks/16-i18n-ve-pdf-sablonu-duzeltmeleri.md`
- Ekran görüntüleri: `docs/feedback/ux/2026-11-15-pdf-indir-sonrasi-ui.png`, `2026-11-15-pdf-probe-sonuc.json`, `docs/feedback/ux/16-after-pdf-click.png`

## Kapsam ve düzeltmeler

### 1. [P0 / KRİTİK] PDF indirme akışı — JSON parse hatası
- Belirti: "PDF İndir" tıklandığında dosya inmiyor, UI'da `Unexpected token '%', "%PDF-1.4 1"... is not valid JSON` hatası görünüyor (ham teknik hata sızmamalı).
- Backend: `GET /api/talepler/{id}/satinalma-formu-indir` (`backend/src/main/java/com/musfar/talep/web/TalepController.java`) başarılı durumda her zaman geçerli `application/pdf` binary + `Content-Disposition: attachment` döndürmeli; hata durumlarında tutarlı JSON hata gövdesi (`hata`, `hataKodu`) ve uygun HTTP status dönmeli.
- Frontend: `frontend/src/api.ts` (`satinalmaFormuIndir` ve ilgili hata/istek akışı) yanıtı blob/binary olarak işlemeli; PDF/JSON ayrımını `Content-Type` ve gövdeye göre güvenli yapmalı, PDF baytlarını JSON parse etmemeli. 401/403/404/5xx durumlarında kullanıcıya anlaşılır Türkçe/i18n hata mesajı gösterilmeli (ham parse hatası gösterilmemeli).
- `backend/src/main/java/com/musfar/talep/service/TalepService.java` (`satinalmaFormuIndir`, `satinalmaFormuOlustur`) ve `backend/src/main/java/com/musfar/talep/service/DosyaDeposu.java` ile uçtan uca uyumlu olmalı.

### 2. [P0] Türkçe karakter ve font/encoding
- PDF içindeki tüm metinlerde ı, İ, ş, Ş, ğ, Ğ, ü, Ü, ö, Ö, ç, Ç bozulmadan görünmeli ("Satın Alma Formu", bölüm başlıkları, alan etiketleri dahil).
- Ortam yoluna bağımlı olmayan, gömülü (embedded) Unicode/Identity-H destekli TTF font kullan (classpath/proje kaynağından yükleme tercih edilir; bulunamazsa güvenli fallback). Cp1254/Helvetica fallback'ine bağlı bozulma olmamalı.
- Sabit metinler ve etiketler doğru UTF-8 Türkçe karakterlerle yazılmalı.

### 3. [P1] Resmi ve estetik form şablonu
- Hedef: A4, karşı kuruma gönderilebilir kurumsal "Satın Alma / Teklif Değerlendirme Formu".
- Üst/antet blok: kurum adı (MUSFAR), form adı, belge no (`SAF-{talepId}-{yyyyMMdd}` veya mevcut kurala uyumlu), belge/form tarihi, talep no, durum.
- Talep bilgileri: talep no, başlık, açıklama, talep eden, birim, kategori, oluşturma tarihi, aciliyet, miktar, tahmini tutar (mevcut alanlara göre).
- Tedarikçi ve teklif bilgileri: firma/tedarikçi adı, iletişim, **yetkili kişi/isim** (boşsa "Belirtilmedi"), **teklif fiyatı**, **miktar**, teslim süresi, teklif notu (birden fazla tedarikçi/teklif varsa okunaklı satır/tablo).
- Onay/durum bilgileri: form/satın alma durumu, talep onaylayan ve tarihi, amir onay tarihi/notu, red gerekçesi (varsa). Boş alanlar tutarlı placeholder ile gösterilmeli.
- İmza alanları: Hazırlayan (Satın Alma), Onaylayan (Birim Amiri/Yetkili), Karşı Kurum Yetkilisi için ad-soyad/ünvan/imza-kaşe/tarih kutuları.
- Alt bilgi: belge oluşturma notu ve sayfa no (uygunsa).
- Düzen: hizalı tablolar/çerçeveler, yeterli boşluk, okunabilir tipografi (gövde/bold başlık hiyerarşisi), uzun metinlerde taşma/sayfa kırılımı kontrollü. Tutarlar okunaklı biçimde (örn. yerel format + TL), tarihler tutarlı (`dd.MM.yyyy`).
- "İlkel/ucube" düz metin görünümünden uzak, fotokopi/iletişime uygun sade-resmi görünüm.

### 4. [P1] İçerik tamlığı
- Rapor maddeleri doğrulanabilir olmalı: belge no-tarih, talep temel alanları, tedarikçi + iletişim + yetkili kişi, fiyat + miktar + teslim süresi + not, onay tarihi/notu ve imza alanları PDF'te görünür olmalı.

### 5. [P2] Kullanıcı geri bildirimi
- Başarılı indirmede (varsa mevcut bildirim akışına uyumlu) net davranış; başarısızda anlaşılır Türkçe/i18n hata mesajı (teknik detay sızmasın).

## Olası değişen dosyalar
- `backend/src/main/java/com/musfar/talep/service/TalepService.java`
- `backend/src/main/java/com/musfar/talep/web/TalepController.java`
- `backend/src/main/java/com/musfar/talep/service/DosyaDeposu.java`
- `frontend/src/api.ts`
- `frontend/src/pages/SatinAlmaPazarArastirma.tsx` (gerekirse bildirim/hata gösterimi)
- `backend/pom.xml` ve/veya font kaynağı (classpath için) — gerekirse
- `frontend/src/locales/tr.json`, `frontend/src/locales/en.json` (gerekirse hata/bildirim metinleri)

## Teknik kurallar (dev.md / AGENTS)
- Kod yorumu ekleme.
- Mevcut migration değiştirme; yeni migration sadece şema gerekirse.
- `.env` / sırlar commit edilmez, rapora yazılmaz.
- Seed/demo veri korunur. TR/EN.
- Mevcut testleri bozma.

## Kabul kriterleri (AC)
- **AC-1** "PDF İndir" başarılı durumda dosya indirir; UI'da JSON parse/teknik ham hata gösterilmez.
- **AC-2** İndirme endpoint'i başarılı durumda `application/pdf` + attachment döndürür; hata durumları tutarlı ve frontend tarafından düzgün ele alınır.
- **AC-3** PDF resmi, estetik ve okunabilir form düzenindedir (antet/başlık, tablolu bölümler, imza alanları).
- **AC-4** PDF'de belge no/tarih, talep bilgileri, tedarikçi/firma-iletişim-yetkili kişi, fiyat-miktar-teslim süresi-teklif notu, onay/durum bilgileri ve imza alanları yer alır.
- **AC-5** PDF'de Türkçe karakterler bozulmadan görünür; font/encoding güvenli.
- **AC-6** Hata/başarı geri bildirimi kullanıcı dostu (i18n uyumlu).
- **AC-7** `mvn -f backend -q -DskipTests package`, `mvn -f backend test` ve `npm --prefix frontend run build` hatasız (mevcut testler korunur).

## Doğrulama komutları
```powershell
mvn -f backend -q -DskipTests package
mvn -f backend test
npm --prefix frontend run build
```

## Rapor formatı (sonunda)
```
TAMAM / KISMİ / BLOKE
Değişen dosyalar:
PDF mekanizması dosya yolu/yolları:
Çalıştırılan komutlar + sonuç:
Kök neden / düzeltme özeti (madde madde):
Riskler / notlar:
```