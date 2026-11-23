# Görev 07 — Dosya Loglama (Audit) — Dev Raporu

Tarih: 2026-11-01
Durum: **TAMAM**
Görev: `docs/tasks/07-dosya-loglama.md` (AC-1 … AC-11)
Sözleşme notu: `docs/log-sozlesmesi.md`

## 1. Yapılanlar

- `MUSFAR_AUDIT` adlı ayrı logger eklendi (`additivity=false`); audit satırları
  yalnız dosyaya yazılıyor, konsola düşmüyor.
- Dosya appender: `${TALEP_LOG_DIR:-logs}/talep.log`, `append=true`, UTF-8.
- Talep oluşturma, onaylama, reddetme ve soft delete işlemleri için olay
  yayınlandı. Olaylar `@TransactionalEventListener(AFTER_COMMIT)` ile yalnız
  commit sonrası dosyaya yazılıyor; rollback/başarısız istek loglanmıyor.
- Dört servis metodu (`olustur`, `onayla`, `reddet`, `sil`) `@Transactional`
  yapıldı; böylece `AFTER_COMMIT` güvenilir çalışıyor.
- Tek satır `anahtar=değer` biçimi; boşluk/`"`/`=`/`\` içeren değerler
  tırnaklanıyor, `\\`, `\"`, `\r`, `\n`, `\t` kaçışlanıyor.
- `ozet` 80 karakterde kesiliyor; `ayrinti` yalnız red olayında yazılıyor.
- Log yazma hatası yakalanıyor, işlem bozulmuyor; konsola uyarı düşüyor.
- Docker Compose: `TALEP_LOG_DIR=/app/logs`, `log-verisi:/app/logs` ve
  `log-verisi` hacmi eklendi.
- Kök `.gitignore`'a `logs/` eklendi.
- Flyway migration eklenmedi; mevcut V1–V4 korundu.
- Frontend kodu/API sözleşmesi değişmedi; frontend imajı yeniden derlenmedi.

## 2. Değişen / eklenen dosyalar (tam liste)

Eklenen:
- `backend/src/main/java/com/musfar/talep/audit/TalepOlayTuru.java`
- `backend/src/main/java/com/musfar/talep/audit/TalepOlayi.java`
- `backend/src/main/java/com/musfar/talep/audit/DenetimLogDinleyicisi.java`
- `backend/src/main/resources/logback-spring.xml`
- `docs/log-sozlesmesi.md`
- `docs/feedback/dev/2026-11-01-dosya-loglama.md`

Değişen:
- `backend/src/main/java/com/musfar/talep/service/TalepService.java`
- `backend/src/test/java/com/musfar/talep/service/TalepServiceOnayTest.java`
- `backend/src/test/java/com/musfar/talep/service/TalepServiceSilmeTest.java`
- `docker-compose.yml`
- `.gitignore`

Not: İki servis test sınıfına yalnız `@Mock ApplicationEventPublisher` eklendi;
test sayısı ve kapsamı değişmedi (18/18).

## 3. Doğrulama (komut + sonuç)

### Derleme ve regresyon

| Komut | Sonuç |
|-------|-------|
| `mvn -f backend test` | **PASS** — 18/18 (Onay 6, Silme 9, Controller 3), hata/atlama yok |
| `mvn -f backend -q -DskipTests package` | **PASS** |
| `npm --prefix frontend run build` | **PASS** — `tsc --noEmit` + `vite build` |
| `docker compose up -d --build backend` | **PASS** — imaj yenilendi; Flyway "4 migrations validated", yeni migration yok |
| `UX_BASE_URL=http://localhost:5173 npm --prefix frontend run test:e2e` | **PASS** — 26/26 |
| `UX_BASE_URL=http://localhost:3000 npm --prefix frontend run test:e2e` | **PASS** — 26/26 |

### Olay üretimi ve dosya içeriği

Kendi test kayıtları: talep **231** (onay), **232** (red), **233** (silme),
**234–235** (kaçış testi). Seed verisine dokunulmadı.

