# Musfar Talep Sistemi — Mevcut Durum
Tarih: 2026-11-26

Durum: **Faz 1 + Faz 2a/2b + Pazar Araştırması/Tedarikçi (13–18) çalışıyor; Görev 19–44 tamamlandı (33b iptal edildi; 41/42 ve 43/44 build bazında, test/E2E/UX doğrulaması bekliyor). 2026-11-23'te kullanıcı tetiklemesiyle 4 rollü UX34 ve UX38 provaları yapıldı; Görev 34–38 dev tarafından tamamlandı. 2026-11-25'te Görev 39 (container healthcheck/readiness) ve Görev 40 (yedekleme sağlamlaştırma, restore, DB secret env geçişi) dev tarafından tamamlandı; aynı gün kullanıcı açıkça dev ajanına devir verdi ve Görev 41 (birim test mock + E2E beklenti/flake) ile Görev 42 (sayaç/form durumu/doğrulama) dev tarafından TAMAM, Gilemcode tarafından build ile doğrulandı. Canlı satın alma eşiği **7500 TL** (son doğrulanan değer; bu turda yetkisiz API 401 döndüğü için yeniden okunmadı); backend jar 2026-11-25 12:05 sürümüne güncellendi ve üç servis `healthy`. Mail gönderimi `.env` üzerinden `MAIL_ENABLED=true` (2026-11-25 maskeli doğrulama) olduğu için gerçek SMTP yolu açık; önceki "simülasyon" ifadesi güncel değil. Aynı gün kullanıcı onayıyla talep **3015** için 4 gerçek tedarikçi adresine (ID 21–24) PDF ekli form gönderildi; 4/4 `formGonderildiMi=true`, `simulasyon=false`, hata yok. Kullanıcı kararı: “gerçek mail göndermesinde sıkıntı yok, mailler benim elimde”; “Yeniden dene” SMTP riski kapsam dışıdır. "Hepsini kalıcı sil" akışı korundu. 2026-11-25'te kullanıcı açıkça `test yap` + `ux start` tetikledi: backend 131 testten 116 PASS / 3 FAIL / 12 ERROR (birim test mock boşluğu), E2E 62 testten 53 PASS / 9 FAIL (Görev 35/36 diyaloglarına göre eski test beklentileri), UX11 provası 45 ekranla tamamlandı. Görev 41/42 düzeltmelerinden sonra `mvn test`/Playwright/E2E ve yeni UX provası **koşulmadı**; commit yapılmadı. Test sahipliği ve UX yalnız açık tetikleme kuralı geçerli; `tester` ajanı kaldırıldı. 2026-11-26'te kullanıcı iki yeni tespit getirdi: tedarikçi silme butonu ve PDF indirme/gönderilen form farkı. Salt-okuma analizi sonrası ayrı görev dosyaları açıldı ve ayrı ayrı `dev` ajanına devredildi: Görev 43 (tedarikçi "Sil (pasifleştir)" + "Aktifleştir" + onay + audit; hard delete/migration yok) ve Görev 44 (kanonik `TedarikciFormuPdfServisi`, deterministik `TF-…` belge no, seçili tedarikçi, rakip fiyatı sızıntısı yok) **TAMAM**; Gilemcode build ile doğruladı, test/E2E/UX/gerçek mail/commit koşulmadı. Son commit `f0febdd` 2026-11-25 22:52 tarihli, bu turda yeni commit yok; çalışan jar 2026-11-25 12:05 ve canlı eşik 7500 yeniden okunmadı. Mobil en sona ertelendi; Amir onay ayrılığı (B20) şirket toplantısı sonrasına bırakıldı.**

