# UX Doğrulama Raporu — Görev 16 (i18n, PDF, Pazar Araştırması, Tedarikçi, Guard, Mobil)
**Tarih:** 2026-11-15  
**Ajan:** ux (simülasyon)  
**Ortam:** Frontend http://localhost:3000 (Docker/nginx) ve http://localhost:5173 (Vite) — her ikisi erişilebilir; Backend http://localhost:8081/api aktif.  
**Hesaplar:** zeynep@musfar.local (SATIN_ALMA), selin@musfar.local (ADMIN, bu turda kullanılmadı), murat@musfar.local (BIRIM_AMIRI), elif@musfar.local (CALISAN). Şifre: 1234.  
**Yöntem:** Playwright (headless Chromium, node `frontend/node_modules`), ekran görüntüleri ve otomatik metin/DOM kontrolleri. Kod değiştirilmedi.

## Kapsam ve özet

| Alan | Durum | Özet |
|---|---|---|
| i18n / mojibake | **BÜYÜK ÖLÇÜDE PASS** | Kontrol edilen sayfalarda `Ã/Ä/Å/�` benzeri mojibake tespit edilmedi; Türkçe karakterler (ı,İ,ş,Ş,ğ,Ğ,ü,Ü,ö,Ö,ç,Ç) metin örneklerinde doğru görünüyor. |
| PDF indirme | **FAIL (kritik)** | "PDF İndir" tıklanınca dosya inmiyor; ekranda `Unexpected token '%', "%PDF-1.4 1"... is not valid JSON` hatası görünüyor (frontend PDF yanıtını JSON parse etmeye çalışıyor). PDF içerik/şablon doğrulanamadı. |
| Pazar araştırması akışı | **KISMEN PASS / KISMEN BLOKE** | "Pazar Araştırması Başlat" ve modal akışı çalışıyor (2. denemede JS click ile `TEKLIF_GONDERILDI` görüldü). Ancak modal UI erişilebilirlik sorunu (buton viewport dışında) var. "Teklif Kaydet" modalı otomasyonla kaydedilemedi (overlay intercept). "Satın Alma Formu Oluştur" başarı bildirimi görüldü (UNCLEAR). |
| Tedarikçi ekleme/tutarlılık | **UNCLEAR** | Ekleme formu doldurulup Kaydet denendi; sonrası listede yeni kayıt metin olarak tespit edilemedi (başarı/hata bildirimi net doğrulanamadı). |
| Guard | **KISMEN FAIL** | CALISAN erişimi engelli (PASS). BIRIM_AMIRI `/satin-alma/pazar-arastirma` URL'ine erişebiliyor; sayfada işlem yetkisi olmadığı mesajı var ama rota/erişim tamamen kapalı değil (FAIL). |
| Mobil 375px | **FAIL** | `/satin-alma/pazar-arastirma` ve `/tedarikciler` sayfalarında yatay taşma var. |

**Kritik bulgular (ilk 3):** 1) PDF indirme JSON parse hatası (bloklayıcı), 2) BIRIM_AMIRI guard tam kapalı değil, 3) Mobil yatay taşma + modal butonunun viewport dışına taşması.

---

## 1) i18n / Türkçe karakterler (mojibake)

| Adım | Sonuç | Beklenen | Gerçekleşen | Kanıt |
|---|---|---|---|---|
| 3000 login yükleme | PASS | Giriş sayfası görünür | Yüklendi, `/giris` | `16-giris-3000.png` |
| 5173 login yükleme | PASS | 5173'te giriş görünür | Yüklendi | `16-giris-5173.png` (http://localhost:5173/giris) |
| Zeynep login + ilk sayfa encoding | PASS | Başarılı giriş, mojibake yok | `url=http://localhost:3000/`, `mojibake=false` (HTML taraması) | `16-zeynep-home-3000.png` |
| `/satin-alma/pazar-arastirma` i18n | PASS | TR karakterler doğru, mojibake yok | `mojibake=false`, `replacementChar=false`; örnek metin: "Pazar Araştırması", "Çöp Kutusu", "Tedarikçiler", "Satın Alma", "Çıkış" doğru | `16-pazar-arastirma-zeynep.png` |
| `/tedarikciler` i18n | PASS | TR karakterler doğru | `mojibake=false`, `replacementChar=false`; "Tedarikçi Yönetimi", "Çıkış", "Kırtasiye" doğru | `16-tedarikciler-zeynep.png` |
| TR/EN dil geçişi (Pazar Araştırması) | PASS (kısmi) | Toggle çalışır, metin bozulmaz | Toggle tıklandı, önce/sonra ekran alındı; bozuk karakter görülmedi. *Not:* otomatik metin örneğinde dil farkı belirgin yakalanamadı (UNCLEAR tarafı: gerçek çeviri değişimi gözle doğrulanmalı) | `16-pazar-before-lang.png`, `16-pazar-after-lang.png` |

