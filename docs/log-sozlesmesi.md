# Musfar Talep — Operasyon ve Log Sözleşmesi

## Log sözleşmesi (özet)

- Audit kayıtları UTF-8, tek satır, `anahtar=değer` biçimindedir; olay adları dil bağımsızdır.
- Yazma dizini `TALEP_LOG_DIR` ile değişir; yerel default `logs`, compose değeri `/app/logs` olarak kalır.
- Railway önerilen değeri `TALEP_LOG_DIR=/app/data/logs` ile tek volume modelidir (`/app/data`).
- Logger adı `MUSFAR_AUDIT`, `additivity=false`; parola, token ve dosya içeriği loglanmaz.
- Bu görevde olay listesi, alan biçimi ve commit sonrası yazma davranışı değişmemiştir.

## Ortam değişkeni anahtarları (yalnızca adlar)

| Anahtar | Kullanım |
|---------|----------|
| `PORT` | Backend HTTP portu; Railway enjekte eder, default 8080 |
| `DB_HOST` | Backend JDBC sunucu host'u |
| `DB_PORT` | Backend JDBC portu |
| `DB_NAME` | Backend veritabanı adı |
| `DB_USER` | Backend veritabanı kullanıcısı |
| `DB_PASSWORD` | Backend veritabanı parolası (sır) |
| `MYSQLHOST` | Railway MySQL referans değişkeni |
| `MYSQLPORT` | Railway MySQL referans değişkeni |
| `MYSQLDATABASE` | Railway MySQL referans değişkeni |
| `MYSQLUSER` | Railway MySQL referans değişkeni |
| `MYSQLPASSWORD` | Railway MySQL referans değişkeni (sır) |
| `UPLOADS_DIR` | Backend yükleme dizini; Railway önerisi `/app/data/uploads` |
| `TALEP_LOG_DIR` | Audit log dizini; Railway önerisi `/app/data/logs` |
| `MAIL_HOST` | SMTP sunucu host'u |
| `MAIL_PORT` | SMTP portu |
| `MAIL_USERNAME` | SMTP kullanıcısı |
| `MAIL_PASSWORD` | SMTP parolası (sır) |
| `MAIL_FROM` | Gönderen adres |
| `MAIL_SMTP_AUTH` | SMTP auth anahtarı |
| `MAIL_SMTP_STARTTLS_ENABLE` | SMTP STARTTLS anahtarı |
| `MAIL_ENABLED` | Mail gönderimi açık/kapalı anahtarı |
| `APP_CORS_ORIGIN` | Üretim CORS origin'i; boşsa localhost desenleri |
| `BACKEND_INTERNAL_HOST` | Frontend nginx upstream host:port; default `backend:8080` |
| `STORAGE_BACKEND` | Depolama stratejisi anahtarı (Görev 48) |
| `R2_ACCOUNT_ID` | R2 hesap anahtarı (Görev 48) |
| `R2_BUCKET` | R2 bucket anahtarı (Görev 48) |
| `R2_ACCESS_KEY_ID` | R2 erişim anahtarı (sır, Görev 48) |
| `R2_SECRET_ACCESS_KEY` | R2 gizli anahtar (sır, Görev 48) |
| `R2_ENDPOINT` | R2 endpoint anahtarı (Görev 48) |
| `R2_PREFIX` | R2 nesne prefix'i (Görev 48) |
| `R2_BACKUP_PREFIX` | R2 yedek prefix'i; default `backups/` (Görev 58) |
| `BACKUP_RUNNER` | Yedek çalışma modu: `local` veya `cron`; default `local` (Görev 58) |
| `R2_LOCAL_FALLBACK_YAZ` | R2 yazması sonrası yerel kopya anahtarı (default `true`, Görev 48) |
| `R2_LOCAL_FALLBACK_OKU` | R2 okuma hatasında yerel okuma anahtarı (default `true`, Görev 48) |

Değerler repoya yazılmaz; sır olan anahtarlar Railway değişkenlerinde tutulur. `.env` dosyası bu görevde değiştirilmemiştir.

## Railway UI/CLI ayarları (yalnızca tarif; uygulanmadı)