- Oluştur → `201`, onayla → `200`, reddet → `200`, sil → `204`.
- İlk kontrolde `wc -l /app/logs/talep.log` → **6** satır; 4 olay türünün
  tamamı mevcut.
- Başarısız işlemler: `401` (başlıksız oluşturma), `403` (farklı birim amiri
  onayı), `409` (onaylı talebi tekrar onaylama), `400` (kısa başlık/açıklama).
  Sonrasında satır sayısı **6** kaldı; başarısız istek loglanmadı.
- `docker compose exec backend sh -c "tail -n 20 /app/logs/talep.log"` ilk
  turda 4 olayı gösterdi (örnekler bölüm 4).
- `docker compose restart backend` sonrası satır sayısı **8** olarak korundu;
  ardından yeni onay ile **9** oldu. Hacim kalıcı.
- Playwright/regresyon sonrası dosya **54** satır; test olayları da eklendi.

### Kaçış ve UTF-8

Başlık: `çok` + satır sonu + `satırlı "tırnak" = test` (talep 235). Log satırı
tek satır kaldı ve şu biçimde yazıldı:

```
ts=2026-11-01T18:25:00.963Z event=TALEP_OLUSTURULDU talepId=235 aktorId=1 aktorAd="Elif Yılmaz" rol=CALISAN durum=YENI birim="İdari İşler" ozet="çok\nsatırlı \"tırnak\" = test"
```

Türkçe karakterler (`ç`, `ş`, `ı`, `İ`, `ğ`) bozulmadı; `\n` ve `\"` kaçışları
doğru; `=` içeren değer tırnaklandı.

### Hacim ve hassas veri

- `docker compose exec backend sh -c "ls -l /app/logs; wc -l /app/logs/talep.log"`
  → `/app/logs/talep.log` mevcut ve büyüyor.
- `docker volume inspect musfar-talep_log-verisi` → hacim var,
  mountpoint `/var/lib/docker/volumes/musfar-talep_log-verisi/_data`,
  proje `musfar-talep`, volume adı `log-verisi`.
- Hassas veri taraması:
  `grep -Ein 'sifre|hash|base64|password|03ac6742' /app/logs/talep.log`
  → eşleşme yok.
- Konsol kontrolü: `docker compose logs backend` içinde audit olay adı
  eşleşmesi **0** (`additivity=false` çalışıyor); uygulama konsol formatı
  korunuyor.

### Yerel varsayılan yol

Paketlenmiş jar, `TALEP_LOG_DIR` tanımsızken geçici bir çalışma dizininde
`--server.port=8082` ile çalıştırıldı. `logs/talep.log` otomatik oluştu, bir
olay yazıldı; dosya UTF-8 olarak `Elif Yılmaz` ve `İdari İşler` değerlerini
içeriyor. Yani yerel varsayılan `./logs/talep.log` doğrulandı.

## 4. Örnek log satırları (olay başına bir tane)

```
ts=2026-11-01T18:24:36.571Z event=TALEP_OLUSTURULDU talepId=231 aktorId=1 aktorAd="Elif Yılmaz" rol=CALISAN durum=YENI birim="İdari İşler" ozet="Log testi onay için"
ts=2026-11-01T18:24:42.302Z event=TALEP_ONAYLANDI talepId=231 aktorId=5 aktorAd="Murat Demir" rol=BIRIM_AMIRI durum=ONAYLANDI birim="İdari İşler" ozet="Log testi onay için"
ts=2026-11-01T18:24:42.351Z event=TALEP_REDDEDILDI talepId=232 aktorId=5 aktorAd="Murat Demir" rol=BIRIM_AMIRI durum=REDDEDILDI birim="İdari İşler" ozet="Log testi red için" ayrinti="Bütçe yetersiz kaldı, gelecek çeyrekte tekrar değerlendirilecek."
ts=2026-11-01T18:24:42.397Z event=TALEP_SILINDI talepId=233 aktorId=1 aktorAd="Elif Yılmaz" rol=CALISAN durum=YENI birim="İdari İşler" ozet="Log testi sil için"
```

Dosya yolu: Docker **`/app/logs/talep.log`**, yerel **`./logs/talep.log`**.

## 5. AC özeti

