# Görev 15 - Pazar Araştırması: PDF İndirme, Tedarikçi Modal UI ve UX Bulguları

## Amaç
Kullanıcı ve UX provalarında tespit edilen pazar araştırması akışındaki hataları ve kullanılabilirlik sorunlarını düzeltmek.

## Kaynaklar
- `docs/feedback/ux/2026-11-14-ux-gorevli-prova.md` (özellikle "Ek Prova — Satın Alma: Pazar Araştırması Başlat")
- Kullanıcı bildirimi:
  - PDF indir: `Unexpected token '%', "%PDF-1.4 1"... is not valid JSON`
  - "Pazar Araştırması Başlat" modalı tüm tedarikçileri göstermeye çalıştığı için çok kötü UI

## Kapsam ve düzeltmeler

### 1. [KRİTİK] PDF indirme JSON parse hatası
- `frontend/src/api.ts`: `satinalmaFormuIndir` şu an `istek<void>` kullanıyor; `istek()` her yanıtta `response.json()` çağırıyor. Backend `GET /talepler/{id}/satinalma-formu-indir` `application/pdf` döndürüyor → `Unexpected token '%'` hatası.
- Çözüm: PDF indirme için `istek` yerine özel bir fetch akışı kullan (blob al, `Content-Disposition`/varsayılan adla `URL.createObjectURL` + `<a download>` ile indir veya uygun yöntem). 401/oturum süresi doldu ve hata gövdeleri (JSON/text) düzgün ele alınmalı.
- Backend `TalepController.satinalmaFormuIndir` davranışı korunacak (Content-Type pdf, dosya adı).

### 2. [YÜKSEK] "Pazar Araştırması Başlat" tedarikçi seçim modalı UI
- `frontend/src/components/TedarikciSecimModal.tsx` (ve gerekirse ilgili stiller) tüm tedarikçileri uzun tabloda gösteriyor; modal taşıyor, "Seç ve Başlat" butonu viewport dışında kalabiliyor.
- İyileştirmeler:
  - Modal gövdesi için maksimum yükseklik ve dikey scroll (liste alanı scrollable, başlık/filtreler ve aksiyon butonları görünür/sabit).
  - Liste alanını daha kompakt ve kullanılabilir yap (gereksiz genişlik/yatay taşma olmasın, mobil 375px dahil).
  - Tüm kayıtlar yine erişilebilir olmalı (scroll/pagination/filtre ile); veri gizlenmemeli ama UI çökmesin.
  - "Seç ve Başlat" ve kapat/iptal butonları her zaman erişilebilir olmalı.
- `frontend/src/styles.css` ve gerekirse `SatinAlmaPazarArastirma.tsx` uyumlu güncellenmeli.

### 3. [YÜKSEK] "Seç ve Başlat" sonrası durum geçişi tutarsızlığı
- Ek prova: #5 KIRTASIYE "A4 fotokopi kağıdı 5 koli" için "Seç ve Başlat" sonrası API 200/UI hatasız ama `satinAlmaFormuDurumu` ONAYLANDI kaldı (TEKLIF_GONDERILDI olmadı). Diğer taleplerde (#1958, #1574) geçti.
- `TalepService.pazarArastirmaBaslat` ve ilgili controller/durum geçiş kurallarını incele; hangi koşulda sessizce/no-op kalıyor veya yanlış durumda kalıyor tespit et ve düzelt. Geçerli olmayan geçişte açık hata dön; geçerli durumda durum tutarlı güncellensin.
- Teklif kaydet/sonraki adımlar bu akışla uyumlu olmalı (var olan testleri bozma).

### 4. [ORTA] Tedarikçi ekleme / liste tutarlılığı
- UX raporu: "Test Tedarikçi A" form doldurulup kaydedildi ama API'de/listelemede görünmedi (toplam 19 kaldı). Olası nedenler: form payload/alan adları, başarı sonrası liste yenileme, hata yutma.
- `TedarikciYonetimi.tsx`, modal içi "Yeni Tedarikçi Ekle" (`TedarikciSecimModal.tsx`) ve `TedarikciController/Service` akışını kontrol et; kayıt gerçekten oluşuyor mu, oluşuyorsa listeye ekleniyor mu doğrula ve düzelt. Hata varsa kullanıcıya göster.

### 5. [ORTA] Mobil yatay scroll ve erişim guard
- 375px: `/satin-alma/pazar-arastirma` ve `/tedarikciler` yatay scroll oluşuyor (UX ölçümleri: 700/375, 453/375). Tablolar/alanlar dar ekrana sığacak şekilde responsive düzenlensin (yatay taşma kaldırılmalı veya kontrollü olmalı; içerik okunabilir kalmalı).
- `/satin-alma/pazar-arastirma` rotası SATIN_ALMA ve ADMIN dışı rollere tam kapalı olmalı (Murat BIRIM_AMIRI şu an URL ile erişip sayfa içi uyarı görüyor; rota guard/redirect ile engelle). `/tedarikciler` guard davranışı korunmalı/tutarlı olmalı.

## Bağımlılık
- Görev 13, 13-v2 (14 içerik), 14 (UX düzeltmeleri), V12/V13 seed ve Docker/Flyway uygulaması mevcut.
- Mevcut migration'ları değiştirme; gerekirse yeni migration ekle (veri modeli değişikliği gerekiyorsa).

## Teknik kurallar (dev.md)
- Kod yorumu ekleme.
- `.env` / sırlar commit edilmez, rapora yazılmaz.
- Seed kullanıcıları ve mevcut demo verisi korunur.
- TR/EN i18n, 375px mobil.
- Kod içinde sabit kullanıcı metni kalmayacak.
- `mvn -f backend -q -DskipTests package`, `mvn -f backend test`, `npm --prefix frontend run build` hatasız olmalı (mevcut 89 test bozulmamalı).

## Kabul kriterleri (AC)
- **AC-1** "PDF indir" tıklandığında JSON parse hatası alınmaz; PDF dosyası indirilir/açılır.
- **AC-2** "Pazar Araştırması Başlat" modalında tedarikçi listesi scrollable ve kullanılabilir; "Seç ve Başlat" butonu viewport içinde erişilebilir; modal UI bozuk değil.
- **AC-3** Farklı kategorilerdeki ONAYLANDI taleplerde "Seç ve Başlat" tutarlı şekilde `TEKLIF_GONDERILDI` (veya tanımlı doğru durum) durumuna geçirir; sessiz no-op olmamalı (geçersizse anlamlı hata).
- **AC-4** Yeni tedarikçi ekleme (yönetim sayfası ve modal içi) başarıyla kaydedilir ve listelerde görünür; hata varsa kullanıcıya gösterilir.
- **AC-5** 375px'de `/satin-alma/pazar-arastirma` ve `/tedarikciler` sayfalarında yatay taşma sorunu giderilir.
- **AC-6** `/satin-alma/pazar-arastirma` SATIN_ALMA/ADMIN dışı rollere rota guard ile kapalıdır.
- **AC-7** `mvn test` 89+/89+ PASS, `mvn package` ve `npm run build` hatasız.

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
Çalıştırılan komutlar + sonuç:
Kök neden / düzeltme özeti (madde madde):
Riskler / notlar:
```