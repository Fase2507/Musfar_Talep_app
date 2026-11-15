# Görev 07 — Taleplerin Harici Dosyaya Loglanması (Audit Log)

Bağımlılık: Görev 05 (onay/red) ve 06 (silme) tamamlandıktan sonra; böylece tüm olaylar loglanır.
Mevcut durum: `docs/current_situation.md`.

## Amaç

Talep yaşam döngüsü olaylarını veritabanından bağımsız, kalıcı bir dosyaya yazmak.
Dosya konteyner yeniden başlasa da kaybolmamalı; ileride boyut sınırı/rotasyon ve cron ile
arşivleme eklenebilecek şekilde düzenli olmalı. **Bu görevde rotasyon/boyut sınırı/cron YOK.**

## Loglanacak olaylar

| Olay | Ne zaman |
|------|----------|
| `TALEP_OLUSTURULDU` | POST /api/talepler başarıyla commit olduğunda |
| `TALEP_ONAYLANDI` | onayla başarılı olduğunda |
| `TALEP_REDDEDILDI` | reddet başarılı olduğunda |
| `TALEP_SILINDI` | soft delete başarılı olduğunda |

Loglanmayacaklar: listeleme/detay okumaları, giriş denemeleri, dosya içeriği, şifre/hash,
fotoğraf base64, tam HTTP gövdeleri.

## Biçim

Tek satır, UTF-8, anahtar=değer; değerler boşluk içeriyorsa çift tırnak + kaçış.
Örnek:

```
ts=2026-11-01T09:15:22.431Z event=TALEP_ONAYLANDI talepId=7 aktorId=2 aktorAd="Murat Demir" rol=BIRIM_AMIRI durum=ONAYLANDI birim="İdari İşler" ozet="Tuvalet peçetesi bitti"
```

- `ts`: ISO-8601 UTC, milisaniye
- `ozet`: başlık, en fazla 80 karakter, satır sonu/özel karakter kaçışlı
- `ayrinti`: red gerekçesi varsa (`ayrinti="..."`), yoksa alan yazılmaz
- Olay adları **dilden bağımsız** sabittir (i18n ile değişmez)

## Yapılandırma

- `backend/src/main/resources/logback-spring.xml`:
  - Uygulama logu mevcut davranışını korur (konsol).
  - Ayrı logger `MUSFAR_AUDIT` (additivity=false), `FileAppender`, `append=true`, UTF-8.
  - Dosya yolu: `${TALEP_LOG_DIR:-logs}/talep.log` (dizin yoksa oluşturulur).
- `docker-compose.yml` (backend):
  - `TALEP_LOG_DIR=/app/logs`
  - Volume: `log-verisi:/app/logs`
  - Volumes bölümüne `log-verisi` eklenir.
- Yerel çalıştırmada varsayılan `./logs/talep.log`.
- Kök `.gitignore`'a `logs/` eklenir.
- Log yazımı iş mantığını bozmamalı: yazma hatası istek yanıtını değiştirmez, konsola uyarı düşer.
- Log, DB transaction'ı commit olduktan sonra yazılmalı (rollback olan işlem loglanmaz).
  `@TransactionalEventListener(phase = AFTER_COMMIT)` veya eşdeğeri kullanılabilir.

## Kabul kriterleri

- **AC-1** Talep oluştur → dosyada `TALEP_OLUSTURULDU` satırı; talepId, aktorId, aktorAd, rol,
  durum, birim, ozet doğru.
- **AC-2** Onayla/reddet → ilgili olay satırı; redde `ayrinti` gerekçeyi içerir.
- **AC-3** Sil → `TALEP_SILINDI` satırı.
- **AC-4** Başarısız işlem (400/401/403/409) log dosyasına olay satırı yazmaz.
- **AC-5** Dosya UTF-8 ve tek satır kayıt; Türkçe karakterler bozulmaz; satır sonu enjeksiyonu
  (başlık/açıklamaya `\n`) log satırını bölmez.
- **AC-6** `docker compose restart backend` sonrası eski satırlar korunur, yeni satırlar eklenir
  (volume kalıcı).
- **AC-7** Dosya yolu Docker'da `/app/logs/talep.log`, yerelde `./logs/talep.log`; rapor bu yolu
  ve örnek 4 satırı (olay başına bir tane) içerir.
- **AC-8** Loglarda şifre, hash, dosya içeriği yok; yalnız tanımlı alanlar var.
- **AC-9** Console log davranışı bozulmaz; audit satırları konsola düşmez (additivity=false).
- **AC-10** Regresyon: AC-01…AC-16 + görev 05/06 davranışı bozulmaz; Playwright smoke 6/6;
  build'ler hatasız.
- **AC-11** Değişen/eklenen dosyaların tam listesi raporda; kod yorumu yok.

## Kapsam dışı (bilinçli)

- Boyut sınırı, rotasyon, sıkıştırma, arşiv temizliği, cron/planlı iş
- Log görüntüleme arayüzü, log arama, harici log toplayıcı (ELK/Loki)
- Okuma erişimlerinin (list/detail) loglanması

## Rapor

`docs/feedback/dev/2026-11-01-dosya-loglama.md`
Ek olarak `docs/` altında kısa bir "log sözleşmesi" notu (alanlar + olay adları) bırakılmalı.
