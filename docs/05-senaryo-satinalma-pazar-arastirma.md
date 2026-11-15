# Senaryo — Satın Alma Pazar Araştırması ve Tedarikçi Fiyat Formu

## Hedef akış (faz 2b)

```
Çalışan talep açar (başlık + açıklama + kategori + tahmini tutar + fotoğraf)
  → Birim amiri onay / red (gerekçeli)
  → Satın alma görevlisi talebi görür (ONAYLANDI durumu)
  → Satın alma görevlisi pazar araştırması başlatır:
      • Tedarikçi listesi seçilir / eklenir
      • Her tedarikçiye “Malzeme / Hizmet Fiyat Teklif Formu” gönderilir
      • Tedarikçi formu doldurur, fiyatı ve teslim süresini belirtir
      • Tüm teklifler tek belgede toplanır (satın alma formu)
  → Satın alma görevlisi formu amirine (birim amiri) iletir
  → Amir onay verir veya reddeder (gerekçeli)
  → Onay sonrası satın alma gerçekleşir (sipariş / teslim alma)
  → Tüm işlemler belgelenir; patronun önüne sunulur
```

## Kavramsal amç

Satın alma görevlisi (Zeynep Kaya, id6), personel taleplerinden ve birim amiri onayından sonra gelen talepleri
pazar araştırması yaparak tedarikçilerden fiyat toplamakla yükli. Bugün bu işlem telefon veya yazışma yoluyla
yapılıyor; elinde patrona gösterecek somut bir belge yok. Yeni akış ile:

- Tedarikçiye resmi bir “Malzeme / Hizmet Fiyat Teklif Formu” gönderilir
- Tedarikçi formu doldurup fiyatını ve teslim süresini iletir
- Tüm teklifler tek, belgeli ve resmi döküman olarak toplanır
- Döküman patronun onayına sunulur (fiziksel gidip bekleme veya telefon süreci ortadan kalkar)
- Satın alma görevlisi hem fiyat toplamada hem de satın alma onayından operasyonel olarak rahatlar
- İsteğe bağlı sonraki adım: mobil uyarlama

## Rol ve yetki matrisi

| Rol | Yetki (bu senaryo) |
|-----|--------------------|
| Çalışan | Talep açar (başlık, açıklama, kategori, tahmini tutar, fotoğraf) |
| Birim Amiri | Talebi onaylar / reddeder (gerekçeli) |
| Satın Alma | Pazar araştırması yapar, tedarikçi teklif formu gönderir, amire formu iletir |
| Yönetici / Patron | Satın alma formunu onaylar / reddeder, nihai karar verir |

## Detaylı akış adımları

| Adım | Aktör | Eylem | Not |
|------|-------|-------|-----|
| 1 | Çalışan | Talep açar | “YENI” durumunda oluşur |
| 2 | Birim Amiri | Onay / red | Gerekçeli karar; onay sonrası “ONAYLANDI” |
| 3 | Satın Alma | ONAYLANDI talepleri görür | Satın alma ekranında listeleme |
| 4 | Satın Alma | Pazar araştırması başlatır | Tedarikçi seçimi, form gönderimi |
| 5 | Tedarikçi | Fiyat teklif formunu doldurur | Fiyat, teslim süresi, notlar |
| 6 | Satın Alma | Teklifleri birleştirir | Tek belgeli “Satın Alma Formu” oluşturur |
| 7 | Satın Alma | Formu amire iletir | Amir onayı beklenir |
| 8 | Birim Amiri (Patron) | Onay / red | Gerekçeli karar |
| 9 | Satın Alma | Satın alma gerçekleşir | Sipariş / teslim alma |
| 10 | Sistem | Kayıt arşivi | Tüm işlemler belgelenir, patrona rapor |

## Veri modeli (plan)

### Yeni alanlar / varlıklar

| Alan | Tür | Not |
|------|-----|-----|
| `satinAlmaFormuDurumu` | enum | `BEKLIYOR`, `TEKLIF_GONDERILDI`, `TEKLIF_ALINDI`, `AMIR_ONAYI_BEKLİYOR`, `ONAYLANDI`, `REDDEDILDI`, `TESLIM_EDILDI` |
| `tedarikciListesi` | JSON / tablo | Seçilen tedarikçiler (ad, iletişim) |
| `teklifFiyati` | decimal | Tedarikçi tarafından girilen fiyat |
| `teklifTeslimSuresi` | string | Tedarikçi tarafından girilen teslim süresi |
| `teklifNotu` | string | Tedarikçi notu |
| `satinAlmaFormuDokumu` | dosya | Toplanan tüm tekliflerin bir araya geldiği PDF / belge |
| `amirOnayTarihi` | datetime | Amir onay tarihi |
| `amirOnayNotu` | string | Amir gerekçesi (red varsa) |

### Durumlar (genişletme)

`YENI`, `ONAY_BEKLIYOR`, `ONAYLANDI`, `REDDEDILDI`, `SATIN_ALINDI`, `TESLIM_EDILDI` +
`SATIN_ALMA_BEKLIYOR`, `TEKLIF_BEKLIYOR`, `AMIR_ONAY_BEKLIYOR`.

## Kabul kriterleri (AC)

| ID | Kriter | Doğrulama |
|----|--------|-----------|
| AC-01 | Satın alma görevlisi, onaylanan talepleri görür ve pazar araştırması başlatabilir | UI + API |
| AC-02 | Tedarikçi seçimi yapılabilir ve her birine “Fiyat Teklif Formu” gönderilebilir | UI + API |
| AC-03 | Tedarikçi fiyat ve teslim süresi girer; sistemde kayıt altında tutulur | API + UI |
| AC-04 | Tüm teklifler tek “Satın Alma Formu” dökümanında toplanır | Dosya indirme / görüntüleme |
| AC-05 | Form amire iletilir; amir onay veya red verir (gerekçeli) | UI + API |
| AC-06 | Amir onay sonrası satın alma (sipariş / teslim alma) gerçekleştirilebilir | UI + API |
| AC-07 | Tüm işlemler belgelenir; patron raporu için döküman mevcuttur | Dosya / rapor |
| AC-08 | Telefon / yazışma dışı, resmi belge akışı sağlanır | İş akışı denetimi |
| AC-09 | Mobil uyarlama istenebilir (sonraki aşama) | Not / geri bildirim |
| AC-10 | Backend `mvn -DskipTests package`, frontend `npm run build` hatasız | CI komutları |

## Kenar durumlar

| Durum | Beklenen |
|-------|----------|
| Tedarikçi fiyat girmez | Teklif eksik olarak işaretlenir; amire gitmez |
| Aynı tedarikçi iki kez seçilir | Duplikat uyarısı |
| Amir red verir | Satın alma durdurulur; gerekçe çalışana iletilir |
| Tedarikçi süresi içinde yanıt vermez | Hatırlatma / süre dolumu işareti |
| Form patrona ulaştıktan sonra iptal | Yönetici onayıyla geri alınabilir |

## Not

- Bu senaryo mevcut `02-senaryo.md` (Talep Akışı) üzerinden uyarlanmıştır.
- MVP dışı; veri modeli ve API bunu destekleyecek şekilde tasarlanmalıdır.
- Mobil uyarlama (satın alma görevlisinin cep telefonundan teklif görebilmesi) sonraki aşamaya bırakılmıştır.
- Tüm demo / prova verileri kurgusaldır; gerçek müşteri, müşteri, tedarikçi ve fiyat verisi kullanılmaz.
