# Görev 10 — Hesap Yönetimi, Kayıt ve Şifre Sıfırlama

Durum: Açık
Öncelik: Yüksek (kimlik güvenliği + self-servis hesap)
Bağımlılık: Görev 08 (i18n) kapanmış olmalı; görev 09 tamam.
Numara notu: Bu görev satın alma kuyruğundan önce ele alınır; satın alma 11, talep kalitesi 12,
sağlamlaştırma 13 olarak yeniden numaralanır.

## İnceleme özeti (mevcut kod)

- `kullanicilar` yalnız 6 alan: id, ad_soyad, email, sifre_hash, rol, birim. `aktif`,
  `email_dogrulandi`, oluşturulma/şifre değişim tarihi yok.
- Kayıt, şifre sıfırlama, e-posta doğrulama, kullanıcı/rol yönetimi ucu **yok**;
  kullanıcılar yalnız V1 seed (8 hesap).
- `SifreUtil` **tuzsuz SHA-256** kullanıyor; `sifre_hash` 64 karakter. Bu parola saklama
  yöntemi güvenli değil; BCrypt/Argon2'ye geçilmeli (mevcut hash'ler girişte yükseltilebilir).
- Kimlik doğrulama **sunucu oturumu/token üretmiyor**. Arayüz kullanıcıyı `localStorage`'da
  tutuyor, API'ler `X-Kullanici-Id` başlığına güveniyor. Bu başlık istemci tarafından
  değiştirilebildiği için **herkes herhangi bir kullanıcı (ör. ADMIN) gibi davranabilir**.
  Güvenli kullanıcı/rol yönetimi bu temel düzeltilmeden eklenemez.
- `pom.xml`'de mail/security bağımlılığı yok; `application.yml`'de mail ayarı yok.
- `.gitignore` `.env` ve `*.log` içeriyor; yani yerel sır dosyası repoya girmiyor.
- Frontend'de giriş dışında hesap sayfası yok; `auth.tsx` yalnız kullanıcı nesnesini saklıyor.

## Güvenlik uyarısı (önemli)

Sohbette paylaşılan Gmail uygulama şifresi **açığa çıkmıştır**. Bu görev kapsamında hiçbir
dosyaya yazılmaz. Kullanıcı:

1. Google Hesabı → Güvenlik → Uygulama şifreleri'nden mevcut şifreyi **iptal etmeli**,
2. yeni bir uygulama şifresi üretmeli,
3. yalnız yerel `.env` dosyasına (git dışı) koymalıdır.

Repoya gerçek parola, app password veya kişisel e-posta yazılmaz. `.env.example` yalnız
değişken adları ve örnek/boş değerler içerir.

## Faz 0 — Kimlik temeli (bloklayıcı)

Amaç: `X-Kullanici-Id` yerine sunucu tarafından üretilen, iptal edilebilir oturum token'ı;
parolaların güvenli hash'lenmesi.

- `spring-security-crypto` ekle; `SifreUtil` BCrypt (`BCryptPasswordEncoder`, cost 10–12)
  kullanacak şekilde değiştir. `sifre_hash` uzunluğu 100'e çıkar.
- Geriye uyum: 64 karakter hex eski hash ise SHA-256 ile doğrula, başarılı girişte BCrypt'e
  yükselt ve kaydet. Yeni kayıt/şifre değişiklikleri yalnız BCrypt.
- `oturumlar` tablosu (V6): id, kullanici_id, token_hash (SHA-256, 64), olusturulma,
  son_kullanma, iptal, ip, user_agent. Token: 32 byte `SecureRandom` → Base64URL; yalnız
  hash'i DB'de. Varsayılan ömür 12 saat; süre dolunca geçersiz.
- `POST /api/auth/login` yanıtı: `{token, sonKullanma, kullanici}`.
  `POST /api/auth/logout` token'ı iptal eder. `GET /api/auth/ben` token'dan kullanıcıyı döner.
- `Authorization: Bearer <token>` çözümleyen servis/filtre; controller'lardaki
  `X-Kullanici-Id` kullanımı kaldırılır (geçiş dönemi yok; istemci ve testler birlikte güncellenir).
- Pasif/doğrulanmamış kullanıcı token üretemez; token sahibi pasifleştirilirse istek 401.
- Şifre sıfırlama, pasifleştirme ve ADMIN işlemlerinde ilgili kullanıcının tüm oturumları iptal.
- Frontend `auth.tsx`: token + kullanıcı sakla; `api.ts` her isteğe `Authorization` ekle;
  401'de oturumu temizle ve girişe yönlendir; `cikisYap` logout ucunu çağır.
