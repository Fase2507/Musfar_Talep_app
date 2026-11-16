# Musfar Talep Sistemi — Mevcut Durum

Tarih: 2026-11-16
Durum: **Faz 1 + Faz 2a/2b + Pazar Araştırması/Tedarikçi (13–18) çalışıyor; Görev 19 (tedarikçi formu e-posta akışı + ortak onay sekmesi) ve Görev 20 (UX bulgu düzeltmeleri) dev tarafından uygulandı ve doğrulandı. Mobil iskelet (M01, Flutter) kuruldu. Bekleyen: enum durum sadeleştirmesi + tedarikçi başına teklif (Görev 19b adayı), M02 mobil.**

Özet:
- Görev 01–12: önceki kapsam (talep, onay/red, soft delete, loglama, i18n, satın alma kuyruğu, hesap yönetimi, çöp kutusu, talep kalitesi) korunuyor.
- Görev 13–18: pazar araştırması, tedarikçi yönetimi, UX düzeltmeleri, frontend yazdırılabilir form — dev **TAMAM**; PDF sorunu frontend print ile çözüldü (kullanıcı canlıda teyit etti).
- Görev 19 (`docs/tasks/19-tedarikci-formu-mail-akisi.md`): tedarikçi satın alma formu **e-posta akışı** — 4 gerçek tedarikçi (V14 seed), seçili tedarikçilere ayrı ayrı PDF ekli mail, gelen formun platforma yüklenmesi, SATIN_ALMA + BIRIM_AMIRI + ADMIN'in ortak "Form Onay / Yazışmalar" sekmesi (`/form-onaylar`), amir karar + zaman çizelgesi — dev **TAMAM** (102/102, 62/62, Docker rebuild OK).
- Görev 20 (`docs/tasks/20-ux-bulgu-duzeltmeleri.md`): iki UX koşusunun bulguları düzeltildi (B1–B8: ham i18n anahtarları, amir karar döngüsü, red sonrası kilitlenme, bağlamsız onay diyaloğu, buton gizleme, Miktar gösterimi, satır tıklama, form karşılaştırma tablosu; B9 inceleme: kök neden kalıcı volume + kolon kapsamı, kod gerektirmedi) — dev **TAMAM** (107/107, 62/62).
- Mobil: **M01** (`docs/tasks/M01-mobil-iskelet.md`) — `mobile/musfar_mobil` Flutter iskelet kuruldu; login ekranı gerçek backend'e bağlı, token secure storage; `flutter analyze` 0 issue, `flutter test` 11/11, `flutter build apk --debug` PASS. Rapor: `docs/feedback/mobile_dev/2026-11-15-m01-mobil-iskelet.md`. Canlı emülatör/backend provası yapılmadı (not düşüldü).
- UX: iki koşu raporu mevcut (`docs/feedback/ux/2026-11-16-ux-genel-kosu-talep-pazar-arastirma.md`, `2026-11-16-ux-gorev19-yeni-mekanikler.md`); ikinci koşu Görev 20 ile kapatıldı. `tester start 20` tetiklenmedi → **denetlenmedi**.

## 1. Ürün ve kapsam

Musfar (Afyonkarahisar otomotiv grubu) için şirket içi **talep → onay → satın alma → pazar araştırması → tedarikçi yazışması** sistemi.

Tamamlanan/uygulanan kapsam (dev):
- 8 seed kullanıcı, 4 rol; Bearer token oturumu, BCrypt/kimlik akışı
- Talep: oluşturma (miktar/aciliyet/talep kalitesi), listeleme/filtre, detay, fotoğraf; onay/red; soft delete; audit log
- Satın alma kuyruğu: satın al/teslim et, kuyruk/sıralama/özet, 5.000 TL ikinci onay
- i18n TR/EN, hesap yönetimi, çöp kutusu toplu işlemler
- Pazar araştırması: araştırma başlatma, tedarikçi seçimi, teklif kaydı, satın alma formu oluşturma, amir onay/red, **frontend yazdırılabilir form** (`/talep/:id/satin-alma-formu?print=1`, `window.print()`)
- Tedarikçi yönetimi: CRUD, sektör/arama filtresi, talep-tedarikçi ilişkisi (M2M)
- **Tedarikçi formu e-posta akışı (Görev 19):** tedarikçi kayıtlarında gerçek e-posta; seçili tedarikçilere ayrı ayrı, doldurulacak alanları boş form PDF'i ekli mail; gönderim kaydı (tarih/durum/hata + Yeniden dene); tedarikçiden dönen imzalı formun satın alma sorumlusu tarafından tedarikçiye bağlı olarak yüklenmesi; ortak "Form Onay / Yazışmalar" sekmesinde (üç rol) amir karar (gerekçe zorunlu) ve gönderildi → geldi → amir onayı bekliyor → onaylandı/reddedildi zaman çizelgesi

