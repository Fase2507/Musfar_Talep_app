# Musfar Talep Sistemi — Mevcut Durum
Tarih: 2026-11-20

Durum: **Faz 1 + Faz 2a/2b + Pazar Araştırması/Tedarikçi (13–18) çalışıyor; Görev 19–31c + Görev 32 tamamlandı. Görev 24 bağımsız doğrulamada PASS; Görev 23/25/26/27/28/30 ek denetim görmedi; Görev 29 ve 31b/31c CSS/mantıksal düzenlemeler. Görev 30'da eşik ayarı Form Onay sayfasına taşındı ve canlı API üzerinden doğrulandı; Backend Docker build'i Maven `dependency:go-offline` adımında takıldığı için güncel JAR yerel derleme çıktısından servise alındı; eşik API'leri 5000 döndürüyor. Son genel UX provası 2026-11-20'de yapıldı ve yüksek/orta bulguları Görev 28'de ele alındı; kullanıcı geri bildirimiyle navbar scroll'u Görev 29'da kaldırıldı. Mobil en sona ertelendi; Amir onay ayrılığı (B20) şirket toplantısı sonrasına bırakıldı. Test sahipliği netleştirildi: dev yalnızca derleme yapar; mvn test/E2E yalnızca kullanıcı açıkça `test yap` derse koşulur.**

Özet:
- Görev 01–12: önceki kapsam (talep, onay/red, soft delete, loglama, i18n, satın alma kuyruğu, hesap yönetimi, çöp kutusu, talep kalitesi) korunuyor.
- Görev 13–18: pazar araştırması, tedarikçi yönetimi, UX düzeltmeleri, frontend yazdırılabilir form — dev **TAMAM**; PDF sorunu frontend print ile çözüldü (kullanıcı canlıda teyit etti).
- Görev 19–22: tedarikçi formu e-posta akışı, UX bulgu düzeltmeleri, ikinci onay (5.000 TL+), yazışma modalı aşama kilidi — **TAMAM**; Görev 19/20 bağımsız doğrulamada **PASS** (19/19 AC).
- Görev 23: sıralama (aciliyet/tutar), aciliyet ve ≥5.000 TL filtreleri, duruma duyarlı satır butonu, reddedilen form satır tutarlılığı, çöp kutusu yıkıcı buton güvenliği, menü sayaç rozetleri, aciliyet renkleri — dev **TAMAM** (117 test, 62/62 E2E, build OK).
- Görev 24: otomatik yedekleme/restore (`scripts/yedekle.ps1`), Logback boyut+zaman rotasyonu, oturum temizliği — dev **TAMAM**, bağımsız doğrulama **PASS** (AC-1..AC-5; restore provası kanıtlı).
- Görev 25: ikinci onay için bağımsız audit olayı (`TALEP_IKINCI_ONAYLANDI`), tedarikçi form olaylarının standardizasyonu, `docs/log-sozlesmesi.md` senkronu — dev **TAMAM** (118 test).
- Görev 26: kuyruk sıralama deadlock çözümü (`PESSIMISTIC_WRITE` + `ORDER BY id ASC`), DB seviyesinde Türkçe arama (V16 `utf8mb4_turkish_ci`), 415/400 Content-Type; revizyonda HikariCP, Caffeine cache, `satinAlmaOzet`/`copKutusu` DB aggregate/JPQL — dev **TAMAM** (131 test, build OK).
- Görev 27: tedarikçi bazlı teklif fiyatı/teslim süresi/not (V17), çoklu teklif karşılaştırma matrisi, "En Uygun Fiyat"/"Teklif Bekleniyor", yazdırılabilir form dökümü — dev **TAMAM** (yalnızca derleme; test/E2E koşulmadı).
- Görev 28: son UX raporlarındaki hatalar (kuyruk `{ad}` placeholder'ı, form/geribildirim ve amir karar deneyimi) düzeltildi; 5.000 TL ikinci onay eşiği yönetici tarafından değiştirilebilir hale getirildi (V18 `sistem_ayarlari`, admin GET/PUT endpoint'i) — dev **TAMAM** (yalnızca derleme; test/E2E koşulmadı). Bu görev için ek denetim/UX provası yapılmadı.
- Görev 29: kullanıcı şikayeti üzerine navbar'daki yatay scroll tamamen kaldırıldı; `.ustbar-ic` genişliği 1440px'e çıkarıldı; yalnızca navbar buton/link padding ve boşlukları estetik olarak düzenlendi — dev **TAMAM**, `npm --prefix frontend run build` başarılı. Görsel/E2E doğrulama yapılmadı.
- Görev 30: satın alma eşiği kartı Kullanıcı Yönetimi'nden `/form-onaylar` sayfasına taşındı; yalnızca ADMIN'e gösteriliyor. Eşik değiştirme API'si canlı backend üzerinde 5100'e güncellenip kalıcılığı doğrulandı, ardından mevcut değer 5000'e geri alındı. Runtime hatasını gidermek için kaynak kod değişikliği yapılmadı; neden eski backend JAR'ının eşik controller'larını içermemesiydi.
- Görev 31b: çöp kutusu her silinmiş talep `article.cop-kart` için selection checkbox'ını en sağ üstte (`CopKutusu.tsx`/`styles.css`, `top: 6px; right: 8px; z-index: 2`) konumlandırdı. Dev raporu: `docs/feedback/dev/2026-11-20-gorev31b-copkutusu-secim-checkbox-saag-ust.md`.
- Görev 31c: kontrol raporu `docs/feedback/dev/2026-11-20-gorev31c-dogrulama.md`; kod analizinde `.cop-islem-cubugu` bloğu `.sayfa-baslik` hemen altına taşındı, absolute `top/right` kuralı kaldırıldı, `justify-content: flex-end`, `flex-wrap` ile header altına sağda hizalı bar olması sağlandı; 31b selection checkbox korundu; build başarılı. Screenshot `çöp_kutusu_secileni_sil3.png` mevcut, manuel görsel analiz yapılmadı (bu modelde image girişi yok).
- Gelen form badge düzeltmesi: backend `bekleyenFormSayisi` ile gerçek bekleyen form sayısı; FormOnayYazismalar bekleyen formlu talebi önce seçiyor. Kullanıcı isteğiyle App.tsx'teki "gelen form" badge span'ı kaldırıldı; link/rota korundu.
- UI: buton padding/margin düzeltmeleri ve talep kartı aciliyet renkleri uygulandı.
- Mobil: **M01** (`docs/tasks/M01-mobil-iskelet.md`) — Flutter iskelet; login gerçek backend'e bağlı, token secure storage; `flutter analyze` 0 issue, `flutter test` 11/11, `flutter build apk --debug` PASS. Canlı emülatör provası yapılmadı.
- UX: dört koşu raporu mevcut (`2026-11-16-ux-genel-kosu-...`, `2026-11-16-ux-gorev19-yeni-mekanikler`, `2026-11-17-ux-kapsamli-tarama`, `2026-11-17-ux-gorev22-dogrulama`). Görev 22 bağımsız UX doğrulaması 12/12 PASS.
- **2026-11-23 — Kullanıcı tetiklemesiyle 4 rol (Elif/Murat/Zeynep/Selin) uçtan uca canlı UX provası yapıldı:** `docs/feedback/ux/2026-11-23-ux-4-rol-silme-ve-akış-provası.md` (52 ekran görüntüsü). Kullanıcı şikâyeti tekrarlandı: silme yalnızca açık diğer sekmede listeye yansımıyor. Ayrıca eşik metni 5.000/7.500 çelişkisi, onaylı form PDF'sinin yanlış durum yazması ve teklif satırlarının birbirini silmesi bulundu. Görev 34 ile dev **TAMAM**; koordinatör `npm run build` ve `mvn -f backend -q -DskipTests package` ile tekrar doğruladı. Test/E2E koşulmadı; canlı eşik 7500 korundu, prova senaryosu 8.000 TL'ye uyarlandı.