Özet:
- Görev 01–12: önceki kapsam (talep, onay/red, soft delete, loglama, i18n, satın alma kuyruğu, hesap yönetimi, çöp kutusu, talep kalitesi) korunuyor.
- Görev 13–18: pazar araştırması, tedarikçi yönetimi, UX düzeltmeleri, frontend yazdırılabilir form — dev **TAMAM**; PDF sorunu frontend print ile çözüldü (kullanıcı canlıda teyit etti).
- Görev 19–22: tedarikçi formu e-posta akışı, UX bulgu düzeltmeleri, ikinci onay eşiği (başlangıçta 5.000 TL, çalışan değer 7.500 TL), yazışma modalı aşama kilidi — **TAMAM**; Görev 19/20 bağımsız doğrulamada **PASS** (19/19 AC).
- Görev 23: sıralama (aciliyet/tutar), aciliyet ve ≥eşik tutarı filtreleri, duruma duyarlı satır butonu, reddedilen form satır tutarlılığı, çöp kutusu yıkıcı buton güvenliği, menü sayaç rozetleri, aciliyet renkleri — dev **TAMAM** (117 test, 62/62 E2E, build OK).
- Görev 24: otomatik yedekleme/restore (`scripts/yedekle.ps1`), Logback boyut+zaman rotasyonu, oturum temizliği — dev **TAMAM**, bağımsız doğrulama **PASS** (AC-1..AC-5; restore provası kanıtlı).
- Görev 25: ikinci onay için bağımsız audit olayı (`TALEP_IKINCI_ONAYLANDI`), tedarikçi form olaylarının standardizasyonu, `docs/log-sozlesmesi.md` senkronu — dev **TAMAM** (118 test).
- Görev 26: kuyruk sıralama deadlock çözümü (`PESSIMISTIC_WRITE` + `ORDER BY id ASC`), DB seviyesinde Türkçe arama (V16 `utf8mb4_turkish_ci`), 415/400 Content-Type; revizyonda HikariCP, Caffeine cache, `satinAlmaOzet`/`copKutusu` DB aggregate/JPQL — dev **TAMAM** (131 test, build OK).
- Görev 27: tedarikçi bazlı teklif fiyatı/teslim süresi/not (V17), çoklu teklif karşılaştırma matrisi, "En Uygun Fiyat"/"Teklif Bekleniyor", yazdırılabilir form dökümü — dev **TAMAM** (yalnızca derleme; test/E2E koşulmadı).
- Görev 28: son UX raporlarındaki hatalar (kuyruk `{ad}` placeholder'ı, form/geribildirim ve amir karar deneyimi) düzeltildi; ikinci onay eşiği yönetici tarafından değiştirilebilir hale getirildi (V18 `sistem_ayarlari`, admin GET/PUT endpoint'i) — dev **TAMAM** (yalnızca derleme; test/E2E koşulmadı). Bu görev için ek denetim/UX provası yapılmadı.
- Görev 29: kullanıcı şikayeti üzerine navbar'daki yatay scroll tamamen kaldırıldı; `.ustbar-ic` genişliği 1440px'e çıkarıldı; yalnızca navbar buton/link padding ve boşlukları estetik olarak düzenlendi — dev **TAMAM**, `npm --prefix frontend run build` başarılı. Görsel/E2E doğrulama yapılmadı.
- Görev 30: satın alma eşiği kartı Kullanıcı Yönetimi'nden `/form-onaylar` sayfasına taşındı; yalnızca ADMIN'e gösteriliyor. O tarihte API `5000` döndürüyordu; **güncel değer 7500**. Eski backend JAR kaynaklı runtime sorunu Görev 37/38'de kalıcı olarak çözüldü.
- Görev 31b: çöp kutusu her silinmiş talep `article.cop-kart` için selection checkbox'ını en sağ üstte (`CopKutusu.tsx`/`styles.css`, `top: 6px; right: 8px; z-index: 2`) konumlandırdı. Dev raporu: `docs/feedback/dev/2026-11-20-gorev31b-copkutusu-secim-checkbox-saag-ust.md`.
- Görev 31c: kontrol raporu `docs/feedback/dev/2026-11-20-gorev31c-dogrulama.md`; kod analizinde `.cop-islem-cubugu` bloğu `.sayfa-baslik` hemen altına taşındı, absolute `top/right` kuralı kaldırıldı, `justify-content: flex-end`, `flex-wrap` ile header altına sağda hizalı bar olması sağlandı; 31b selection checkbox korundu; build başarılı. Screenshot `çöp_kutusu_secileni_sil3.png` mevcut, manuel görsel analiz yapılmadı (bu modelde image girişi yok).
- Gelen form badge düzeltmesi: backend `bekleyenFormSayisi` ile gerçek bekleyen form sayısı; FormOnayYazismalar bekleyen formlu talebi önce seçiyor. Kullanıcı isteğiyle App.tsx'teki "gelen form" badge span'ı kaldırıldı; link/rota korundu.
- UI: buton padding/margin düzeltmeleri ve talep kartı aciliyet renkleri uygulandı.
- Mobil: **M01** (`docs/tasks/M01-mobil-iskelet.md`) — Flutter iskelet; login gerçek backend'e bağlı, token secure storage; `flutter analyze` 0 issue, `flutter test` 11/11, `flutter build apk --debug` PASS. Canlı emülatör provası yapılmadı.
- UX: dört koşu raporu mevcut (`2026-11-16-ux-genel-kosu-...`, `2026-11-16-ux-gorev19-yeni-mekanikler`, `2026-11-17-ux-kapsamli-tarama`, `2026-11-17-ux-gorev22-dogrulama`). Görev 22 bağımsız UX doğrulaması 12/12 PASS.
- **2026-11-23 — Kullanıcı tetiklemesiyle 4 rol (Elif/Murat/Zeynep/Selin) uçtan uca canlı UX provası yapıldı:** `docs/feedback/ux/2026-11-23-ux-4-rol-silme-ve-akış-provası.md` (52 ekran görüntüsü). Kullanıcı şikâyeti tekrarlandı: silme yalnızca açık diğer sekmede listeye yansımıyor. Ayrıca eşik metni 5.000/7.500 çelişkisi, onaylı form PDF'sinin yanlış durum yazması ve teklif satırlarının birbirini silmesi bulundu. Görev 34 ile dev **TAMAM**; koordinatör `npm run build` ve `mvn -f backend -q -DskipTests package` ile tekrar doğruladı. Test/E2E koşulmadı; canlı eşik 7.500 korundu, prova senaryosu 8.000 TL'ye uyarlandı.
- **2026-11-23 — Görev 35:** UX P1/P2 kapsamı; `docs/tasks/35-ux-p1-p2-tek-islem-terim-ve-filtreler.md`. `OnayPenceresi.tsx` ile tek işlem/tek onay akışı, "Yönetici onayı" / "İkinci onay" terimleri, "Son 30 gün / Tüm zamanlar" filtreleri ve prova/gerçek tedarikçi ayrımı eklendi. Dev **TAMAM**, build OK; rapor `docs/feedback/dev/2026-11-23-gorev35-ux-p1-p2-akisesitleme.md`.
- **2026-11-23 — Görev 36:** UX38 öncesi fotoğraf/toplu silme provası sonrası; `docs/tasks/36-foto-kutusu-toplu-cope-tasima-ve-silme-nedeni.md`. Fotosuz talep kartları hizalandı; çoklu seçim, "Seçilenleri çöp kutusuna taşı", `POST /api/talepler/toplu-cope-tasima` ve silme nedeni eklendi. **"Hepsini kalıcı sil" akışına dokunulmadı.** Dev **TAMAM**, build OK; rapor `docs/feedback/dev/2026-11-23-gorev36-foto-toplu-cope-tasima-silme-nedeni.md`.
- **2026-11-23 — Görev 37:** UX36 fonksiyon doğrulaması (9 PASS / 4 FAIL / 1 N/A) sonrası runtime, FK/403 ve ince ayarlar; `docs/tasks/37-ux36-final-runtime-ve-ince-ayar.md`. Eski jar kaynaklı 500/405 sorunu `docker compose up -d --build backend` ile çözüldü; hata mesajları, yazdırma formu yetkisi ve fotoğraf kutusu düzeltildi. Dev **TAMAM**, o tarihteki jar 15:15 (güncel jar 2026-11-25 12:05); rapor `docs/feedback/dev/2026-11-23-gorev37-final-runtime-ve-ince-ayar.md`.
- **2026-11-23 — Görev 38:** Kullanıcı tetiklemesiyle UX38 provası; `docs/tasks/38-zeynep-cop-kutusu-ve-tasima-sonucu.md`. SATIN_ALMA rolü her `YENI` talebi yumuşak silebiliyor; `tasinan: 0` ve kısmi sonuçlar uyarı stiliyle gösteriliyor; çöp kutusu ve geri yükleme `silenId OR talepEdenId` kapsamına alındı; **"Hepsini kalıcı sil" akışı korundu**. Dev **TAMAM**, build/deploy/endpoint doğrulaması OK; rapor `docs/feedback/dev/2026-11-23-gorev38-zeynep-cop-kutusu-ve-tasima-sonucu.md`.
- **2026-11-25 — Görev 39:** Container healthcheck/readiness; `docs/tasks/39-container-healthcheck-ve-readiness.md`. Actuator yalnız `health`, liveness/readiness, backend/frontend healthcheck, `frontend.depends_on.backend: service_healthy`, nginx `/healthz`. Dev **TAMAM**, build + compose `--wait` + curl smoke OK; `flyway` health indicator olmadığı için `validate-group-membership: false` eklendi. Rapor: `docs/feedback/dev/2026-11-25-gorev39-container-healthcheck-ve-readiness.md`.
- **2026-11-25 — Görev 40:** Yedekleme sağlamlaştırma, restore betiği, log arşivi ve DB parolasının `.env`'e taşınması; `docs/tasks/40-yedekleme-saglamlastirma-ve-restore.md`. `scripts/yedekle.sh` ve `scripts/geriyukle.sh` eklendi; `scripts/yedekle.ps1` yalnız parola okuma kısmında değişti. Dev **TAMAM**, checksum/.OK/retention/flock/restore dry-run smoke OK; canlıya `--apply` yapılmadı. Rapor: `docs/feedback/dev/2026-11-25-gorev40-yedekleme-saglamlastirma-ve-restore.md`.
- **Mail durumu (2026-11-25 maskeli doğrulama):** `.env` içinde `MAIL_ENABLED=true`; `app.mail.enabled=true` olduğu için `MailGonderici` SMTP yolunu kullanır. Önceki "`MAIL_ENABLED=false` + `simulasyon=true`" kaydı güncel değildir. Kullanıcı açık onayıyla talep 3015 için dört gerçek adrese (21 fthsvr2026@gmail.com, 22 fase2507@gmail.com, 23 fatihsever2002@gmail.com, 24 emine43senlik@gmail.com) form PDF'i gönderildi; API `formGonderildiMi=true`, `simulasyon=false`, `formHataMesaji=null` döndü (18:06:11–18:06:19). Sırlar bu dosyaya yazılmadı. Kullanıcı son kararıyla mail kendi kontrolünde olduğu için “Yeniden dene” butonu/gönderim akışı değiştirilmedi.
- **2026-11-25 — Görev 41:** `docs/tasks/41-birim-test-ve-e2e-beklenti-guncelleme.md`; beş `TalepService*Test` sınıfına eksik constructor mock'ları, olumsuz senaryolarda `ApiException` beklentileri, onay/red/silme E2E beklentilerinin diyalog sonrasına kaydırılması ve `kapsam.spec.ts` flake'inin kendi geçici Elif/Burak verisiyle izole edilmesi yapıldı. Dev **TAMAM**, build OK; test/E2E yeniden koşulmadı. Rapor: `docs/feedback/dev/2026-11-25-gorev41-test-ve-e2e-guncelleme.md`.
- **2026-11-25 — Görev 42:** `docs/tasks/42-ux11-sayac-form-durumu-ve-dogrulama.md`; `talepDegisimleri.ts` yerel dinleyici + `onay`/`ikinciOnay`/`red`/`formKarari` olayları, onay/red API bildirimleri, Form Onay başlığında bekleyen form sayısı ve `YeniTalep` alan bazlı hata temizliği yapıldı; `App.tsx` değişmedi. Dev **TAMAM**, build OK; test/E2E/UX yeniden koşulmadı. Rapor: `docs/feedback/dev/2026-11-25-gorev42-ux11-sayac-durum-dogrulama.md`.
- **2026-11-26 — Görev 43:** `docs/tasks/43-tedarikci-silme-butonu-ve-aktiflestirme.md`; kullanıcı "Tedarikçileri silme butonu olsun" tespiti üzerine mevcut soft-delete korundu, "Sil (pasifleştir)" + erişilebilir onay dialog'u, pasif kayıt için "Aktifleştir", `MUSFAR_AUDIT` olayları ve TR/EN metinler eklendi. Hard delete, migration ve toplu kalıcı silme yok; çöp kutusu akışı korundu. Dev **TAMAM**, build OK; test/E2E/UX koşulmadı. Rapor: `docs/feedback/dev/2026-11-26-gorev43-tedarikci-silme-butonu.md`.
- **2026-11-26 — Görev 44:** `docs/tasks/44-pdf-indirme-ve-tedarikci-formu-tutarliligi.md`; kullanıcı "indirilen form ile tedarikçiye iletilen form farklı" tespiti üzerine `TedarikciFormuPdfServisi` kanonik alındı; "PDF İndir" seçili tedarikçi için aynı `TF-…` formunu indiriyor, belge no/tarih kayıtlı gönderim/onay verisinden geliyor, rakip teklifleri ve iç onay notları dış evraktan çıkarıldı. Gerçek SMTP, "Yeniden dene" ve Görev 19/34/37 akışları korundu. Dev **TAMAM**, build OK; test/E2E/UX/gerçek mail koşulmadı. Rapor: `docs/feedback/dev/2026-11-26-gorev44-pdf-ve-tedarikci-formu-tutarliligi.md`.

## 1. Ürün ve kapsam

Musfar (Afyonkarahisar otomotiv grubu) için şirket içi **talep → onay → satın alma → pazar araştırması → tedarikçi yazışması** sistemi.

Tamamlanan/uygulanan kapsam (dev):
- 8 seed kullanıcı, 4 rol; Bearer token oturumu, BCrypt/kimlik akışı
- Talep: oluşturma (miktar/aciliyet/talep kalitesi), listeleme/filtre/sıralama, detay, fotoğraf; onay/red; soft delete; audit log
- Satın alma kuyruğu: satın al/teslim et, kuyruk/sıralama/özet, **7.500 TL ikinci onay** (çalışan ayar; migration varsayılanı 5.000 TL)
- Talep listesi: çoklu seçim ve toplu çöp kutusuna taşıma; taşıyan/talep eden ayrımına göre çöp kutusu görünürlüğü; SATIN_ALMA her `YENI` talebi yumuşak silebilir
- Tek işlem/tek onay akışı (`OnayPenceresi`), "Yönetici onayı" / "İkinci onay" terimleri, "Son 30 gün / Tüm zamanlar" filtresi, prova/gerçek tedarikçi ayrımı
- i18n TR/EN, hesap yönetimi, çöp kutusu toplu yumuşak silme/geri yükleme/kalıcı silme
- Pazar araştırması: araştırma başlatma, tedarikçi seçimi, **tedarikçi bazlı teklif kaydı**, satın alma formu oluşturma, amir onay/red, **frontend yazdırılabilir form** (`/talep/:id/satin-alma-formu?print=1`, `window.print()`)
- Tedarikçi yönetimi: CRUD, sektör/arama filtresi, talep-tedarikçi ilişkisi (M2M)
- **Tedarikçi formu e-posta akışı (Görev 19):** tedarikçi kayıtlarında gerçek e-posta; seçili tedarikçilere ayrı ayrı, doldurulacak alanları boş form PDF'i ekli mail; gönderim kaydı (tarih/durum/hata + Yeniden dene); tedarikçiden dönen imzalı formun satın alma sorumlusu tarafından tedarikçiye bağlı olarak yüklenmesi; ortak "Form Onay / Yazışmalar" sekmesinde (üç rol) amir karar (gerekçe zorunlu) ve gönderildi → geldi → amir onayı bekliyor → onaylandı/reddedildi zaman çizelgesi. **2026-11-25 itibarıyla `MAIL_ENABLED=true`; gönderimler gerçek SMTP yoluna gider (önceki simülasyon notu güncel değil). “Yeniden dene” butonu kullanıcı kararıyla değiştirilmedi; mail kendi elinde olduğu için bu risk kapsam dışıdır.**
- **Çoklu teklif karşılaştırma (Görev 27):** her tedarikçi için ayrı fiyat/teslim/not; en düşük fiyat yeşil "En Uygun Fiyat"; teklifsiz tedarikçi "Teklif Bekleniyor"; yazdırılabilir formda tedarikçi bazlı döküm
- Operasyonel altyapı (Görev 24): yedekleme/restore betiği, log rotasyonu, oturum temizliği
- Konteyner sağlığı (Görev 39): actuator liveness/readiness, backend/frontend/mysql healthcheck, `depends_on: service_healthy`, nginx `/healthz`; frontend healthcheck'i yalnız kendi nginx durumunu izler (backend-down algılama ayrı iş)
- Yedekleme sağlamlaştırma (Görev 40): atomik geçici dizin + `.OK` + `SHA256SUMS`, 7 yedek retention, `logs.tar.gz`, izole test DB restore ve `--apply` kapısı; DB parolaları `.env` üzerinden
- Tedarikçi silme/aktifleştirme (Görev 43): "Sil (pasifleştir)" onay dialog'u, pasif kayıt için "Aktifleştir", `TEDARIKCI_PASIFLESTIRILDI` / `TEDARIKCI_AKTIFLESTIRILDI` audit olayları; FK/ilişki/form/teklif geçmişi korunur, hard delete yok
- Resmî PDF birliği (Görev 44): indirilen ve tedarikçiye gönderilen form aynı `TedarikciFormuPdfServisi` şablonu, aynı `TF-{id}-{tarih}` kuralı ve aynı dosya adlandırması; indirme tek tedarikçi bağlamında, iç karşılaştırma yalnızca uygulamada