Faz dışı / bilinçli ertelenen: gerçek dış entegrasyonlar, otomatik sipariş, bildirim altyapısı, raporlama, log rotasyonu/arşivleme, gelişmiş finans akışları.

## 2. Mimari ve teknoloji

| Katman | Teknoloji |
|--------|-----------|
| Backend | Spring Boot 3.3.5, Spring MVC, JPA/Hibernate, Java 17, Flyway, SLF4J/Logback, OpenPDF (gönderim PDF'i) |
| Frontend | React 19, TypeScript, Vite 7, React Router, i18next + react-i18next |
| Mobil | Flutter 3.44.8 / Dart 3.12.2, Riverpod, Dio, go_router, flutter_secure_storage (`mobile/musfar_mobil`) |
| Veritabanı | MySQL 8.4 (Docker hacmi `mysql-verisi`), utf8mb4 |
| Dosya | `uploads-verisi` hacmi; tedarikçi formları uygulama dosya deposunda |
| Log | `log-verisi` hacmi, `TALEP_LOG_DIR`, `MUSFAR_AUDIT` logger |
| E-posta | Gmail SMTP (.env, gitignored); Docker'da `app.mail.enabled=false` — gönderim işaretlenir, mail gitmez |
| Konteyner | Docker Compose: mysql, backend, frontend (nginx) |
| Test | JUnit/Spring Boot Test (**107**, Görev 20 sonrası), Playwright (**62**, Görev 20 dev turunda 62/62 koşuldu), Flutter test (**11**) |

Kod düzeni (öne çıkan):
- `backend/.../domain/`: `Talep`, `Kullanici`, `Tedarikci`, `TalepTedarikci`, **`TalepTedarikciFormu`** (Görev 19), `SatinAlmaFormuDurumu`, `AmirFormDurumu`
- `backend/.../service/`: `TalepService`, `TedarikciService`, `DosyaDeposu`, `OturumFiltresi`, mail gönderimi
- `backend/.../web/`: `TalepController`, `TedarikciController`, `AuthController`, `AdminKullaniciController`, `ApiHataYakalayici`
- `frontend/src/pages/`: `SatinAlmaPazarArastirma.tsx`, `SatinAlmaFormuYazdir.tsx`, `TedarikciYonetimi.tsx`, **`FormOnayYazismalar.tsx`** (`/form-onaylar`), `TalepListesi`, `YeniTalep`, `TalepDetay`, `CopKutusu`, `Kullanicilar`
- `frontend/src/components/`: `TedarikciSecimModal.tsx`, **`TedarikciFormGonderimModal.tsx`** (gönderim + gelen form yükleme), `DilSecici`, `DurumEtiketi`
- `mobile/musfar_mobil/lib/`: `core/` (config, theme, i18n, network), `features/auth/` (login + Riverpod auth state)

## 3. Veri modeli ve roller

`Talep`: temel alanlar + onay/soft-delete + satın alma kuyruğu + talep kalitesi (V9) + pazar araştırması (V10). `Tedarikci`/`TalepTedarikci` (M2M) V11; V14: `tedarikciler.e_posta` (unique), `talep_tedarikci` gönderim alanları (`formGonderildiMi`, `formGonderimTarihi`, `formHataMesaji`), `talep_tedarikci_formlari` tablosu (dosya, yükleme bilgileri, `AmirFormDurumu`).

Roller: `CALISAN`, `BIRIM_AMIRI`, `SATIN_ALMA`, `ADMIN`
Talep durumları: `YENI`, `ONAY_BEKLIYOR`, `ONAYLANDI`, `REDDEDILDI`, `SATIN_ALINDI`, `TESLIM_EDILDI`
Form durumları: `SatinAlmaFormuDurumu` (7 değer — **sadeleştirme adayı, bkz. borç B30**), `AmirFormDurumu` (`BEKLIYOR`, `ONAYLANDI`, `REDDEDILDI`)
Kategoriler: `SARF_MALZEME`, `KIRTASIYE`, `IT_EKIPMAN`, `ATOLYE_IG`, `TEMIZLIK`, `DIGER`

Migration (Flyway): **V1–V14** uygulandı.
- V1–V8: çekirdek, onay, soft delete, hesap/oturum, satın alma kuyruğu
- V9: talep kalitesi; V10: pazar araştırması; V11: tedarikçi yönetimi
- V12: tedarikçi seed (4); V13: tedarikçi mock veri (15; toplam 19)
- **V14: tedarikçi e-posta alanı + gönderim alanları + `talep_tedarikci_formlari` + 4 gerçek tedarikçi (toplam 23)**

Gerçek tedarikçiler (V14, e-postalar gerçek — canlıda gönderim yapılmaz test dışında):
fthsvr2026@gmail.com (Kırtasiye), fase2507@gmail.com (Gıda), fatihsever2002@gmail.com (Tekstil), emine43senlik@gmail.com (Elektrik-Elektronik).

Demo hesaplar (şifre `1234`): elif id1 (ÇALISAN, İdari İşler), burak id2, merve id3, onur id4 (ÇALISAN), murat id5 (BIRIM_AMIRI, İdari İşler), zeynep id6 (SATIN_ALMA), hakan id7 (BIRIM_AMIRI, Servis), selin id8 (ADMIN).

## 4. Çalışan API (özet + yeni)

| Metot | Yol | Not |
|-------|-----|-----|
| POST | `/api/auth/login`, `/logout` | token (Bearer) |
| GET/POST | `/api/talepler`, `/api/talepler/{id}` | liste/detay/oluşturma (multipart) |
| POST | `/api/talepler/{id}/onayla`, `/reddet` | amir/ADMIN |
| DELETE | `/api/talepler/{id}` | soft delete |
| POST | `/api/talepler/{id}/satin-al`, `/teslim-et` | satın alma akışı |
| GET/POST | `/api/satin-alma/kuyruk`, `/kuyruk/sirala`, `/ozet` | kuyruk |
| POST | `/api/talepler/{id}/pazar-arastirma-baslat` | tedarikçi seçimi ile başlatma |
| POST | `/api/talepler/{id}/teklif-kaydet` | teklif kaydı |
| POST | `/api/talepler/{id}/satinalma-formu-olustur` | form akışı (backend PDF üretmez; kullanıcı yüzeyi frontend print) |
| POST | `/api/talepler/{id}/amir-onay` | amir onay/red |
| GET | `/api/talepler/{id}/satinalma-formu-indir` | fallback PDF endpoint |
| POST | `/api/talepler/{id}/satinalma-formu-gonder` | **Görev 19:** seçili tedarikçilere ayrı e-posta (PDF ekli, doldurulacak alanlar boş) |
| POST | `/api/talepler/{id}/tedarikci-formu-yukle` | **Görev 19:** gelen formu tedarikçiye bağlı yükleme (multipart, 5 MB) |
| GET | `/api/talepler/{id}/tedarikci-formlari` | **Görev 19:** talep başına yazışma listesi |
| POST | `/api/talepler/{id}/tedarikci-formu/{kayitId}/amir-karar` | **Görev 19:** amir onay/red + not |
| GET/POST/PUT/DELETE | `/api/tedarikciler` | tedarikçi CRUD (ADMIN/SATIN_ALMA) |
| GET | `/api/tedarikciler/talep/{talepId}` | talebe bağlı tedarikçiler |

Hata gövdesi: `{"hata": "...", "hataKodu": "..."}` (i18n/Accept-Language ile). Desteklenmeyen Content-Type hâlâ 500 dönebiliyor (B5/B24).

## 5. Arayüz

- Pazar Araştırması: `/satin-alma/pazar-arastirma` (SATIN_ALMA/ADMIN guard); tedarikçi seçim modalı; **"Formu E-posta ile Gönder"** (gönderim durumu/tarih/hata + Yeniden dene) ve **"Gelen formu yükle"** (`TedarikciFormGonderimModal`, tedarikçi bazında); **Görev 20 ile:** gelen form karşılaştırma tablosu, Miktar gösterimi, karar verilmiş talepte buton gizleme
- Form Onay / Yazışmalar: `/form-onaylar` (SATIN_ALMA + BIRIM_AMIRI + ADMIN) — satın alma sorumlusu gelen formu notla amire iletir, amir karar verir; zaman çizelgesi; **Görev 20 ile:** amir karar diyaloğu bağlam içerir (talep başlığı/tutar/tedarikçi/dosya), BIRIM_AMIRI kendi biriminin yazışmalarını görebilir
- Satın alma formu: `/talep/:id/satin-alma-formu?print=1` — yazdırılabilir A4 form (`SatinAlmaFormuYazdir.tsx`, `window.print()`)
- Tedarikçi Yönetimi: `/tedarikciler` (ADMIN/SATIN_ALMA), liste/filtre/CRUD, e-posta alanı
- Önceki sayfalar: giriş/kayıt/şifre, talep listesi/detay/yeni talep, çöp kutusu, kullanıcı yönetimi, satın alma kuyruğu
- Mobil uygulama (Flutter, M01): login ekranı gerçek backend'e bağlı; `/login` → `/home` iskelet

## 6. Çalıştırma ve ortam

Portlar:
- `http://localhost:5173` → Vite (strictPort; `::1` dinler, `127.0.0.1` çalışmaz — B8)
- `http://localhost:3000` → Docker frontend (nginx)
- `http://localhost:8081` → backend, `3306` → MySQL
- Mobil (Android emülatör): `--dart-define=API_BASE_URL=http://10.0.2.2:8081`

Başlatma: `powershell -ExecutionPolicy Bypass -File .\basla.ps1` (Docker + Vite). Kod/migration değişikliğinden sonra `docker compose up -d --build`.

E-posta: Gmail SMTP bilgileri `.env`'de (gitignored). Docker'da `app.mail.enabled=false` → gönderim "gönderildi" işaretlenir, mail **gitmez**; canlı gönderim yalnız kullanıcı UI'dan tetikler. Tedarikçi e-postaları gerçek — test sırasında toplu/otomatik gönderim yok.

## 7. Doğrulama durumu

- Backend: **107/107 PASS** (Görev 20 sonrası; 102 + 5 form gönderim testi).
- Frontend build: **başarılı**; Playwright: **62/62 PASS** (Görev 20 dev turunda tam koşum).
- Flutter: analyze 0 issue, test 11/11, `flutter build apk --debug` PASS.
- Docker/Flyway: V14 uygulandı (success=1), Türkçe karakterler bozulmadı; canlı API duman testi: gönderim ✓ → yükleme ✓ → amir kararı ✓ → yazışma listesi ✓; çalışan rolü 403 ✓.
- Tester: Görev 13-v2 **PASS**. Görev 19/20 için `tester start` tetiklenmedi → **denetlenmedi**.
- UX: iki koşu raporu (`2026-11-16-ux-genel-kosu-...`, `2026-11-16-ux-gorev19-yeni-mekanikler`); ekran görüntüleri `docs/feedback/ekranlar/` (ux4-*, ux5-*). Görev 19 koşusunun YÜKSEK bulguları Görev 20 ile düzeltildi; düzeltmeler sonrası bağımsız UX turu yapılmadı.

## 8. Görev geçmişi

| Görev | Konu | Durum | Rapor / not |
|-------|------|-------|-------------|
| 01–08 | Talep, onay/red, silme, loglama, i18n, Vite/port | TAMAM | önceki kayıtlar |
| 09 | Satın alma kuyruğu | TAMAM | V8 |
| 10 | Hesap yönetimi | TAMAM | dev |
| 11 | Çöp kutusu toplu silme | TAMAM | tester PASS |
| 12 | Talep kalitesi | TAMAM | V9 |
| 13 | Satın alma pazar araştırması | TAMAM | V10 |
| 13-v2 | Tedarikçi yönetimi | TAMAM (dev+tester) | V11, tester PASS |
| 14 | UX prova düzeltmeleri | TAMAM | V12 |
| 15 | PDF indir, modal UI, guard/mobil | TAMAM | 89/89; PDF UX sorunu sürmüştü |
| 16 | Tedarikçi mock verisi / düzeltmeler | TAMAM | V13 |
| 17 | PDF indirme ve resmi form (backend) | TAMAM | 89/89; indirme hatası sürmüştü |
| 18 | Frontend yazdırılabilir satın alma formu | TAMAM | kullanıcı canlıda teyit etti |
| **19** | **Tedarikçi formu e-posta akışı + ortak onay sekmesi** | **TAMAM** | V14, 102/102, 62/62; rapor `2026-11-16-gorev19-...` |
| **20** | **UX bulgu düzeltmeleri (B1–B9)** | **TAMAM** | 107/107, 62/62; rapor `2026-11-16-gorev20-...` |
| **M01** | **Flutter mobil iskelet** | **TAMAM** | `mobile/musfar_mobil`; 11/11 test; canlı emülatör provası yok |

## 9. Bilinen sorunlar ve teknik borç

| # | Önem | Konu |
|---|------|------|
| **B30** | **Yüksek (borç planı)** | **Enum durum sadeleştirmesi (Görev 19b adayı):** `SatinAlmaFormuDurumu` 7 → 3 daraltma (TEKLIF_GONDERILDI/TEKLIF_ALINDI/AMIR_ONAYI_BEKLIYOR/TESLIM_EDILDI kayıtlardan türetilebilir); boolean temizliği (`satinAlindiMi`, `teslimEdildiMi`, `formGonderildiMi`, `mukerrerUyarisiGonderildiMi`); **tedarikçi başına teklif fiyatı/teslim süresi** (bugün talep düzeyinde tek alan — Görev 19 dev raporunda 19b'ye devredildi). Migration/geriye dönük etkisi nedeniyle ayrı görev olmalı. |
| B2 | Yüksek | Form doğrulaması alan bazlı değil; bazı akışlarda tarayıcı varsayılan balonu kalabilir |
| B4 | Orta | Türkçe büyük harf araması hatalı (`toLowerCase(Locale.ROOT)` sorunu) |
| B5/B24 | Orta | Desteklenmeyen `Content-Type` hâlâ 500 dönebiliyor (415/400 hedefi) |
| B6 | Orta | Demo veri kirliliği; demo öncesi sıfırlama gerekebilir (tedarikçi kayıtları V12–V14 seed ile yeniden oluşur) |
| B8 | Düşük | Vite yalnız `::1` dinliyor |
| B10 | Süreç | Görev 04 bağımsız tester denetimi bekliyor |
| B15 | Yüksek (UX) | Onay/red tek tıkla ve geri alınamaz; onay dialogu yok |
| B19 | Orta | Optimistic locking (`@Version`) yok |
| B20 | Yüksek | Amir kendi talebini onaylayabiliyor (görev ayrılığı yok) |
| B27 | Orta | Pazar araştırma/form akışı farklı kategori ve taleplerde canlıda tekrar teyit edilmeli |
| B29 | Düşük | Backend OpenPDF artık gönderim üreticisi (Görev 19); print kullanıcı yüzeyi birincil. Font kaynağı (`fonts/arial.ttf`) ve fallback sadeleştirme değerlendirilebilir |
| B31 | Süreç | Görev 19/20 için `tester start` tetiklenmedi (denetlenmedi); düzeltme sonrası bağımsız UX turu yok |

## 10. Demo verisi

V1 seed + prova/test artıkları nedeniyle DB kirlidir. **Veri silme yapılmadı.** Tedarikçi tablosunda 23 kayıt (V12–V14: 19 eski + 4 gerçek e-postalı). Demo öncesi kullanıcı onayıyla `docker compose down -v && docker compose up -d` sıfırdan kurulum değerlendirilebilir — V14 seed gerçek tedarikçileri yeniden oluşturur.

## 11. Önerilen sonraki adımlar

1. **Görev 19b:** enum durum sadeleştirmesi + tedarikçi başına teklif fiyatı/teslim süresi (B30).
2. **Denetim:** `tester start 20` (ve 19) ile AC denetimi; gerekirse `ux start` ile düzeltme sonrası yeniden prova.
3. **Mobil M02:** talep listesi/kart tasarımı + filtreleme görevi (M01 iskelet üzerinde).
4. **Teknik borç:** B4 (Türkçe arama), B5/B24 (415/400), B15 (onay dialogu), B20 (görev ayrılığı), B19 (`@Version`) için ayrı görev dosyaları.

## 12. Ajan süreci

- `AGENTS.md`: Gilemcode kod yazmaz; iş `docs/tasks/NN-*.md` + AC ile **dev'e**, mobil işler `M*.md` ile **mobile_dev'e** gider.
- Ajanlar: `dev`, `mobile_dev`, `tester` (denetim), `ux` (persona provası) — `docs/feedback/{dev,mobile_dev,tester,ux}/`.
- **Tester/UX yalnız açık tetikleme:** `tester start` / `ux start` (görev no opsiyonel).
- Döngü: en fazla 2 düzeltme turu; 3. tur kullanıcıya çıkar.