## 1. Ürün ve kapsam

Musfar (Afyonkarahisar otomotiv grubu) için şirket içi **talep → onay → satın alma → pazar araştırması → tedarikçi yazışması** sistemi.

Tamamlanan/uygulanan kapsam (dev):
- 8 seed kullanıcı, 4 rol; Bearer token oturumu, BCrypt/kimlik akışı
- Talep: oluşturma (miktar/aciliyet/talep kalitesi), listeleme/filtre/sıralama, detay, fotoğraf; onay/red; soft delete; audit log
- Satın alma kuyruğu: satın al/teslim et, kuyruk/sıralama/özet, 5.000 TL ikinci onay
- i18n TR/EN, hesap yönetimi, çöp kutusu toplu işlemler
- Pazar araştırması: araştırma başlatma, tedarikçi seçimi, **tedarikçi bazlı teklif kaydı**, satın alma formu oluşturma, amir onay/red, **frontend yazdırılabilir form** (`/talep/:id/satin-alma-formu?print=1`, `window.print()`)
- Tedarikçi yönetimi: CRUD, sektör/arama filtresi, talep-tedarikçi ilişkisi (M2M)
- **Tedarikçi formu e-posta akışı (Görev 19):** tedarikçi kayıtlarında gerçek e-posta; seçili tedarikçilere ayrı ayrı, doldurulacak alanları boş form PDF'i ekli mail; gönderim kaydı (tarih/durum/hata + Yeniden dene); tedarikçiden dönen imzalı formun satın alma sorumlusu tarafından tedarikçiye bağlı olarak yüklenmesi; ortak "Form Onay / Yazışmalar" sekmesinde (üç rol) amir karar (gerekçe zorunlu) ve gönderildi → geldi → amir onayı bekliyor → onaylandı/reddedildi zaman çizelgesi
- **Çoklu teklif karşılaştırma (Görev 27):** her tedarikçi için ayrı fiyat/teslim/not; en düşük fiyat yeşil "En Uygun Fiyat"; teklifsiz tedarikçi "Teklif Bekleniyor"; yazdırılabilir formda tedarikçi bazlı döküm
- Operasyonel altyapı (Görev 24): yedekleme/restore betiği, log rotasyonu, oturum temizliği

Faz dışı / bilinçli ertelenen: gerçek dış entegrasyonlar, otomatik sipariş, bildirim altyapısı, raporlama, gelişmiş finans akışları, async mail/PDF, sayfalama (Görev 23 kapsamı dışında bırakıldı).

## 2. Mimari ve teknoloji