- Backend servisi `backend/Dockerfile` ile build edilir. Railway `PORT` değerini enjekte eder; uygulama `${PORT:8080}` kullanır, yerel default 8080'dir. Service target port Railway tarafından verilen `PORT` olur.
- Backend healthcheck path'i `/actuator/health/readiness`; liveness yolu `/actuator/health/liveness` kodda korunur.
- Frontend servisi `frontend/Dockerfile` ile build edilir; target port **80**, nginx `listen 80`, healthcheck path'i `/healthz`.
- Frontend `BACKEND_INTERNAL_HOST` değeri Railway'de `<BACKEND>.railway.internal:8080` biçiminde ayarlanır; `<BACKEND>` gerçek servis adı kullanıcı tarafından konur. Değer verilmezse `backend:8080` default'u üretir. `proxy_pass` literal üretilir; nginx değişkeni, `resolver` veya runtime DNS çözümü kullanılmaz.
- CORS: aynı-origin nginx proxy ile çalışılıyorsa `APP_CORS_ORIGIN` boş bırakılır; boşken mevcut `http://localhost:[*]` ve `http://127.0.0.1:[*]` desenleri korunur. Başka bir browser origin'i gerekiyorsa yalnızca `https://<DOMAIN>` exact değeri yazılır; wildcard, liste veya path kabul edilmez ve yapılandırma startup'ta reddedilir.
- Replica sayısı **1**'dir. Gerekçe: oturumlar veritabanında tutulur; kural `Caffeine` cache ile Görev 48'deki R2/local fallback tutarlılığını korumaktır. "In-memory oturum" gerekçesi geçerli değildir.
- Backend servisine tek volume `/app/data` bağlanır. Railway variable önerisi `UPLOADS_DIR=/app/data/uploads` ve `TALEP_LOG_DIR=/app/data/logs`'tur; Görev 48 yerel fallback yolu `/app/data/uploads` ile çelişmez. Compose varsayılan akışı (`/app/uploads`, `/app/logs`) korunur.
- Gerçek domain, region ve usage limit kullanıcı kararıdır. DNS/CNAME/TXT, domain bağlama ve deploy bu görevde yapılmamıştır.
- `railway.json` eklenmemiştir; yukarıdaki ayarlar Railway UI/CLI üzerinden uygulanır.

## R2 depolama notları (Görev 48)

- `STORAGE_BACKEND` default `local`; compose ve yerel geliştirme akışı değişmedi. `r2` seçilirse `R2_BUCKET`, `R2_ACCESS_KEY_ID`, `R2_SECRET_ACCESS_KEY` ve `R2_ACCOUNT_ID` veya `R2_ENDPOINT` zorunludur; eksikse startup yalnızca anahtar adlarını içeren net hata verir, secret değeri loglanmaz.
- `R2_PREFIX` default `uploads/`; key = prefix + UUID dosya adı (`[a-f0-9]{32}\.(jpg|png|webp|pdf)`). DB'de yalnızca dosya adı tutulur; kolon ve migration yok.
- Private bucket; signed URL/public link üretilmez. Dosya backend üzerinden `Resource` olarak döner; R2 okumasında `ByteArrayResource` kullanılır, böylece `Content-Length`, `Content-Disposition` ve `Content-Type` korunur.
- Yazma önce R2'ye, ardından `R2_LOCAL_FALLBACK_YAZ=true` ise yerel `/app/data/uploads` altına yapılır. Okuma önce R2'den, hata/eksikte `R2_LOCAL_FALLBACK_OKU=true` ise yerel dosyaya düşer. İkisi de default `true`; doğrulama sonrası operasyonel olarak `false` yapılabilir, kod değişikliği gerekmez.
- Kalıcı silmede R2 objesi ve varsa yerel fallback dosyası silinir; hata loglanır, akışı patlatmaz. Geçersiz dosya adı kontrolü korunur.
- Geçiş aracı `scripts/r2-uploads-kopyala.sh`: varsayılan dry-run, `--apply` ile gerçek kopyalama; key, boyut ve sha256 doğrulanır. Yerel dosyalar silinmez.
- `uploads-manifest.json` şeması: `prefix` (üst düzey) ve `entries` içinde `key`, `size`, `sha256` (Görev 46 restore sözleşmesi).
- Geçici rclone config `0600` yazılır ve script bitince silinir; sırlar loglara, manifeste veya repoya yazılmaz.

## Railway cron otomatik yedek notları (Görev 58)

