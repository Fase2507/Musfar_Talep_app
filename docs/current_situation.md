# Musfar Talep Sistemi — Mevcut Durum

Tarih: 2026-11-15
Durum: **Faz 1 + Faz 2a/2b akışları çalışıyor; Pazar Araştırması ve Tedarikçi Yönetimi (Görev 13–18) dev tarafından uygulandı. Satın alma formu/PDF indirme sorunu frontend yazdırılabilir forma taşınarak giderildi; kullanıcı canlıda form hatasının düzeldiğini bildirdi. Tester/UX (görev bazlı, açık tetikleme) ve tam Playwright regresyonu bekliyor.**

Özet:
- Görev 01–12: önceki kapsam (talep, onay/red, soft delete, loglama, i18n, satın alma kuyruğu, hesap yönetimi, çöp kutusu, talep kalitesi) korunuyor.
- Görev 13: Satın Alma Pazar Araştırması (V10) — dev **TAMAM**.
- Görev 13-v2 (`docs/tasks/13-satinalma-pazar-arastirma2.md`, içerik: Tedarikçi Yönetimi): V11, tedarikçi CRUD + M2M — dev **TAMAM**, tester **PASS** (AC-01..AC-06).
- Görev 14 (`docs/tasks/14-ux-duzeltmeler.md`): UX düzeltmeleri (buton, tablo/stil, V12 seed) — dev **TAMAM**.
- Görev 15 (`docs/tasks/15-pazar-arastirma-pdf-ui-ve-bulgular.md`): PDF indirme (blob) denemesi, modal UI, durum geçişi sertleştirme, tedarikçi ekleme/yenileme, guard/mobil — dev **TAMAM** (89/89, build OK).
- Görev 16/17 (veri/Docker): Tedarikçi mock verisi V13 ve Docker rebuild/Flyway uygulaması — dev **TAMAM** (DB: 19 tedarikçi, 16 aktif / 3 pasif).
- Görev 17 (`docs/tasks/17-pdf-indirme-ve-resmi-form.md`): Backend OpenPDF + indirme akışı düzeltme denemesi (Unicode font, resmi şablon, blob/hata ayrımı) — dev **TAMAM** (89/89, build OK) ancak UX provalarında indirme hatası sürdü.
- Görev 18 (`docs/tasks/18-pdf-frontend-yazdirilabilir-form.md`): PDF üretimi **frontend yazdırılabilir forma** taşındı (`/talep/:id/satin-alma-formu?print=1`, `window.print()` / "PDF olarak kaydet") — dev **KISMİ** (kod+test/build OK, Docker image güncellemesi oturumda doğrulanamadı); **kullanıcı canlıda form hatasının düzeldiğini bildirdi**.

## 1. Ürün ve kapsam

Musfar (Afyonkarahisar otomotiv grubu) için şirket içi **talep → onay → satın alma → pazar araştırması** sistemi.

Tamamlanan/uygulanan kapsam (dev):
- 8 seed kullanıcı, 4 rol; Bearer token oturumu, BCrypt/kimlik akışı
- Talep: oluşturma, listeleme/filtre, detay, fotoğraf; onay/red; soft delete; audit log
- Satın alma kuyruğu: satın al/teslim et, kuyruk/sıralama/özet, 5.000 TL ikinci onay
- i18n TR/EN, hesap yönetimi, çöp kutusu toplu işlemler, talep kalitesi alanları (V9)
- **Pazar araştırması:** onaylı talepler için araştırma başlatma, tedarikçi seçimi, teklif kaydı, satın alma formu oluşturma, amir onay/red, **form yazdırma/PDF olarak kaydetme (frontend print)**
- **Tedarikçi yönetimi:** tedarikçi CRUD, sektör/arama filtresi, talep-tedarikçi ilişkisi (M2M), modal ile seçim

Faz dışı / bilinçli ertelenen: gerçek dış entegrasyonlar, otomatik sipariş, bildirim altyapısı, raporlama, log rotasyonu/arşivleme, 5.000 TL iş kuralı ötesi gelişmiş finans akışları.

## 2. Mimari ve teknoloji

| Katman | Teknoloji |
|--------|-----------|
| Backend | Spring Boot 3.3.5, Spring MVC, JPA/Hibernate, Java 17, Flyway, SLF4J/Logback |
| Frontend | React 19, TypeScript, Vite 7, React Router, i18next + react-i18next |
| Veritabanı | MySQL 8.4 (Docker hacmi `mysql-verisi`), utf8mb4 |
| Dosya | `uploads-verisi` hacmi; form çıktıları (backend fallback) uygulama dosya deposu üzerinden |
| Log | `log-verisi` hacmi, `TALEP_LOG_DIR`, `MUSFAR_AUDIT` logger |
| Konteyner | Docker Compose: mysql, backend, frontend (nginx) |
| Test | JUnit/Spring Boot Test (**89**, son dev doğrulaması), Playwright (**62**, mevcut paket; bu oturumda tam e2e tekrar çalıştırılmadı) |

