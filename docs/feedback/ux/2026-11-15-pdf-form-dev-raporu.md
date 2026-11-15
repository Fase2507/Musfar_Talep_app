# Satın Alma Formu PDF — UX/Canlı Prova ve @dev Düzeltme Raporu

- **Tarih:** 2026-11-15
- **Persona/rol:** Zeynep Kaya (SATIN_ALMA, `zeynep@musfar.local` / `1234`)
- **Ortam:** Frontend http://localhost:3000 (Docker/nginx, erişilebilir), http://localhost:5173 (erişilebilir), Backend http://localhost:8081/api (erişilebilir)
- **Yöntem:** Playwright (Chromium, headless) ile canlı prova + ekran görüntüsü; mevcut repo kanıtlarıyla çapraz kontrol. **Kod değiştirilmedi.**

## 1) Özet
- **PDF indirilebilir mi?** **Hayır (kritik bloklayıcı).** `/satin-alma/pazar-arastirma` sayfasında "PDF İndir" butonları görünüyor ancak tıklanınca dosya inmiyor; bunun yerine ekranda teknik hata gösteriliyor.
- **Genel kalite:** **Değerlendirilemedi (PDF açılamadı/indirilmedi).** Bu nedenle karşı kuruma gönderilecek resmi/estetik uygunluk, içerik tamlığı ve PDF içi Türkçe karakterler gerçek çıktı üzerinden doğrulanamadı. Kod tarafındaki PDF üretim şablonu incelendiğinde biçimlendirme/encoding riskleri tespit edildi (bkz. Bölüm 4-5).
- **İlgili akış durumu:** "Satın Alma Formu Oluştur" bildirimi görülebiliyor; ancak oluşturulan formun indirilmesi başarısız.

## 2) Ekran görüntüsü ve kanıt dosyaları (`docs/feedback/ux/`)
### Bu tur (2026-11-15 PDF odaklı probe)
- `2026-11-15-pdf-giris.png` — giriş ekranı (3000).
- `2026-11-15-pdf-sonrasi-giris.png` — Zeynep ile giriş sonrası.
- `2026-11-15-pdf-pazar-liste.png` — Pazar Araştırması listesi, "PDF İndir" butonları görünür.
- `2026-11-15-pdf-indir-oncesi-ui.png` — "PDF İndir" tıklaması öncesi UI durumu.
- `2026-11-15-pdf-indir-sonrasi-ui.png` — "PDF İndir" sonrası UI; sayfada hata uyarısı görünür.
- `2026-11-15-pdf-probe-sonuc.json` — otomasyon sonucu (adımlar, hata, gövde özeti).

### Önceki doğrulama turundan ilişkili kanıtlar (aynı akış)
- `16-pazar-arastirma-zeynep.png` — Pazar Araştırması sayfası genel görünüm.
- `16-pazar-initial-list.png` — liste ve aksiyon butonları.
- `16-pazar-action-attempt.png` — aksiyon denemesi.
- `16-after-pdf-click.png` — PDF tıklaması sonrası görünen hata.
- `16-form-olustur-sonrasi.png` — "Satın alma formu oluşturuldu" bildirimi.
- `16-all.json`, `downloads-16/` (boş) — indirme gerçekleşmediğine dair kayıt.

## 3) Tespit edilen hatalar/eksikler (kanıtla)

### 3.1 [Kritik / Akışı engelliyor] PDF indirilmiyor, kullanıcıya teknik JSON parse hatası gösteriliyor
- **Beklenen:** "PDF İndir" tıklandığında tarayıcı `application/pdf` dosyasını indirir; hata varsa kullanıcı dostu Türkçe mesaj gösterilir.
- **Gerçekleşen:** Dosya indirilmedi (download event oluşmadı). Sayfada uyarı olarak şu teknik metin gösterildi:
  - `Unexpected token '%', "%PDF-1.4 1"... is not valid JSON`
