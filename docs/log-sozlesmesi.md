# Musfar Talep — Log Sözleşmesi (Audit)

Sürüm: 2026-11-18 (Görev 25)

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
| `TALEP_IKINCI_ONAYLANDI` | 5.000 TL+ talebe ADMIN ikinci onay commit olduğunda |
| `TALEP_REDDEDILDI` | Reddetme commit olduğunda |
| `TALEP_SILINDI` | Soft delete commit olduğunda |
| `TALEP_GERI_YUKLENDI` | Çöp kutusundan geri yükleme commit olduğunda |
| `TALEP_KALICI_SILINDI` | Çöp kutusundan kalıcı silme commit olduğunda |
| `TALEP_SATIN_ALINDI` | Satın alma commit olduğunda |
| `TALEP_TESLIM_EDILDI` | Teslim commit olduğunda |
| `SATIN_ALMA_FORMU_OLUSTURULDU` | Satın alma formu oluşturma/pazar araştırması başlatma commit olduğunda |
| `TEKLIF_ALINDI` | Tedarikçi teklifi kaydetme commit olduğunda |
| `AMIR_ONAY_VERILDI` | Amir form onay/red kararı commit olduğunda |
| `TEDARIKCI_FORMU_GONDERILDI` | Tedarikçiye form e-postası gönderme commit olduğunda |
| `TEDARIKCI_FORMU_YUKLENDI` | Tedarikçiden gelen form yükleme commit olduğunda |
| `TEDARIKCI_FORMU_AMIR_KARARI` | Amirin yüklenen form karar commit olduğunda |
| `TEDARIKCI_PASIFLESTIRILDI` | Tedarikçinin arşive taşınması (`aktif=false`) commit olduğunda |
| `TEDARIKCI_AKTIFLESTIRILDI` | Tedarikçinin arşivden çıkarılması (`aktif=true`) commit olduğunda |

### Olay ayrıntı biçimleri

| Olay | `ayrinti` biçimi |
|------|------------------|
| `TALEP_IKINCI_ONAYLANDI` | `<onaylayan yönetici adı> - <ikinci onay notu>`; not yoksa yalnızca `<onaylayan yönetici adı>` |
| `TEDARIKCI_FORMU_GONDERILDI` | `OK:<tedarikciId>` veya `HATA:<tedarikciId>` |
| `TEDARIKCI_FORMU_YUKLENDI` | `<tedarikciId>:<dosyaAdi>` |
| `TEDARIKCI_FORMU_AMIR_KARARI` | `ONAY:<kayitId>:<not>` veya `RED:<kayitId>:<gerekçe>` |
| `TEDARIKCI_PASIFLESTIRILDI` | `tedarikciId=<id> aktorId=<id> rol=<rol>` |
| `TEDARIKCI_AKTIFLESTIRILDI` | `tedarikciId=<id> aktorId=<id> rol=<rol>` |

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
| `ayrinti` | Hayır | Olaya özgü detay: red gerekçesi, ikinci onay notu + onaylayan adı, teklif fiyatı, tedarikçi id/durum/dosya adı, amir kararı + gerekçe |

Tedarikçi arşivleme/arşivden çıkarma olayları talep olayı değildir: `talepId`,
`durum`, `birim` ve `ozet` yazılmaz; `tedarikciId` eklenir. `TalepOlayi` ve
`TalepOlayTuru` değişmez, talep audit sözleşmesi korunur. Olay adları Görev 43'ten
beri aynıdır: `TEDARIKCI_PASIFLESTIRILDI` arşivleme, `TEDARIKCI_AKTIFLESTIRILDI`
arşivden çıkarma anlamına gelir. Her iki işlem de yalnızca `ADMIN` ile yapılır;
`aktorId` ve `rol` oturumdaki kullanıcıdan alınır. Örnek:

```
ts=2026-11-26T10:15:00.000Z event=TEDARIKCI_PASIFLESTIRILDI tedarikciId=12 aktorId=1 rol=ADMIN
ts=2026-11-26T10:20:00.000Z event=TEDARIKCI_AKTIFLESTIRILDI tedarikciId=12 aktorId=1 rol=ADMIN
```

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
ts=2026-11-02T09:10:00.000Z event=TALEP_IKINCI_ONAYLANDI talepId=42 aktorId=8 aktorAd="Selin Koç" rol=ADMIN durum=ONAYLANDI birim="İdari İşler" ozet="Toplantı odası ekranı" ayrinti="Selin Koç - Bütçe onayı"
ts=2026-11-02T09:15:00.000Z event=TEDARIKCI_FORMU_GONDERILDI talepId=42 aktorId=6 aktorAd="Zeynep Kaya" rol=SATIN_ALMA durum=ONAYLANDI birim="İdari İşler" ozet="Toplantı odası ekranı" ayrinti="OK:10"
ts=2026-11-02T09:20:00.000Z event=TEDARIKCI_FORMU_YUKLENDI talepId=42 aktorId=6 aktorAd="Zeynep Kaya" rol=SATIN_ALMA durum=ONAYLANDI birim="İdari İşler" ozet="Toplantı odası ekranı" ayrinti="10:form.pdf"
ts=2026-11-02T09:25:00.000Z event=TEDARIKCI_FORMU_AMIR_KARARI talepId=42 aktorId=5 aktorAd="Murat Demir" rol=BIRIM_AMIRI durum=ONAYLANDI birim="İdari İşler" ozet="Toplantı odası ekranı" ayrinti="ONAY:200:Uygun"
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