Kod düzeni (öne çıkan):
- `backend/.../domain/`: `Talep`, `Kullanici`, `Tedarikci`, `TalepTedarikci`, `SatinAlmaFormuDurumu`, vb.
- `backend/.../service/`: `TalepService`, `TedarikciService`, `DosyaDeposu`, `OturumFiltresi`, vb.
- `backend/.../web/`: `TalepController`, `TedarikciController`, `AuthController`, `AdminKullaniciController`, `ApiHataYakalayici`
- `backend/.../dto/`: talep/tedarikçi/pazar araştırma/teklif/amir onay DTO'ları
- `frontend/src/pages/`: `SatinAlmaPazarArastirma.tsx`, `SatinAlmaFormuYazdir.tsx`, `TedarikciYonetimi.tsx`, `TalepListesi`, `YeniTalep`, `TalepDetay`, `CopKutusu`, `Kullanicilar`, vb.
- `frontend/src/components/`: `TedarikciSecimModal.tsx`, `DilSecici`, `DurumEtiketi`
- `frontend/src/api.ts`, `auth.tsx`, `i18n.ts`, `App.tsx`, `styles.css`, `locales/{tr,en}.json`

## 3. Veri modeli ve roller

`Talep`: temel talep alanları + onay/soft-delete + satın alma kuyruğu + talep kalitesi (V9) + pazar araştırması alanları (V10). `Tedarikci` ve `TalepTedarikci` (M2M) V11 ile eklendi.

Roller: `CALISAN`, `BIRIM_AMIRI`, `SATIN_ALMA`, `ADMIN`
Talep durumları: `YENI`, `ONAY_BEKLIYOR`, `ONAYLANDI`, `REDDEDILDI`, `SATIN_ALINDI`, `TESLIM_EDILDI`
Pazar araştırması/form durumu: `SatinAlmaFormuDurumu` (`BEKLIYOR`, `TEKLIF_GONDERILDI`, `TEKLIF_ALINDI`, `AMIR_ONAYI_BEKLIYOR`, `ONAYLANDI`, `REDDEDILDI`, `TESLIM_EDILDI`)
Kategoriler: `SARF_MALZEME`, `KIRTASIYE`, `IT_EKIPMAN`, `ATOLYE_IG`, `TEMIZLIK`, `DIGER`

Migration (Flyway): **V1–V13** uygulandı.
- V1–V8: çekirdek, onay, soft delete, hesap/oturum, satın alma kuyruğu
- V9: talep kalitesi
- V10: satın alma pazar araştırması
- V11: tedarikçi yönetimi (ilişkisel yapı)
- V12: tedarikçi veri seed (4)
- V13: tedarikçi mock veri (15; toplam 19, 16 aktif / 3 pasif)

Demo hesaplar (şifre `1234`): elif id1 (ÇALISAN, İdari İşler), burak id2, merve id3, onur id4 (ÇALISAN), murat id5 (BIRIM_AMIRI, İdari İşler), zeynep id6 (SATIN_ALMA), hakan id7 (BIRIM_AMIRI, Servis), selin id8 (ADMIN).

## 4. Çalışan API (özet + yeni)

| Metot | Yol | Not |
|-------|-----|-----|
| POST | `/api/auth/login` | token (Bearer) |
| POST | `/api/auth/logout` | oturum kapatma |
| GET/POST | `/api/talepler`, `/api/talepler/{id}` | liste/detay/oluşturma (multipart) |
| POST | `/api/talepler/{id}/onayla`, `/reddet` | amir/ADMIN |
| DELETE | `/api/talepler/{id}` | soft delete |
| POST | `/api/talepler/{id}/satin-al`, `/teslim-et` | satın alma akışı |
| GET/POST | `/api/satin-alma/kuyruk`, `/kuyruk/sirala`, `/ozet` | kuyruk |
| POST | `/api/talepler/{id}/pazar-arastirma-baslat` | tedarikçi seçimi ile başlatma |
| POST | `/api/talepler/{id}/teklif-kaydet` | teklif kaydı |
| POST | `/api/talepler/{id}/satinalma-formu-olustur` | form durumu/akışı (Görev 18: backend PDF dosyası üretmez, akış korunur) |
| POST | `/api/talepler/{id}/amir-onay` | amir onay/red |
| GET | `/api/talepler/{id}/satinalma-formu-indir` | uyumluluk/fallback PDF endpoint'i (birincil yol frontend print) |
| GET/POST/PUT/DELETE | `/api/tedarikciler` | tedarikçi CRUD (ADMIN/SATIN_ALMA) |
| GET | `/api/tedarikciler/talep/{talepId}` | talebe bağlı tedarikçiler |

