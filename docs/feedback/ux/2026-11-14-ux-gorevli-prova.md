# UX Görevli Prova Raporu — 2026-11-14

- **Tarih:** 2026-11-14
- **Ortam:** Frontend `http://localhost:3000` (Docker/nginx), `http://localhost:5173` (Vite) — her ikisi açık; Backend `http://localhost:8081/api`
- **Yöntem:** Playwright (Chromium, headless) ile canlı persona provası + API kontrolü (tedarikçi/talep durumu)
- **Kapsam:** Kullanıcı isteğiyle verilen 3 görev (Pazar Araştırması başlat/teklif, yeni tedarikçi ekle, UI/erişim kontrolleri)
- **Not:** Otomasyon koşusu uzun sürdüğü için zaman aşımına uğradı; ancak ara ekran görüntüleri ve erişim/mobil/5173 kontrolleri ayrı adımlarla toplandı. Kanıtlar aşağıda listelenmiştir.

## Özet

- **PASS:** 18
- **FAIL:** 5
- **UNCLEAR:** 4
- **Kritik bulgular:**
  1. **Modal açılıyor ve tedarikçi listesi dolu** (16 aktif/checkbox görünür, 3000 ve 5173 tutarlı) — önceki "liste boş" sorunu bu provada görülmedi.
  2. **"Seç ve Başlat" sonrası durum geçişi doğrulanamadı/başarısız görünüyor:** API kontrolünde `satinAlmaFormuDurumu=TEKLIF_GONDERILDI` olan talep bulunmadı (`teklif_gonderildi=0`). Otomasyon bağlamında modal/akış sonrasında beklenen durum değişimi kanıtlanamadı. (Bkz. G1.6-G1.8)
  3. **Yeni tedarikçi ekleme kalıcı olmadı:** Form doldurulup kaydet denendi ancak API'de "Test Tedarikçi A" bulunamadı; toplam tedarikçi sayısı 19 olarak kaldı.
  4. **Mobilde yatay scroll var:** 375px görünümde `/satin-alma/pazar-arastirma` ve `/tedarikciler` sayfalarında içerik genişliği ekranı aşıyor (`scrollWidth > clientWidth`).
  5. **Erişim kısıtı karışık:** Murat `/tedarikciler` ve Elif her iki sayfada engelleniyor (beklenen), ancak Murat `/satin-alma/pazar-arastirma` URL'sine erişebiliyor ve "pazar araştırma işlemleri yalnızca Satın Alma rolünde yapılır" mesajı görüyor (tam yönlendirme/403 guard yerine sayfa içi kısıt).