- Login'e basit hız sınırı: aynı e-posta/IP için 5 başarısız denemede 1 dakika bekleme
  (in-memory; tek örnek varsayımı, çok örnek için DB/Redis ayrı görev).

## Faz 1 — Veritabanı (V6)

`kullanicilar`:
- `aktif BOOLEAN NOT NULL DEFAULT TRUE`
- `email_dogrulandi BOOLEAN NOT NULL DEFAULT TRUE` (seed kullanıcılar TRUE)
- `sifre_degisim_tarihi DATETIME(6) NULL`
- `olusturulma_tarihi DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)`
- `sifre_hash` → `VARCHAR(100)`

`dogrulama_kodlari`:
- id, kullanici_id (FK, nullable), email (150), tur (`KAYIT`, `SIFRE_SIFIRLAMA`),
  kod_hash (BCrypt/HMAC), son_kullanma (UTC), kullanildi, deneme_sayisi,
  olusturulma, gonderen_ip (45)
- Index: `(email, tur, kullanildi)`, `(son_kullanma)`

`oturumlar`: Faz 0'daki alanlar + `(token_hash unique)`, `(kullanici_id)`, `(son_kullanma)`.

Notlar: Gerçek kod DB'de düz saklanmaz; loglara yazılmaz. Tarihler UTC (`Instant`).
Kullanıcı silme = **pasifleştirme** (`aktif=false`); fiziksel silme yok, e-posta benzersizliği
korunur, talep/audit referansları bozulmaz. Yeniden ekleme = aynı kaydı aktive etme.

## Faz 2 — Mail altyapısı ve yapılandırma