- `BACKUP_RUNNER=local` varsayılandır; mevcut manuel akış korunur. `DB_HOST=127.0.0.1` zorunludur, `railway ssh` ile log tar'ı alınır, local `backups/` altında en yeni 7 yedek tutulur.
- `BACKUP_RUNNER=cron` Railway backup service içinde çalışır. `railway` CLI gerekmez, `railway ssh` çağrılmaz, `logs.tar.gz` üretilmez. Cron modu `STORAGE_BACKEND=r2` gerektirir; `DB_HOST` yalnızca `127.0.0.1` veya `*.railway.internal` kabul eder, public host reddedilir.
- Cron zamanlaması `0 0 * * 3,5` UTC'dir; Türkiye saatiyle Çarşamba ve Cuma 03:00'e karşılık gelir. Railway minimum sıklığı 5 dakikadır ve saatler UTC'dir; önceki run bitmemişse sonraki run skip edilir.
- `STORAGE_BACKEND=r2` iken her upload objesi `backups/<timestamp>/uploads/<goreli_ad>` altına gerçek dosya olarak kopyalanır. Kaynak canlı `uploads/` objeleri silinmez veya değiştirilmez. Path traversal koruması (`..`, başta `/`, ters slash, boş relative key) korunur.
- Kopya sonrası her dosyanın boyutu ve `sha256` değeri canlı obje/manifest ile karşılaştırılır; uyuşmazlıkta yedek başarısız olur. `SHA256SUMS`; `musfar.sql`, `uploads-manifest.json` ve `uploads/` altındaki gerçek kopyaları kapsar.
- `uploads-manifest.json` geriye uyumlu olarak `prefix`, `backup_prefix`, `key`, `backup_key`, `size`, `sha256` alanlarını içerir. Eski manifest-only yedekler `prefix`, `key`, `size`, `sha256` ile okunmaya devam eder.
- Her başarılı yedekte `musfar.sql`, `SHA256SUMS`, `uploads-manifest.json` veya `uploads.tar.gz` ve `.OK` üretilir. `.OK` içinde `backup_runner` ve log durumu (`logs=skipped` veya `logs=logs.tar.gz`) açıkça yazılır.
- Cron modunda local retention'a güvenilmez; container geçicidir. R2 `backups/` prefix'inde script kaynaklı otomatik silme yapılmaz; retention Cloudflare R2 lifecycle kuralı ile yönetilir.
- `scripts/Dockerfile.backup` backup image'ını tanımlar; backend `Dockerfile` değişmez. Image repo kökünü `/app` altına alır ve varsayılan başlangıç komutu `bash scripts/yedekle-railway.sh`'tir. Railway service ayarları: restart policy `Never`, replica `1`, public domain yok, MySQL ile aynı region.
- Restore dry-run, `$BACKUP_DIR/uploads/` altında gerçek kopya varsa R2'den yeniden indirmeden `size`/`sha256` doğrular. Kopya yoksa eski manifest-only akışı kullanılır. `--apply` kapısı ve mevcut `BLOKE` davranışı değişmez; canlı DB/R2'ye yazılmaz.
- Secret değerleri yalnızca Railway Variables içinde tutulur; script çıktısında, manifestte, `.OK` içinde, dokümanda veya repoda yalnızca env anahtar adları yer alır.

## R2 lifecycle önerisi (Görev 58)

- Prefix: `backups/`
- Expiration: 30 gün (kullanıcı onayıyla değiştirilebilir)
- Incomplete multipart upload cleanup: 7 gün
- Not: Lifecycle silmesi geri alınamaz; süre bilinçli seçilmelidir ve kural canlıda kullanıcı onayıyla uygulanır.

## Railway yedek/restore notları (Görev 46)

