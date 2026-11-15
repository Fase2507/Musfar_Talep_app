# Musfar Talep — Log Sözleşmesi (Audit)

Sürüm: 2026-11-02 (Görev 09)

## Amaç

Talep yaşam döngüsündeki başarılı yazma işlemlerini veritabanından bağımsız,
kalıcı ve satır bazlı bir dosyaya kaydetmek. Okuma işlemleri, giriş denemeleri ve
başarısız istekler loglanmaz.

## Olay adları

Olay adları dilden bağımsızdır; i18n ile değişmez.

| Olay | Tetiklendiği an |
|------|-----------------|
| `TALEP_OLUSTURULDU` | Talep oluşturma commit olduğunda |
| `TALEP_ONAYLANDI` | Onaylama commit olduğunda |
| `TALEP_REDDEDILDI` | Reddetme commit olduğunda |
| `TALEP_SILINDI` | Soft delete commit olduğunda |
| `TALEP_GERI_YUKLENDI` | Çöp kutusundan geri yükleme commit olduğunda |
| `TALEP_KALICI_SILINDI` | Çöp kutusundan kalıcı silme commit olduğunda |

## Alanlar

| Alan | Zorunlu | Açıklama |
|------|---------|----------|
| `ts` | Evet | ISO-8601 UTC, milisaniye (`2026-11-01T18:24:36.571Z`) |
| `event` | Evet | Yukarıdaki olay adlarından biri |
| `talepId` | Evet | Talebin veritabanı kimliği |
| `aktorId` | Evet | İşlemi yapan kullanıcının kimliği |
| `aktorAd` | Evet | İşlemi yapan kullanıcının ad soyadı |
| `rol` | Evet | Aktörün rolü (`CALISAN`, `BIRIM_AMIRI`, `SATIN_ALMA`, `ADMIN`) |
| `durum` | Evet | İşlem sonrası talep durumu (`YENI`, `ONAYLANDI`, `REDDEDILDI`, ...) |
| `birim` | Evet | Talebin birimi |
| `ozet` | Evet | Talep başlığı, en fazla 80 karakter |
| `ayrinti` | Hayır | Yalnızca red olayında red gerekçesi |

## Biçim kuralları

- Her kayıt tek satırdır; kayıtlar `\n` ile ayrılır.
- Kodlama UTF-8'dir.
- Biçim `anahtar=değer`; alanlar tek boşlukla ayrılır.
- Değer boşluk, çift tırnak, eşittir veya ters bölü içeriyorsa çift tırnak
  içine alınır.
- Kaçışlar: `\\`, `\"`, `\r`, `\n`, `\t`. Başlık/açıklamadaki satır sonu ve
  tırnak karakterleri log satırını bölmez, alan enjeksiyonu yapamaz.
- `ozet` 80 karakterde kesilir.
- `ayrinti` boşsa alan hiç yazılmaz.

Örnek:

```
ts=2026-11-01T18:24:42.302Z event=TALEP_ONAYLANDI talepId=231 aktorId=5 aktorAd="Murat Demir" rol=BIRIM_AMIRI durum=ONAYLANDI birim="İdari İşler" ozet="Log testi onay için"
ts=2026-11-01T18:25:00.963Z event=TALEP_OLUSTURULDU talepId=235 aktorId=1 aktorAd="Elif Yılmaz" rol=CALISAN durum=YENI birim="İdari İşler" ozet="çok\nsatırlı \"tırnak\" = test"
```

## Yazma zamanı ve hata davranışı

- Kayıt, veritabanı transaction'ı commit olduktan sonra yazılır
  (`@TransactionalEventListener(AFTER_COMMIT)`).
- Rollback olan veya doğrulama/yetki nedeniyle başarısız olan istek loglanmaz.
- Log yazma hatası işlemi bozmaz; hata konsola uyarı olarak düşer.
- Kalıcı silmede olay anlık görüntüsü (talep id, başlık, birim, durum) satır
  silinmeden önce hazırlanır; kayıt commit sonrası yazılır. Fotoğraf dosyası da
  commit sonrası kaldırılır; dosya yoksa uyarı loglanır, işlem başarısız olmaz.

## Konum ve yapılandırma

| Ortam | Yol |
|-------|-----|
| Docker | `/app/logs/talep.log` (`log-verisi` hacmi) |
| Yerel | `./logs/talep.log` |

- Dizin `TALEP_LOG_DIR` ortam değişkeniyle değiştirilir; varsayılan `logs`.
- Docker hacmi: `log-verisi` (`musfar-talep_log-verisi`), backend'e `/app/logs`
  olarak bağlanır.
- Logger adı `MUSFAR_AUDIT`, `additivity=false`; audit satırları konsola düşmez.
- Dosya `append=true`, UTF-8; dizin yoksa oluşturulur.
- Rotasyon, boyut sınırı, sıkıştırma ve cron **bu sürümde yoktur** (görev 11).

## Loglanmayan veriler

Şifre, şifre hash'i, fotoğraf içeriği/base64, tam HTTP gövdeleri, dosya içeriği,
listeleme/detay okumaları ve giriş denemeleri loglanmaz.

## Kullanıcı yönetimi olayları
- KULLANICI_OLUSTURULDU, KULLANICI_GUNCELLENDI, KULLANICI_PASIFLESTIRILDI, KULLANICI_AKTIVLESTIRILDI, SIFRE_SIFIRLAMA_ISTENDI
- Parola/kod/token asla loglanmaz.
