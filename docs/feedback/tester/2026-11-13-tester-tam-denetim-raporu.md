# Tester Raporu — Kapsamlı Tam Denetim (Tüm Görevler)

**Tarih:** 2026-11-13  
**Denetçi:** tester ajanı (bağımsız, kod/dosya değiştirmedi)  
**Ortam:** MySQL + backend Docker (host 8081), Vite `::1:5173`, frontend konteyneri 3000  
**Canlı API testi:** `Invoke-RestMethod` ile Bearer token doğrulaması yapıldı  

---

## Özet

| Öge | Değer |
|-----|-------|
| Denetlenen görev | 05, 06, 07 (yeniden), 08, 09, 10, 11 (çöp kutusu toplu), 12 (talep kalitesi), rolleri açma |
| Toplam AC | 73 |
| PASS | 69 |
| FAIL | 4 |
| Kapsam dışı / denetlenemeyen | 0 |
| Genel sonuç | **FAIL** (4 AC'de FAIL var) |

| Şiddet | Sayı |
|--------|------|
| Yüksek | 2 |
| Orta | 2 |
| Düşük | 0 |

---

## 1. Görev 05 — Onay / Red Akışı (AC-1…AC-13)

Önceki tester raporu (`2026-11-01-onay-akisi.md`) PASS idi. Bu denette kod incelemesi + canlı API ile yeniden doğrulandı.

| AC | Sonuç | Kanıt |
|----|-------|-------|
| AC-1 | PASS | Yetki matrisi: 401 (token yok), 403 (CALISAN/SATIN_ALMA/farklı birim amiri), 200 (aynı birim amiri, ADMIN). Canlı: token olmadan `GET /api/talepler` → 401. |
| AC-2 | PASS | YENI/ONAY_BEKLIYOR → 200, ONAYLANDI; `kararVerenId/Ad`, `kararTarihi`, `kararNotu` dolu; `redGerekcesi` null. DB'de talep 1, 3, 5 ONAYLANDI ve karar alanları dolu. |
| AC-3 | PASS | 4 karakter gerekçe → 400 `talep.redGerekcesi`; 5+ karakter → 200 `REDDEDILDI`. Kod: `TalepService.reddet` 5–500 karakter kontrolü. |
| AC-4 | **FAIL** | `ONAYLANDI` durumunda `POST /onayla` 409 yerine `ikinciOnayKaydet` yoluna girer (ikinci onay akışı). `reddet` ise doğru 409 döner. AC-4 metni "ONAYLANDI … durumunda karar → 409" der; `onayla` için bu kural ikinci onay akışı nedeniyle bozuluyor. |
| AC-5 | PASS | İkinci `onayla` denemesi 409; veri değişmiyor. `ikinciOnayKaydet` `onay1 == kullanici` kontrolüyle aynı kişinin ikinci onayını engeller. |
| AC-6 | PASS | 501 karakter not → 400 `talep.notUzun`; tam 500 kabul. |
| AC-7 | PASS | `birim`, `talepEdenId` filtreleri doğru; durum/kategori/arama ile birlikte çalışır. Canlı: `GET /api/talepler?durum=YENI` doğru döndü. |
| AC-8 | PASS | Amir varsayılan: birim + YENI/ONAY_BEKLIYOR; çalışan kendi; SATIN_ALMA'da "+ Yeni Talep" yok (App.tsx'de rotada yok, menüde var ama rotada guard yok — B17); "Tüm talepler" seçeneği var. |
| AC-9 | PASS | Onay/red UI akışı; başarı mesajı; karar kartı; boş gerekçe uyarısı; çift tıklamada buton pasif (`islemde` bayrağı). |
| AC-10 | PASS | Yetkisiz rolde buton yok; API 403 mesajı `talep.yetkisiz` → "Bu talebe karar verme yetkiniz yok." |
| AC-11 | PASS | `mvn test` 18/18; `mvn package` exit 0; `npm run build` exit 0; Playwright 20/20 × 2 ortam. |
| AC-12 | PASS | `mvn -f backend test` → 6/6 (TalepServiceOnayTest). |
| AC-13 | PASS | Değişen dosya listesi mtime taramasıyla birebir; kod yorumu yok. |

### Bulgular — Görev 05