- **Kanıt:** `2026-11-15-pdf-indir-sonrasi-ui.png`, `2026-11-15-pdf-probe-sonuc.json` (`errors[0].step = "download-wait"`, timeout; `alerts: ["Unexpected token '%', \"%PDF-1.4 1\"... is not valid JSON"]`, `download: null`), önceki tur `16-after-pdf-click.png`.
- **Etkisi:** Karşı kuruma gönderilecek resmi form üretilemiyor/paylaşılamıyor.
- **Muhtemel kök neden ipuçları (kod incelemesi, kanıt değil):**
  - Frontend `frontend/src/api.ts` içinde `satinalmaFormuIndir` blob+Content-Type kontrolü ve JSON fallback yapıyor; ancak genel `istek`/`hataBilgisi` akışları veya çağrı sırasında yanıtın JSON gibi ele alınması (ör. interceptor/başlık/yanlış endpoint kullanımı senaryosu) veya backend'in hata/başarı durumunda beklenmeyen gövde döndürmesi bu hatayı üretebilir.
  - Backend `TalepController#satinalmaFormuIndir` (`GET /api/talepler/{id}/satinalma-formu-indir`) 200 durumda `Content-Type: application/pdf` ve `Content-Disposition: attachment` ile `Resource` döndürüyor; 401/404/hata durumları muhtemelen JSON `ApiException` gövdesi dönüyor. Hatanın "%PDF..." içermesi, PDF baytlarının istemci tarafında metin/JSON parse yoluna girdiğini düşündürüyor.
  - **@dev aksiyonu:** Ağ yanıtını (status, Content-Type, gövde ilk baytlar) doğrulayın; indirme uç noktasının her durumda binary PDF veya tutarlı JSON hata döndürdüğünden ve frontend'in bunu blob olarak işlediğinden emin olun. Hata mesajını kullanıcıya `hata.*` i18n anahtarıyla Türkçe gösterin (ham parse hatası asla sızmamalı).

### 3.2 [Kritik / İçerik doğrulanamadı] PDF şablonu ve içerik resmi/estetik uygunluk açısından onaylanamadı
- **Beklenen:** Karşı kuruma gönderilebilecek, düzenli, kurumsal görünümlü PDF; istenen tüm alanlar eksiksiz ve okunaklı.
- **Gerçekleşen:** İndirme başarısız olduğu için PDF içeriği görsel olarak doğrulanamadı.
- **Kanıt:** `downloads-16/` boş, `2026-11-15-pdf-probe-sonuc.json` `download: null`.
- **Doğrulanamayan maddeler:** Belge başlığı ve belge no/tarih düzeni; talep no, başlık, açıklama, birim, kategori, talep eden, oluşturma tarihi, aciliyet, miktar, tahmini tutar; tedarikçi/firma adı, iletişim, **yetkili kişi/isim**; teklif **fiyatı**, **miktar**, teslim süresi, teklif notu; form/onay durumu, amir onay tarihi/notu; imza/onay alanlarının görünümü ve yerleşimi; PDF içi Türkçe karakterlerin doğruluğu.