Hata gövdesi: `{"hata": "...", "hataKodu": "..."}` (i18n/Accept-Language ile). Desteklenmeyen Content-Type hâlâ 500 dönebiliyor (B24).

## 5. Arayüz

- Pazar Araştırması: `/satin-alma/pazar-arastirma` (SATIN_ALMA/ADMIN guard), tedarikçi seçim modalı, teklif/form/amir işlemleri.
- Satın alma formu: `/talep/:id/satin-alma-formu?print=1` — yazdırılabilir A4 form (`SatinAlmaFormuYazdir.tsx`, `window.print()` ile "PDF olarak kaydet"); pazar araştırması ekranından tetiklenir.
- Tedarikçi Yönetimi: `/tedarikciler` (ADMIN/SATIN_ALMA), liste/filtre/CRUD.
- Önceki sayfalar: giriş/kayıt/şifre, talep listesi/detay/yeni talep, çöp kutusu, kullanıcı yönetimi, satın alma kuyruğu.
- i18n TR/EN, 375px hedefi (kısmi iyileştirmeler; canlı doğrulama önerilir).

## 6. Çalıştırma ve ortam

Portlar:
- `http://localhost:5173` → Vite (strictPort)
- `http://localhost:3000` → Docker frontend (nginx)
- `http://localhost:8081` → backend, `3306` → MySQL
- Vite yalnız `::1` dinliyor; `127.0.0.1:5173` çalışmaz (B8)

Başlatma: `powershell -ExecutionPolicy Bypass -File .\basla.ps1` (Docker + Vite). Kod/migration değişikliklerinden sonra `docker compose up -d --build` gerekebilir.

## 7. Doğrulama durumu

- Backend: **89/89 PASS** (son dev doğrulaması; `mvn -f backend test`).
- Frontend build: **başarılı** (`npm --prefix frontend run build`).
- Playwright: **62/62** (önceki kayıtlar, 5173+3000). Görev 13–18 sonrası tam Playwright koşumu yapılmadı → **yeniden doğrulama önerilir**.
- Tester: Görev 13-v2 **PASS** (AC-01..AC-06). Görev 17/18 için `tester start` tetiklenmedi → **denetlenmedi**.
- UX: 2026-11-14/15 raporları mevcut (`docs/feedback/ux/2026-11-14-ux-pazar-arastirma*.md`, `2026-11-15-ux-gorev16-dogrulama.md`, `2026-11-15-pdf-form-dev-raporu.md`, ekran görüntüleri). Görev 17 sırasında indirme hatası tekrarlandı; Görev 18 sonrası **kullanıcı canlıda form hatasının düzeldiğini bildirdi** (ayrı `ux start` raporu yok).

**PDF indirme sorunu (çözüldü — kullanıcı teyidi):**
- Kök neden: frontend indirme akışının PDF baytlarını JSON olarak parse etmesi (`Unexpected token '%', "%PDF-1.4..."`) ve 3000'de eski Docker frontend image'ının çalışmaya devam etmesi.
- Çözüm: form üretimi frontend yazdırılabilir görünüme taşındı (`SatinAlmaFormuYazdir.tsx`, `window.print()`); `api.ts` blob+JSON-parse akışı kaldırıldı. Backend PDF endpoint'i uyumluluk/fallback olarak bırakıldı.
- Not: dev oturumunda `docker compose up -d --build` zaman aşımına takıldığı için konteyner yenilemesi araçla doğrulanamadı; kullanıcı canlı doğrulamayı yaptı.

## 8. Görev geçmişi

| Görev | Konu | Durum | Rapor / not |
|-------|------|-------|-------------|
| 01 | Talep modülü | TAMAM | tester/ux geçmişi mevcut |
| 02 | Vite IPv6/proxy | TAMAM | dev |
| 03 | 403 ve port karmaşası | TAMAM | dev/tester |
| 04 | Kalıcı başlatma + 500 mesajı | TAMAM (dev) | bağımsız tester turu yok (B10) |
| 05 | Onay/red | TAMAM | dev+tester+ux |
| 06 | Talep silme (soft delete) | TAMAM | dev+tester+ux |
| 07 | Dosya loglama | TAMAM (dev) | yeniden denetim opsiyonel |
| 08 | i18n TR/EN | TAMAM | dev raporu + e2e geçmişi |
| 09 | Satın alma kuyruğu | TAMAM | dev |
| 10 | Hesap yönetimi | TAMAM | dev |
| 11 | Çöp kutusu toplu silme | TAMAM | — |
| 12 | Talep kalitesi | TAMAM | V9 |
| 13 | Satın alma pazar araştırması | TAMAM (dev) | V10 |
| 13-v2 | Tedarikçi yönetimi + pazar araştırma revizyonu | TAMAM (dev+tester) | V11, tester PASS |
| 14 | UX prova düzeltmeleri | TAMAM (dev) | V12, ux rev2 |
| 15 | PDF indir, modal UI, durum geçişi, guard/mobil | TAMAM (dev) | 89/89; PDF indirme UX'ta sorunlu kalmıştı |
| 16 | Tedarikçi mock verisi / i18n-PDF düzeltmeleri | TAMAM (dev) | V13, build/test OK |
| 17 | PDF indirme ve resmi form (backend odaklı) | TAMAM (dev) | 89/89; indirme hatası UX'ta sürdü |
| 18 | Frontend yazdırılabilir satın alma formu | KISMİ (dev) + kullanıcı canlı doğruladı | frontend print; Docker image doğrulaması manuel |