| AC | Durum | Kanıt |
|----|-------|-------|
| AC-1 | PASS | Talep 231 oluşturma satırı; talepId/aktorId/aktorAd/rol/durum/birim/ozet doğru |
| AC-2 | PASS | 231 onay, 232 red satırları; redde `ayrinti` gerekçe |
| AC-3 | PASS | 233 için `TALEP_SILINDI` satırı |
| AC-4 | PASS | 401/403/409/400 sonrası satır sayısı artmadı (6 → 6) |
| AC-5 | PASS | Tek satır, UTF-8, Türkçe bozulmadı; `\n`, `"`, `=` kaçışlandı |
| AC-6 | PASS | Restart sonrası 8 satır korundu, yeni olayla 9 oldu |
| AC-7 | PASS | Docker `/app/logs/talep.log`, yerel `./logs/talep.log`; 4 örnek satır raporda |
| AC-8 | PASS | Hassas veri grep'i temiz; yalnız tanımlı alanlar |
| AC-9 | PASS | Konsol formatı korundu; konsolda audit eşleşmesi 0 |
| AC-10 | PASS | Backend 18/18, Playwright 26/26 (5173 + 3000), build'ler hatasız |
| AC-11 | PASS | Tam dosya listesi bölüm 2; kod yorumu eklenmedi |

## 6. Kullanıcı adımları

1. `docker compose up -d --build backend`
2. Arayüzden veya API'den talep oluştur / onayla / reddet / sil.
3. Logu izle:
   `docker compose exec backend sh -c "tail -f /app/logs/talep.log"`
4. Yerelde çalıştırırken dosya kök dizindeki `logs/talep.log` altında oluşur.
5. Farklı bir dizin için `TALEP_LOG_DIR` ortam değişkenini ayarlayın.

## 7. Riskler / notlar

- **Rotasyon yok:** Dosya sürekli büyür; boyut/rotasyon/arşiv görev 11
  kapsamında.
- **Veri kirliliği:** Doğrulama kayıtları DB'ye eklendi (yaklaşık id 231–260);
  seed ve mevcut veriler değiştirilmedi. B6 kapsamındaki test artıkları arttı.
- **Transaction kapsamı:** Dört yazma metodu `@Transactional` yapıldı. API
  davranışı değişmedi; `olustur` içinde fotoğrafın commit öncesi diske
  yazılması mevcut davranıştır.
- **Test değişikliği:** İki birim test sınıfına `ApplicationEventPublisher`
  mock'u eklendi; test sayısı 18'de kaldı.
- **fallbackExecution=true:** Üretimde dört metot transaction içinde olduğu
  için `AFTER_COMMIT` kullanılır; transaction dışı çağrıda olay anında yazılır.
- **Alan değerlerinde `=`:** Değer tırnaklanarak belirsizlik önlenir; kaçış
  sözleşmesi `docs/log-sozlesmesi.md` içinde tanımlı.

## 8. Düzeltme turu (bağımsız denetim FAIL sonrası)

Tarih: 2026-11-01
Tetikleyen: AC-10 bulgusu — onay/red yanıtındaki `updatedAt`, işlem
öncesi (`createdAt`) değerini döndürüyordu.

### Kök neden

`@PreUpdate` flush/commit anında çalışıyor. `save()` sonrası DTO kurulduğu için
yanıt eski `updatedAt` değerini taşıyordu; DB ve sonraki GET doğruydu.

### Değişiklikler

- `TalepService`: dört yazma yolu (`olustur`, `onayla`, `reddet`, `sil`)
  `saveAndFlush(...)` kullanıyor; DTO ve olay flush sonrası kuruluyor.
- `Talep`: `@PrePersist` / `@PreUpdate` zaman damgaları `ChronoUnit.MICROS`a
  kırpılıyor. Böylece yanıttaki değer MySQL `DATETIME(6)` ile birebir aynı
  oluyor (nanosaniye kırpılması kaynaklı yanıt/GET farkı önleniyor).
- `TalepServiceOnayTest`: mojibake temizlendi; sabitler UTF-8 Türkçe
  (`İdari İşler`, `Bütçe aşıldı`, `Elif Yılmaz`). `save` stub'ları
  `saveAndFlush` oldu.