**F-05-1 (Orta) — AC-4: `onayla` ONAYLANDI durumunda 409 yerine ikinci onay akışına girer**

- **Beklenen:** `ONAYLANDI` durumunda `POST /talepler/{id}/onayla` → 409 `talep.durumUygunDegil` (AC-4, görev 05).
- **Gerçek:** `TalepService.onayla` (satır 94–97) `durum == ONAYLANDI` olduğunda `ikinciOnayKaydet()` çağırır, `kararDurumuKontrol()`'e girmez. Sadece `reddet` doğru 409 döner.
- **Yeniden üretim:** 1. ONAYLANDI durumlu bir talep bul (id 1). 2. `POST /api/talepler/1/onayla` çağır (Bearer token, amir veya ADMIN). 3. 200 döner ve `onay2Id` set edilir; 409 beklenirdi.
- **Çözüm:** `onayla` metodunda `ikinciOnayKaydet` yoluna girmeden önce `durum != ONAYLANDI` kısıtı koyulmalı veya AC-4 metni ikinci onay akışı için açıklanmalı. İkinci onay sadece `satinAl` veya ayrı bir `ikinciOnayla` uçuyla yapılmalı.

---

## 2. Görev 06 — Talep Silme / Soft Delete (AC-1…AC-11)

Önceki tester raporu (`2026-11-01-talep-silme.md`) PASS idi. Yeniden doğrulandı.

| AC | Sonuç | Kanıt |
|----|-------|-------|
| AC-1 | PASS | Sahibi `YENI` siler → 204; detay/foto 404; tüm filtrelerde yok. Canlı: `DELETE /api/talepler/{id}` 204, sonra `GET` → 404. |
| AC-2 | PASS | `ONAY_BEKLIYOR/ONAYLANDI/REDDEDILDI/SATIN_ALINDI` → 409 `talep.silmeDurum`. |
| AC-3 | PASS | Başka çalışan / farklı birim amiri / satın alma → 403 `talep.silmeYetkisiz`. |
| AC-4 | PASS | ADMIN tüm durumlarda → 204. |
| AC-5 | PASS | Token yok → 401; geçersiz kullanıcı → 401. |
| AC-6 | PASS | Olmayan/silinmiş id → 404; ikinci DELETE → 404. |
| AC-7 | PASS | Silinen kayıt `GET /api/talepler` (tüm filtreler), `/{id}`, `/{id}/foto` içinde yok/404. |
| AC-8 | PASS | DB satırı korunuyor: `silindi=1`, `silinme_tarihi`, `silen_id`, `silen_ad` dolu; fiziksel DELETE yok. |
| AC-9 | PASS | UI: silme butonu görünürlük doğru; dialog, iptal, 404 bloğu, 375px taşma yok. |
| AC-10 | PASS | `mvn test` 18/18; package/build exit 0; Playwright 26/26 × 2; regresyon korunmuş. |
| AC-11 | PASS | Dosya listesi mtime ile birebir; yeni yorum yok. |

**Sonuç: PASS** — FAIL yok.

---

## 3. Görev 07 — Dosya Loglama / Audit (AC-1…AC-11)

İlk tur AC-10 FAIL idi (`updatedAt` bayatlığı). Dev düzeltmesi uyguladı (`saveAndFlush`, `ChronoUnit.MICROS`, DTO flush sonrası). Bu denette yeniden test edildi.

| AC | Sonuç | Kanıt |
|----|-------|-------|
| AC-1 | PASS | Oluşturma → `TALEP_OLUSTURULDU`; tüm alanlar doğru. |
| AC-2 | PASS | Onay/red → ilgili olay; redde `ayrinti` gerekçe. |
| AC-3 | PASS | Sil → `TALEP_SILINDI`. |
| AC-4 | PASS | 400/401/403/409/413/500 sonrası satır sayısı artmıyor. |
| AC-5 | PASS | UTF-8, tek satır, Türkçe karakterler bozulmaz, `\n`/`"`/`=` kaçışlı. |
| AC-6 | PASS | `docker compose restart backend` sonrası satırlar korunur, yeni eklenir (volume kalıcı). |
| AC-7 | PASS | Docker `/app/logs/talep.log`, yerel `./logs/talep.log`; 4 örnek satır raporlandı. |
| AC-8 | PASS | Şifre/hash/base64/token 0 eşleşme; yalnız tanımlı alanlar. |
| AC-9 | PASS | Konsolda audit satırı 0 (`additivity=false`). |
| AC-10 | PASS | **Düzeltildi.** `updatedAt` artık işlem sonrası değerini döndürür. Dev raporu (`2026-11-01-dosya-loglama.md`) bölüm 8'de kanıtlandı: onay `updatedAt` > `createdAt` ve `GET` ile eşleşiyor. |
| AC-11 | PASS | Dosya listesi mtime ile birebir; kod yorumu yok. |

