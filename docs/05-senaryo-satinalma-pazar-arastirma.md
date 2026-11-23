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

## Kavramsal amaç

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

---

## Güncelleme — 2026-11-17 (senaryonun uygulanan hali)

Bu senaryo 2026-11-17 itibarıyla **Görev 13–20 ile uygulandı**; aşağıdaki notlar
plan ile gerçek arasındaki farkları kaydeder. Güncel ayrıntı:
`docs/current_situation.md`.

**Plan → gerçek farkları:**

| Plan maddesi | Uygulanan gerçek |
|--------------|------------------|
| Tedarikçi platformda formu doldurur | **E-posta ile çalışıyor** (Görev 19): seçili tedarikçilere doldurulacak alanları boş PDF form ekli ayrı ayrı mail; tedarikçi kendi e-postasında doldurup imzalı geri gönderir; satın alma sorumlusu formu platforma yükler (`TedarikciFormGonderimModal` → "Gelen formu yükle") |
| Tek belgeli Satın Alma Formu (PDF) | Önce backend PDF (Görev 15/17, indirme sorunları), sonra **frontend yazdırılabilir form** ile çözüldü (Görev 18): `/talep/:id/satin-alma-formu?print=1`, `window.print()` — "PDF olarak kaydet". Backend OpenPDF üretimi artık e-posta ekinin üreticisi |
| Form amire "iletilir" | Ortak **"Form Onay / Yazışmalar" sekmesi** (`/form-onaylar`): satın almacı notla iletir; BIRIM_AMIRI (kendi birimi) + ADMIN karar verir; SATIN_ALMA karar veremez (Görev 20 B2 düzeltmesi). Plan'daki "Patron" = Amir/Admin rolleri |
| Tedarikçi fiyat/teslim süresi `Talep` üstünde | Talep düzeyinde tek alan olarak uygulandı (V10); **tedarikçi başına taşıma Görev 19b adayı** (kullanıcı kararıyla ertelendi) |
| Veri modeli | `SatinAlmaFormuDurumu` (V10, 7 değer — sadeleştirme adayı), `TalepTedarikci` M2M (V11), `TalepTedarikciFormu` + `AmirFormDurumu` (V14) |

**AC durumu:** AC-01…AC-05, AC-08, AC-10 gerçeklendi ve uçtan uca prova edildi
(UX 2026-11-16 koşuları + 19/19 AC bağımsız doğrulama). AC-07 (patron raporu) kısmi —
tek form var, toplu rapor yok. AC-09 (mobil) başladı: Flutter iskeleti (M01)
kuruldu, satın alma ekranları mobilde henüz yok.

**Kenar durumlar tablosunun güncel karşılığı:** "Tedarikçi fiyat girmez" →
teklif kaydı tedarikçiye bağlı değil (19b bekliyor); "süresi içinde yanıt
vermez / hatırlatma" → yok (ertelenen); "form sonrası iptal" → yok (ertelenen).

**Veri notu (orijinal "kurgusaldır" maddesinin güncellenmesi):** V14 ile 4
**gerçek tedarikçi** eklendi (fthsvr2026 Kırtasiye, fase2507 Gıda,
fatihsever2002 Tekstil, emine43senlik Elektrik-Elektronik — gerçek Gmail adresleri).
Bunlar prova kurgusu dışındaki tek gerçek veridir; canlıda e-posta gönderimi
yalnız kullanıcı UI'dan tetikler, test/otomasyon asla gerçek mail atmaz
(Docker'da `app.mail.enabled=false`).