**Not:** Otomatik kontrol regex ile `Ã, Ä, Å, �` aradı ve bulmadı. Görsel/manuel inceleme için ekran görüntüleri kanıt olarak saklandı.

## 2) PDF satın alma formu

| Adım | Sonuç | Beklenen | Gerçekleşen | Kanıt |
|---|---|---|---|---|
| PDF/Form buton taraması | PASS (varlık) | PDF/Form aksiyonları bulunur | `PDF İndir` (3), `Satın Alma Formu Oluştur` (1), `Teklif Kaydet` (1) butonu görüldü | `16-pazar-initial-list.png`, `16-pazar-action-attempt.png` |
| PDF indirme denemesi | **FAIL** | Dosya iner, JSON parse hatası yok, `%PDF` header | **İndirme gerçekleşmedi** (`download=false`). Sayfada hata metni: `Unexpected token '%', "%PDF-1.4 1"... is not valid JSON` | `16-after-pdf-click.png` |
| Satın Alma Formu Oluştur | UNCLEAR/PASS? | Form oluşur, hata yok | "Satın alma formu oluşturuldu." bildirimi görüldü | `16-form-olustur-sonrasi.png` |

**PDF içerik/şablon değerlendirmesi:** **Yapılamadı (BLOKE)** — PDF indirilemediği için belge başlığı/tarih-no, talep bilgileri, tedarikçi/yetkili, fiyat/miktar, teslim süresi, durum/onay, imza alanları ve PDF içi Türkçe karakter kontrolü doğrulanamadı.  
**Yeniden üretim:** Zeynep ile giriş → `/satin-alma/pazar-arastirma` → "PDF İndir" butonuna tıkla → sayfada JSON parse hatası belirir, dosya inmez.  
**Öneri (kullanıcı diliyle):** PDF indirirken sistem dosyayı metin/JSON gibi okumaya çalışıyor; tarayıcıya doğrudan PDF dosyası (blob/download) olarak verilmeli ve hata durumunda kullanıcıya anlaşılır Türkçe mesaj gösterilmeli.

## 3) "Pazar Araştırması Başlat" akışı ve modal UI

| Adım | Sonuç | Beklenen | Gerçekleşen | Kanıt |
|---|---|---|---|---|
| Başlat butonları varlığı | PASS | En az 1-2 uygun talepte buton | 135 "Pazar Araştırması Başlat" butonu tespit edildi | `16-pazar-initial-list.png` |
| Modal: liste, scroll, buton erişimi | **PASS/FAIL (karma)** | Tedarikçi listesi dolu, taşma kontrolü, "Seç ve Başlat" viewport içinde | Modal açıldı, tedarikçi listesi dolu (Aksoy Kırtasiye, Bilgi Donanım vb.). `scrollInfo` overflow visible. **Ancak "Seç ve Başlat" viewport dışında:** `selBox.y=1219.25` (viewport 900px), modal konumu yukarı taşmış (`y=-385.25`, height ~1670). | `16-pazar-modal-1.png`, `16-pazar-modal-2.png` |
| Tedarikçi seçimi | PASS | Modal içinde seçim yapılabilir | Seçim yapıldı (checkbox/radio/card heuristic) | `16-pazar-modal-secim.png`, `16-pazar-modal-2-secim.png` |
| Seç ve Başlat (1. deneme) | FAIL (otomasyon/erişilebilirlik) | Tıklanır, akış ilerler | Normal click viewport dışı olduğu için başarısız: `Element is outside of the viewport` | — |
| Seç ve Başlat (2. deneme, JS click) | PASS | Durum `TEKLIF_GONDERILDI`/beklenen | JS ile tıklandı (`ok:true`), sayfa metninde `TEKLIF_GONDERILDI` görüldü; beklenmeyen hata gözlenmedi | `16-pazar-after-start-2.png` |
| Teklif Kaydet | **FAIL/BLOKE (otomasyon)** | Teklif kaydedilir | Modal açıldı ve alanlar doldurulmaya çalışıldı; Kaydet tıklaması `silme-dialog-arka` overlay'inin pointer event'leri engellemesi nedeniyle 30sn timeout aldı. İşlevsel sonuç doğrulanamadı | `16-teklif-modal.png`, `16-teklif-dolu.png`, `16-teklif-error.png` |

**Yeniden üretim (modal buton sorunu):** Zeynep → Pazar Araştırması → "Pazar Araştırması Başlat" → modal açılır, liste uzun; "Seç ve Başlat" altta kalıp ekranda görünmeyebilir/kaydırma ile erişim sorunlu.  
**Öneri:** Modal yüksekliğini viewport'a sığdırıp iç listeyi scrollable yapın; "Seç ve Başlat" butonunu modal footer'da sabit/sticky ve her zaman görünür tutun.

## 4) Tedarikçi ekleme ve liste tutarlılığı