### 3.3 [Yüksek / Risk] PDF üretiminde Türkçe karakter ve tipografi bozulma riski (kod gözlemi)
- **Beklenen:** ı,İ,ş,Ş,ğ,Ğ,ü,Ü,ö,Ö,ç,Ç karakterleri PDF'te doğru görünmeli; kurumsal okunaklı font.
- **Gözlem:** `TalepService#satinAlmaFormuPdfOlustur` ve yardımcıları OpenPDF/Lowagie kullanıyor; `pdfFont` önce Windows/DejaVu TTF dosya yollarını deniyor, bulamazsa `BaseFont.HELVETICA` + `"Cp1254"` + `EMBEDDED` fallback yapıyor, o da olmazsa standart Helvetica'ya düşüyor. Docker/Linux ortamında TTF yolu bulunamazsa Cp1254/Helvetica fallback Türkçe karakterleri (özellikle İ/ı/ş/ğ) bozabilir. Kaynakta bazı metin sabitleri encoding açısından bozuk görünüyor (örn. "Sat��n Alma...", "B��LG��LER��", "Kar�Y��") — derleme/locale bağlı olarak PDF'e yanlış karakter basılabilir.
- **Kanıt:** Kod incelemesi `backend/src/main/java/com/musfar/talep/service/TalepService.java` (satinAlmaFormuPdfOlustur/pdfFont/bolum başlıkları), `backend/src/main/java/com/musfar/talep/service/DosyaDeposu.java` (pdf uzantı/içerik türü desteği mevcut). *Canlı PDF doğrulaması yapılamadı.*
- **@dev aksiyonu:** PDF fontunu Unicode/Identity-H destekleyen, gömülü (embedded) bir TTF ile garanti altına alın (projeye font dosyası ekleyip classpath'ten yüklemek tercih edilir; ortam yoluna bağımlı olmayın). Tüm sabit metinleri doğru UTF-8 Türkçe karakterlerle yazın ve üretilen PDF'i TR karakter setiyle görsel doğrulayın.

### 3.4 [Orta / Estetik-risk] Şablon yerleşimi "resmi form" beklentisine göre iyileştirilmeli (kod gözlemi, canlı doğrulanamadı)
- **Gözlem:** Mevcut şablon üst başlık tablosu (MUSFAR + belge no/tarih/talep no), 3 bölüm (Talep Bilgileri, Tedarikçi/Firma ve Teklif Bilgileri, Onay/Durum Bilgileri) ve 3'lü imza alanı içeriyor; alanların çoğu kapsanmış durumda. Ancak:
  - Kurumsal kimlik öğeleri (logo, sabit adres/iletişim/ünvan alanı, "Konu/İlgili" satırı) yok; başlık hiyerarşisi ve boşluklar yoğun tablolu yapıda "sistem çıktısı" hissi verebilir.
  - Tutar gösterimi `tutarPdf` ile ham `toPlainString() + " TL"` (binlik ayraç/yerel biçim yok) — okunabilirlik/resmiyet zayıf.
  - `Düzenleme Tarihi` günün tarihi; talep oluşturma tarihi ayrıca var — karşı kurum için "Form Tarihi/Belge Tarihi" net ayrılmalı.
  - Birden fazla tedarikçi satırı destekleniyor ancak çoklu firma/teklif karşılaştırması için ayrı teklif satırları/tablosu yerine tekrar eden bilgi blokları var; seçilen/kazanan tedarikçi vurgusu belirsiz olabilir.
  - İmza alanları mevcut ama "Kaşe" ve "Görev/Ünvan" alanları kısmen sınırlı; sayfa taşması/uzun açıklama durumunda sayfa sonu kontrolü belirsiz.
- **Kanıt:** Kod incelemesi `TalepService#satinAlmaFormuPdfOlustur`; canlı görsel yok.

## 4) "Daha uygun form tipi" önerisi (karşı kuruma gönderilebilir, dev için uygulanabilir)

**Hedef:** A4, tek/iki sayfa, kurumsal antetli, net tablo düzeni, imzalı resmi teklif değerlendirme/satın alma formu.

### 4.1 Sayfa ve tipografi
- **Sayfa:** A4 dikey, kenar boşlukları ~20 mm (üst/alt 18-22 mm). Uzun açıklama/notlarda otomatik yeni sayfa; üst bilgi (belge no/tarih) isteğe bağlı tekrar.
- **Font:** Gömülü Unicode TTF (örn. DejaVu Sans veya Noto Sans) — normal/bold; gövde 9-10 pt, bölüm başlığı 10-11 pt bold, ana başlık 14-16 pt bold. Satır aralığı 1.2-1.35.
- **Renk/çizgi:** Siyah-gri tonlar (resmi çıktı/fotokopi uyumu), başlık satırlarında çok açık gri arka plan (#F2F4F7 benzeri), ince 0.5 pt çerçeveler; gereksiz koyu bloklardan kaçının.

### 4.2 Yerleşim ve bölümler (önerilen şablon)
1. **Antet / Üst blok (tam genişlik tablo, 2 sütun):**
   - Sol: Kurum adı "MUSFAR" (ve varsa logo placeholder), belge türü **"SATIN ALMA / TEKLİF DEĞERLENDİRME FORMU"**, alt satır "Karşı Kurum Bilgilendirme ve Onay Formu".
   - Sağ (etiket:değer): **Belge No** (`SAF-{talepId}-{yyyyMMdd}`), **Belge/Form Tarihi**, **Talep No**, **Durum**.
2. **Talep Bilgileri bölümü** (etiketli 4 kolonlu ızgara tablo):
   - Satır: `Talep Başlığı` (2 kolon geniş) | `Oluşturma Tarihi`
   - Satır: `Talep Eden` | `Birim` | `Kategori` | `Aciliyet`
   - Satır: `Miktar` | `Tahmini Tutar (TL)` | `Talep Durumu` | (boş/gerekirse)
   - Satır (tam genişlik): `Açıklama / İhtiyaç Detayı` (çok satırlı alan, min yükseklik)
3. **Tedarikçi ve Teklif Bilgileri bölümü:**
   - **Tedarikçi/Firma kartı veya tablo** (seçilen/kazanan firmayı üstte veya işaretli göster): `Firma Adı`, `Yetkili Kişi/İsim` (zorunlu görünür), `İletişim Bilgisi (tel/e-posta/adres)`.
   - **Teklif özet tablosu** (sütunlar): `Firma` | `Yetkili` | `Teklif Fiyatı (TL)` | `Miktar` | `Teslim Süresi` | `Teklif Notu` (birden fazla teklif varsa satır satır; tek teklif varsa tek satır + geniş not alanı).
   - Tutarlar yerel biçimde: `1.450,00 TL` (binlik nokta, ondalık virgül) — sağa hizalı.
4. **Onay ve Süreç Bilgileri bölümü:**
   - `Form/Satın Alma Durumu`, `Talep Onaylayan` ve `Onay Tarihi`, `Amir Onay Tarihi`, `Amir Onay/Red Notu`, `Red Gerekçesi` (varsa). Boş alanlar "-" yerine "Belirtilmedi" veya boş çizgi değil, tutarlı "-" ile gösterilebilir ama etiket hep görünür olmalı.
5. **İmza/Onay alanları** (alt, 3 eşit kutu, yeterli yükseklik ~28-35 mm):
   - **Hazırlayan (Satın Alma):** Ad Soyad / Ünvan — İmza — Tarih
   - **Onaylayan (Birim Amiri / Yetkili):** Ad Soyad / Ünvan — İmza — Tarih
   - **Karşı Kurum Yetkilisi:** Firma / Ad Soyad / Ünvan — İmza / Kaşe — Tarih
   - Kutular arası boşluk ve iç padding ile yazı alanı bırakın.
6. **Alt bilgi (footer):** `Bu belge {talepId} numaralı talep için sistem üzerinden {oluşturmaZamanı} tarihinde oluşturulmuştur.` + sayfa no (örn. `1/1`).

### 4.3 Alan eşleme ve gösterim kuralları (netleştirme)
- **Tedarikçi yetkili kişi/isim:** Her firma için ayrı alan olarak mutlaka gösterilmeli (`yetkiliKisi`; boşsa "Belirtilmedi" yazılmalı, tamamen gizlenmemeli).
- **Fiyat ve miktar:** Teklif fiyatı ve talep/teklif miktarı ayrı sütun/etiket; para birimi "TL" açık yazılmalı.
- **Tarih/saat:** `dd.MM.yyyy` (ve gerekirse `HH:mm`) tutarlı format.
- **Null/boş:** Tutarlı placeholder (`-` veya `Belirtilmedi`) — aynı belgede karışık kullanım olmasın.
- **Uzun metin:** Açıklama/not alanları wrap + hücre yüksekliği genişlesin; taşma halinde yeni sayfa.

### 4.4 Kabul için önerilen hızlı kontrol (dev sonrası)
- 3000 ve 5173'te Zeynep ile PDF indirme: dosya iner, uzantı `.pdf`, açılır, hata mesajı yok.
- PDF içi: TR karakterler doğru; belge no/tarih, talep alanları, tedarikçi + yetkili kişi, fiyat+miktar+teslim süresi+not, form/onay durumu ve tarih/not, 3 imza alanı eksiksiz.
- Mobil/masaüstü UI: "PDF İndir" sonrası başarı/başarısızlık bildirimi kullanıcı dostu Türkçe.

## 5) Ek gözlemler (aynı sayfa, bağlam)
- 2026-11-15 probe sırasında "Pazar Araştırması" sayfasında 5 "PDF İndir" butonu tespit edildi; hata uyarısı liste üstünde gösterildi. Önceki tur kanıtlarında modal buton erişilebilirliği ve mobil yatay taşma sorunları da raporlanmıştı (`16-*`, `2026-11-15-ux-gorev16-dogrulama.md`) — bu raporun odağı PDF olmakla birlikte yeniden testte birlikte doğrulanmalı.

## 6) @dev için önceliklendirilmiş yapılacaklar
1. **[P0] İndirme akışını düzelt:** `GET /api/talepler/{id}/satinalma-formu-indir` yanıtını ve frontend `satinalmaFormuIndir`/hata yönetimini uyumlu hale getir; PDF binary indirilsin, teknik parse hatası kullanıcıya gösterilmesin.
2. **[P0] PDF Türkçe/encoding ve fontu güvenceye al:** Gömülü Unicode font + doğru UTF-8 metin sabitleri; üretilen PDF'te TR karakter doğrulaması.
3. **[P1] Şablonu resmi/estetik forma yükselt:** Bölüm 4'teki antet, bölümlü tablo, tedarikçi-yetkili-teklif alanları, tutar biçimi, imza/kaşe alanları ve footer düzenini uygula.
4. **[P1] İçerik tamlığı:** Belge no/tarih, talep eden/oluşturma tarihi/aciliyet/tahmini tutar, seçili tedarikçi iletişim + yetkili kişi, miktar+fiyat+teslim süresi, onay tarihi/notu alanlarının PDF'te görünür olduğundan emin ol.
5. **[P2] Hata/başarı geri bildirimi:** Başarılı indirmede net bildirim, başarısızda anlaşılır Türkçe mesaj ve tekrar deneme imkanı.

---
*Bu rapor yalnızca canlı gözlem, ekran görüntüsü ve kod incelemesine dayanır; PDF çıktısı indirilemediği için görsel şablon onayı yapılamamıştır.*
