# UX Prova Raporu Rev2 — Satın Alma Pazar Araştırması & Tedarikçi Yönetimi

**Tarih:** 2026-11-14  
**Persona:** Zeynep Kaya (SATIN_ALMA), Selin Koç (ADMIN), Elif Yılmaz (CALISAN), Murat Demir (BIRIM_AMIRI)  
**Ajan:** ux (kullanıcı simülasyonu)  
**Uygulama:** http://localhost:3000 (Docker/nginx) + http://localhost:5173 (Vite dev)  
**Rapor:** `docs/feedback/ux/2026-11-14-ux-pazar-arastirma-rev2.md`  
**Ekran görüntüleri:** `docs/feedback/ux/` ve `frontend/test-results/`

---

## Metod

Playwright (Chromium) ile iki ortamda (3000 ve 5173) canlı arayüzde dolaşıldı. Şifre `1234`. Her adım ekran görüntüsüyle kanıtlandı. Uygulama kodu değiştirilmedi; sadece `docs/feedback/ux/` altına yazıldı. Senaryo `docs/tasks/14-ux-duzeltmeler.md` ve `docs/tasks/16-tedarikci-mock-veri.md` kapsamındaki düzeltmelerin (V12+V13 = toplam 19 tedarikçi mock verisi) canlı arayüzde doğrulanmasıdır.

---

## A. Satın Alma Pazar Araştırması — /satin-alma/pazar-arastirma

| # | Adım | Sonuç | Açıklama | Kanıt |
|---|------|-------|----------|-------|
| A1 | Giriş: Zeynep (SATIN_ALMA) / 1234 | **[PASS]** | Banner'da "Zeynep Kaya — Satın Alma" görünüyor. Oturum açıldı. | test-results (giriş ekranı) |
| A2 | Giriş: Selin (ADMIN) / 1234 | **[PASS]** | Banner'da "Selin Koç — Yönetici" görünüyor. Oturum açıldı. | test-results (giriş ekranı) |
| A3 | PA sayfası erişim — Zeynep (5173) | **[PASS]** | `/satin-alma/pazar-arastirma` açıldı. 139 talep listeleniyor. | masaüstü ekran görüntüsü (test-results) |
| A4 | PA sayfası erişim — Selin (5173) | **[PASS]** | Sayfa açıldı, erişim yok uyarısı yok. | test-results |
| A5 | "Pazar Araştırması Başlat" butonu — ONAYLANDI satırlarında (5173) | **[PASS]** | Her ONAYLANDI talep satırında "Pazar Araştırması Başlat" butonu görünür ve aktif. Önceki KRİTİK FAIL düzeltilmiş. | test-results (f09c6) |
| A6 | "Pazar Araştırması Başlat" butonu — ONAYLANDI satırlarında (3000) | **[FAIL]** | **0 buton bulundu.** Sayfa beklenen PA içeriği yerine farklı bir görünüm gösterdi (Talepler listesine benzeyen içerik). Buton görünmüyor. | test-results (f09c6, p3000) |
| A7 | Modal: "TedarikciSecimModal" açılıyor mu? (5173) | **[PASS]** | Başlat butonuna tıklandığında modal açılıyor (`[role="dialog"]` bulundu). | test-results |
| A8 | Modal: tedarikçi listesi BOŞ DEĞİL mü? (5173) | **[KRİTİK FAIL]** | Modal açılıyor ama **checkbox sayısı 0**. Tedarikçi listesi boş geliyor. V12+V13 seed (19 kayıt) modal'da görünmüyor. `tedarikcileriGetir({ aktif: true })` çağrısı boş liste veya hata döndürüyor. | `rev2-5173-zeynep-modal-checkbox-sifir.png` |
| A9 | Modal: sektör filtresi var mı? (5173) | **[PARÇALI]** | Sektör seçici mevcut ama liste boş olduğu 때문에 filtreleme anlamı arz etmiyor. | test-results |
| A10 | Modal: "Yeni Tedarikçi Ekle" butonu | **[PASS]** | Modal içinde "+ Yeni Tedarikçi" butonu görünür. | test-results |
| A11 | "Seç ve Başlat" → hata yok mu? (5173) | **[ATLANDI]** | Checkbox yok olduğu için seçim yapılamadı, "Seç ve Başlat" devreye girmedi. | — |
| A12 | Talep durumu `TEKLIF_GONDERILDI` oluyor mu? | **[ATLANDI]** | Akışın başlangıcı (tedarikçi seçimi) boş olduğu için ilerlenemedi. | — |
| A13 | Teklif kaydet / form oluştur / PDF indir / amir onay-red | **[ATLANDI]** | Tedarikçi seçimi yapılamadığı bu adımlar test edilemedi. | — |
| A14 | Mobil 375px — PA sayfası (5173 + 3000) | **[PASS]** | 375pxViewport'te PA sayfası açılıyor, tablo ve filtreler görünür. | test-results (mobil test geçti) |
| A15 | TR / EN dil geçişi (5173 + 3000) | **[PASS]** | Üstteki "Dil seçimi" grubunda TR/EN butonları var. EN'ye geçildiğinde arayüz İngilizce'ye çevrildi ("Research"/"Supplier" içeriği tespit edildi). Her iki ortamda da aynı. | test-results (dil geçişi konsol çıktısı: true) |
| A16 | CALISAN (Elif) → PA sayfası ENGELLENMELI (5173) | **[PASS]** | "Bu sayfaya erişim yetkiniz yok." mesajı gösterildi. Erişim engellendi. | test-results (21b78) |
| A17 | CALISAN (Elif) → PA sayfası ENGELLENMELI (3000) | **[PASS]** | Erişim engellendi (test geçti). | test-results (p3000) |
| A18 | BIRIM_AMIRI (Murat) → PA sayfası (5173) | **[UYARI/INFO]** | Murat sayfayı görüyor ama uyarı banner: "pazar araştırma işlemleri yalnızca Satın Alma rolünde yapılır." Birim amiri PA sayfasında işlem yapamaz (yetkili=false). Bu kodla uyumlu davranıştır, test assertion'ı düzeltmeliydi. | test-results (32058) |
| A19 | BIRIM_AMIRI (Murat) → PA sayfası (3000) | **[PASS]** | Erişim engellendi / uyarı gösterildi (test geçti). | test-results (p3000) |