| Adım | Sonuç | Beklenen | Gerçekleşen | Kanıt |
|---|---|---|---|---|
| Yeni tedarikçi ekleme ( `/tedarikciler` ) | **UNCLEAR** | Kayıt sonrası liste anında/tutarlı güncellenir, net bildirim | "+ Yeni Tedarikçi" formu açıldı, alanlar dolduruldu (`UX Test Tedarikci 1794730390091`), Kaydet tıklandı; sonrası sayfa metninde yeni isim bulunamadı (`found=false`). Başarı/toast veya doğrulama hatası net yakalanamadı | `16-tedarikciler-before-add.png`, `16-tedarikci-ekle-form.png`, `16-tedarikci-ekle-dolu.png`, `16-tedarikciler-after-add.png` |

**Öneri:** Kayıt sonrası açık başarı mesajı ve listeyi otomatik yenileme/eklenen kaydı üste gösterme; zorunlu alan eksikse alan bazlı Türkçe hata.

## 5) Guard ve mobil

| Adım | Sonuç | Beklenen | Gerçekleşen | Kanıt |
|---|---|---|---|---|
| Guard CALISAN (elif) `/satin-alma/pazar-arastirma` | PASS | Erişim engelli/redirect | URL aynı kalsa da sayfada "Bu sayfaya erişim yetkiniz yok." mesajı gösterildi | `16-guard-calisan-pazar.png` |
| Guard BIRIM_AMIRI (murat) `/satin-alma/pazar-arastirma` | **FAIL** | SATIN_ALMA/ADMIN dışı erişemez | URL `http://localhost:3000/satin-alma/pazar-arastirma` olarak kaldı, sayfa içeriği render edildi; metin: "Kendi biriminizdeki talepleri görürsünüz; pazar araştırma işlemleri yalnızca Satın Alma rolünde yapılır." (işlem kısıtı var ama rota erişimi tam kapalı değil) | `16-guard-birim_amiri-pazar.png` |
| Mobil 375px `/satin-alma/pazar-arastirma` | **FAIL** | Yatay taşma yok, kullanılabilir | `horizontalOverflow=true` (scrollWidth 700, clientWidth 375) | `16-mobile-pazar.png` |
| Mobil 375px `/tedarikciler` | **FAIL** | Yatay taşma yok | `horizontalOverflow=true` (scrollWidth 453, clientWidth 375) | `16-mobile-tedarikciler.png` |

**Yeniden üretim (guard):** Murat ile giriş → adres çubuğuna `/satin-alma/pazar-arastirma` yaz → sayfa açılıyor (bilgilendirme metni var). **Öneri:** CALISAN gibi tam yetki ekranı/redirect uygulayın veya en azından veri/aksiyonları role göre tamamen gizleyin.  
**Yeniden üretim (mobil):** 375px genişlikte ilgili sayfaları aç → sağa taşma oluşuyor. **Öneri:** Tablo/kartları mobilde tek sütun/stack ve yatay scroll gerektirmeyecek şekilde kırın.

## Kanıt dosyaları (docs/feedback/ux/)
Ekran görüntüleri: `16-giris-3000.png`, `16-giris-5173.png`, `16-zeynep-home-3000.png`, `16-pazar-arastirma-zeynep.png`, `16-tedarikciler-zeynep.png`, `16-pazar-before-lang.png`, `16-pazar-after-lang.png`, `16-guard-calisan-pazar.png`, `16-guard-birim_amiri-pazar.png`, `16-mobile-pazar.png`, `16-mobile-tedarikciler.png`, `16-tedarikci-ekle-form.png`, `16-tedarikci-ekle-dolu.png`, `16-tedarikciler-after-add.png`, `16-pazar-initial-list.png`, `16-pazar-modal-1.png`, `16-pazar-modal-secim.png`, `16-pazar-modal-2.png`, `16-pazar-modal-2-secim.png`, `16-pazar-after-start-2.png`, `16-pazar-action-attempt.png`, `16-after-pdf-click.png`, `16-teklif-modal.png`, `16-teklif-dolu.png`, `16-teklif-error.png`, `16-form-olustur-sonrasi.png`.  
Ham koşum verisi: `16-all.json`, `16-partial*.json`. İndirme klasörü: `downloads-16/` (boş — PDF inmedi).

## Genel değerlendirme
- **i18n:** Kontrol edilen ana sayfalarda mojibake düzelmiş görünüyor (PASS eğilimli). EN/TR gerçek çeviri farkı manuel teyit edilmeli.
- **PDF:** İndirme akışı kırık ve kullanıcıya teknik JSON hatası gösteriyor; şablon/içerik/resmiyet doğrulanamadı (kritik).
- **Pazar araştırması:** Akış kısmen ilerliyor (durum TEKLIF_GONDERILDI görüldü) ancak modal kullanılabilirliği ve teklif kaydetme adımı sorunlu/belirsiz.
- **Tedarikçi ekleme:** Sonuç geri bildirimi/tutarlılık belirsiz.
- **Guard/Mobil:** BIRIM_AMIRI için tam engel yok; mobilde yatay taşma var.
