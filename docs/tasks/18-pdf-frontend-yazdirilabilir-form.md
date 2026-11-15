# Görev 18 - Satın Alma Formu PDF: Frontend Yazdırılabilir Form (Backend PDF'den geçiş)

## Amaç
"PDF indir" ile üretilen formun karşı kuruma gönderilebilir, resmi ve estetik olması. Mevcut backend (OpenPDF/Java) PDF üretimi yerine **frontend tarafında yazdırılabilir HTML form** (`window.print()` / CSS `@media print`, tarayıcının "PDF olarak kaydet" özelliği) kullanılacak.

## Neden frontend?
- Backend OpenPDF şablonu birden fazla turda düzeltildi; hâlâ "ilkel/ucube" görünüyor, Türkçe font/encoding ve yerleşim kontrolü zor.
- Tarayıcı yazdırma motoru HTML/CSS ile tam tipografi, hizalama, tablo/çerçeve ve Türkçe karakter desteği sağlar; bakım ve görsel doğrulama kolaylaşır.
- Kullanıcı talebi: PDF üretimini frontend yapsın.

## Mevcut mekanizma (değişecek/uyarlanacak dosyalar)
- `backend/src/main/java/com/musfar/talep/service/TalepService.java` — `satinAlmaFormuPdfOlustur`, `satinalmaFormuOlustur`, `satinalmaFormuIndir`
- `backend/src/main/java/com/musfar/talep/web/TalepController.java` — `GET /api/talepler/{id}/satinalma-formu-indir`, `POST /api/talepler/{id}/satinalma-formu-olustur`
- `backend/src/main/java/com/musfar/talep/service/DosyaDeposu.java` — PDF kaydet/yükle (ham)
- `backend/src/main/resources/fonts/arial.ttf` — backend PDF fontu
- `frontend/src/api.ts` — `satinalmaFormuIndir` (şu an blob indirme)
- `frontend/src/pages/SatinAlmaPazarArastirma.tsx` — "PDF İndir" / "Satın Alma Formu Oluştur" aksiyonları
- Gerekirse: `frontend/src/App.tsx` (yazdırılabilir rota), yeni sayfa/bileşen, `frontend/src/styles.css`, `frontend/src/types.ts`

## Kapsam ve çözüm

### 1. [P0] Frontend yazdırılabilir satın alma formu
- Satın alma formu verilerini gösterecek **yazdırılabilir görünüm** oluştur (örn. `/talepler/:id/satin-alma-formu` rotası veya yeni pencere/print view bileşeni). Veriler mevcut API/`Talep` ve talep-teklif/tedarikçi bilgilerinden alınmalı.
- "PDF İndir" / "Form görüntüle-yazdır" aksiyonu bu görünümü açıp `window.print()` tetiklemeli (kullanıcı tarayıcıdan "PDF olarak kaydet" seçebilir). Mevcut blob+JSON-parse hatası yaşatmamalı.
- `POST /satinalma-formu-olustur` iş kuralı/durum geçişi korunmalıysa backend çağrısı yapılabilir; ancak PDF dosyası üretimi backend'de zorunlu olmamalı (frontend render yeterli). Tasarım kararı: durum/akış bozulmadan, indirme deneyimi frontend kaynaklı olmalı.

### 2. [P0] Resmi ve estetik form içeriği/yerleşimi
Karşı kuruma gönderilebilir A4 form:
- **Antet/başlık:** "MUSFAR — Satın Alma / Teklif Değerlendirme Formu", belge no (örn. `SAF-{talepId}-{tarih}`), belge/form tarihi, talep no, durum.
- **Talep bilgileri:** talep no, başlık, açıklama, talep eden, birim, kategori, oluşturma tarihi, aciliyet, miktar, tahmini tutar (mevcutsa).
- **Tedarikçi ve teklif:** firma/tedarikçi adı, iletişim, **yetkili kişi/isim** (boşsa "Belirtilmedi"), **teklif fiyatı**, **miktar**, teslim süresi, teklif notu (birden fazla varsa okunaklı tablo).
- **Onay/durum:** form/satın alma durumu, talep onaylayan ve tarihi, amir onay tarihi/notu, red gerekçesi (varsa); boş alanlar tutarlı.
- **İmza alanları:** Hazırlayan (Satın Alma), Onaylayan (Birim Amiri/Yetkili), Karşı Kurum Yetkilisi — ad-soyad/ünvan/imza-kaşe/tarih kutuları.
- **Footer:** oluşturma notu ve sayfa bilgisi (uygunsa).
- Düzen: tablolu/çerçeveli, hizalı, yeterli boşluk, okunaklı tipografi; tutarlar yerel biçimde (TL), tarihler `dd.MM.yyyy` tutarlı. Uzun metin/sayfa kırılımı `@media print` ile kontrollü.
- Türkçe karakterler (ı,İ,ş,Ş,ğ,Ğ,ü,Ü,ö,Ö,ç,Ç) doğru görünmeli.

### 3. [P1] Backend sadeleştirme / uyumluluk
- Backend PDF (OpenPDF) üretimi artık birincil yol değilse: "PDF indir" endpoint'i frontend akışıyla çakışmayacak şekilde uyarlanmalı (gereksiz/bozuk binary üretimi kaldırılabilir veya sadece veri/durum endpoint'i bırakılabilir). Kullanılmayan font/PDF bağımlılığı ve dosya yazma yükü değerlendirilmeli.
- API sözleşmesi ve mevcut akışlar (form oluşturma durumu, amir onay, teklif) bozulmamalı.

### 4. [P1] Kullanıcı geri bildirimi
- Başarılı/başarısız durumda anlaşılır i18n mesaj; ham teknik hata (JSON parse, `%PDF...`) kullanıcıya sızmamalı.
- Yazdırma/önizleme açılamazsa uygun hata bildirimi.

### 5. [P1] 3000/5173 ve Docker
- Kod değişikliği sonrası frontend image/build güncellenmeli ki 3000 (Docker/nginx) eski `api.ts` davranışını göstermesin. Gerekirse `docker compose up -d --build` ile doğrula.

## Kabul kriterleri (AC)
- **AC-1** "PDF İndir" / form yazdırma aksiyonu frontend üzerinden çalışır; JSON parse veya ham teknik hata gösterilmez.
- **AC-2** Yazdırılabilir form resmi ve estetik (A4, tablolu/antetli, imza alanlı) görünümdedir.
- **AC-3** Formda talep, tedarikçi/firma-yetkili, fiyat-miktar-teslim süresi-not, onay/durum ve imza alanları eksiksiz ve okunaklıdır.
- **AC-4** Türkçe karakterler ve tutar/tarih biçimleri doğru görünür.
- **AC-5** Mevcut pazar araştırması akışı (başlat/teklif/form durumu/amir onay) bozulmaz.
- **AC-6** `mvn -f backend -q -DskipTests package`, `mvn -f backend test`, `npm --prefix frontend run build` hatasız.

## Not
- Gerekirse örnek/çıktı PDF'i `docs/feedback/dev/` altına koyulabilir (kullanıcı manuel ekleyebilir); dev görsel referansla şablonu iyileştirebilir.
- Doğrulama için canlı ortamda `ux start` ile form yazdırma/önizleme ve ekran görüntüsü alınmalı.

## Rapor formatı
```
TAMAM / KISMİ / BLOKE
Değişen dosyalar:
PDF/form mekanizması dosya yolu/yolları (frontend/backend):
Çalıştırılan komutlar + sonuç:
Kök neden / düzeltme özeti (madde madde):
Riskler / notlar:
```