- `spring-boot-starter-mail` ekle.
- `application.yml` (değerler env'den):
  - `spring.mail.host=${MAIL_HOST:}`, `port=${MAIL_PORT:587}`,
    `username=${MAIL_USERNAME:}`, `password=${MAIL_PASSWORD:}`,
    `properties.mail.smtp.auth=${MAIL_SMTP_AUTH:true}`,
    `properties.mail.smtp.starttls.enable=${MAIL_SMTP_STARTTLS_ENABLE:true}`
  - `app.mail.from=${MAIL_FROM:${MAIL_USERNAME:}}`
  - `app.mail.enabled=${MAIL_ENABLED:false}` (dev/test'te kapalı; prod'da true)
  - `app.dogrulama.gecerlilik-dakika=${DOGRULAMA_GECERLILIK_DAKIKA:15}`
  - `app.dogrulama.maks-deneme=${DOGRULAMA_MAKS_DENEME:5}`
  - `app.dogrulama.yeniden-gonderme-saniye=${DOGRULAMA_YENIDEN_GONDERME_SANIYE:60}`
- `.env.example` (commit edilir, sır yok):
  `MAIL_HOST=smtp.gmail.com`, `MAIL_PORT=587`, `MAIL_USERNAME=`, `MAIL_PASSWORD=`,
  `MAIL_SMTP_AUTH=true`, `MAIL_SMTP_STARTTLS_ENABLE=true`, `MAIL_FROM=`, `MAIL_ENABLED=false`,
  doğrulama süreleri.
- `.env` (commit edilmez; zaten `.gitignore`'da) kullanıcı tarafından doldurulur.
  Docker'da backend servisine `env_file: .env` veya ilgili `MAIL_*` ortam değişkenleri eklenir.
- Gmail: `MAIL_FROM` = `MAIL_USERNAME`; normal hesap şifresi değil **uygulama şifresi**.
- `MailGonderici` servisi: `JavaMailSender`, HTML gövde (kod + geçerlilik + "kodu kimseyle
  paylaşmayın"), TR/EN (istek dili), `MailException` → 502 `mail.gonderilemedi` + log.
- Test profilinde gerçek SMTP'ye çıkılmaz; sahte `MailGonderici`/GreenMail kullanılır.
- `MAIL_ENABLED=false` iken kod üretilir ve loglanır mı? Hayır: dev'de yanıt
  `mail.gonderilemedi` döner veya test profilinde fake sender devrededir. Üretimde eksik
  ayarla başlatma fail-fast olur.

## Faz 3 — Kayıt (registration)

Uçlar:
- `POST /api/auth/kayit` — `{adSoyad, email, sifre, birim}`.
  - E-posta normalize (trim + lower), format ve benzersizlik kontrolü.
  - Şifre: en az 8, en fazla 72 karakter; en az bir harf + bir rakam (mesaj anahtarları).
  - Kullanıcı `aktif=false`, `email_dogrulandi=false`, rol **CALISAN**, BCrypt hash ile
    oluşturulur; 6 haneli kod üretilir, hash'lenir, 15 dk geçerli, e-posta gönderilir.
  - Aktif kayıt varsa 409 `auth.emailKayitli`; pasif/doğrulanmamış varsa kodu yenile (202).
  - Yanıt 201/202; parola veya kod yanıtta/logda yok.
- `POST /api/auth/kayit/dogrula` — `{email, kod}`.
  - Kod tek kullanımlık; 5 hatalı denemede iptal; süre dolmuşsa 400 `auth.kodSuresiDoldu`.
  - Başarı: `email_dogrulandi=true`, `aktif=true`, `sifre_degisim_tarihi=now`,
    token üret ve `{token, sonKullanma, kullanici}` döndür (otomatik giriş).
- `POST /api/auth/kayit/kod-yenile` — `{email}`; 60 sn cooldown, saatte en fazla 5,
  eski kodları iptal et. Yanıt kullanıcı varlığını ayırt etmez.

Kurallar:
- ADMIN/BIRIM_AMIRI/SATIN_ALMA rolleri self-registration'da seçilemez.
- `birim` serbest metin 2–100 karakter; ADMIN sonradan düzeltebilir.
- Aynı e-posta ile eşzamanlı kayıt: DB unique + yakalanan çakışma → 409.
- Doğrulanmamış ve 24 saatten eski kullanıcı + kodları temizlik işiyle silinir.

## Faz 4 — Şifremi unuttum

Uçlar:
- `POST /api/auth/sifre-sifirla` — `{email}`.
  - Her durumda **202 aynı genel yanıt** (kullanıcı numaralandırması yok).
  - Kullanıcı aktifse 6 haneli `SIFRE_SIFIRLAMA` kodu üret, eski kodları iptal et, mail at.
  - Cooldown/hız sınırı kayıtla aynı.
- `POST /api/auth/sifre-sifirla/dogrula` — `{email, kod, yeniSifre}`.
  - Kod doğrulanır, tek kullanımlık, deneme/süre kuralları aynı.
  - Yeni şifre BCrypt ile yazılır; `sifre_degisim_tarihi=now`; tüm oturumlar iptal edilir;
    kod `kullanildi=true`. 200; istemci girişe yönlendirir.
- Admin tetiklemeli sıfırlama: `POST /api/admin/kullanicilar/{id}/sifre-sifirla` aynı kodu
  kullanıcının e-postasına gönderir; ADMIN şifreyi görmez/ayarlamaz.

## Faz 5 — ADMIN kullanıcı yönetimi

Uçlar (hepsi ADMIN, Bearer token; `X-Kullanici-Id` yok):
- `GET /api/admin/kullanicilar?arama=&rol=&aktif=` — sayfasız liste (mevcut listelerle tutarlı).
- `POST /api/admin/kullanicilar` — adSoyad, email, rol, birim; kullanıcı `aktif=false` +
  davet/doğrulama kodu maili. ADMIN rastgele şifre belirlemez.
- `PUT /api/admin/kullanicilar/{id}` — adSoyad, email, rol, birim güncelle (e-posta değişimi
  yeni doğrulama gerektirir).
- `POST /api/admin/kullanicilar/{id}/aktiflestir|pasiflestir` — pasifleştirmede tüm oturumlar
  iptal; giriş 403 `auth.hesapPasif`.
- `POST /api/admin/kullanicilar/{id}/sifre-sifirla` — Faz 4'teki kod akışı.
- Son aktif ADMIN pasifleştirilemez/düşürülemez; ADMIN kendini pasifleştiremez (400/409).
- Kullanıcı silme = pasifleştirme; talep/audit kayıtları korunur.
- **Rol yönetimi kararı:** Roller kodda enum + yetki matrisi olarak kalır. Dinamik rol/izin
  CRUD bu görevde **yok**; ADMIN yalnız mevcut 4 rolden birini atar. Gerekçe: yetki matrisi
  kodda; DB'den rol eklemek ayrı bir izin modeli gerektirir (ayrı görev).
- Log: `KULLANICI_OLUSTURULDU`, `KULLANICI_GUNCELLENDI`, `KULLANICI_PASIFLESTIRILDI`,
  `KULLANICI_AKTIVLESTIRILDI`, `SIFRE_SIFIRLAMA_ISTENDI` olayları mevcut audit biçimine eklenir;
  parola/kod asla loglanmaz.

Frontend:
- `/yonetim/kullanicilar` (yalnız ADMIN; rota guard + backend 403).
- Tablo: ad, e-posta, rol, birim, aktif, oluşturulma; arama + rol/aktif filtresi.
- Yeni kullanıcı ve düzenleme dialogu; satır aksiyonları (aktifleştir/pasifleştir,
  şifre sıfırlama e-postası); son ADMIN koruması UI'da da görünür.
- Tüm metinler TR/EN `t()`; 375px'te taşma yok; erişilebilir dialog (odak tuzağı + Esc).

## Faz 6 — Kayıt / şifre sayfaları

- `/kayit`: ad soyad, e-posta, birim, şifre, şifre tekrar; istemci + sunucu doğrulama;
  başarıda kod doğrulama ekranına geç.
- `/kayit/dogrula`: 6 haneli kod, süre bilgisi, "kodu yeniden gönder" (cooldown sayacı);
  başarıda otomatik giriş.
- `/sifremi-unuttum`: e-posta → her durumda aynı "e-posta gönderildi" mesajı.
- `/sifre-sifirla`: kod + yeni şifre + tekrar; başarıda girişe yönlendir.
- Giriş sayfasına "Kayıt ol" ve "Şifremi unuttum" bağlantıları.
- Demo hesap kısayolları korunur (yalnız dev/demo; üretimde kapatılabilir ayar).
- Tüm hata kodları `hataKodu` + `Accept-Language` ile TR/EN.

## Faz 7 — Eksik kalan diğer başlıklar (bu görevde kodlanmaz)

Bunlar görev dosyasında kayıt altına alınır; ayrı görev açılmalı:

| Eksik | Öneri | Ayrı görev |
|-------|-------|------------|
| İzin/rol CRUD | Dinamik rol + izin tabloları, yetki matrisi DB'ye taşınmalı | 13+ |
| Sistem ayarları paneli | CORS/port/log runtime'dan değiştirilmemeli; salt okunur "sistem bilgisi" (sürüm, DB, mail durumu, log yolu) | 13 |
| Log rotasyonu/arşiv | `logback` rolling policy + saklama süresi | 13 |
| CSV/Excel dışa aktarma | Filtreli talep listesi; yetki + formül enjeksiyonu koruması | 12 |
| E-posta bildirimleri | Onay/red/satın alma olaylarında bilgilendirme; kullanıcı tercihleri | 12 |
| API anahtarları / servis hesapları | Ayrı token türü, kapsam (scope), iptal | 13 |
| Çoklu oturum yönetimi UI | Kullanıcının aktif oturumlarını görüp sonlandırması | 13 |
| MFA / SSO | TOTP veya kurumsal OIDC | 14 |
| Kalıcı kullanıcı silme/anonimleştirme | KVKK politikası; talep referansları korunarak anonimleştirme | 14 |

## Kabul kriterleri

- **AC-1** API'ler `X-Kullanici-Id` ile kimlik kabul etmez; geçersiz/eksik Bearer token 401.
  Başka kullanıcının id'si elle gönderilerek yetki yükseltilemez (test kanıtı).
- **AC-2** Parolalar BCrypt ile saklanır; eski SHA-256 kullanıcı başarılı girişte yükseltilir;
  düz parola hiçbir yerde (DB/log/yanıt) yoktur.
- **AC-3** Kayıt: geçerli kayıt 201/202 + mail; doğrulama ile hesap aktifleşir ve token döner;
  yanlış/expired/tekrar kullanılan kod reddedilir; 5 hatalı denemede kod iptal.
- **AC-4** Kodlar 15 dk (env ile değiştirilebilir) geçerli; süresi dolan kod 400
  `auth.kodSuresiDoldu`; yeni kod eskiyi iptal eder; 60 sn cooldown çalışır.
- **AC-5** Şifremi unuttum her e-postada aynı 202 yanıtını verir (numaralandırma yok);
  doğru kod + yeni şifre ile giriş yapılır; tüm eski oturumlar iptal olur.
- **AC-6** Pasif/doğrulanmamış kullanıcı giriş yapamaz (403 `auth.hesapPasif`,
  `auth.emailDogrulanmadi`); ADMIN pasifleştirince mevcut token'lar 401 olur.
- **AC-7** ADMIN kullanıcı listesi/oluşturma/güncelleme/aktifleştirme/pasifleştirme/
  şifre-sıfırlama uçları yalnız ADMIN'e açık; diğer roller 403.
- **AC-8** Son aktif ADMIN pasifleştirilemez/düşürülemez; ADMIN kendini pasifleştiremez.
- **AC-9** Kullanıcı "silme" pasifleştirmedir; talep/audit referansları korunur; aynı e-posta
  ile yeni kayıt açılamaz, mevcut pasif kayıt aktive edilir.
- **AC-10** Temizlik işi: süresi dolmuş/kullanılmış kodlar ve 24 saatten eski doğrulanmamış
  kullanıcılar periyodik silinir; iş idempotent ve logludur (kod içeriği loglanmaz).
- **AC-11** Kayıt/doğrulama/şifre sıfırlama/admin ekranları TR/EN, mobil 375px, erişilebilir;
  hardcoded kullanıcı metni yok; tarih/saat `Intl` ile.
- **AC-12** Mail ayarları yalnız env'den; repoda sır yok; `.env.example` güvenli;
  `MAIL_ENABLED=false` testte gerçek mail göndermez; eksik prod ayarında uygulama fail-fast.
- **AC-13** Log olayları (kullanıcı CRUD, şifre sıfırlama) mevcut biçimde; parola/kod/token
  loglanmaz; `docs/log-sozlesmesi.md` güncel.
- **AC-14** Regresyon: mevcut backend 51 test + yeni testler; Playwright 50 test + yeni
  kayıt/şifre/admin senaryoları 5173 ve 3000'de geçer; `mvn test`, `npm run build` hatasız.
- **AC-15** Rapor `docs/feedback/dev/2026-11-02-hesap-yonetimi.md`: faz faz durum, tam dosya
  listesi, API örnekleri, migration, test sayıları, sır yönetimi, kalan riskler.

## Test planı (özet)

- **Birim/entegrasyon:** BCrypt + legacy yükseltme; token üret/doğrula/iptal/süre; kayıt
  mutlu/duplicate/pasif; kod expiry (sabit `Clock`), yanlış deneme, tek kullanım, cooldown;
  forgot generic; reset oturum iptali; pasif giriş; son ADMIN; yetki matrisi; temizlik job.
- **Mail:** fake sender ile içerik/kod yakalama; gerçek SMTP yok; hata → 502.
- **Playwright:** kayıt → kod → otomatik giriş; yanlış kod; süre/cooldown mesajı;
  şifremi unuttum → yeni şifre → giriş; ADMIN kullanıcı oluştur/düzenle/pasifleştir;
  çalışan `/yonetim/kullanicilar` erişemez; TR/EN; 375px; 5173 + 3000.
- **Güvenlik:** `X-Kullanici-Id: 8` ile admin ucu 401; başka kullanıcı token'ıyla 403;
  kod deneme limiti; e-posta numaralandırma yok; loglarda sır yok.

## Kapsam dışı

- Dinamik rol/izin CRUD, SSO/OIDC, MFA, API anahtarları, oturum yönetimi UI
- E-posta bildirimleri (onay/red), CSV dışa aktarma, log rotasyonu, sistem ayarları paneli
- Otomatik yedekleme, çok örnekli (multi-instance) zamanlayıcı kilidi
- KVKK anonimleştirme/kalıcı kullanıcı silme

## Riskler

- Gmail uygulama şifresi açığa çıktı; iptal edilmezse hesap riski. Repoya yazılmayacak.
- `X-Kullanici-Id` kaldırılması tüm frontend/e2e testlerini etkiler; fazlı geçiş ve tam
  regresyon gerekir.
- SMTP teslim edilebilirliği (spam), Gmail limitleri; üretimde kurumsal SMTP önerilir.
- Token `localStorage`'da XSS'e açık; ileride httpOnly cookie + CSRF değerlendirilmeli.
- Eski SHA-256 hash'ler yükseltilene kadar geriye uyum kodu geçici risk taşır.
- Temizlik job'u tek örnek varsayar; çok örnekte DB kilidi/dağıtık kilit gerekir.

## Rapor

`docs/feedback/dev/2026-11-02-hesap-yonetimi.md`