- `TalepServiceSilmeTest`: yalnız `save` stub'ları `saveAndFlush` oldu; test
  sayısı ve kapsamı değişmedi.
- Transaction sınırı, `AFTER_COMMIT` loglama ve rollback davranışı korundu.
  Frontend kodu, API alanları ve HTTP kodları değişmedi.

### AC-10 kanıtı — API (`updatedAt`)

Onay (talep 290):

```
CREATE createdAt=2026-11-01T20:55:24.392489 updatedAt=2026-11-01T20:55:24.392489
ONAY   createdAt=2026-11-01T20:55:24.392489 updatedAt=2026-11-01T20:55:26.555891
GET    createdAt=2026-11-01T20:55:24.392489 updatedAt=2026-11-01T20:55:26.555891
OnayUpdatedGtCreated=True  OnayEqualsGet=True
```

Red (talep 291):

```
CREATE createdAt=2026-11-01T20:55:31.773626 updatedAt=2026-11-01T20:55:31.773626
RED    createdAt=2026-11-01T20:55:31.773626 updatedAt=2026-11-01T20:55:46.379644
GET    createdAt=2026-11-01T20:55:31.773626 updatedAt=2026-11-01T20:55:46.379644
RedUpdatedGtCreated=True   RedEqualsGet=True
```

Sil (talep 292): `DELETE` → `204`, sonrası `GET` → `404`; davranış değişmedi.

### AC-10 kanıtı — UI ("Son güncelleme", F5 öncesi)

Tek seferlik Playwright provası (talep 296 onay, 297 red; dakika sınırı
geçildikten sonra işlem yapıldı):

```
[onay] id=296 olusturma=1 Kas 2026 20:57 ilkGuncelleme=1 Kas 2026 20:57
       yeniGuncelleme=1 Kas 2026 20:58 beklenen=1 Kas 2026 20:58
[onay] F5 sonrasi=1 Kas 2026 20:58 eslesti=true
[red]  id=297 olusturma=1 Kas 2026 20:57 ilkGuncelleme=1 Kas 2026 20:57
       yeniGuncelleme=1 Kas 2026 20:58 beklenen=1 Kas 2026 20:58
[red]  F5 sonrasi=1 Kas 2026 20:58 eslesti=true
UI_UPDATEDAT_PASS
```

Onay/red yanıtındaki değer, F5 öncesinde de GET ile aynı; "Son güncelleme"
oluşturulma değerinden farklı.

### Loglama regresyonu

- 4 olay türü de commit sonrası yazıldı (290 oluştur/onay, 291 oluştur/red,
  292 oluştur/sil).
- Başarısız işlem satır eklemedi: 403 denemesinde 113 → 113.
- `docker compose restart backend` sonrası 113 → 113; hacim kalıcı.
- Türkçe karakterler (`İdari İşler`, `Elif Yılmaz`) ve `ayrinti` alanı doğru.

### Test / build sonuçları

| Komut | Sonuç |
|-------|-------|
| `mvn -f backend test` | **PASS** — 18/18 (Onay 6, Silme 9, Controller 3) |
| `mvn -f backend -q -DskipTests package` | **PASS** |
| `npm --prefix frontend run build` | **PASS** |
| `docker compose up -d --build backend` | **PASS** — Flyway 4 migration, yeni migration yok |
| `UX_BASE_URL=http://localhost:5173 npm --prefix frontend run test:e2e` | **PASS** — 26/26 |
| `UX_BASE_URL=http://localhost:3000 npm --prefix frontend run test:e2e` | **PASS** — 26/26 |

### Önceki raporun düzeltilen iddiası

Bölüm 7'deki "API davranışı değişmedi" ifadesi eksikti. Doğrusu: HTTP kodları,
alanlar ve sözleşme değişmedi; ancak onay/red yanıtındaki `updatedAt` artık
işlem sonrası güncel değeri döndürüyor (önceki davranış hataydı). Silme yanıtı
gövdesiz `204` olarak aynı kaldı.