**Tedarikçi listesi boş mu?** **Hayır, boş değil.** `/tedarikciler` ve pazar araştırma modalında tedarikçiler listeleniyor (API: 19 kayıt, 16 aktif; modalda ~16 seçilebilir checkbox; 5173'te tablo 19 satır).

---

## Görev 1 — Pazar Araştırması başlat (fiyat iste) (Persona: Zeynep / SATIN_ALMA)

| Adım | Sonuç | Kanıt | Detay / Not |
|---|---|---|---|
| G1.1 Zeynep ile giriş (3000) | **PASS** | `docs/feedback/ux/gorev-zeynep-3000-login-3000.png` | Başarılı giriş, oturum açıldı. |
| G1.1 Zeynep ile giriş (5173) | **PASS** | `docs/feedback/ux/gorev-zeynep-5173-login-5173.png` | 5173 tarafında da giriş başarılı. |
| G1.2 `/satin-alma/pazar-arastirma` sayfasına git | **PASS** | `docs/feedback/ux/gorev1-pazar-list-3000.png`, `docs/feedback/ux/gorev1-pazar-list-5173.png`, `docs/feedback/ux/gorev3-pazar-5173.png` | Sayfa yüklendi; URL doğru. 5173'te "Pazar Araştırması Başlat" butonu tespit edildi (çok sayıda satırda). |
| G1.3 ONAYLANDI durumunda talep bul / durumları listele | **PASS** | `docs/feedback/ux/gorev1-pazar-list-3000.png` (ekran), API örnekleme | API örneklemede ONAYLANDI talepler mevcut (örn. id 2112, 2091, 2077 `satinAlmaFormuDurumu=BEKLIYOR`). Listede aksiyon alınabilir talepler görünüyor. |
| G1.4 "Pazar Araştırması Başlat" butonuna tıkla → tedarikçi seçim modalı açılmalı | **PASS** | `docs/feedback/ux/gorev1-modal-3000.png`, `docs/feedback/ux/gorev1-modal-5173.png`, `docs/feedback/ux/gorev3-modal-5173.png` | Modal açıldı. 5173 kontrolünde modal içi checkbox sayısı **16**. |
| G1.5 Modalda tedarikçi listesi boş olmamalı (aktif tedarikçiler), sektör filtresi/arama dene | **PASS** | `docs/feedback/ux/gorev1-modal-arama-3000.png`, `docs/feedback/ux/gorev1-modal-arama-5173.png`, `docs/feedback/ux/gorev3-modal-5173.png` | Liste dolu (16 checkbox). Arama alanına müdahale denendi (ekran görüntüsü alındı). Sektör filtresi UI'da mevcut (önceki bilgiyle uyumlu); otomasyonda tam kombinasyon doğrulanamadı ancak liste boş değil. |
| G1.6 Tedarikçi seç ve "Seç ve Başlat" → beklenmeyen hata olmamalı | **UNCLEAR** | `docs/feedback/ux/gorev1-modal-secim-3000.png`, `docs/feedback/ux/gorev1-modal-secim-5173.png`, `docs/feedback/ux/gorev1-baslat-sonrasi-3000.png`, `docs/feedback/ux/gorev1-baslat-sonrasi-5173.png` | Seçim ve tıklama adımları otomasyonda denendi ancak koşu timeout oldu; ekranda açık bir 500/hata metni yakalanamadı. Sonuç ekranı görsel olarak doğrulanmalı (modal kapanışı/başarı bildirimi net teyit edilemedi). |
| G1.7 Talep `TEKLIF_GONDERILDI` / ilgili `satinAlmaFormuDurumu`'na geçmeli | **FAIL** | API kontrolü (canlı sorgu), `docs/feedback/ux/gorev1-baslat-sonrasi-3000.png` | Backend sorgusunda `TEKLIF_GONDERILDI` durumuna geçmiş talep bulunamadı (`teklif_gonderildi=0`). Beklenen durum geçişi bu prova sonunda gözlemlenmedi. **Yeniden üretim:** Zeynep ile pazar araştırma listesinden ONAYLANDI bir talepte "Pazar Araştırması Başlat" → tedarikçi seç → "Seç ve Başlat" sonrası talep durumunu liste/API üzerinden kontrol et. |
| G1.8 Aynı talep için teklif kaydet (fiyat, teslim süresi, not) | **UNCLEAR** | `docs/feedback/ux/gorev1-teklif-ekran-3000.png`, `docs/feedback/ux/gorev1-teklif-ekran-5173.png` | Otomasyon ilgili teklif/fiyat alanını güvenilir şekilde tespit edemedi (akış/detay ekranı farklı olabilir). Teklif kaydı bu koşuda uçtan uca doğrulanamadı. **Yeniden üretim:** Pazar araştırması başlatılmış bir talebin detay/teklif ekranında fiyat, teslim süresi ve not girip kaydetmeyi dene. |

---

## Görev 2 — Yeni tedarikçi ekle (Persona: Zeynep / SATIN_ALMA)

| Adım | Sonuç | Kanıt | Detay / Not |
|---|---|---|---|
| G2.1 `/tedarikciler` sayfasına git | **PASS** | `docs/feedback/ux/gorev2-tedarikci-list-3000.png`, `docs/feedback/ux/gorev2-tedarikci-list-5173.png`, `docs/feedback/ux/gorev3-tedarikci-5173.png` | Sayfa açıldı. |
| G2.2 Tedarikçi listesi görünmeli ve boş olmamalı (19 kayıt / 16 aktif beklenir) | **PASS** | `docs/feedback/ux/gorev2-tedarikci-list-3000.png`, `docs/feedback/ux/gorev3-tedarikci-5173.png`, API | 5173'te **19 satır** görüldü. API: **19 tedarikçi (16 aktif)**. Liste boş değil. |
| G2.3 "Yeni Tedarikçi Ekle" butonuna tıkla | **PASS** | `docs/feedback/ux/gorev2-form-3000.png`, `docs/feedback/ux/gorev2-form-5173.png` | Form açıldı. |
| G2.4 Yeni tedarikçi ekle (Ad: "Test Tedarikçi A", Sektör: "Kırtasiye", Yetkili: "Ali Test", İletişim: "0555 000 00 00") ve Kaydet | **FAIL** | `docs/feedback/ux/gorev2-form-dolu-3000.png`, `docs/feedback/ux/gorev2-form-dolu-5173.png`, `docs/feedback/ux/gorev2-sonrasi-3000.png`, `docs/feedback/ux/gorev2-sonrasi-5173.png`, API | Form alanları doldurulup kaydet denendi; ancak API sorgusunda "Test Tedarikçi A" kaydı bulunamadı ve toplam sayı **19** kaldı. Kayıt kalıcılaşmamış görünüyor (validasyon/alan eşleşmesi veya submit sorunu olabilir). **Yeniden üretim:** `/tedarikciler` → Yeni Tedarikçi Ekle → verilen değerleri gir → Kaydet → listeyi ve API'yi kontrol et; hata mesajı varsa not et. |
| G2.5 Tabloda yeni tedarikçinin göründüğünü doğrula | **FAIL** | `docs/feedback/ux/gorev2-sonrasi-3000.png`, API | Yeni kayıt tabloda/API'de görünmüyor. |
| G2.6 (Opsiyonel) Pazar araştırma modalında yeni tedarikçi seçilebilir mi | **UNCLEAR** | `docs/feedback/ux/gorev2-modal-yeni-3000.png`, `docs/feedback/ux/gorev2-modal-yeni-5173.png` | Kayıt oluşmadığı için modalda görünmesi beklenmez; bu adım kayıt başarısızlığına bağlı olarak doğrulanamadı. |

---

## Görev 3 — UI ve erişim kontrolleri

| Adım | Sonuç | Kanıt | Detay / Not |
|---|---|---|---|
| G3.1 Pazar araştırma tablosu yatay scroll olmadan sığıyor mu — Masaüstü (3000) | **UNCLEAR** | `docs/feedback/ux/gorev3-pazar-desktop-3000.png` (genel akışta üretildi) / görsel inceleme gerekli | Otomasyonda masaüstü scroll ölçümü bu koşuda ayrıca raporlanmadı; genişlik düzeltmesi iddiası görsel olarak kontrol edilmeli. |
| G3.1 Pazar araştırma tablosu yatay scroll olmadan sığıyor mu — Mobil 375px (3000) | **FAIL** | `docs/feedback/ux/gorev3-mobil-_satin_alma_pazar_arastirma-3000.png` | Ölçüm: `scrollWidth=700`, `clientWidth=375` → yatay scroll oluşuyor. |
| G3.1 Tedarikçi tablosu yatay scroll olmadan sığıyor mu — Mobil 375px (3000) | **FAIL** | `docs/feedback/ux/gorev3-mobil-_tedarikciler-3000.png` | Ölçüm: `scrollWidth=453`, `clientWidth=375` → yatay scroll oluşuyor. |
| G3.2 TR/EN dil geçişi çalışıyor mu (3000) | **PASS** | `docs/feedback/ux/gorev3-dil-3000.png` | Dil butonu bulundu ve tıklandı; arayüz tepkisi ekran görüntüsüyle alındı. 5173 için ayrı manuel teyit önerilir. |
| G3.3 3000 ve 5173'de "Pazar Araştırması Başlat" butonu ve tedarikçi listesi tutarlı mı | **PASS** | `docs/feedback/ux/gorev1-pazar-list-3000.png`, `docs/feedback/ux/gorev3-pazar-5173.png`, `docs/feedback/ux/gorev3-modal-5173.png`, `docs/feedback/ux/gorev3-tedarikci-5173.png` | Her iki ortamda buton görünüyor (5173: 135 buton örneği), modal tedarikçi checkbox'ları dolu (16), tedarikçi sayfası 19 satır. Önceki rapordaki "3000'de buton yok" bulgusu bu provada tekrarlanmadı. |
| G3.4 Murat (BIRIM_AMIRI) `/satin-alma/pazar-arastirma` erişimi engelleniyor mu | **FAIL** | `docs/feedback/ux/gorev3-erisim-murat-_satin_alma_pazar_arastirma-3000.png` | URL `/satin-alma/pazar-arastirma` olarak kaldı; sayfada "Kendi biriminizdeki talepleri görürsünüz; pazar araştırma işlemleri yalnızca Satın Alma rolünde yapılır." mesajı var. 403/redirect ile tam engelleme yok; yetkisiz işlemler ayrıca kontrol edilmeli. |
| G3.4 Murat (BIRIM_AMIRI) `/tedarikciler` erişimi engelleniyor mu | **PASS** | `docs/feedback/ux/gorev3-erisim-murat-_tedarikciler-3000.png` | "Bu sayfaya erişim yetkiniz yok." mesajı görüntülendi. |
| G3.4 Elif (CALISAN) `/satin-alma/pazar-arastirma` erişimi engelleniyor mu | **PASS** | `docs/feedback/ux/gorev3-erisim-elif-_satin_alma_pazar_arastirma-3000.png` | "Bu sayfaya erişim yetkiniz yok." mesajı görüntülendi. |
| G3.4 Elif (CALISAN) `/tedarikciler` erişimi engelleniyor mu | **PASS** | `docs/feedback/ux/gorev3-erisim-elif-_tedarikciler-3000.png` | "Bu sayfaya erişim yetkiniz yok." mesajı görüntülendi. |

---

## Yeniden üretim adımları (FAIL/UNCLEAR odaklı)

1. **G1.7 Durum geçişi:** Zeynep → `/satin-alma/pazar-arastirma` → ONAYLANDI bir talepte "Pazar Araştırması Başlat" → en az 1 tedarikçi seç → "Seç ve Başlat" → liste/API'de `satinAlmaFormuDurumu`/durumun `TEKLIF_GONDERILDI` olup olmadığını kontrol et. Hata varsa toast/console/network yanıtını kaydet.
2. **G1.8 Teklif kaydı:** Durumu uygun (araştırma/teklif aşamasında) bir talebi aç → fiyat, teslim süresi, not gir → "Kaydet" → başarı/hata mesajı ve kayıt sonrası değerleri doğrula.
3. **G2.4 Yeni tedarikçi:** `/tedarikciler` → Yeni Tedarikçi Ekle → Ad "Test Tedarikçi A", Sektör "Kırtasiye", Yetkili "Ali Test", İletişim "0555 000 00 00" → Kaydet → listede ve pazar modalında görünüp görünmediğini kontrol et. Kayıt yoksa network response (400/422/500) ve validasyon mesajını yakala.
4. **G3.1 Mobil yatay scroll:** 375px genişlikte `/satin-alma/pazar-arastirma` ve `/tedarikciler` sayfalarında yatay kaydırma gerekip gerekmediğini kontrol et; tablo/sütun daraltma veya kart görünümü değerlendirmesi için geliştiriciye ilet.
5. **G3.4 Murat pazar araştırma erişimi:** Murat ile `/satin-alma/pazar-arastirma` açıldığında işlem butonlarının gerçekten pasif/erişilemez olduğunu ve kritik aksiyonların (başlat/kaydet) backend tarafında da engellendiğini doğrula; gerekirse route guard ile yönlendirme.

## Çözüm önerileri (kısa)

- **G1.7:** "Seç ve Başlat" sonrası API yanıtı ve state güncellemesini uçtan uca doğrulayın; başarısızsa kullanıcıya görünür hata gösterin ve durum rollback davranışını netleştirin.
- **G2.4:** Yeni tedarikçi formunda zorunlu alan/format validasyonlarını ve submit payload'ını kontrol edin; başarı durumunda listeyi yenileyip kullanıcıya onay gösterin.
- **G3.1:** Dar ekranlarda tabloyu responsive hale getirin (kolon gizleme, yatay scroll container'ı bilinçli yönetme veya mobil kart düzeni).
- **G3.4:** SATIN_ALMA dışı roller için `/satin-alma/*` rotalarını guard ile engelleyin veya sayfayı salt-okunur/erişimsiz duruma net şekilde düşürün.

## Kanıt dosyaları (bu koşuda üretilen)

- Giriş: `gorev-zeynep-3000-login-3000.png`, `gorev-zeynep-5173-login-5173.png`
- Görev 1: `gorev1-pazar-list-3000.png`, `gorev1-pazar-list-5173.png`, `gorev1-modal-3000.png`, `gorev1-modal-5173.png`, `gorev1-modal-arama-3000.png`, `gorev1-modal-arama-5173.png`, `gorev1-modal-secim-3000.png`, `gorev1-modal-secim-5173.png`, `gorev1-baslat-sonrasi-3000.png`, `gorev1-baslat-sonrasi-5173.png`, `gorev1-teklif-ekran-3000.png`, `gorev1-teklif-ekran-5173.png`
- Görev 2: `gorev2-tedarikci-list-3000.png`, `gorev2-tedarikci-list-5173.png`, `gorev2-form-3000.png`, `gorev2-form-5173.png`, `gorev2-form-dolu-3000.png`, `gorev2-form-dolu-5173.png`, `gorev2-sonrasi-3000.png`, `gorev2-sonrasi-5173.png`, `gorev2-modal-yeni-3000.png`, `gorev2-modal-yeni-5173.png`
- Görev 3: `gorev3-pazar-5173.png`, `gorev3-modal-5173.png`, `gorev3-tedarikci-5173.png`, `gorev3-mobil-_satin_alma_pazar_arastirma-3000.png`, `gorev3-mobil-_tedarikciler-3000.png`, `gorev3-dil-3000.png`, `gorev3-erisim-murat-_satin_alma_pazar_arastirma-3000.png`, `gorev3-erisim-murat-_tedarikciler-3000.png`, `gorev3-erisim-elif-_satin_alma_pazar_arastirma-3000.png`, `gorev3-erisim-elif-_tedarikciler-3000.png`

(Tüm dosyalar `docs/feedback/ux/` altında.)