- Yürütme bağlamı geliştirici/local terminaldir. Railway betikleri `docker compose exec` kullanmaz; DB private TCP proxy üzerinden `127.0.0.1:<proxy_port>` adresine bağlanır. `mysql`/`mysqldump` istemcileri çalışan makinede bulunmalıdır; backend `Dockerfile` değişmez ve DB istemcisi kurulmaz. Eksik araç/env anahtarı yalnızca araç/anahtar adıyla net hata verir; değer veya sır loglanmaz.
- Giriş noktaları `scripts/yedekle-railway.sh` ve `scripts/geriyukle-railway.sh`'tir. `scripts/yedekle.sh` / `scripts/geriyukle.sh` compose akışı korunur. `BACKUP_MODE` env'i ayarlıysa yalnızca `railway` kabul edilir.
- Env anahtarları (yalnız ad): `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`. Railway referans karşılıkları `MYSQLHOST`→`DB_HOST`, `MYSQLPORT`→`DB_PORT`, `MYSQLDATABASE`→`DB_NAME`, `MYSQLUSER`→`DB_USER`, `MYSQLPASSWORD`→`DB_PASSWORD`'dur. `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD` compose modunda kalır. `DB_HOST` yalnızca `127.0.0.1` kabul edilir; `DB_PORT` sayısal olmalıdır. `RAILWAY_BACKEND_SERVICE` isteğe bağlı `railway ssh` servis adıdır, değeri repoya yazılmaz.
- DB yedeği `mysqldump --single-transaction --routines --triggers --default-character-set=utf8mb4` ile yerel geçici dosyaya alınır. Railway günlük yedek ve PITR ayrıca açık kalır.
- Log yedeği host `logs/` dizinini okumaz; `railway ssh` ile `TALEP_LOG_DIR` (default `/app/data/logs`) altındaki `talep.log` / `talep-*.log.gz` dosyaları `tar` ile alınır. Harici log drain kapsam dışıdır; log yoksa `logs.tar.gz` üretilmez.
- Uploads: `STORAGE_BACKEND=r2` ise `rclone` ile R2 objeleri okunup `uploads-manifest.json` üretilir; şema `prefix` + `entries[{key,size,sha256}]` (Görev 48 ile aynı). `local` ise `railway ssh` ile `UPLOADS_DIR` (default `/app/data/uploads`) altı `tar` ile alınır ve `uploads.tar.gz` üretilir.
- Yedek dizini: `musfar.sql`, `SHA256SUMS`, `.OK`, `uploads.tar.gz` veya `uploads-manifest.json`; varsa `logs.tar.gz`. `SHA256SUMS` bu dosyaları kapsar; `sha256sum -c SHA256SUMS` yedek sonrası ve restore öncesi zorunludur. `.OK` içinde `timestamp`, `backup_mode=railway`, dosya boyutları ve `r2_backup_prefix` yazılır.
- Offsite: aynı timestamp dizini `R2_BACKUP_PREFIX/<timestamp>/` altına (default `backups/<timestamp>/`) `rclone copy` ile yüklenir. Credential'lar Görev 48'in `R2_BUCKET`, `R2_ACCESS_KEY_ID`, `R2_SECRET_ACCESS_KEY`, `R2_ENDPOINT` veya `R2_ACCOUNT_ID` anahtarlarından okunur. Geçici config `0600` yazılır ve geçici dizinle birlikte silinir; sır loglara, manifest'e, `.OK`'ya veya rapora yazılmaz. R2'de otomatik silme yapılmaz; partial yükleme operatör kararıdır.
- Retention: local `backups` altında en yeni 7 dizin tutulur; `.OK` veya `SHA256SUMS` olmayan/gizli dizinler silinmez. Hata durumunda geçici dizin temizlenir; partial yedek `FINAL_DIR` adı altında bırakılmaz.
- Restore dry-run: `.OK`, 4 zorunlu dosya ve hash doğrulaması sonrası izole `musfar_restore_test_<timestamp>` DB oluşturulur; dump yüklenir; tablo, `flyway_schema_history`, `talepler` ve `kullanicilar` sayıları raporlanır; test DB silinir. `CREATE`/`DROP DATABASE` yetkisi yoksa açık `BLOKE` döner, gizli fallback yoktur. Dump içinde `USE`/`CREATE DATABASE`/`DROP DATABASE` ifadesi varsa red edilir. R2 manifest'indeki objeler geçici dizine indirilip `size`/`sha256` karşılaştırılır; canlı R2'ye yazılmaz ve canlı DB'ye dokunulmaz.
- `--apply` kapısı `RESTORE_ONAY=1` veya etkileşimli `RESTORE` ile korunur; onaysız çağrı red edilir. Railway canlı apply bu görevde uygulanmadığından onaylı çağrı da `BLOKE` döner, yıkıcı komut çalışmaz. Railway'de compose stop/start yerine deployment restart/rollback operatör kararıdır; script restart/rollback çalıştırmaz.
- Bu görevde yalnızca shell sözdizimi kontrolü ve backend build çalıştırıldı; gerçek dry-run/restore, R2 erişimi, test/E2E/UX, deploy ve commit koşulmadı.

## VPS host Nginx notu (Görev 59)

- Oracle VPS'te TLS ve reverse proxy host Nginx + Certbot ile yapılır; uygulama Docker Compose ile çalışır.
- Host Nginx `location /api/` isteklerini doğrudan `http://127.0.0.1:8081` (backend container) adresine yönlendirir.
- Host Nginx `location /` isteklerini `http://127.0.0.1:3000` (frontend container) adresine yönlendirir.
- Canonical domain `https://geomorphosis.info`; `APP_CORS_ORIGIN=https://geomorphosis.info` ile uyumludur.
- `www.geomorphosis.info` -> `https://geomorphosis.info` 301 yönlendirmesi host Nginx düzenlemesiyle Görev 60'ta uygulanacaktır.
- Compose servis portları yalnız `127.0.0.1` üzerine bağlanır; public `22/80/443` dışında port açılmaz. Frontend nginx Railway resolver'ı kaldırılmış, Docker embedded DNS `127.0.0.11` kullanılır.

## Doğrulama sınırı

Bu görevde yalnızca frontend ve backend build komutları çalıştırılmıştır. Runtime, healthcheck yanıtı, Railway erişimi ve G4 kapısı ayrı kullanıcı doğrulamasıdır.

Görev 48'de yalnızca backend build komutu çalıştırılmıştır; gerçek R2 erişimi, `rclone --apply`, test/E2E/UX, deploy ve commit ayrı kullanıcı kapısıdır.