Faz dışı / bilinçli ertelenen: gerçek dış entegrasyonlar, otomatik sipariş, bildirim altyapısı, raporlama, gelişmiş finans akışları, async mail/PDF, sayfalama (Görev 23 kapsamı dışında bırakıldı). Gerçek SMTP yolu 2026-11-25 itibarıyla açıktır; açma/kapatma kullanıcı onayına bağlıdır. Aynı gün talep 3015 üzerinden dört gerçek adrese form gönderimi yapıldı (kullanıcı onaylı).

## 2. Mimari ve teknoloji

| Katman | Teknoloji |
|--------|-----------|
| Backend | Spring Boot 3.3.5, Spring MVC, JPA/Hibernate, Java 17, Flyway, SLF4J/Logback, OpenPDF (`TedarikciFormuPdfServisi` kanonik form + e-posta eki), Caffeine cache, tedarikçi audit olayları |
| Frontend | React 19, TypeScript, Vite 7, React Router, i18next + react-i18next, `TedarikciFormuIndirmeModal.tsx` (tek tedarikçi seçimi) |
| Mobil | Flutter 3.44.8 / Dart 3.12.2, Riverpod, Dio, go_router, flutter_secure_storage (`mobile/musfar_mobil`) |
| Veritabanı | MySQL 8.4 (Docker hacmi `mysql-verisi`), utf8mb4; arama kolonları `utf8mb4_turkish_ci` (V16) |
| Bağlantı havuzu | HikariCP: maximum-pool-size 20, minimum-idle 5, connection-timeout 20000, leak-detection-threshold 5000 |
| Önbellek | Caffeine (JVM içi): tedarikçi listesi, maximumSize 1000, expireAfterWrite 10m; yazma sonrası evict |
| Dosya | `uploads-verisi` hacmi; tedarikçi formları uygulama dosya deposunda |
| Log | `log-verisi` hacmi, `TALEP_LOG_DIR`, `MUSFAR_AUDIT` logger; 50MB dosya, 90 gün, 3GB cap; Görev 43 ile `TEDARIKCI_PASIFLESTIRILDI` / `TEDARIKCI_AKTIFLESTIRILDI` |
| E-posta | Gmail SMTP bilgileri `.env` (gitignored); 2026-11-25 maskeli doğrulama: `MAIL_ENABLED=true` / `app.mail.enabled=true`; `MailGonderici.isEnabled()` true → form gönderimleri gerçek SMTP yoluna gider. Önceki `simulasyon=true` notu güncel değil; sırlar bu dosyaya yazılmadı |
| Sağlık / readiness | Spring Boot Actuator (yalnız `health`), `/actuator/health/liveness`, `/actuator/health/readiness`, `show-details: never`; `flyway` grup üyesi korunup `validate-group-membership: false` (Spring Boot 3.3.5'te indicator yok) |
| Konteyner | Docker Compose: mysql, backend, frontend (nginx) üçü healthcheck'li; backend jar `2026-11-25 12:05`, `docker compose ps` üç servis `healthy`; frontend `depends_on.backend: service_healthy` |
| Yedekleme | `scripts/yedekle.sh` + `scripts/geriyukle.sh` (Görev 40); `SHA256SUMS`/`.OK`, 7 yedek retention, `logs.tar.gz`, izole restore; DB parolaları env'den |
| Test | JUnit/Spring Boot Test (**2026-11-25 `test yap`: 131 koşuldu, 116 PASS, 3 FAIL + 12 ERROR** — `tedarikciFormlari` mock boşluğu; Görev 41 ile düzeltme uygulandı, **test yeniden koşulmadı**; son tam PASS 131/131 Görev 26), Playwright (**2026-11-25: 62 koşuldu, 53 PASS / 9 FAIL** — Görev 35/36 diyaloglarına göre eski beklentiler; Görev 41 ile düzeltme uygulandı, **E2E yeniden koşulmadı**; son tam PASS 62/62 Görev 23), Flutter test (**11**). Görev 43/44 yalnız build ile doğrulandı; test/E2E/UX koşulmadı. `tester` ajanı yok; test yalnız kullanıcı `test yap` derse koşulur |
| Sistem ayarı | `sistem_ayarlari` tablosu (V18), `satin_alma_esigi` migration varsayılanı **5000**, çalışan değer **7500**, Caffeine cache'li `AyarlarService`, ADMIN GET/PUT endpoint'i |

Kod düzeni (öne çıkan):
- `backend/.../domain/`: `Talep`, `Kullanici`, `Tedarikci`, `TalepTedarikci` (teklif kolonları), `TalepTedarikciFormu`, `SatinAlmaFormuDurumu`, `AmirFormDurumu`
- `backend/.../service/`: `TalepService` (silme, çöp kutusu, toplu taşıma, geri yükleme, mail kararı, kanonik PDF indirme), `TedarikciService` (`@Cacheable`/`@CacheEvict`, pasifleştirme/aktifleştirme audit), `TedarikciFormuPdfServisi` (tek PDF üretici), `DosyaDeposu`, `OturumFiltresi`, mail gönderimi
- `backend/.../web/`: `TalepController`, `TedarikciController`, `AuthController`, `AdminKullaniciController`, `ApiHataYakalayici`
- `frontend/src/pages/`: `SatinAlmaPazarArastirma.tsx` (tedarikçi bazlı teklif matrisi), `SatinAlmaFormuYazdir.tsx`, `TedarikciYonetimi.tsx`, `FormOnayYazismalar.tsx` (`/form-onaylar`), `TalepListesi`, `YeniTalep`, `TalepDetay`, `CopKutusu`, `Kullanicilar`
- `frontend/src/components/`: `OnayPenceresi.tsx` (Görev 35), `TedarikciSecimModal.tsx`, `TedarikciFormGonderimModal.tsx`, `TedarikciFormuIndirmeModal.tsx` (Görev 44), `DilSecici`, `DurumEtiketi`
- `frontend/src/talepDegisimleri.ts`: sekme içi + sekmeler arası talep değişim olayları (Görev 34 `BroadcastChannel`/`storage`; Görev 42 yerel dinleyici + `onay`/`ikinciOnay`/`red`/`formKarari`)
- `mobile/musfar_mobil/lib/`: `core/` (config, theme, i18n, network), `features/auth/` (login + Riverpod auth state)

## 3. Veri modeli ve roller

`Talep`: temel alanlar + onay/soft-delete + satın alma kuyruğu + talep kalitesi (V9) + pazar araştırması (V10) + `silenId`/`silenAd` (yumuşak silen kaydı). `Tedarikci`/`TalepTedarikci` (M2M) V11; V14: `tedarikciler.e_posta` (unique), `talep_tedarikci` gönderim alanları (`formGonderildiMi`, `formGonderimTarihi`, `formHataMesaji`), `talep_tedarikci_formlari` tablosu (dosya, yükleme bilgileri, `AmirFormDurumu`). V17: `talep_tedarikci` üzerinde `teklif_fiyati`, `teslim_suresi`, `teklif_notu`, `teklif_kayit_tarihi`; eski talep düzeyi teklif ilk tedarikçi satırına göç edildi.

Roller: `CALISAN`, `BIRIM_AMIRI`, `SATIN_ALMA`, `ADMIN`
Yumuşak silme yetkisi: ADMIN her talebi; SATIN_ALMA her `YENI` talebi; CALISAN/BIRIM_AMIRI yalnızca kendi `YENI` talebi. `durum != YENI` talepler ADMIN dışında silinemez.
Tedarikçi yaşam döngüsü (Görev 43): `ADMIN`/`SATIN_ALMA` mevcut `DELETE /api/tedarikciler/{id}` ile kaydı pasifleştirir ve `PUT` + `aktif: true` ile yeniden aktifleştirir; `talep_tedarikci`, form ve teklif kayıtları silinmez, fiziksel silme/migration yok. Pasif kayıt seçim modalında gizlenir, ad/e-posta benzersizliğini korur.
Çöp kutusu kapsamı: ADMIN tüm silinmiş talepleri; diğer rolleri `silenId = kullanıcı` **veya** `talepEdenId = kullanıcı` olan kayıtları görür ve geri yükleyebilir.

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
- **V18: `sistem_ayarlari` tablosu + `satin_alma_esigi` varsayılan 5000 (Görev 28); çalışan değer 7500**

Gerçek tedarikçiler (V14, e-postalar gerçek — 2026-11-25 itibarıyla `MAIL_ENABLED=true`, gerçek SMTP yolu açık):
fthsvr2026@gmail.com (Kırtasiye), fase2507@gmail.com (Gıda), fatihsever2002@gmail.com (Tekstil), emine43senlik@gmail.com (Elektrik-Elektronik).

Demo hesaplar (şifre `1234`): elif id1 (ÇALISAN, İdari İşler), burak id2, merve id3, onur id4 (ÇALISAN), murat id5 (BIRIM_AMIRI, İdari İşler), zeynep id6 (SATIN_ALMA), hakan id7 (BIRIM_AMIRI, Servis), selin id8 (ADMIN).

## 4. Çalışan API (özet + yeni)

| Metot | Yol | Not |
|-------|-----|-----|
| POST | `/api/auth/login`, `/logout` | token (Bearer) |
| GET/POST | `/api/talepler`, `/api/talepler/{id}` | liste/detay/oluşturma (multipart); sıralama/filtre |
| POST | `/api/talepler/{id}/onayla`, `/reddet` | amir/ADMIN |
| DELETE | `/api/talepler/{id}` | soft delete (Görev 38 yetki kuralı) |
| GET | `/api/talepler/cop-kutusu` | Görev 38: silinmiş talepler; ADMIN tümü, diğerleri `silenId OR talepEdenId` |
| POST | `/api/talepler/{id}/geri-yukle` | Görev 38: geri yükleme; görünürlükle aynı yetki kapsamı |
| POST | `/api/talepler/toplu-cope-tasima` | Görev 36/38: seçili talepleri yumuşak siler; `tasinan` + `atlananlar` döner |
| DELETE | `/api/talepler/cop-kutusu/toplu-silme` | kalıcı toplu silme (Görev 32; korundu) |
| POST | `/api/talepler/{id}/satin-al`, `/teslim-et` | satın alma akışı |
| GET/POST | `/api/satin-alma/kuyruk`, `/kuyruk/sirala`, `/ozet` | kuyruk; deadlock korumalı sıralama; DB aggregate özet |
| POST | `/api/talepler/{id}/pazar-arastirma-baslat` | tedarikçi seçimi ile başlatma |
| POST | `/api/talepler/{id}/teklif-kaydet` | **Görev 27:** gövde `{tedarikciId, fiyat, teslimSuresi, not}`; teklif tedarikçi satırına yazılır |
| POST | `/api/talepler/{id}/satinalma-formu-olustur` | form akışı (backend PDF üretmez; kullanıcı yüzeyi frontend print) |
| POST | `/api/talepler/{id}/amir-onay` | amir onay/red |
| GET | `/api/talepler/{id}/satinalma-formu-indir` | **Görev 44:** `tedarikciId` ile kanonik `TF-…` PDF'ini blob olarak indirir; `SATIN_ALMA`/`ADMIN`, rakip teklifi yok |
| POST | `/api/talepler/{id}/satinalma-formu-gonder` | Görev 19: seçili tedarikçilere ayrı e-posta (PDF ekli, alanlar boş); 2026-11-25: `MAIL_ENABLED=true`, gerçek SMTP gönderimi |
| POST | `/api/talepler/{id}/tedarikci-formu-yukle` | Görev 19: gelen formu tedarikçiye bağlı yükleme (multipart, 5 MB) |
| GET | `/api/talepler/{id}/tedarikci-formlari` | Görev 19: talep başına yazışma listesi; tedarikçi bazlı teklif alanları |
| POST | `/api/talepler/{id}/tedarikci-formu/{kayitId}/amir-karar` | Görev 19: amir onay/red + not |
| POST | `/api/talepler/{id}/ikinci-onay` | Görev 21: ADMIN ikinci onay (çalışan eşik 7.500 TL+ ONAYLANDI talep) |
| GET/POST/PUT/DELETE | `/api/tedarikciler` | tedarikçi CRUD (ADMIN/SATIN_ALMA); liste Caffeine cache'li; Görev 43: `DELETE` soft-delete, `PUT` + `aktif: true` aktifleştirme + `MUSFAR_AUDIT` |
| GET | `/api/tedarikciler/talep/{talepId}` | talebe bağlı tedarikçiler + teklif bilgileri |
| GET/PUT | `/api/admin/ayar/satin-alma-esigi` | **Görev 28:** ADMIN satın alma eşiğini okur/günceller (çalışan değer 7500) |
| GET | `/api/ayar/satin-alma-esigi` | **Görev 28:** frontend için güncel eşik (7500) |
| PUT | `/api/talepler/{id}` | **Görev 28:** çalışan kendi "Yeni" talebini düzenler |
| GET | `/actuator/health/liveness`, `/actuator/health/readiness`, `/actuator/health` | **Görev 39:** yalnızca `health` expose; liveness/readiness `UP`, DB down ise readiness `DOWN`/503; `/actuator/beans` ve `/actuator/env` 404 |
| GET | `/healthz` (nginx, `:3000`) | **Görev 39:** tam eşleşen healthcheck, `200 text/plain`, gövde `ok`; SPA fallback'e düşmez |

Hata gövdesi: `{"hata": "...", "hataKodu": "..."}` (i18n/Accept-Language ile). Desteklenmeyen Content-Type artık **415** döner (`istek.medyaTuru`); 500 değil. İkinci onay eşiği hardcoded değil; `sistem_ayarlari.satin_alma_esigi` üzerinden ADMIN tarafından güncellenebilir ve çalışan değer **7500 TL**'dir. Form gönderiminde `MAIL_ENABLED=true` ise SMTP çağrısı yapılır; 2026-11-25 itibarıyla yanıt `simulasyon=true` dönmez (önceki not güncel değil). Görev 43 ile tedarikçi pasifleştirme/aktifleştirme `MUSFAR_AUDIT` satırı yazar; Görev 44 ile indirme ve e-posta eki aynı `TF-{id}-{tarih}` kuralını kullanır.

## 5. Arayüz

- Görev 39/40 yalnız operasyonel katman ve yapılandırmaydı; `/healthz` yalnız nginx healthcheck'dir. Görev 42 UI davranışlarını değiştirdi: onay/ikinci onay/red sonrası "Karar Bekliyor" rozeti aynı sekmede ve diğer sekmelerde güncelleniyor; Form Onay başlığında bekleyen form sayısı görünüyor ve karar sonrası talep/yazışmalar yenileniyor; Yeni Talep formunda düzeltilen alanın kırmızı doğrulama mesajı anında kalkıyor. Görev 43 ile tedarikçi satırında "Sil" (pasifleştirme) ve pasif satırda "Aktifleştir" onay dialog'lu aksiyonları eklendi; Görev 44 ile "PDF İndir" tek tedarikçi seçiminden kanonik `TF-…` formunu indiriyor, yazdırma görünümü iç değerlendirmeye indirgendi. "Yeniden dene" butonu kullanıcı kararıyla aynı kaldı. Bu değişiklikler için yeni UX provası koşulmadı.

- Pazar Araştırması: `/satin-alma/pazar-arastirma` (SATIN_ALMA/ADMIN guard); tedarikçi seçim modalı; **"Formu E-posta ile Gönder"** (gönderim durumu/tarih/hata + Yeniden dene; 2026-11-25: `MAIL_ENABLED=true`, gerçek SMTP yolu açık) ve **"Gelen formu yükle"** (`TedarikciFormGonderimModal`, tedarikçi bazında); **Görev 27:** tedarikçi bazlı teklif girişi/karşılaştırma tablosu, en uygun fiyat rozeti, teklif bekleniyor durumu; **Görev 44:** "PDF İndir" `TedarikciFormuIndirmeModal` ile tek tedarikçi seçer ve aynı resmî formu blob olarak indirir
- Form Onay / Yazışmalar: `/form-onaylar` (SATIN_ALMA + BIRIM_AMIRI + ADMIN) — satın alma sorumlusu gelen formu notla amire iletir, amir karar verir; zaman çizelgesi; bağlamlı karar diyaloğu; tedarikçi bazlı teklif karşılaştırma
- Satın alma formu: `/talep/:id/satin-alma-formu?print=1` — yazdırılabilir **iç değerlendirme** formu; tüm tedarikçilerin kendi teklifleri dökümde; tedarikçi listesi SATIN_ALMA/ADMIN ile sınırlı (Görev 37, 403 düzeltildi). Görev 44 sonrası "karşı kuruma gönderilecek resmî form" iddiası kaldırıldı; dış evrak kanonik `TedarikciFormuPdfServisi` çıktısıdır
- Tedarikçi Yönetimi: `/tedarikciler` (ADMIN/SATIN_ALMA), liste/filtre/CRUD, e-posta alanı; **Görev 43:** aktif satırda onay dialog'lu "Sil (pasifleştir)", pasif satırda "Aktifleştir"; fiziksel silme/toplu silme yok
- Talep listesi: aciliyet/tutar sıralama, aciliyet ve **≥7.500 TL** filtreleri (güncel ayar; migration varsayılanı 5.000 TL), aciliyet renk rozetleri, sayfa başına sayaç/badge
- Talep listesi (Görev 36/38): çoklu seçim checkbox'ları; "Tümünü seç" yalnızca taşınabilir kayıtları seçer; taşınamaz satırda kısa neden; "Seçilenleri çöp kutusuna taşı"; `tasinan: 0` ve kısmi sonuçlar uyarı stili, atlanan başlık/neden ayrı listelenir
- Onay akışı (Görev 35): `OnayPenceresi` ile tek işlem/tek onay, "Yönetici onayı" / "İkinci onay" terimleri, "Son 30 gün / Tüm zamanlar", prova/gerçek tedarikçi ayrımı
- Satın alma kuyruğu: onay sütununda gerçek karar veren adı; `{ad}` placeholder kaldırıldı
- Form Onay / Yazışmalar: satın alma eşiği kartı yalnızca ADMIN'e görünür; GET/PUT ile eşik güncellenebilir (Görev 30). Screenshot `çöp_kutusu_secileni_sil3.png` mevcut, manuel görsel analiz yapılmadı (bu modelde image girişi yok).
- Navbar: buton padding/margin düzeltildi; `.ustbar-ic` genişliği 1440px, taşmayı önleyici kurallar; CSS-only
- Talep detayı: mükerrer uyarısı, "Karara git" kısayolu; çalışan kendi "Yeni" talebini düzenleyebilir; SATIN_ALMA başkasının `YENI` talebinde Sil butonu görür; onaylı talepte neden açıklaması; form gönderim geri bildirimi iyileştirildi
- Fotoğraf kartları (Görev 36/37): fotosuz kartlar hizalandı, boş dikey alan kaldırıldı; `.kart-foto` `max-height: 205px`, `object-fit: contain`
- Çöp kutusu: her silinmiş talep `article.cop-kart` için selection checkbox'ı en sağ üstte; “Seçili olanları Sil”/“Hepsini Sil” butonları `CopKutusu.tsx`/`styles.css`’te aralıklı hale getirildi; toolbar `.cop-islem-cubugu` bloğu `.sayfa-baslik` altına taşındı; **Görev 38:** görünürlük `silenId OR talepEdenId`, geri yükleme aynı kapsam, arama yoksa boş mesaj "Henüz silinmiş talebiniz yok."; **"Hepsini kalıcı sil" / "Seçili olanları kalıcı sil" akışları değişmedi**
- Menü: BIRIM_AMIRI için karar bekleyen sayaç rozeti; "gelen form" badge span'ı kullanıcı isteğiyle kaldırıldı (link/rota korunuyor)
- Önceki sayfalar: giriş/kayıt/şifre, talep listesi/detay/yeni talep, çöp kutusu, kullanıcı yönetimi, satın alma kuyruğu
- Mobil uygulama (Flutter, M01): login ekranı gerçek backend'e bağlı; `/login` → `/home` iskelet

## 6. Çalıştırma ve ortam

Portlar:
- `http://localhost:5173` → Vite (strictPort; `::1` dinler, `127.0.0.1` çalışmaz — B8)
- `http://localhost:3000` → Docker frontend (nginx; Görev 39 healthcheck smoke için kullanıldı)
- `http://localhost:8081` → backend, `3306` → MySQL
- `8097/8098/8099` → dev doğrulama sırasında geçici başlatılan yerel backend (`java -jar ... --server.port=...`); canlı sistem portu değildir, kapatılabilir
- Mobil (Android emülatör): `--dart-define=API_BASE_URL=http://10.0.2.2:8081`

Başlatma: `powershell -ExecutionPolicy Bypass -File .\basla.ps1` (Docker + Vite). Kod/migration değişikliğinden sonra `docker compose up -d --build`.

2026-11-25/26 runtime notu: Görev 39/40 kapsamında `docker compose up -d --build backend frontend`, `docker compose down` + `docker compose up -d --wait --wait-timeout 180` başarılı; o turda `docker compose ps` mysql/backend/frontend üçünü `healthy` gösteriyor. Çalışan `/app/app.jar` **2026-11-25 12:05** tarihli. Frontend yerel Vite 5173 korundu; Docker frontend `:3000` healthcheck smoke için kullanıldı. Eski `dependency:go-offline` takılması güncel durum değil. Görev 41/42 ve 43/44 sonrası Gilemcode `mvn -f backend -q -DskipTests package` (sessiz EXIT 0) ve `npm --prefix frontend run build` (EXIT 0; son ölçümde `514.05 kB` chunk uyarısı, hata değil) ile bağımsız build doğrulaması yaptı; çalışan backend jar ve Docker imajı 43/44 için yeniden build/deploy edilmedi. Canlı eşik API'si 2026-11-25 turunda yetkisiz `401` döndü; son doğrulanan **7500** değeri korundu, yeniden okunmadı.

E-posta: Gmail SMTP bilgileri `.env` dosyasında (gitignored). 2026-11-25 maskeli doğrulama: `MAIL_ENABLED=true` / `app.mail.enabled=true`; `MailGonderici.isEnabled()` true → SMTP çağrısı yapılır ve `simulasyon=true` bayrağı üretilmez. Kullanıcı "mail neden gitmiyor" sorusunu sorduğunda değer `false` idi; sonrasında `.env` değiştirildi ve eski tester raporu da Docker'da `true` olduğunu kaydetti. Tedarikçi e-postaları gerçektir; gerçek gönderim riski/izni kullanıcı onayına bağlıdır. 2026-11-25'te kullanıcı onayıyla talep 3015 için dört gerçek adrese gönderim yapıldı; API `formGonderildiMi=true`, `simulasyon=false` döndü. Sırlar bu dosyaya yazılmadı. Kullanıcı son kararıyla “mailler benim elimde, sıkıntı yok” dedi; “Yeniden dene” butonu bu nedenle Görev 42 kapsamına alınmadı ve değiştirilmedi.

## 7. Doğrulama durumu

- Backend: **2026-11-25 `mvn -f backend test`: 131 koşuldu, 116 PASS, 3 FAIL, 12 ERROR** (BUILD FAILURE). Kök neden: Görev 34 sonrası `TalepService` birim testlerinde `TalepTedarikciFormuRepository` (`tedarikciFormlari`) mock'lanmadı; `etkinAmirOnay`/`yanitlar`/`kaliciSilHazirla` NPE, iki olumsuz senaryoda beklenen `ApiException` yerine `TalepOlayi.olustur()` NPE. Son tam PASS 131/131 (Görev 26) kaydı korunur. Rapor: `docs/feedback/tester/2026-11-25-test-yap-27-40-regresyon.md`. **Görev 41 ile eksik mock'lar ve olumsuz senaryolar düzeltildi; `mvn test` bu düzeltmeden sonra koşulmadı, son koşu hâlâ yukarıdaki kırmızı sonuçtur.** Rapor: `docs/feedback/dev/2026-11-25-gorev41-test-ve-e2e-guncelleme.md`.
- Eşik doğrulaması: Görev 30'da o tarihteki 5000 değeri GET/PUT ile doğrulandı; Görev 34 sonrası çalışan değer **7500** ve dokümanlar bu değere güncellendi. Görev 30 için bağımsız test koşusu yapılmadı.
- Frontend build: **başarılı** (Görev 27–44; en son Görev 43/44 sonrası Gilemcode `npm --prefix frontend run build` EXIT 0, `514.05 kB` chunk uyarısı hata değil). Playwright: **2026-11-25 `npm --prefix frontend run test:e2e`: 62 koşuldu, 53 PASS, 9 FAIL** — 8'i Görev 35/36 onay/silme diyalogları nedeniyle eski "ilk tıklamada bildirim" beklentisi, 1'i mobil `kapsam.spec.ts` demo veri/parallel koşum flake'i. UX11 bu metinlerin canlıda diyalog sonrası göründüğünü doğruladı; ürün hatası değil, test beklentisi güncellenmeli. **Görev 41 ile beklentiler ve flake düzeltildi; E2E yeniden koşulmadı.** Son tam PASS 62/62 (Görev 23).
- Flutter: analyze 0 issue, test 11/11, `flutter build apk --debug` PASS.
- Docker/Flyway: V1–V18 uygulandı; backend image 2026-11-25 12:05 itibarıyla güncel kodla build edildi. Görev 39: `docker compose ps` üç servis `healthy`, `up -d --wait --wait-timeout 180` exit 0, liveness/readiness `200 UP`, MySQL stop → readiness `503 DOWN`, `/healthz` `200 text/plain`, `/actuator/beans` ve `/actuator/env` 404. Görev 40: `docker compose config --quiet` 0, rebuild + `--wait` healthy, `sh -n` iki yeni script için 0. Önceki Maven `dependency:go-offline` beklemesi güncel sorun değil.
- Runtime (Görev 37/38): `POST /api/talepler/toplu-cope-tasima` 200, `GET /api/talepler/cop-kutusu` roller arası doğrulandı; o tarihteki jar 15:15, güncel jar 2026-11-25 12:05. Build'ler OK; o tarihte test/E2E koşulmadı (2026-11-25 regresyonu ayrıca yapıldı, §7).
- Yedekleme/restore smoke (Görev 40): `.OK` + `SHA256SUMS` 3/3, `talep.log` ve dönen loglar var, `local-backend.log` yok, uploads 43 dosya, retention 7 işaretli dizin, eşzamanlı yedek `Başka bir yedek çalışıyor; çıkılıyor.` ile reddedildi; izole test DB 9/18/850/99 raporu, canlıya `--apply` yapılmadı; `.ps1` eksik anahtarda `Eksik env anahtari: MYSQL_ROOT_PASSWORD` veriyor. WSL kısıtları nedeniyle doğrulamada repo dışı geçici shim'ler kullanıldı, projeye eklenmedi.
- UX: 2026-11-20 genel prova; 2026-11-23 4 rollü UX34 (`docs/feedback/ux/2026-11-23-ux-4-rol-silme-ve-akış-provası.md`); 2026-11-23 UX36 fotoğraf/toplu silme (`docs/feedback/ux/2026-11-23-ux-foto-kutusu-toplu-silme-ve-silme-yetkisi.md`); 2026-11-23 UX36 fonksiyon doğrulaması (9 PASS / 4 FAIL / 1 N/A, `docs/feedback/ux/2026-11-23-ux-gorev36-fonksiyon-dogrulama.md`); 2026-11-23 UX38 Zeynep çöp kutusu (`docs/feedback/ux/2026-11-23-ux-zeynep-cop-kutusu-bos.md`).
- **2026-11-25 UX11 (`ux start`, Görev 39/40 sonrası son durum): PROVA EDİLDİ.** `docs/feedback/ux/2026-11-25-ux-gorev40-prova.md` + `docs/feedback/ekranlar/ux11-*.png` (45 dosya). 4 rol (Elif/Murat/Zeynep/Selin) uçtan uca; talep 3015'in gerçek gönderim rozetleri okundu, tekrar mail gönderilmedi. Kritik bulgular: **[YÜKSEK]** gönderilmiş formda "Yeniden dene" butonu aktif (yanlışlıkla tekrar SMTP riski); **[ORTA]** onay sonrası "Karar Bekliyor" sayacı reload'a kadar güncellenmiyor; **[ORTA]** Form Onay ekranında genel "Onaylandı" ile bekleyen form çelişiyor; **[ORTA]** yeni talep formunda düzeltilen alanlarda eski kırmızı doğrulama mesajları kalıyor. Ayrıca E2E'de eksik görünen 4 bildirim metninin canlıda diyalog sonrası göründüğü doğrulandı (**test beklentisi eski, ürün hatası değil**). **Görev 42, 43 ve 44 düzeltmelerinden sonra `ux start` tetiklenmedi; bu tur için "yeni UX provası yapılmadı" notu geçerli.** Kullanıcı “mailler benim elimde” kararıyla “Yeniden dene” bulgusunu kapsam dışı bıraktı; sayaç/form durumu/doğrulama maddeleri Görev 42'de düzeltildi.
- Bağımsız denetim (geçmiş kayıtlar): Görev 13-v2 PASS; Görev 19/20 PASS (19/19 AC); Görev 24 PASS (AC-1..AC-5). Görev 23/25/26/27/28/35/36/37/38/39/40/41/42/43/44 için ek bağımsız AC denetimi yapılmadı; 2026-11-25 `test yap` + UX11 ile davranışsal doğrulama yapıldı. Dört eski UX koşusu ve Görev 22 doğrulaması 12/12 PASS; ekran görüntüleri `docs/feedback/ekranlar/`.
- Test sahipliği: `.opencode/agent/dev.md` ve `AGENTS.md` gereği dev yalnızca `mvn -DskipTests package` + frontend build koşar; `mvn test`/Playwright E2E yalnızca kullanıcı açıkça `test yap` derse koşulur. `tester` ajanı kaldırıldı; 2026-11-25 regresyonu Gilemcode koştu ve raporu `docs/feedback/tester/2026-11-25-test-yap-27-40-regresyon.md` altına kaydetti (ajan çağrılmadı).
- **2026-11-25 Görev 41/42 devir-doğrulama:** Kullanıcı açıkça dev ajanına devir verdi; dev iki görevi tamamladı. Gilemcode `mvn -f backend -q -DskipTests package` (sessiz EXIT 0), `npm --prefix frontend run build` (EXIT 0), `docker compose ps` (3/3 `healthy`), `.env` içinde yalnız `MAIL_ENABLED=true` (maskeli) ve `/app/app.jar` 2026-11-25 12:05 okumasıyla durumu doğruladı; `mvn test` / Playwright / UX koşulmadı, commit yapılmadı. Raporlar: `docs/feedback/dev/2026-11-25-gorev41-test-ve-e2e-guncelleme.md`, `docs/feedback/dev/2026-11-25-gorev42-ux11-sayac-durum-dogrulama.md`.
- **2026-11-26 Görev 43/44 devir-doğrulama:** Kullanıcı iki tespit için ayrı ayrı dosya ve dev aktarımı istedi; salt-okuma analizi sonrası `docs/tasks/43-*` ve `docs/tasks/44-*` açıldı, dev ajanı sırayla **TAMAM** döndü. Gilemcode `npm --prefix frontend run build` (EXIT 0, `514.05 kB` chunk uyarısı) ve `mvn -f backend -q -DskipTests package` (sessiz EXIT 0) ile çapraz doğrulama yaptı; `mvn test`, Playwright, UX, gerçek SMTP, deploy ve commit koşulmadı. Son commit `f0febdd` 2026-11-25 22:52 tarihlidir. Raporlar: `docs/feedback/dev/2026-11-26-gorev43-tedarikci-silme-butonu.md`, `docs/feedback/dev/2026-11-26-gorev44-pdf-ve-tedarikci-formu-tutarliligi.md`.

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
| **28** | **Son UX hataları + navbar + yönetici eşiği** | **TAMAM (dev)** | V18 `sistem_ayarlari`; `{ad}` placeholder kaldırıldı; navbar spacing; kendi talebini düzenleme; yalnızca derleme |
| **29** | **Navbar scroll kaldırma ve buton boşlukları** | **TAMAM (dev)** | CSS-only; frontend build başarılı; görsel/E2E doğrulama yapılmadı |
| **30** | **Eşik ayarını Form Onay sayfasına taşıma ve denetim** | **TAMAM (çalışma ortamında doğrulandı)** | UI kartı `/form-onaylar` sayfasında ADMIN'e özel; GET/PUT ve kalıcılık API'den doğrulandı; eski Docker JAR güncellendi. Bağımsız test koşusu yapılmadı |
| **31b** | **Çöp kutusu selection checkbox'larının sağ üstleri** | **TAMAM (dev)** | `article.cop-kart` sağ üstünde selection checkbox; Screenshot `çöp_kutusu_secileni_sil3.png` mevcut; build başarılı; manuel görsel analiz yapılmadı (PNG girişi yok) |
| **31c** | **Çöp kutusu toolbar yerleşimi/butonları** | **TAMAM (dev+kontrol)** | `.cop-islem-cubugu` bloğu `.sayfa-baslik` altına taşındı, absolute `top/right` kuralı kaldırıldı, `flex-wrap`/`max-width`; build başarılı; doğrulama raporu `docs/feedback/dev/2026-11-20-gorev31c-dogrulama.md` |
| **32** | **Çöp kutusu kalıcı silme FK hatası** | **TAMAM + canlı doğrulama PASS** | `docs/tasks/32-cop-kutusu-toplu-silme-fk-hatasi.md`; formlar → talep_tedarikci → talep sırası + `.pdf` temizliği; 2129 tekli ve `[2409]` ID'li toplu silme 204, çöp kutusu 507 → 505, PDF silindi; eski JAR yenilendi. Rapor: `docs/feedback/dev/2026-11-22-gorev32-canli-dogrulama.md` |
| **33** | **Pazar araştırması sıralama seçimi** | **TAMAM (dev)** | En Güncel (varsayılan) / En Eski select'i; `createdAt` + `id` ile istemci tarafı sıralama, API tekrarı yok; TR/EN çevirileri; `npm run build` PASS. Rapor: `docs/feedback/dev/2026-11-22-gorev33-pazar-arastirma-siralama.md` |
| **33b** | Filtre çubuğu genişliği | İPTAL / GERİ ALINDI | 4 kontrol olduğu için genel 4 kolonlu grid yeterliydi; ek CSS geri alındı, `styles.css` temiz. |
| **34** | **UX P0: silme senkronizasyonu, eşik tutarlılığı, onaylı PDF, teklif kaydı** | **TAMAM (dev + koordinatör build doğrulaması)** | Kullanıcı şikâyeti üzerine tetiklenen 4 rollü canlı prova; `BroadcastChannel`/`storage` ile sekmeler arası silme, bayat mesaj temizliği, eşik 7.500 tutarlılığı, form onay kaydından türetilen PDF/DTO, teklif satırlarının korunması. Canlı eşik ve migration'lar değişmedi; test/E2E koşulmadı. Rapor: `docs/feedback/dev/2026-11-23-gorev34-ux-p0-duzeltmeleri.md` |
| **35** | **UX P1/P2: tek işlem terimi ve filtreler** | **TAMAM (dev)** | `OnayPenceresi.tsx`, "İkinci onay" terimi, 30 gün/tüm zamanlar, prova/gerçek tedarikçi; build OK. Rapor: `docs/feedback/dev/2026-11-23-gorev35-ux-p1-p2-akisesitleme.md` |
| **36** | **Fotoğraf kartı, toplu çöp taşıma, silme nedeni** | **TAMAM (dev + koordinatör build)** | Fotosuz kart hizalaması, çoklu seçim, `POST /api/talepler/toplu-cope-tasima`, silme nedeni; "Hepsini kalıcı sil" dokunulmadı. Rapor: `docs/feedback/dev/2026-11-23-gorev36-foto-toplu-cope-tasima-silme-nedeni.md` |
| **37** | **UX36 runtime, FK/403 ve ince ayarlar** | **TAMAM (dev + runtime)** | Eski jar deploy sorunu, `atlananlar` mesajı, FK 409, SATIN_ALMA/ADMIN yazdırma yetkisi, fotoğraf `max-height: 205px`; o tarihteki jar 15:15. Rapor: `docs/feedback/dev/2026-11-23-gorev37-final-runtime-ve-ince-ayar.md` |
| **38** | **Zeynep çöp kutusu görünürlüğü ve taşıma sonucu** | **TAMAM (dev + koordinatör doğrulama)** | Kullanıcı tetiklemesiyle UX38; SATIN_ALMA her `YENI` talebi silebiliyor; `tasinan: 0`/kısmi uyarı stili; çöp kutusu + geri yükleme `silenId OR talepEdenId`; kalıcı silme korundu; o tarihteki jar 15:15. Rapor: `docs/feedback/dev/2026-11-23-gorev38-zeynep-cop-kutusu-ve-tasima-sonucu.md` |
| **39** | **Container healthcheck ve readiness** | **TAMAM (dev, build + compose smoke)** | Actuator yalnız `health`, liveness/readiness, backend/frontend healthcheck, `depends_on: service_healthy`, nginx `/healthz`; üç servis healthy; `flyway` grup üyesi korunup `validate-group-membership: false`. Rapor: `docs/feedback/dev/2026-11-25-gorev39-container-healthcheck-ve-readiness.md` |
| **40** | **Yedekleme sağlamlaştırma, restore ve DB secret env geçişi** | **TAMAM (dev, yedek/restore smoke)** | `scripts/yedekle.sh`, `scripts/geriyukle.sh`; `.OK`/checksum/retention/flock; izole test DB restore; `--apply` kapısı; `.ps1` yalnız parola okumasında env'e geçti; canlıya apply yapılmadı. Rapor: `docs/feedback/dev/2026-11-25-gorev40-yedekleme-saglamlastirma-ve-restore.md` |
| **M01** | **Flutter mobil iskelet** | **TAMAM** | 11/11 test; canlı emülatör provası yok |
| **2026-11-25 TEST** | **`test yap` regresyon (27–40)** | **KOŞULDU, BULGULAR VAR** | Backend 116/131 PASS (3 FAIL + 12 ERROR: `tedarikciFormlari` mock boşluğu); E2E 53/62 PASS (9 FAIL: eski diyalog beklentileri + 1 flake). Görev 41 düzeltmelerinden sonra yeniden koşulmadı. Rapor: `docs/feedback/tester/2026-11-25-test-yap-27-40-regresyon.md` |
| **2026-11-25 UX11** | **`ux start` son durum provası** | **PROVA EDİLDİ** | 4 rol, 45 ekran; Y1 "Yeniden dene", sayaç gecikmesi, form durum çelişkisi, doğrulama mesajı kalıcılığı. Görev 42 düzeltmelerinden sonra yeni prova yapılmadı; "Yeniden dene" kullanıcı kararıyla kapsam dışı. Rapor: `docs/feedback/ux/2026-11-25-ux-gorev40-prova.md` |
| **2026-11-25 MAIL** | **Gerçek form gönderimi** | **TAMAM** | Talep 3015 → ID 21–24, 4/4 `formGonderildiMi=true`, `simulasyon=false`; kullanıcı onaylı |
| **41** | **Birim test mock + E2E beklenti/flake güncellemesi** | **TAMAM (dev, build)** | 5 `TalepService*Test`, `onay`/`i18n`/`silme`/`kapsam`/`helpers`; mock'lar, diyalog sonrası mesajlar, kendi geçici verisiyle izole flake. Test/E2E yeniden koşulmadı. Rapor: `docs/feedback/dev/2026-11-25-gorev41-test-ve-e2e-guncelleme.md` |
| **42** | **UX11 sayaç/form durumu/doğrulama** | **TAMAM (dev, build)** | `talepDegisimleri.ts`, `api.ts`, `FormOnayYazismalar.tsx`, `YeniTalep.tsx`, TR/EN; yerel bildirim + 4 yeni olay, bekleyen form sayısı, alan bazlı hata temizliği. UX/test yeniden koşulmadı. Rapor: `docs/feedback/dev/2026-11-25-gorev42-ux11-sayac-durum-dogrulama.md` |
| **43** | **Tedarikçi silme butonu (pasifleştir) ve aktifleştirme** | **TAMAM (dev, build)** | `docs/tasks/43-tedarikci-silme-butonu-ve-aktiflestirme.md`; mevcut soft-delete korundu, onay dialog'lu "Sil", "Aktifleştir", `MUSFAR_AUDIT` olayları, TR/EN. Hard delete/migration/toplu silme yok; çöp kutusu korundu. Rapor: `docs/feedback/dev/2026-11-26-gorev43-tedarikci-silme-butonu.md` |
| **44** | **PDF indirme ve tedarikçi formu tutarlılığı** | **TAMAM (dev, build)** | `docs/tasks/44-pdf-indirme-ve-tedarikci-formu-tutarliligi.md`; `TedarikciFormuPdfServisi` kanonik, deterministik `TF-{id}-{tarih}`, `TedarikciFormuIndirmeModal.tsx`, rakip fiyatı/iç onay notu dış PDF'te yok. Gerçek SMTP/test/E2E/UX koşulmadı. Rapor: `docs/feedback/dev/2026-11-26-gorev44-pdf-ve-tedarikci-formu-tutarliligi.md` |
| **2026-11-25 KARAR** | **Gerçek mail kullanıcıda** | **KAPSAM DIŞI** | “Mailler benim elimde, sıkıntı yok”; “Yeniden dene” butonu/gönderim akışı değiştirilmedi, yeni mail gönderilmedi |

## 9. Bilinen sorunlar ve teknik borç

| # | Önem | Konu |
|---|------|------|
| **B30** | **Kısmen çözüldü (Görev 27)** | **Tedarikçi başına teklif fiyatı V17 ile çözüldü.** Kalan: `SatinAlmaFormuDurumu` 7 → 3 daraltma ve boolean temizliği (`satinAlindiMi`, `teslimEdildiMi`, `formGonderildiMi`, `mukerrerUyarisiGonderildiMi`) — ayrı migration görevi. |
| ~~**Görev 32**~~ | **ÇÖZÜLDÜ + CANLI DOĞRULANDI** | Çöp kutusu "Hepsini Sil" 500: FK zinciri nedeniyle kalıcı silme başarısızdı. `kaliciSilHazirla` sırası ve `.pdf` temizliği 2129/2409 üzerinde doğrulandı (tekli 204, ID'li toplu 204; çöp kutusu 505; PDF silindi). Çalışan konteynerdeki eski JAR yenilendi. Rapor: `docs/feedback/dev/2026-11-22-gorev32-canli-dogrulama.md`. |
| **B32** | **Orta (yapılandırma)** | **Gerçek e-posta gönderimi açık:** 2026-11-25 maskeli doğrulamada `.env` içinde `MAIL_ENABLED=true`; `MailGonderici.isEnabled()` true → SMTP çağrısı yapılır, `simulasyon=true` üretilmez. Gerçek gönderim riski/izni kullanıcı onayına bağlıdır; kapatmak için `MAIL_ENABLED=false` gerekir. |
| B2 | Kısmen çözüldü (Görev 42), doğrulama bekliyor | `YeniTalep` alan bazlı hata temizliği eklendi; düzeltilen alanın mesajı anında kalkıyor. Tarayıcı varsayılan balonu/E2E yeniden doğrulanmadı |
| ~~B4~~ | **ÇÖZÜLDÜ (Görev 26)** | Türkçe büyük/küçük harf araması: V16 `utf8mb4_turkish_ci` + DB JPQL arama |
| ~~B5/B24~~ | **ÇÖZÜLDÜ (Görev 26)** | Desteklenmeyen Content-Type artık 415 (`istek.medyaTuru`) |
| B6 | Orta | Demo veri kirliliği; demo öncesi sıfırlama gerekebilir (tedarikçi kayıtları V12–V14 seed ile yeniden oluşur) |
| B8 | Düşük | Vite yalnız `::1` dinliyor |
| B10 | Süreç | Görev 04 için bağımsız denetim kaydı yok |
| B15 | Yüksek (UX) | Görev 35 ile tek işlem onay diyaloğu eklendi; "Bu işlem geri alınamaz." riski sürüyor |
| B19 | Orta | Optimistic locking (`@Version`) yok |
| B20 | Yüksek | Amir kendi talebini onaylayabiliyor (görev ayrılığı yok) — şirket toplantısı sonrası |
| B27 | Orta | Pazar araştırma/form akışı UX11'de 4 rollü tekrar teyit edildi; kalan sorun form durum/bekleyen form çelişkisi (B38) |
| B29 | Düşük (Görev 44 ile güncellendi) | Backend OpenPDF (`TedarikciFormuPdfServisi`) indirme ve e-posta eki için tek kaynak; print yüzeyi iç değerlendirmeye indirgendi. Gömülü `arial.ttf` korundu; font fallback değerlendirmesi yine ayrı kalır |
| B31 | Süreç | Görev 19/20 bağımsız doğrulama PASS; Görev 23–44 için ek bağımsız AC denetimi yok. 2026-11-25 `test yap` + UX11 ile davranışsal doğrulama yapıldı; 43/44 yalnız build ile doğrulandı, ayrı AC raporu hâlâ yok |
| **B33** | **Orta (Görev 39)** | Spring Boot 3.3.5'te `FlywayHealthIndicator` yok; readiness grubundaki `flyway` üyesi korunup `management.endpoint.health.validate-group-membership: false` eklendi. Migration hatası açılışı durdurduğu için `readinessState` kapsıyor; çalışma anında ayrı flyway göstergesi istenirse özel HealthIndicator/sürüm yükseltmesi gerekir. |
| **B34** | **Orta (Görev 39)** | Frontend healthcheck yalnız kendi nginx `/healthz` durumunu izler; backend sonradan düşerse frontend `healthy` kalabilir. Backend-down algılama/alert ayrı izleme işidir. |
| **B35** | **Orta (Görev 40)** | Canlı restore `--apply` yalnız fake docker ile doğrulandı; gerçek DB'ye apply yapılmadı. VPS'te gerçek bir restore provası yapılana kadar operasyonel risk sürüyor. |
| **B36** | **Düzeltme uygulandı (Görev 41), test doğrulaması bekliyor** | `TalepService` testlerine eksik constructor mock'ları ve olumsuz senaryolarda `ApiException` beklentileri eklendi; `mvn test` yeniden koşulmadı, son koşu hâlâ 3 FAIL + 12 ERROR |
| **B37** | **Düzeltme uygulandı (Görev 41), E2E doğrulaması bekliyor** | Diyalog sonrası mesaj/silme eşlemesi güncellendi; `kapsam` testi kendi geçici Elif/Burak verisiyle izole edildi. Playwright yeniden koşulmadı |
| **B38** | **Kısmen çözüldü (Görev 42)** | Sayaç gecikmesi, Form Onay durum çelişkisi ve doğrulama mesajı kalıcılığı düzeltildi; "Yeniden dene" kullanıcı kararıyla kapsam dışı ve değişmedi. Görev 43/44 sonrası dahil yeni UX/test doğrulaması yapılmadı |
| **B39** | **Düşük (deploy)** | Görev 41/42 ve 43/44 değişiklikleri yerel build ile doğrulandı; çalışan backend jar 2026-11-25 12:05 ve Docker frontend imajı 43/44 için yeniden build edilmedi. Canlı doğrulama için `docker compose up -d --build` gerekir |
| **B40** | **Orta (Görev 43/44)** | Tedarikçi pasifleştirme/aktifleştirme audit + onay akışı ve kanonik PDF indirme yalnız build ile doğrulandı; `mvn test`, Playwright, UX, PDF endpoint smoke ve gerçek SMTP koşulmadı. Kullanıcı `test yap` / `ux start 43` / `ux start 44` derse doğrulama yapılmalı |
| ~~Y1~~ | **ÇÖZÜLDÜ (Görev 21)** | 5.000 TL+ ikinci onay: ADMIN paneli + uyarı + `onay2_ad/onay2_notu` (V15); çalışan eşik 7.500 TL |
| ~~Y2~~ | **ÇÖZÜLDÜ (Görev 21)** | Kuyrukta "{ad}" kırık şablonu → gerçek ad + 2. onay bilgisi |
| ~~Y3~~ | **ÇÖZÜLDÜ (Görev 21)** | Talep detayına Aciliyet + Tedarikçi/Bütçe + Yorum eklendi |
| ~~O2~~ | **ÇÖZÜLDÜ (Görev 21)** | Gönderim modalında tarih + mail kapalıyken simülasyon notu (2026-11-25: `MAIL_ENABLED=true`, gerçek SMTP yolu açık) |
| ~~O4~~ | **ÇÖZÜLDÜ (Görev 21)** | Yetkisiz rolde pazar sayfası sessiz redirect yerine bilgilendirme |
| O1/O3/O5–O10 | Orta (UX) | Bir kısmı Görev 23/27/35/36/38 ile çözüldü (aciliyet, e-postasız köprü, fiyat sıralaması, yıkıcı butonlar, mobil taşma). Kalanlar: amir karar paneli bağlamı, form gönderilmeden amir onayına çıkma, sayfalama/badge, bekleyen form durumu ve B38 bulguları |
| ~~U1~~ | **ÇÖZÜLDÜ (Görev 22 + UX 12/12)** | "Formu E-posta ile Gönder" aşama koşulları; kitaplık talebi 2406'da teyit |
| ~~U2~~ | **ÇÖZÜLDÜ (Görev 22)** | Modal "Gönderilen form"/"Gelen form" kartları |
| ~~U3~~ | **ÇÖZÜLDÜ (Görev 22)** | E-postasız tedarikçide "Tedarikçiyi düzenle" köprüsü |

## 10. Demo verisi

V1 seed + prova/test artıkları nedeniyle DB kirlidir. **Veri silme yapılmadı.** Tedarikçi tablosunda 23 kayıt (V12–V14: 19 eski + 4 gerçek e-postalı). Son doğrulanan çöp kutusu sayısı **529 silinmiş talep** (2026-11-22); Görev 36–44 sonrası sayı yeniden okunmadı. UX38 test kayıtları (3038–3042) ve DEV38 test kayıtları (3043–3046) aktif durumda bırakıldı/geri yüklendi; **kalıcı silme kullanılmadı**, "Hepsini kalıcı sil" akışına dokunulmadı. Demo öncesi kullanıcı onayıyla `docker compose down -v && docker compose up -d` sıfırdan kurulum değerlendirilebilir — V14 seed gerçek tedarikçileri yeniden oluşturur. Görev 40 restore dry-run izole `musfar_restore_test_<timestamp>` DB'sini oluşturup tablo/flyway/talepler/kullanicilar = 9/18/850/99 raporladı ve test DB'sini sildi; canlıya `--apply` yapılmadı. 2026-11-25 UX11 provasında `UX11` önekli deneme talepleri oluşturuldu ve "Tuvalet peçetesi bitti" talebi (#3096) çöp kutusundan geri yüklendi. Talep **3015** gerçek form gönderimi için kullanıldı; dört gerçek tedarikçiye mail gitti. **Kalıcı silme kullanılmadı**, "Hepsini kalıcı sil" akışına dokunulmadı. Görev 41/42 sırasında demo/üretim verisi silinmedi/sıfırlanmadı; yalnız test kodu, frontend kaynak dosyaları ve build çıktıları değişti. `kapsam.spec.ts` çalıştırıldığında kendi geçici Elif/Burak taleplerini oluşturup temizleyecek; bu turda test koşulmadığı için yeni kayıt oluşmadı. 3015 ve UX11 kayıtları aynen duruyor. Görev 43/44 sırasında demo/üretim verisi silinmedi/sıfırlanmadı; tedarikçi pasifleştirilmedi, yeni mail gönderilmedi, PDF yalnızca mevcut kayıtlardan üretildi. Sayı/veri durumu bu turda yeniden okunmadı.

## 11. Kalan işler ve gelecek görevler

1. ~~**Bekleyen test doğrulamaları (yalnızca kullanıcı `test yap` derse):** Görev 23, 25, 26, 27, 28, 30, 34, 35, 36, 37, 38, 39, 40.~~ **2026-11-25'te koşuldu:** backend 116/131 PASS (B36 mock boşluğu), E2E 53/62 PASS (B37 eski beklentiler). **Görev 41/42 ile B36 ve B37 düzeltmeleri uygulandı; `mvn test`/Playwright bu düzeltmelerden sonra yeniden koşulmadı.** Kalan: test turunda AC-1/AC-4 doğrulaması ve B31 bağımsız AC denetimi. Raporlar: `docs/feedback/tester/2026-11-25-test-yap-27-40-regresyon.md`, `docs/feedback/dev/2026-11-25-gorev41-test-ve-e2e-guncelleme.md`.
2. ~~**Görev 32 canlı doğrulaması:**~~ Tamamlandı (2026-11-22): 2129 tekli, 2409 ID'li toplu silme 204; ilişki/form kayıtları ve PDF temizlendi, çöp kutusu 505. Eski JAR konteynere kopyalandı.
3. **Görev 23 sayfalama:** Görev 26 kapsamından devredilen sayfalama/API sözleşmesi işi.
4. **Async mail/PDF:** transaction dışına alma; ayrı görev.
5. **future-F01:** `docs/tasks/future-F01-operasyonel-hijyen-ve-veri-bakimi.md` — operasyonel hijyen/veri bakımı.
6. **Mobil:** M02–M08 (M01 tamamlandı); kullanıcı kararıyla en sona ertelendi.
7. **B20 (Amir onay ayrılığı):** Şirket toplantısı sonrası (alternatif: amir talebini yönetici onaylar).
8. **B30 kalanı:** `SatinAlmaFormuDurumu` enum sadeleştirmesi + boolean temizliği.
9. **Demo veri sıfırlama:** Kullanıcı onayıyla `docker compose down -v && docker compose up -d`.
10. ~~**Docker imaj tazeleme:**~~ Backend 2026-11-25 12:05 sürümüne `docker compose up -d --build backend` ile güncellendi (Görev 39/40); o turda mysql/backend/frontend üçü `healthy`. Frontend Vite 5173 ile çalışıyor; Docker frontend `:3000` healthcheck smoke için kullanıldı. Görev 43/44 yalnız yerel build ile doğrulandı, canlı imaj/jar yenilenmedi.
11. **Gerçek mail gönderimi:** 2026-11-25 itibarıyla `.env` içinde `MAIL_ENABLED=true` ve SMTP yolu açık; kullanıcı onayıyla talep 3015 için 4 gerçek adrese gönderim yapıldı. Yeni gönderim/temizlik için yeniden onay gerekir; kapatmak için `MAIL_ENABLED=false`. Kullanıcı “mailler benim elimde, sıkıntı yok” kararıyla “Yeniden dene” butonunu kapsam dışı bıraktı; bu turda yeni mail gönderilmedi.
12. ~~**İsteğe bağlı görsel doğrulama:** Görev 38/39/40 sonrası UX provası yapılmadı~~ — **2026-11-25 UX11 tetiklendi ve tamamlandı** (45 ekran, 4 rol). Bulgular B38; rapor `docs/feedback/ux/2026-11-25-ux-gorev40-prova.md`. Görev 42 düzeltmeleri dev tarafından tamamlandı; sonrasında `ux start` tetiklenmedi. Yeni görsel doğrulama istenirse `ux start 42` kullanılabilir.
13. **B33:** Spring Boot 3.3.5 readiness grubunda `flyway` göstergesi yok; `validate-group-membership: false` geçici çözüm. Özel HealthIndicator veya sürüm yükseltmesi değerlendirilmeli.
14. **B34:** Backend-down algılama/alert ayrı izleme işi; frontend healthcheck bilinçli olarak yalnız nginx sağlığını izler.
15. **B35:** Gerçek VPS'te canlı restore `--apply` provası yapılmalı; Görev 40 yalnız fake docker ile doğrulandı.
16. **B36:** ~~`TalepService` birim testlerinde mock boşluğu~~ — Görev 41 ile eksik mock'lar ve `ApiException` beklentileri düzeltildi; **`mvn test` yeniden koşulmadı**, son koşu hâlâ 3 FAIL + 12 ERROR.
17. **B37:** ~~Playwright beklentileri ve mobil `kapsam` flake'i~~ — Görev 41 ile diyalog sonrası mesajlar, esnek silme eşlemesi ve kendi geçici verisiyle izole edilmiş `kapsam` testi uygulandı; **Playwright yeniden koşulmadı**.
18. **B38 / UX11:** ~~Karar sonrası sayaç, Form Onay durumu ve doğrulama mesajları~~ — Görev 42 ile düzeltildi; **yeni UX/E2E doğrulaması yapılmadı**. “Yeniden dene” butonu kullanıcı kararıyla kapsam dışı ve değişmedi.
19. **B39 / deploy:** Görev 41/42 ve 43/44 yerel build'le doğrulandı; çalışan backend jar `2026-11-25 12:05`, Docker frontend imajı 43/44 için yeniden build edilmedi. Canlı doğrulama için `docker compose up -d --build` ve ardından kullanıcı onaylı test/UX turu gerekir.
20. **Görev 41/42/43/44 sonrası test/UX:** `test yap` derse AC-1/AC-4 ve 43/44 AC'leri yeniden ölçülecek; `ux start 42` derse sayaç/form durumu/doğrulama, `ux start 43` / `ux start 44` derse tedarikçi silme ve PDF indirme akışları canlı prova edilecek. Bu durum kaydı turunda hiçbiri koşulmadı.
21. **Görev 43/44 canlı doğrulaması (B40):** `docker compose up -d --build` sonrası `SATIN_ALMA`/`ADMIN` ile "Sil (pasifleştir)" + "Aktifleştir" ve audit satırı; tedarikçi seçimli "PDF İndir" çıktısının gönderilen ekle aynı başlık/no/alan setini taşıdığı kontrol edilmeli. Gerçek SMTP çağrısı yapılmamalı.

## 12. Ajan süreci

- `AGENTS.md`: Gilemcode kod yazmaz; iş `docs/tasks/NN-*.md` + AC ile **dev'e**, mobil işler `M*.md` ile **mobile_dev'e** gider.
- Ajanlar: `dev` (kod + yalnızca derleme), `mobile_dev` (Flutter kod + build), `ux` (persona provası), `devops` (CI/CD + canlıya alma analizi; uygulama koduna dokunmaz) — `docs/feedback/{dev,mobile_dev,ux,devops}/`. Geçmiş denetim kayıtları da `docs/feedback/` altında duruyor.
- **Test sahipliği:** `mvn test`, Playwright E2E ve benzeri tam testler dev'in görevi değildir; yalnızca kullanıcı açıkça `test yap` derse koşulur.
- **UX yalnız açık tetikleme:** `ux start` / `ux başlat` (görev no opsiyonel). Testler için kullanıcı `test yap` der. 2026-11-25'te her iki ifade de kullanıcı tarafından tetiklendi: regresyon Gilemcode tarafından koşuldu (tester ajanı yok), Görev 39/40 sonrası UX11 provası yapıldı. **Görev 42, 43 ve 44 sonrası `ux start` tetiklenmediği için bu tur için "prova edilmedi" notu geçerli.**
- **Durum kaydı:** 12 bölümlük şablon korundu. Önceki turlarda kullanıcı onayıyla `.opencode/skills/current-situation-update/SKILL.md` güncellendi; `docs/tasks/41-*` / `42-*` ve `docs/tasks/43-tedarikci-silme-butonu-ve-aktiflestirme.md` / `docs/tasks/44-pdf-indirme-ve-tedarikci-formu-tutarliligi.md` eklendi; dev ajanı açıkça devredildi. Son commit `f0febdd` 2026-11-25 22:52 tarihli, 43/44 bu commit'e dahil değil. **Bu durum kaydı turunda yalnız `docs/current_situation.md` değiştirildi**; kaynak kod, konfigürasyon, test/E2E/UX ve commit bu akışın dışında.
- Döngü: en fazla **3 düzeltme turu**; 3. tur kullanıcıya çıkar.