| Katman | Teknoloji |
|--------|-----------|
| Backend | Spring Boot 3.3.5, Spring MVC, JPA/Hibernate, Java 17, Flyway, SLF4J/Logback, OpenPDF (gönderim PDF'i), Caffeine cache |
| Frontend | React 19, TypeScript, Vite 7, React Router, i18next + react-i18next |
| Mobil | Flutter 3.44.8 / Dart 3.12.2, Riverpod, Dio, go_router, flutter_secure_storage (`mobile/musfar_mobil`) |
| Veritabanı | MySQL 8.4 (Docker hacmi `mysql-verisi`), utf8mb4; arama kolonları `utf8mb4_turkish_ci` (V16) |
| Bağlantı havuzu | HikariCP: maximum-pool-size 20, minimum-idle 5, connection-timeout 20000, leak-detection-threshold 5000 |
| Önbellek | Caffeine (JVM içi): tedarikçi listesi, maximumSize 1000, expireAfterWrite 10m; yazma sonrası evict |
| Dosya | `uploads-verisi` hacmi; tedarikçi formları uygulama dosya deposunda |
| Log | `log-verisi` hacmi, `TALEP_LOG_DIR`, `MUSFAR_AUDIT` logger; 50MB dosya, 90 gün, 3GB cap |
| E-posta | Gmail SMTP (.env, gitignored); Docker'da `app.mail.enabled=false` — gönderim işaretlenir, mail gitmez (çalışan ortamda `MAIL_ENABLED=true` gözlemi kaydedildi) |
| Konteyner | Docker Compose: mysql, backend, frontend (nginx) |
| Test | JUnit/Spring Boot Test (**131**, Görev 26 revizyonu sonrası; Görev 28/31b/31c yalnız derleme), Playwright (**62**, son tam koşum Görev 23), Flutter test (**11**) |
| Sistem ayarı | `sistem_ayarlari` tablosu (V18), `satin_alma_esigi` varsayılan **5000**, Caffeine cache'li `AyarlarService`, ADMIN GET/PUT endpoint'i |

Kod düzeni (öne çıkan):
- `backend/.../domain/`: `Talep`, `Kullanici`, `Tedarikci`, `TalepTedarikci` (teklif kolonları), `TalepTedarikciFormu`, `SatinAlmaFormuDurumu`, `AmirFormDurumu`
- `backend/.../service/`: `TalepService`, `TedarikciService` (`@Cacheable`/`@CacheEvict`), `DosyaDeposu`, `OturumFiltresi`, mail gönderimi
- `backend/.../web/`: `TalepController`, `TedarikciController`, `AuthController`, `AdminKullaniciController`, `ApiHataYakalayici`
- `frontend/src/pages/`: `SatinAlmaPazarArastirma.tsx` (tedarikçi bazlı teklif matrisi), `SatinAlmaFormuYazdir.tsx`, `TedarikciYonetimi.tsx`, `FormOnayYazismalar.tsx` (`/form-onaylar`), `TalepListesi`, `YeniTalep`, `TalepDetay`, `CopKutusu`, `Kullanicilar`
- `frontend/src/components/`: `TedarikciSecimModal.tsx`, `TedarikciFormGonderimModal.tsx`, `DilSecici`, `DurumEtiketi`
- `mobile/musfar_mobil/lib/`: `core/` (config, theme, i18n, network), `features/auth/` (login + Riverpod auth state)

## 3. Veri modeli ve roller

`Talep`: temel alanlar + onay/soft-delete + satın alma kuyruğu + talep kalitesi (V9) + pazar araştırması (V10). `Tedarikci`/`TalepTedarikci` (M2M) V11; V14: `tedarikciler.e_posta` (unique), `talep_tedarikci` gönderim alanları (`formGonderildiMi`, `formGonderimTarihi`, `formHataMesaji`), `talep_tedarikci_formlari` tablosu (dosya, yükleme bilgileri, `AmirFormDurumu`). V17: `talep_tedarikci` üzerinde `teklif_fiyati`, `teslim_suresi`, `teklif_notu`, `teklif_kayit_tarihi`; eski talep düzeyi teklif ilk tedarikçi satırına göç edildi.

Roller: `CALISAN`, `BIRIM_AMIRI`, `SATIN_ALMA`, `ADMIN`
Talep durumları: `YENI`, `ONAY_BEKLIYOR`, `ONAYLANDI`, `REDDEDILDI`, `SATIN_ALINDI`, `TESLIM_EDILDI`
Form durumları: `SatinAlmaFormuDurumu` (7 değer — enum sadeleştirmesi hâlâ borç B30), `AmirFormDurumu` (`BEKLIYOR`, `ONAYLANDI`, `REDDEDILDI`)
Kategoriler: `SARF_MALZEME`, `KIRTASIYE`, `IT_EKIPMAN`, `ATOLYE_IG`, `TEMIZLIK`, `DIGER`

Migration (Flyway): **V1–V18** uygulandı.
- V1–V8: çekirdek, onay, soft delete, hesap/oturum, satın alma kuyruğu
- V9: talep kalitesi; V10: pazar araştırması; V11: tedarikçi yönetimi
- V12: tedarikçi seed (4); V13: tedarikçi mock veri (15; toplam 19)
- V14: tedarikçi e-posta alanı + gönderim alanları + `talep_tedarikci_formlari` + 4 gerçek tedarikçi (toplam 23)
- V15: `talepler.onay2_ad`, `onay2_notu` — ikinci onay kaydı (Görev 21)
- **V16: `baslik`, `aciklama`, `birim` → `utf8mb4_turkish_ci` + JDBC `connectionCollation` (Görev 26)**
- **V17: `talep_tedarikci` teklif kolonları + veri göçü (Görev 27)**
- **V18: `sistem_ayarlari` tablosu + `satin_alma_esigi` varsayılan 5000 (Görev 28)**

Gerçek tedarikçiler (V14, e-postalar gerçek — canlıda gönderim yapılmaz test dışında):
fthsvr2026@gmail.com (Kırtasiye), fase2507@gmail.com (Gıda), fatihsever2002@gmail.com (Tekstil), emine43senlik@gmail.com (Elektrik-Elektronik).

Demo hesaplar (şifre `1234`): elif id1 (ÇALISAN, İdari İşler), burak id2, merve id3, onur id4 (ÇALISAN), murat id5 (BIRIM_AMIRI, İdari İşler), zeynep id6 (SATIN_ALMA), hakan id7 (BIRIM_AMIRI, Servis), selin id8 (ADMIN).

## 4. Çalışan API (özet + yeni)

| Metot | Yol | Not |
|-------|-----|-----|
| POST | `/api/auth/login`, `/logout` | token (Bearer) |
| GET/POST | `/api/talepler`, `/api/talepler/{id}` | liste/detay/oluşturma (multipart); sıralama/filtre |
| POST | `/api/talepler/{id}/onayla`, `/reddet` | amir/ADMIN |
| DELETE | `/api/talepler/{id}` | soft delete |
| POST | `/api/talepler/{id}/satin-al`, `/teslim-et` | satın alma akışı |
| GET/POST | `/api/satin-alma/kuyruk`, `/kuyruk/sirala`, `/ozet` | kuyruk; deadlock korumalı sıralama; DB aggregate özet |
| POST | `/api/talepler/{id}/pazar-arastirma-baslat` | tedarikçi seçimi ile başlatma |
| POST | `/api/talepler/{id}/teklif-kaydet` | **Görev 27:** gövde `{tedarikciId, fiyat, teslimSuresi, not}`; teklif tedarikçi satırına yazılır |
| POST | `/api/talepler/{id}/satinalma-formu-olustur` | form akışı (backend PDF üretmez; kullanıcı yüzeyi frontend print) |
| POST | `/api/talepler/{id}/amir-onay` | amir onay/red |
| GET | `/api/talepler/{id}/satinalma-formu-indir` | fallback PDF endpoint |
| POST | `/api/talepler/{id}/satinalma-formu-gonder` | Görev 19: seçili tedarikçilere ayrı e-posta (PDF ekli, alanlar boş) |
| POST | `/api/talepler/{id}/tedarikci-formu-yukle` | Görev 19: gelen formu tedarikçiye bağlı yükleme (multipart, 5 MB) |
| GET | `/api/talepler/{id}/tedarikci-formlari` | Görev 19: talep başına yazışma listesi; tedarikçi bazlı teklif alanları |
| POST | `/api/talepler/{id}/tedarikci-formu/{kayitId}/amir-karar` | Görev 19: amir onay/red + not |
| POST | `/api/talepler/{id}/ikinci-onay` | Görev 21: ADMIN ikinci onay (5.000 TL+ ONAYLANDI talep) |
| GET/POST/PUT/DELETE | `/api/tedarikciler` | tedarikçi CRUD (ADMIN/SATIN_ALMA); liste Caffeine cache'li |
| GET | `/api/tedarikciler/talep/{talepId}` | talebe bağlı tedarikçiler + teklif bilgileri |
| GET/PUT | `/api/admin/ayar/satin-alma-esigi` | **Görev 28:** ADMIN satın alma eşiğini okur/günceller (varsayılan 5000) |
| GET | `/api/ayar/satin-alma-esigi` | **Görev 28:** frontend için güncel eşik |
| PUT | `/api/talepler/{id}` | **Görev 28:** çalışan kendi "Yeni" talebini düzenler |

Hata gövdesi: `{"hata": "...", "hataKodu": "..."}` (i18n/Accept-Language ile). Desteklenmeyen Content-Type artık **415** döner (`istek.medyaTuru`); 500 değil. 5.000 TL eşiği artık hardcoded değil; `sistem_ayarlari.satin_alma_esigi` üzerinden ADMIN tarafından güncellenebilir.

## 5. Arayüz

- Pazar Araştırması: `/satin-alma/pazar-arastirma` (SATIN_ALMA/ADMIN guard); tedarikçi seçim modalı; **"Formu E-posta ile Gönder"** (gönderim durumu/tarih/hata + Yeniden dene) ve **"Gelen formu yükle"** (`TedarikciFormGonderimModal`, tedarikçi bazında); **Görev 27:** tedarikçi bazlı teklif girişi/karşılaştırma tablosu, en uygun fiyat rozeti, teklif bekleniyor durumu
- Form Onay / Yazışmalar: `/form-onaylar` (SATIN_ALMA + BIRIM_AMIRI + ADMIN) — satın alma sorumlusu gelen formu notla amire iletir, amir karar verir; zaman çizelgesi; bağlamlı karar diyaloğu; tedarikçi bazlı teklif karşılaştırma
- Satın alma formu: `/talep/:id/satin-alma-formu?print=1` — yazdırılabilir A4 form; tüm tedarikçilerin kendi teklifleri dökümde
- Tedarikçi Yönetimi: `/tedarikciler` (ADMIN/SATIN_ALMA), liste/filtre/CRUD, e-posta alanı
- Talep listesi: aciliyet/tutar sıralama, aciliyet ve ≥5.000 TL filtreleri (eşik güncel değerden okunur), aciliyet renk rozetleri, sayfa başına sayaç/badge
- Satın alma kuyruğu: onay sütununda gerçek karar veren adı; `{ad}` placeholder kaldırıldı
- Form Onay / Yazışmalar: satın alma eşiği kartı yalnızca ADMIN'e görünür; GET/PUT ile eşik güncellenebilir (Görev 30). Screenshot `çöp_kutusu_secileni_sil3.png` mevcut, manuel görsel analiz yapılmadı (bu modelde image girişi yok).
- Navbar: buton padding/margin düzeltildi; `.ustbar-ic` genişliği 1440px, taşmayı önleyici kurallar; CSS-only.
- Talep detayı: mükerrer uyarısı, "Karara git" kısayolu; çalışan kendi "Yeni" talebini düzenleyebilir; form gönderim geri bildirimi iyileştirildi
- Çöp kutusu: her silinmiş talep `article.cop-kart` için selection checkbox'ını en sağ üstte; “Seçili olanları Sil”/“Hepsini Sil” butonları `CopKutusu.tsx`/`styles.css`’te aralıklı hale getirildi; toolbar `.cop-islem-cubugu` bloğu `.sayfa-baslik` altına taşındı (`flex-wrap`/`max-width`, absolute `top/right` kuralı kaldırıldı); Screenshot `çöp_kutusu_secileni_sil3.png` mevcut.
- Menü: BIRIM_AMIRI için karar bekleyen sayaç rozeti; "gelen form" badge span'ı kullanıcı isteğiyle kaldırıldı (link/rota korunuyor)
- Önceki sayfalar: giriş/kayıt/şifre, talep listesi/detay/yeni talep, çöp kutusu, kullanıcı yönetimi, satın alma kuyruğu
- Mobil uygulama (Flutter, M01): login ekranı gerçek backend'e bağlı; `/login` → `/home` iskelet

## 6. Çalıştırma ve ortam

Portlar:
- `http://localhost:5173` → Vite (strictPort; `::1` dinler, `127.0.0.1` çalışmaz — B8)
- `http://localhost:3000` → Docker frontend (nginx)
- `http://localhost:8081` → backend, `3306` → MySQL
- `8097/8098/8099` → dev doğrulama sırasında geçici başlatılan yerel backend (`java -jar ... --server.port=...`); canlı sistem portu değildir, kapatılabilir
- Mobil (Android emülatör): `--dart-define=API_BASE_URL=http://10.0.2.2:8081`

Başlatma: `powershell -ExecutionPolicy Bypass -File .\basla.ps1` (Docker + Vite). Kod/migration değişikliğinden sonra `docker compose up -d --build`.

2026-11-20 backend runtime notu: `docker compose build backend` Maven `dependency:go-offline` aşamasında uzun süre ilerlemedi. Mevcut yerel `backend/target/talep-sistemi-0.1.0.jar` doğrulanıp backend container'ına alındı; güncel container image etiketi bu JAR ile saklandı ve servis yeniden oluşturuldu. Frontend yerel Vite ile çalıştığından frontend container'ı build edilmedi. Bu image güncellemesi çalışma ortamına özeldir; image build adımındaki Maven beklemesi ayrıca çözülmüş sayılmaz.

E-posta: Gmail SMTP bilgileri `.env`'de (gitignored). Docker'da `app.mail.enabled=false` hedeflenir; 19/20 doğrulama raporlarında çalışan konteynerde `MAIL_ENABLED=true` gözlemi vardır, demo/test öncesi kontrol edilmeli. Tedarikçi e-postaları gerçek — test sırasında toplu/otomatik gönderim yok.

## 7. Doğrulama durumu

- Backend: **131/131 PASS** (Görev 26 revizyonu; 118 → Hikari/Caffeine/aggregate testleri ile 131). Görev 27/28 yalnızca derleme ile doğrulandı; test koşulmadı. Görev 28 yalnızca test kaynaklarını yeni `AyarlarService` kurucu imzasına uyarladı. Görev 31b/31c CSS/mantıksal düzenlemeler dev raporlarıyla doğrulanmadı; npm build başarılı.
- Eşik runtime doğrulaması: yeni backend JAR ile `/api/ayar/satin-alma-esigi` ve `/api/admin/ayar/satin-alma-esigi` GET uçları `5000` döndürdü. Admin PUT ile geçici `5100` güncellemesi ve geri okuma başarılı oldu; değer ardından `5000`'e geri yüklendi. Görev 30 için bağımsız test koşusu yapılmadı.
- Frontend build: **başarılı** (Görev 27, 28, 29 ve CSS-only 31b/31c dahil). Playwright: **62/62 PASS** (son tam koşum Görev 23; Görev 27/28/29 sonrası koşulmadı).
- Flutter: analyze 0 issue, test 11/11, `flutter build apk --debug` PASS.
- Docker/Flyway: V16 uygulandı (Türkçe collation); V17 migration dosyası mevcut; Docker imajı yeniden build edilmeden eski imaj (V17-era) çalışır; yerel JAR güncellenmiş; image build sorunu Maven `dependency:go-offline` eksikliğinde bir daha incelenmeli.
- UX: **2026-11-20 genel prova** yapıldı (`docs/feedback/ux/2026-11-20-ux-genel-prova.md`, ekranlar `docs/feedback/ekranlar/2026-11-20-uxgenel-*.png`); backend 502, 5.000 TL+ ikinci onay netliği, kuyruk `{ad}` placeholder'ı vb. bulgular Görev 28'de ele alındı; yeniden UX provası tetiklenmedi.
- Bağımsız denetim (geçmiş kayıtlar): Görev 13-v2 PASS; Görev 19/20 PASS (19/19 AC); Görev 24 PASS (AC-1..AC-5). Görev 23/25/26/27/28 için ek denetim yapılmadı → **denetlenmedi**.
- UX: dört koşu raporu; Görev 22 doğrulaması 12/12 PASS; ekran görüntüleri `docs/feedback/ekranlar/`.
- Test sahipliği: `.opencode/agent/dev.md` ve `AGENTS.md` gereği dev yalnızca `mvn -DskipTests package` + frontend build koşar; `mvn test`/Playwright E2E yalnızca kullanıcı `test yap` derse koşulur.

## 8. Görev geçmişi

| Görev | Konu | Durum | Rapor / not |
|-------|------|-------|-------------|
| 01–08 | Talep, onay/red, silme, loglama, i18n, Vite/port | TAMAM | önceki kayıtlar |
| 09 | Satın alma kuyruğu | TAMAM | V8 |
| 10 | Hesap yönetimi | TAMAM | dev |
| 11 | Çöp kutusu toplu silme | TAMAM | bağımsız denetim PASS |
| 12 | Talep kalitesi | TAMAM | V9 |
| 13 | Satın alma pazar araştırması | TAMAM | V10 |
| 13-v2 | Tedarikçi yönetimi | TAMAM (dev+doğrulama) | V11, bağımsız denetim PASS |
| 14 | UX prova düzeltmeleri | TAMAM | V12 |
| 15 | PDF indir, modal UI, guard/mobil | TAMAM | 89/89; PDF UX sorunu sürmüştü |
| 16 | Tedarikçi mock verisi / düzeltmeler | TAMAM | V13 |
| 17 | PDF indirme ve resmi form (backend) | TAMAM | 89/89; indirme hatası sürmüştü |
| 18 | Frontend yazdırılabilir satın alma formu | TAMAM | kullanıcı canlıda teyit etti |
| 19 | Tedarikçi formu e-posta akışı + ortak onay sekmesi | TAMAM (bağımsız doğrulama PASS) | V14, 102/102, 62/62 |
| 20 | UX bulgu düzeltmeleri (B1–B9) | TAMAM (bağımsız doğrulama PASS) | 107/107, 62/62 |
| 21 | UX YÜKSEK bulguları (Y1–Y3 + O2/O4) | TAMAM | V15, 117 test PASS, e2e 62/62, UI prova 14/14 |
| 22 | Yazışma penceresi aşama kilidi + modal hiyerarşisi | TAMAM | 117/117, 62/62, UX 12/12 |
| **23** | **UX mekanik, sıralama, filtre, sürtünme** | **TAMAM** | 117 test, 62/62, build OK |
| **24** | **Yedekleme, log rotasyonu, oturum temizliği** | **TAMAM (bağımsız doğrulama PASS)** | `scripts/yedekle.ps1`, logback, TemizlikGorevi; restore provası |
| **25** | **Audit log kapsam + ikinci onay olayı** | **TAMAM** | 118 test; `TALEP_IKINCI_ONAYLANDI`, `docs/log-sozlesmesi.md` |
| **26** | **Kuyruk deadlock + Türkçe arama + DB koruma revizyonu** | **TAMAM** | V16; 131 test; HikariCP, Caffeine, DB aggregate |
| **27** | **Tedarikçi teklif fiyat modeli + çoklu teklif matrisi (B30)** | **TAMAM (dev)** | V17; yalnızca derleme; test/E2E koşulmadı |
| **28** | **Son UX hataları + navbar + yönetici 5.000 TL eşiği** | **TAMAM (dev)** | V18 `sistem_ayarlari`; `{ad}` placeholder kaldırıldı; navbar spacing; kendi talebini düzenleme; yalnızca derleme; ek denetim/UX provası yapılmadı |
| **29** | **Navbar scroll kaldırma ve buton boşlukları** | **TAMAM (dev)** | CSS-only; frontend build başarılı; görsel/E2E doğrulama yapılmadı |
| **30** | **Eşik ayarını Form Onay sayfasına taşıma ve denetim** | **TAMAM (çalışma ortamında doğrulandı)** | UI kartı `/form-onaylar` sayfasında ADMIN'e özel; GET/PUT ve kalıcılık API'den doğrulandı; eski Docker JAR güncellendi. Bağımsız test koşusu yapılmadı |
| **31b** | **Çöp kutusu selection checkbox'larının sağ üstleri** | **TAMAM (dev)** | `article.cop-kart` sağ üstünde selection checkbox; Screenshot `çöp_kutusu_secileni_sil3.png` mevcut; build başarılı; manuel görsel analiz yapılmadı (PNG girişi yok) |
| **31c** | **Çöp kutusu toolbar yerleşimi/butonları** | **TAMAM (dev+kontrol)** | `.cop-islem-cubugu` bloğu `.sayfa-baslik` altına taşındı, absolute `top/right` kuralı kaldırıldı, `flex-wrap`/`max-width`; build başarılı; doğrulama raporu `docs/feedback/dev/2026-11-20-gorev31c-dogrulama.md` |
| **32** | **Çöp kutusu kalıcı silme FK hatası** | **TAMAM + canlı doğrulama PASS** | `docs/tasks/32-cop-kutusu-toplu-silme-fk-hatasi.md`; formlar → talep_tedarikci → talep sırası + `.pdf` temizliği; 2129 tekli ve `[2409]` ID'li toplu silme 204, çöp kutusu 507 → 505, PDF silindi; eski JAR yenilendi. Rapor: `docs/feedback/dev/2026-11-22-gorev32-canli-dogrulama.md` |
| **33** | **Pazar araştırması sıralama seçimi** | **TAMAM (dev)** | En Güncel (varsayılan) / En Eski select'i; `createdAt` + `id` ile istemci tarafı sıralama, API tekrarı yok; TR/EN çevirileri; `npm run build` PASS; görsel smoke kontrolü sunum öncesinde. Rapor: `docs/feedback/dev/2026-11-22-gorev33-pazar-arastirma-siralama.md` |
| **33b** | Filtre çubuğu genişliği | İPTAL / GERİ ALINDI | 4 kontrol olduğu için genel 4 kolonlu grid yeterliydi; ek CSS geri alındı, `styles.css` temiz. |
| **34** | **UX P0: silme senkronizasyonu, eşik tutarlılığı, onaylı PDF, teklif kaydı** | **TAMAM (dev + koordinatör build doğrulaması)** | Kullanıcı şikâyeti üzerine tetiklenen 4 rollü canlı prova; `BroadcastChannel`/`storage` ile sekmeler arası silme, bayat mesaj temizliği, eşik 7.500 tutarlılığı, form onay kaydından türetilen PDF/DTO, teklif satırlarının korunması. Canlı eşik ve migration'lar değişmedi; test/E2E koşulmadı. Rapor: `docs/feedback/dev/2026-11-23-gorev34-ux-p0-duzeltmeleri.md` |
| **M01** | **Flutter mobil iskelet** | **TAMAM** | 11/11 test; canlı emülatör provası yok |

## 9. Bilinen sorunlar ve teknik borç

| # | Önem | Konu |
|---|------|------|
| **B30** | **Kısmen çözüldü (Görev 27)** | **Tedarikçi başına teklif fiyatı/teslim süresi V17 ile çözüldü.** Kalan: `SatinAlmaFormuDurumu` 7 → 3 daraltma ve boolean temizliği (`satinAlindiMi`, `teslimEdildiMi`, `formGonderildiMi`, `mukerrerUyarisiGonderildiMi`) — ayrı migration görevi. |
| ~~**Görev 32**~~ | **ÇÖZÜLDÜ + CANLI DOĞRULANDI** | Çöp kutusu "Hepsini Sil" 500: FK zinciri nedeniyle kalıcı silme başarısızdı. `kaliciSilHazirla` sırası ve `.pdf` temizliği 2129/2409 üzerinde doğrulandı (tekli 204, ID'li toplu 204; çöp kutusu 505; PDF silindi). Çalışan konteynerdeki eski JAR yenilendi. Rapor: `docs/feedback/dev/2026-11-22-gorev32-canli-dogrulama.md`. |
| B2 | Yüksek | Form doğrulaması alan bazlı değil; bazı akışlarda tarayıcı varsayılan balonu kalabilir |
| ~~B4~~ | **ÇÖZÜLDÜ (Görev 26)** | Türkçe büyük/küçük harf araması: V16 `utf8mb4_turkish_ci` + DB JPQL arama |
| ~~B5/B24~~ | **ÇÖZÜLDÜ (Görev 26)** | Desteklenmeyen Content-Type artık 415 (`istek.medyaTuru`) |
| B6 | Orta | Demo veri kirliliği; demo öncesi sıfırlama gerekebilir (tedarikçi kayıtları V12–V14 seed ile yeniden oluşur) |
| B8 | Düşük | Vite yalnız `::1` dinliyor |
| B10 | Süreç | Görev 04 için bağımsız denetim kaydı yok |
| B15 | Yüksek (UX) | Onay/red tek tıkla ve geri alınamaz; onay dialogu yok |
| B19 | Orta | Optimistic locking (`@Version`) yok |
| B20 | Yüksek | Amir kendi talebini onaylayabiliyor (görev ayrılığı yok) — şirket toplantısı sonrası |
| B27 | Orta | Pazar araştırma/form akışı farklı kategori ve taleplerde canlıda tekrar teyit edilmeli |
| B29 | Düşük | Backend OpenPDF gönderim üreticisi; print kullanıcı yüzeyi birincil. Font kaynağı/fallback değerlendirilebilir |
| B31 | Süreç | Görev 19/20 bağımsız doğrulama PASS ile kapandı; Görev 23/25/26/27 için ek denetim yapılmadı; Görev 31b/31c CSS/mantıksal düzenlemeler |
| ~~Y1~~ | **ÇÖZÜLDÜ (Görev 21)** | 5.000 TL+ ikinci onay: ADMIN paneli + uyarı + `onay2_ad/onay2_notu` (V15) |
| ~~Y2~~ | **ÇÖZÜLDÜ (Görev 21)** | Kuyrukta "{ad}" kırık şablonu → gerçek ad + 2. onay bilgisi |
| ~~Y3~~ | **ÇÖZÜLDÜ (Görev 21)** | Talep detayına Aciliyet + Tedarikçi/Bütçe + Yorum eklendi |
| ~~O2~~ | **ÇÖZÜLDÜ (Görev 21)** | Gönderim modalında tarih + mail kapalıyken simülasyon notu |
| ~~O4~~ | **ÇÖZÜLDÜ (Görev 21)** | Yetkisiz rolde pazar sayfası sessiz redirect yerine bilgilendirme |
| O1/O3/O5–O10 | Orta (UX) | Kalan maddeler: amir karar paneli bağlamı, form gönderilmeden amir onayına çıkma, e-postasız tedarikçi köprüsü, çöp kutusu yıkıcı butonlar, karşılaştırma fiyat sıralaması, amir onayı bekleyen satır boşluğu, sayfalama/badge, mobil kırpılma — bir kısmı Görev 23/27 ile ele alındı; kalanlar için ayrı görev açılmalı |
| ~~U1~~ | **ÇÖZÜLDÜ (Görev 22 + UX 12/12)** | "Formu E-posta ile Gönder" aşama koşulları; kitaplık talebi 2406'da teyit |
| ~~U2~~ | **ÇÖZÜLDÜ (Görev 22)** | Modal "Gönderilen form"/"Gelen form" kartları |
| ~~U3~~ | **ÇÖZÜLDÜ (Görev 22)** | E-postasız tedarikçide "Tedarikçiyi düzenle" köprüsü |

## 10. Demo verisi

V1 seed + prova/test artıkları nedeniyle DB kirlidir. **Veri silme yapılmadı.** Tedarikçi tablosunda 23 kayıt (V12–V14: 19 eski + 4 gerçek e-postalı). Demo öncesi kullanıcı onayıyla `docker compose down -v && docker compose up -d` sıfırdan kurulum değerlendirilebilir — V14 seed gerçek tedarikçileri yeniden oluşturur. Çöp kutusunda 529 silinmiş talep vardır; 2 tanesinde tedarikçi ilişkisi bulunur.

## 11. Kalan işler ve gelecek görevler

1. **Bekleyen test doğrulamaları (yalnızca kullanıcı `test yap` derse):** Görev 23, 25, 26, 27, 28, 30. Özellikle Görev 28 için AC-1..AC-5 (admin eşiği, `{ad}` placeholder, navbar, geri bildirim), Görev 30 için eşik ayarı taşıma/değiştirme ve Görev 26 için AC-1..AC-9. (Görev 31b/31c CSS/mantıksal düzenlemeler — denetlenmedi.)
2. ~~**Görev 32 canlı doğrulaması:**~~ Tamamlandı (2026-11-22): 2129 tekli, 2409 ID'li toplu silme 204; ilişki/form kayıtları ve PDF temizlendi, çöp kutusu 505. Eski JAR konteynere kopyalandı.
3. **Görev 23 sayfalama:** Görev 26 kapsamından devredilen sayfalama/API sözleşmesi işi.
4. **Async mail/PDF:** transaction dışına alma; ayrı görev.
5. **future-F01:** `docs/tasks/future-F01-operasyonel-hijyen-ve-veri-bakimi.md` — operasyonel hijyen/veri bakımı.
6. **Mobil:** M02–M08 (M01 tamamlandı); kullanıcı kararıyla en sona ertelendi.
7. **B20 (Amir onay ayrılığı):** Şirket toplantısı sonrası (alternatif: amir talebini yönetici onaylar).
8. **B30 kalanı:** `SatinAlmaFormuDurumu` enum sadeleştirmesi + boolean temizliği.
9. **Demo veri sıfırlama:** Kullanıcı onayıyla `docker compose down -v && docker compose up -d`.
10. **Docker imaj tazeleme:** V16/V17/V18 ve Görev 25–30 kodu için `docker compose up -d --build`; Maven Docker build'i `dependency:go-offline` aşamasında takıldığı için build sorunu ayrıca incelenmeli.

## 12. Ajan süreci

- `AGENTS.md`: Gilemcode kod yazmaz; iş `docs/tasks/NN-*.md` + AC ile **dev'e**, mobil işler `M*.md` ile **mobile_dev'e** gider.
- Ajanlar: `dev` (kod + yalnızca derleme), `mobile_dev` (Flutter kod + build), `ux` (persona provası) — `docs/feedback/{dev,mobile_dev,ux}/`. Geçmiş denetim kayıtları da `docs/feedback/` altında duruyor.
- **Test sahipliği:** `mvn test`, Playwright E2E ve benzeri tam testler dev'in görevi değildir; yalnızca kullanıcı açıkça `test yap` derse koşulur.
- **UX yalnız açık tetikleme:** `ux start` (görev no opsiyonel). Testler için kullanıcı `test yap` der.
- Döngü: en fazla 2 düzeltme turu; 3. tur kullanıcıya çıkar.