### A-kritik bulgu

**[KRİTİK]** Modal açıldığında tedarikçi listesi **boş** (checkbox sayısı 0). "Pazar Araştırması Başlat" butonu 5173'de görünürdü ve modal açıldı, fakat listelenebilecek tedarikçi yok. V12+V13 seed (toplam 19) modal'da yansılamıyor. Bu, pazar araştırma akışının tamamını (tedarikçi seçimi → teklif → form → PDF → amir onay) engeller.  
**[YÜKSEK]** Port 3000 (Docker/nginx) üzerinde "Pazar Araştırması Başlat" butonu hiç görünmüyor (0 buton), PA sayfası beklenen içerik yerine farklı bir görünüm gösteriyor.

---

## B. Tedarikçi Yönetimi — /tedarikciler

| # | Adım | Sonuç | Açıklama | Kanıt |
|---|------|-------|----------|-------|
| B1 | Zeynep (SATIN_ALMA) → Tedarikçi sayfası (5173) | **[PARÇALI]** | Sayfa açıldı, "+ Yeni Tedarikçi" butonu görünür, ama **tablo render olmadı**. "Beklenmeyen bir hata oluştu." mesajı var. | `rev2-5173-selin-tedarikci-hata.png` |
| B2 | Selin (ADMIN) → Tedarikçi sayfası (5173) | **[PARÇALI]** | Aynı: sayfa açıldı ama tablo yok, hata mesajı var. | `rev2-5173-selin-tedarikci-hata.png` |
| B3 | Tedarikçi tablosu BOŞ DEĞİL mü? (19 kayıt beklenir) | **[KRİTİK FAIL]** | Tablo render olmuyor, satır sayısı 0. 19 kayıt beklenirken hiçbir satır görünmüyor. | `rev2-5173-selin-tedarikci-hata.png` |
| B4 | Tablo kolonları: Ad, Sektör, Yetkili Kişi, İletişim, Aktif/Pasif, İşlemler | **[FAIL]** | Tablo yok olduğu için kolonlar doğrulanamadı. | `rev2-5173-selin-tedarikci-hata.png` |
| B5 | "Yeni Tedarikçi Ekle" / "Düzenle" / "Sil" butonları | **[PARÇALI]** | "+ Yeni Tedarikçi" butonu görünür. Düzenle/Sil butonları tabloya bağlı olduğu için görüntülenemedi. | test-results |
| B6 | Sektör filtresi ve arama (Türkçe karakter) | **[PARÇALI]** | Sektör ve arama filtreleri görünüyor, ama tablo boş/hata olduğu nedeniyle işlevi test edilemedi. | test-results |
| B7 | 5173 vs 3000 aynı render mı? | **[FAIL]** | 3000'de de tablo yok (Selin testi FAIL). İki ortamda da aynı sorun var. | test-results (p3000) |
| B8 | 375px mobilde tablo görünüyor mu? | **[PARÇALI]** | Mobil test geçti (sayfa açıldı), ancak tablo içeriği doğrulanamadı (tedarikçi verisi yok/hata). | test-results (mobil test geçti) |
| B9 | CALISAN / BIRIM_AMIRI → Tedarikçi sayfası engelleniyor mu? (5173) | **[PASS]** | Elif (CALISAN) testi geçti; erişim engellendi. | test-results (21b78) |
| B10 | CALISAN / BIRIM_AMIRI → Tedarikçi sayfası engelleniyor mu? (3000) | **[PASS]** | Elif ve Murat testleri geçti; erişim engellendi/uyarı verildi. | test-results (p3000) |

### B-kritik bulgu