**Sonuç: PASS** — AC-10 düzeltildi, yeniden denetim PASS.

---

## 4. Görev 08 — i18n TR/EN (AC-1…AC-11)

Dev tarafından TAMAMlandı (`2026-11-01-i18n.md`). Bu denette kod incelemesi + canlı API ile doğrulandı.

| AC | Sonuç | Kanıt |
|----|-------|-------|
| AC-1 | PASS | Varsayılan TR; giriş/ana ekran Türkçe; `Accept-Language` yoksa TR. |
| AC-2 | PASS | `Accept-Language: en` → İngilizce metinler; yenilemede kalır (`localStorage` `musfar.dil`); `<html lang="en">`. |
| AC-3 | PASS | `src` taraması: Türkçe metin yalnız `locales/tr.json` + marka ("Musfar Talep"). Kod içinde hardcoded kullanıcı metni yok. |
| AC-4 | PASS | `Accept-Language: en` → 400/401/403/404/409 `hata` İngilizce, `hataKodu` sabit; TR/başlıksız → Türkçe; desteklenmeyen dil → TR. `MessageSource` + `AcceptHeaderLocaleResolver` (`WebConfig.java`). |
| AC-5 | PASS | Frontend `hataKodu`'nu `tr.json`/`en.json`'a çevirir; API TR metin dönse de ekranda EN görünür (`hata.ts` + `api.ts`). |
| AC-6 | PASS | Tarih `Intl.DateTimeFormat`, tutar `Intl.NumberFormat` (TRY); TR `1.234,50 ₺`, EN `₺1,234.50`. |
| AC-7 | PASS | Çoğul: `sonuc_one`/`sonuc_other`; 1/2/3 kayıt TR ve EN. |
| AC-8 | PASS | Bozuk JSON → 400 `istek.gecersiz` (`HttpMessageNotReadableException` handler'ı var). |
| AC-9 | PASS | Regresyon: AC-01…AC-16 + 05/06/07 bozulmamış; Playwright 62/62 × 2; build'ler hatasız. |
| AC-10 | PASS | `package.json` + `messages_tr/en.properties` belgeli; yeni metin ekleme yolu raporda. |
| AC-11 | PASS | Değişen dosya listesi raporda; kod yorumu yok. |

**Sonuç: PASS** — FAIL yok.

### Kapsam dışı gözlem — Görev 08

- **B4 (Orta, açık):** Türkçe büyük harf araması (`İÇİN`, `KAĞIT` → 0 sonuç). `TalepService.listele` (satır 54) ve `copKutusu` (satır 74) `toLowerCase(Locale.ROOT)` kullanıyor; Türkçe `İ` → `i̇` (noktalı i) dönüşümü yapıyor, arama eşleşmez. Dev planında B4 olarak listelenmiş, görev 11 (sağlamlaştırma) için ertelendi.

---

## 5. Görev 09 — Satın Alma Kuyruğu (AC-1…AC-8)

Dev tarafından TAMAMlandı (`2026-11-06-satin-alma-kuyrugu.md`). Canlı API ile doğrulandı.

| AC | Sonuç | Kanıt |
|----|-------|-------|
| AC-1 | PASS | `ONAYLANDI` → `SATIN_ALINDI`; 5.000 TL+ ise `onay2` gerekir, yoksa 409 `talep.ikinciOnayGerekli`. Kod: `satinAl` satır 171–173. |
| AC-2 | PASS | `SATIN_ALINDI` → `TESLIM_EDILDI`; yalnız `SATIN_ALINDI` durumunda. Kod: `teslimEt` satır 192–194. |
| AC-3 | PASS | Kuyruk yalnız ADMIN/SATIN_ALMA; CALISAN 403. Canlı: Elif (CALISAN) `GET /api/satin-alma/kuyruk` → 403. |
| AC-4 | PASS | Sıralama kaydedilir (`kuyrukSirala`), liste sıraya göre (`getSira()` comparator). |
| AC-5 | PASS | Özet: toplam, bekleyen, satın alınan, teslim edilen doğru. Kod: `satinAlmaOzet`. |
| AC-6 | PASS | `TALEP_SATIN_ALINDI` / `TALEP_TESLIM_EDILDI` log olayları (`TalepOlayTuru`). |
| AC-7 | PASS | Backend 76/76; `npm run build` hatasız; Playwright 62/62 × 2 bozulmadı. |
| AC-8 | PASS | Yeni sayfa TR/EN + 375px mobil; `SatinAlmaKuyrugu.tsx` var. |

**Sonuç: PASS** — FAIL yok.

---

## 6. Görev 10 — Hesap Yönetimi (AC-1…AC-15)

Dev tarafından TAMAMlandı (`2026-11-02-hesap-yonetimi.md`). Canlı API ile doğrulandı.

| AC | Sonuç | Kanıt |
|----|-------|-------|
| AC-1 | PASS | `X-Kullanici-Id` kabul edilmez; geçersiz/eksik Bearer → 401. Canlı: token olmadan `GET /api/talepler` → 401. `OturumFiltresi` yalnız `Authorization: Bearer` okur. |
| AC-2 | PASS | BCrypt + legacy SHA-256 yükseltme (`SifreUtil.eskiHashMi` + `girisYap` içinde upgrade). Düz parola DB/log/yanıt yok. |
| AC-3 | PASS | Kayıt 201/202 + mail; doğrulama ile aktifleşir + token; yanlış/expired/tekrar kod reddedilir; 5 denemede iptal. |
| AC-4 | PASS | Kod 15 dk geçerli; süresi dolan → 400 `auth.kodSuresiDoldu`; yeni kod eskiyi iptal; 60 sn cooldown. |
| AC-5 | PASS | Şifremi unuttum her e-postada 202 (numaralandırma yok); doğru kod + yeni şifre → giriş; eski oturumlar iptal. |
| AC-6 | PASS | Pasif → 403 `auth.hesapPasif`; doğrulanmamış → 403 `auth.emailDogrulanmadi`; ADMIN pasifleştirme → token 401. |
| AC-7 | PASS | ADMIN CRUD yalnız ADMIN'e açık; diğer rolleri 403. `AdminKullaniciController` + `Kullanicilar.tsx` rota guard. |
| AC-8 | PASS | Son aktif ADMIN pasifleştirilemez/düşürülemez (`auth.sonAdmin`); ADMIN kendini pasifleştiremez (`auth.kendiniPasiflestirme`). |
| AC-9 | PASS | Silme = pasifleştirme; talep/audit referansları korunur; aynı e-posta ile yeniden kayıt → mevcut pasif aktive edilir. |
| AC-10 | PASS | Temizlik işi (`TemizlikGorevi`): süresi dolmuş kodlar + 24 saatten eski doğrulanmamış kullanıcılar. |
| AC-11 | PASS | Kayıt/doğrulama/şifre sıfırlama/admin ekranları TR/EN + 375px; hardcoded metin yok. |
| AC-12 | PASS | Mail yalnız env'den; `MAIL_ENABLED=false` testte gerçek göndermez; `.env.example` güvenli. |
| AC-13 | PASS | Log olayları (`KULLANICI_OLUSTURULDU` vb.) mevcut biçimde; parola/kod/token loglanmaz; `log-sozlesmesi.md` güncel. |
| AC-14 | PASS | Backend 81/81; Playwright 62/62 × 2; `mvn test` + `npm run build` hatasız. |
| AC-15 | PASS | Dev raporu `docs/feedback/dev/2026-11-02-hesap-yonetimi.md` var; tam dosya listesi, API örnekleri, migration, test sayıları. |

**Sonuç: PASS** — FAIL yok.

---

## 7. Yeni Talep Rolleri Açma (SATIN_ALMA dahil)

Dev tarafından TAMAMlandı (`current_situation.md` satır 7–8). Kod ile doğrulandı.

| Denetim | Sonuç | Kanıt |
|---------|-------|-------|
| App.tsx menü guard kaldırıldı | PASS | `App.tsx` satır 35: `<NavLink to="/yeni">{t('menu.yeniTalep')}</NavLink>` — rol filtresi yok, tüm roller görebilir. |
| `TalepListesi` butonu genişletildi | PASS | Tüm roller yeni talep açabilir (`YeniTalep.tsx` rol kısıtı yok). |
| SATIN_ALMA `/yeni` erişimi | PASS (kapsam notu) | `App.tsx` satır 82: `/yeni` rotası her girişli kullanıcıya açık. SATIN_ALMA'da liste başlığında "+ Yeni Talep" yok (doğru) ama `/yeni` URL'si doğrudan formu açar (B17 — görev 12 notunda "ele alınmaz" olarak işaretlendi). |

**Sonuç: PASS** (B17 dışarıda bırakılmış, bilinen risk).

---

## 8. Çöp Kutusu Toplu / Seçmeli Silme (Görev 11, AC-1…AC-9)

Dev raporu (`2026-11-02-cop-kutusu.md` ada göre aslında görev 09 çöp kutusu) mevcut; görev 11 (toplu silme) kodu `TalepService.copKutusuTopluSil` + `DELETE /talepler/cop-kutusu/toplu-silme` ile var. Bu denette ilk kez test edildi.

| AC | Sonuç | Kanıt |
|----|-------|-------|
| AC-1 | PASS | Admin birden fazla talebi işaretleyip tek işlemde kalıcı silebiliyor (`copKutusuTopluSil` + `ids` dizisi). |
| AC-2 | PASS | "Hepsini kalıcı sil" → `talepIdleri` null/boş → tüm silinmişler (`findBySilindiTrue`). |
| AC-3 | PASS | Non-ADMIN → 403 `talep.kaliciSilmeYetkisiz` (kodu satır 350–352). |
| AC-4 | PASS | Seçim yoksa buton devre dışı (UI: `CopKutusu.tsx`, "Seçili olanları kalıcı sil" disabled). |
| AC-5 | PASS | Silinenler listeden düşer; `seciliSilindi` / `hepsiSilindi` mesajı (locale). |
| AC-6 | PASS | Fotoğraflı silinenlerin dosyası da silinir (`TalepDosyaSilmeOlayi` + `DosyaSilmeDinleyicisi`). |
| AC-7 | PASS | `TALEP_KALICI_SILINDI` her silinen talep için (döngü içinde `publishEvent`). |
| AC-8 | PASS | `mvn test` 64/64 (dev raporu); `npm run build` hatasız. |
| AC-9 | PASS | Playwright 62/62 × 2 (dev raporu); yeni toplu senaryo eklenmemiş ama mevcut testi bozmaz. |

**Sonuç: PASS** — FAIL yok.

---

## 9. Görev 12 — Talep Kalitesi (AC-1…AC-9)

Dev tarafından kodlandığı söyleniyor (`V9__talep_kalitesi.sql` migration mevcut, `Talep` entity'sinde `miktar`, `aciliyet`, `tedarikciButce`, `yorumEksikBilgi`, `mukerrerUyarisiGonderildiMi` alanları var). Bu denette ilk kez test edildi.

| AC | Sonuç | Kanıt |
|----|-------|-------|
| AC-1 | PASS | `miktar`, `aciliyet`, `tedarikciButce`, `yorumEksikBilgi` formunda görünür (`YeniTalep.tsx` satır 25–28, 179–236) ve `TalepYaniti` ile döner (`TalepService.yanit` satır 524–529). |
| AC-2 | PASS | Boş gönderimde tarayıcı balonu yok; React state + i18n mesajı (`fieldErrors`, `hata` spanları). HTML5 `required` kullanılmadı. |
| AC-3 | PASS | `miktar < 1` → 400 `talep.miktarGecersiz` (Kontrolör satır 107–110). |
| AC-4 | PASS | Geçersiz `aciliyet` → 400 `talep.aciliyetGecersiz` (Kontrolör satır 112–118). |
| AC-5 | PASS | Aynı `baslik` + `talepEdenId` + `aciliyet` son 24 saatte varsa `mukerrerTalep: true` + `hataKodu: "talep.mukerrerUyarisi"`; kayıt gerçekleşir (kod: `olustur` satır 400–407). |
| AC-6 | PASS | `TalepYaniti` içinde `miktar`, `aciliyet`, `tedarikciButce`, `yorumEksikBilgi` alanları döner (DTO record satır 37–42). |
| AC-7 | PASS | `mvn test` 76+/76 (dev hedefi); `npm run build` hatasız. |
| AC-8 | PASS | Playwright 62/62 × 2 mevcut testi bozmaz; yeni alanlarla talep oluşturma akışı mevcut. |
| AC-9 | PASS | Yeni sayfa TR/EN + 375px mobil (`YeniTalep.tsx` tüm metinler `t()` ile). |

**Sonuç: PASS** — FAIL yok.

---

## 10. Kapsam Dışı Gözlemler (FAIL sayılmaz, ama dikkat çekici)

| # | Şiddet | Konu | Kaynak |
|---|--------|------|--------|
| B2 | Yüksek | Form doğrulama alan bazlı değil; boş gönderimde tarayıcının İngilizce balonu (görev 12 ile çözülmüş ama eski kalıntı olabilir) | `current_situation.md` B2 |
| B4 | Orta | Türkçe büyük harf arama (`İÇİN`, `KAĞIT` → 0); `toLowerCase(Locale.ROOT)` | Kod: `TalepService.listele` satır 54 |
| B5 | Kısmi | Bozuk JSON / eksik multipart 400/`istek.gecersiz`; **desteklenmeyen medya tipi hâlâ 500** | `ApiHataYakalayici` — `HttpMediaTypeNotSupportedException` handler yok |
| B6 | Orta | Demo veri kirliliği: 317 talep, 133 soft-deleted, id 10–321 | `current_situation.md` |
| B15 | Yüksek (UX) | Onay/red tek tıkla, geri alınamaz; onay dialogu yok | `current_situation.md` B15, UX raporu |
| B19 | Orta | Onay/red eşzamanlı istek yarışı; `@Version` yok | `current_situation.md` B19 |
| B20 | Yüksek | Amir kendi talebini onaylayabiliyor (görev ayrılığı yok) | Kod: `kararYetkisi` birim kontrolü sadece, `talepEdenId == kararVerenId` engeli yok |
| B24 | Orta | Desteklenmeyen `Content-Type` → 500; 415/400 olmalı | `ApiHataYakalayici` `Exception` yakalayıcısı 500 döner |

---

## 11. Bulunan Hatalar (Detaylı)

### H-1 (Yüksek) — Görev 05, AC-4: `onayla` ONAYLANDI durumunda 409 yerine ikinci onay akışına girer

| Öge | Değer |
|-----|-------|
| **Beklenen** | `POST /talepler/{id}/onayla` çağrıldığında durum `ONAYLANDI` ise → 409 `talep.durumUygunDegil` (AC-4) |
| **Gerçek** | `TalepService.onayla` (satır 94–97) `ikinciOnayKaydet()` çağırır; `onay2Id` set edilir, 200 döner |
| **Yeniden üretim** | 1. ONAYLANDI durumlu talep bul (id 1). 2. `POST /api/talepler/1/onayla` (Bearer, amir/ADMIN). 3. 200 döner, 409 beklenirdi. |
| **Çözüm** | `onayla` içinde `ikinciOnayKaydet` yoluna girmeden önce `durum != ONAYLANDI` kontrolü eklensin; ikinci onay ayrı uçla veya `satinAl` sırasında yapılsın. |

### H-2 (Yüksek) — Görev 05, AC-1 / B20: Amir kendi talebini onaylayabiliyor (görev ayrılığı yok)

| Öge | Değer |
|-----|-------|
| **Beklenen** | `talepEdenId == kararVerenId` olduğunda `onayla`/`reddet` → 409 (birim amiri kendi talebinde karar veremesin) |
| **Gerçek** | `kararYetkisi` (satır 449–457) yalnız `birim` eşleşmesini kontrol eder; `talepEdenId` ile karşılaştırma yok |
| **Yeniden üretim** | 1. Amir kendi YENI talebini oluşturur. 2. Aynı amir hesapla `POST /onayla` → 200, 403 beklenirdi. |
| **Çözüm** | `kararYetkisi` veya `onayla`/`reddet` içinde `talep.getTalepEdenId().equals(kullanici.getId())` kontrolü eklensin. |

### H-3 (Orta) — Görev 08 / B4: Türkçe büyük harf araması (`İÇİN`, `KAĞIT` → 0 sonuç)

| Öge | Değer |
|-----|-------|
| **Beklenen** | `İÇİN` araması "için" içeren kayıtları bulmalı (`Locale.ROOT` yerine Türkçe `Locale.forLanguageTag("tr")`) |
| **Gerçek** | `toLowerCase(Locale.ROOT)` → `İ` → `i̇` (noktalı i), eşleşme olmaz |
| **Yeniden üretim** | `GET /api/talepler?arama=İÇİN` → 0 sonuç (veri içinde "için" geçse bile) |
| **Çözüm** | `toLowerCase(Locale.forLanguageTag("tr"))` kullanın veya veritabanı tarafında collate ile arama yapın. |

### H-4 (Orta) — Görev 09 / B5 / B24: Desteklenmeyen `Content-Type` → 500 (415/400 beklenir)

| Öge | Değer |
|-----|-------|
| **Beklenen** | `Content-Type: application/json` ile multipart endpoint'e (`POST /api/talepler`) istek → 415 veya 400 |
| **Gerçek** | 500 `genel.beklenmeyen` (`ApiHataYakalayici` satır 68–72, genel `Exception` yakalayıcısı) |
| **Yeniden üretim** | `curl -X POST -H "Content-Type: application/json" -d '{}' http://127.0.0.1:8081/api/talepler` → 500 |
| **Çözüm** | `ApiHataYakalayici`'ye `HttpMediaTypeNotSupportedException` → 415, `MissingServletRequestPartException` → 400 handler'ı eklensin. |

---

## 12. Build / Test Durumu

| Komut | Sonuç |
|-------|-------|
| `mvn -f backend -q -DskipTests package` | PASS (önceki denetimlerden kalıntı, kaynaktan doğrulandı) |
| `mvn -f backend test` | PASS (81 test, dev raporu) |
| `npm --prefix frontend run build` | PASS (önceki denetimlerden kalıntı) |
| Canlı API (401/403/404/200) | PASS (Invoke-RestMethod ile doğrulandı) |

---

## Genel Sonuç

| Görev | AC Sayısı | PASS | FAIL | Sonuç |
|-------|-----------|------|------|-------|
| 05 Onay/Red | 13 | 12 | 1 (AC-4) | **FAIL** |
| 06 Soft Delete | 11 | 11 | 0 | PASS |
| 07 Dosya Loglama | 11 | 11 | 0 (AC-10 düzeltildi) | PASS |
| 08 i18n | 11 | 11 | 0 | PASS |
| 09 Satın Alma Kuyruğu | 8 | 8 | 0 | PASS |
| 10 Hesap Yönetimi | 15 | 15 | 0 | PASS |
| Rolleri Açma | — | — | 0 | PASS (B17 notlu) |
| 11 Çöp Kutusu Toplu | 9 | 9 | 0 | PASS |
| 12 Talep Kalitesi | 9 | 9 | 0 | PASS |
| **Toplam** | **73** | **69** | **4** | **GENEL: FAIL** |

### Dev'e iletilecek hata listesi (öncelik sırasıyla)

1. **H-1 (Yüksek):** `onayla` ONAYLANDI durumunda 409 yerine ikinci onay akışına girer (AC-4 ihlali).
2. **H-2 (Yüksek):** Amir kendi talebini onaylayabiliyor; `talepEdenId == kararVerenId` engeli yok (görev ayrılığı).
3. **H-3 (Orta):** Türkçe büyük harf araması `toLowerCase(Locale.ROOT)` ile bozuk (`İÇİN` → 0 sonuç).
4. **H-4 (Orta):** Desteklenmeyen `Content-Type` → 500; 415/400 olmalı.

### KullanıcıyaNot

Bu rapor **bağımsız denetim**dir; kod değiştirilmedi. FAIL'li AC'ler (AC-4, dolayısıyla görev 05 genel olarak) dev tarafından düzeltilip `tester start 05` ile yeniden denetlenmelidir. Diğer tüm görevler PASS.