## 9. Bilinen sorunlar ve teknik borç

| # | Önem | Konu |
|---|------|------|
| B2 | Yüksek | Form doğrulaması alan bazlı değil; bazı akışlarda tarayıcı varsayılan balonu kalabilir |
| B3 | Kısmi | Talep kalitesi alanları V9 ile eklendi; kalan UX/iş kuralı boşlukları gözden geçirilmeli |
| B4 | Orta | Türkçe büyük harf araması hatalı (`toLowerCase(Locale.ROOT)` sorunu) |
| B5/B24 | Kısmi/Orta | Bozuk/eksik içeriklerde iyileştirme var; desteklenmeyen `Content-Type` hâlâ 500 `genel.beklenmeyen` olabilir (415/400 hedefi) |
| B6 | Orta | Demo veri kirliliği; demo öncesi sıfırlama gerekebilir |
| B8 | Düşük | Vite yalnız `::1` dinliyor; `127.0.0.1:5173` çalışmıyor |
| B10 | Süreç | Görev 04 bağımsız tester denetimi bekliyor |
| B15 | Yüksek (UX) | Onay/red tek tıkla ve geri alınamaz; onay dialogu yok |
| B19 | Orta | Optimistic locking (`@Version`) yok |
| B20 | Yüksek | Amir kendi talebini onaylayabiliyor (görev ayrılığı yok) |
| B26 | Yüksek (doğrulama) | Görev 13–18 sonrası tam Playwright regresyonu ve `tester start`/`ux start` ile uçtan uca doğrulama yapılmadı |
| B27 | Orta | "Pazar Araştırması Başlat" / teklif / form akışı farklı kategori ve taleplerde canlı ortamda tekrar teyit edilmeli |
| B28 | Düşük | Tedarikçi aktif/pasif sayısı (16/3) seed ile tutarlı; beklenti dokümante edilmeli |
| B29 | Düşük | Backend OpenPDF/PDF fallback kodu ve font kaynağı (`TalepService.satinAlmaFormuPdfOlustur`, `fonts/arial.ttf`) birincil yol olmadığı için sadeleştirme/temizlik değerlendirilebilir |

## 10. Demo verisi

V1 seed + prova/test artıkları nedeniyle DB kirlidir. **Veri silme yapılmadı.** Tedarikçi tablosunda V12+V13 ile 19 kayıt (16 aktif, 3 pasif) bulunur. Demo öncesi kullanıcı onayıyla `docker compose down -v && docker compose up -d` ile sıfırdan kurulum değerlendirilebilir.

## 11. Önerilen sonraki adımlar

1. **Doğrulama:** `tester start 18` (ve/veya 17) ile AC denetimi; `ux start` ile yazdırılabilir form kalitesi, "Seç ve Başlat"/teklif/amir akışı ve 375px/mobil kontrolü.
2. **Regresyon:** Çalışan ortamda Playwright 62 testinin 5173+3000 üzerinde tekrar koşumu.
3. **Teknik borç:** B4 (Türkçe arama), B5/B24 (415/400), B15 (onay dialogu), B20 (görev ayrılığı), B19 (`@Version`), B29 (OpenPDF fallback sadeleştirme) için ayrı görev dosyaları.
4. **Süreç:** `tester`/`ux` yalnız kullanıcı tetiklemesiyle (`tester start`, `ux start`); tetiklenmeyen raporlar "denetlenmedi/prova edilmedi" olarak kalır.

## 12. Ajan süreci

- `AGENTS.md`: Gilemcode kod yazmaz; iş `docs/tasks/NN-*.md` + AC ile dev'e gider.
- Ajanlar: `dev` (kod + build + rapor), `tester` (denetim), `ux` (persona provası, `docs/feedback/`).
- **Tester/UX yalnız açık tetikleme:** `tester start` / `ux start` (görev no opsiyonel).
- Geri bildirim: `docs/feedback/dev/`, `docs/feedback/tester/`, `docs/feedback/ux/`.
- Döngü: en fazla 2 düzeltme turu; 3. tur kullanıcıya çıkar.