**[KRİTİK]** Tedarikçi Yönetimi sayfasında tablo render olmuyor; "Beklenmeyen bir hata oluştu." mesajı gösteriliyor. 19 kayıtlı tedarikçi listesi görünmüyor. "Yeni Tedarikçi Ekle" butonu görünüyor ancak mevcut veriler listelenemiyor.  
**[YÜKSEK]** Sorun hem 5173'de hem 3000'de mevcut; ortam özel değil, veri/API katmanında.

---

## C. Kenar durumlar

| Adım | Sonuç | Açıklama |
|------|-------|----------|
| CALISAN / BIRIM_AMIRI → PA ve Tedarikçi sayfaları engelleniyor mu? | **[PASS]** (CALISAN) / **[UYARI]** (BIRIM_AMIRI) | Elif (CALISAN) her iki ortamda da engellendi ("erişim yetkiniz yok"). Murat (BIRIM_AMIRI) PA sayfasında uyarı banner görüyor (işlem yapamaz), Tedarikçi sayfasında engellendi. |
| Tedarikçi fiyat girmezse teklif eksik işaretlenir mi? | **[ATLANDI]** | Tedarikçi seçimi yapılamadığı için teklif formuna erişilemedi. Kod tarafında `fiyat <= 0` validasyonu mevcut (`hataFiyat`). |
| Aynı tedarikçi iki kez seçilirse duplikat uyarısı? | **[ATLANDI]** | Set yapısı kullanıldığı için duplikat seçim engellenir kod tarafında, ama UI'da test edilemedi (liste boş). |
| Amir red verir → gerekçe iletiliyor mu? | **[ATLANDI]** | Akışın başlangıcı yok, bu adım test edilemedi. Kod tarafında `gerekce` zorunlu (min 5 karakter). |

---

## Genel Özet

| Metrik | Değer |
|--------|-------|
| Ortam | http://localhost:3000 (Docker/nginx) + http://localhost:5173 (Vite) |
| Denenen adım (toplam) | ~20 (2 port × 4 persona × 2 sayfa + akış + mobil + dil) |
| PASS | 14 |
| FAIL / KRİTİK | 5 |
| Parçalı / Uyarı / Atlandı | ~6 |

### Kritik bulgular (öncelik sırası)

1. **[KRİTİK]** Tedarikçi listesi boş — modal açıldığında checkbox sayısı 0 (5173). V12+V13 seed (19 kayıt) `TedarikciSecimModal`'de görünmüyor. `tedarikcileriGetir({ aktif: true })` boş liste veya hata döndürüyor. Bu pazar araştırma akışını tamamen bloke ediyor.
2. **[KRİTİK]** Tedarikçi Yönetimi sayfası (`/tedarikciler`) tablo render olmuyor; "Beklenmeyen bir hata oluştu." mesajı var. 19 kayıt görünmüyor. Hem 5173'de hem 3000'de aynı.
3. **[YÜKSEK]** Port 3000 (Docker/nginx) üzerinde "Pazar Araştırması Başlat" butonu görünmüyor (0 buton), PA sayfası beklenen içerik yerine farklı bir görünüm gösteriyor. 5173'de buton görünürdü.
4. **[ORTA]** CALISAN rolü doğru engelleniyor ("erişim yetkiniz yok"); BIRIM_AMIRI PA sayfasında uyarıyla içereri işlem yapamıyor (kodla uyumlu).

### Pozitif gözlemler

- "Pazar Araştırması Başlat" butonu 5173'de her ONAYLANDI satırında görünür ve tıklanabilir (önceki kritik FAIL düzeltilmiş).
- Modal açılıyor, sektör filtresi, arama, "Yeni Tedarikçi Ekle" butonu mevcut.
- CALISAN rolü PA ve Tedarikçi sayfalarına erişemiyor (doğru guard davranışı).
- Mobil 375px'te sayfalar açılıyor, TR/EN dil geçişi her iki ortamda da çalışıyor.
- Giriş ekranı ve demo hesapları (zeynep/selin/elif/murat, şifre 1234) çalışıyor.

### Öneriler (kullanıcı diliyle)

- Tedarikçi listesinin boş gelmesi engellenmeli: mock veriler (19 kayıt) hem `/tedarikciler` sayfasında hem pazar araştırma modalında görünmeli.
- Tedarikçi Yönetimi sayfasındaki "Beklenmeyen bir hata oluştu." mesajının nedeni bulunmalı ve tablo stabil render edilmeli.
- Port 3000 (Docker/nginx) üzerindeki PA sayfası ve "Başlat" butonu görünürlük sorunu incelenmeli (5173'de çalışıyor).
- 375px mobilde tablo içeriği (tedarikçi listesi) verisi gelindiğinde doğru sığdırılmalı.

---

## Ekran görüntüleri

- `docs/feedback/ux/rev2-5173-zeynep-modal-checkbox-sifir.png` — modal açıldı, checkbox 0 (tedarikçi listesi boş)
- `docs/feedback/ux/rev2-5173-selin-tedarikci-hata.png` — Tedarikçi sayfası: "Beklenmeyen bir hata oluştu", tablo yok
- `frontend/test-results/` altındaki `test-failed-1.png` dosyaları (her başarısız test için ayrı)
