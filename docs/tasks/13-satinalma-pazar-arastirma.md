# Görev 13 - Satın Alma Pazar Araştırması ve Tedarikçi Fiyat Formu

## Amaç
Satın alma görevlisinin personel taleplerinden ve amir onayından gelen talepleri pazar araştırması yapabilmesi, tedarikçilere fiyat teklif formu gönderebilmesi, tüm teklifleri tek belgeli "Satın Alma Formu"nda toplayabilmesi ve amire onay için iletebilmesi.

## Bağımlılık
- Görev 05 (onay/red) tamamlanmış.
- Görev 09 (satın alma kuyruğu) tamamlanmış.
- Görev 10 (token kimlik doğrulaması) etkindir.

## Veri modeli (yeni migration V9)
`Talep` varlığına şu alanlar eklenir:
- `satinAlmaFormuDurumu` (enum: `BEKLIYOR`, `TEKLIF_GONDERILDI`, `TEKLIF_ALINDI`, `AMIR_ONAYI_BEKLIYOR`, `ONAYLANDI`, `REDDEDILDI`, `TESLIM_EDILDI`, default `BEKLIYOR`)
- `tedarikciListesi` (JSON / tablo): seçilen tedarikçiler (ad, iletişim)
- `teklifFiyati` (decimal, nullable): tedarikçi tarafından girilen fiyat
- `teklifTeslimSuresi` (string, nullable): tedarikçi tarafından girilen teslim süresi
- `teklifNotu` (string, nullable): tedarikçi notu
- `satinAlmaFormuDokumu` (string, nullable): oluşturulan PDF dosya yolu / adı
- `amirOnayTarihi` (datetime, nullable)
- `amirOnayNotu` (string, nullable)

`TalepOlayTuru` enum'ına `SATIN_ALMA_FORMU_OLUSTURULDU`, `TEKLIF_ALINDI`, `AMIR_ONAY_VERILDI` eklenir.

## Backend kapsamı
- `TalepController`:
  - `POST /talepler/{id}/pazar-arastirma-baslat` → `SATIN_ALMA_FORMU_OLUSTURULDU`, `satinAlmaFormuDurumu = TEKLIF_GONDERILDI`
  - `POST /talepler/{id}/teklif-kaydet` → tedarikçi teklifi kaydet (`teklifFiyati`, `teklifTeslimSuresi`, `teklifNotu`), durum `TEKLIF_ALINDI`
  - `POST /talepler/{id}/satinalma-formu-olustur` → tüm teklifleri tek `Satın Alma Formu` PDF'sinde birleştir, `satinAlmaFormuDokumu` kaydet, durum `AMIR_ONAYI_BEKLIYOR`
  - `POST /talepler/{id}/amir-onay` → amir onay / red (gerekçeli), durum `ONAYLANDI` / `REDDEDILDI`
  - `GET /talepler/{id}/satinalma-formu-indir` → PDF dosyasını indir (tarayıcı native print / download)
  - `GET /api/satin-alma/kuyruk` → pazar araştırması bekleyen talepleri listele
- `TalepService`: `pazarAraştirmaBaslat`, `teklifKaydet`, `satinalmaFormuOlustur`, `amirOnay`, `satinalmaFormuIndir`
- `TalepOlayTuru`: `SATIN_ALMA_FORMU_OLUSTURULDU`, `TEKLIF_ALINDI`, `AMIR_ONAY_VERILDI` olayları

## Frontend kapsamı
- `frontend/src/api.ts`:
  - `pazarAraştirmaBaslat(talepId)`
  - `teklifKaydet(talepId, fiyat, teslimSuresi, not)`
  - `satinalmaFormuOlustur(talepId)`
  - `amirOnay(talepId, onay, gerekce)`
  - `satinalmaFormuIndir(talepId)` → PDF indirme
- `frontend/src/pages/SatinAlmaPazarArastirma.tsx` (yeni sayfa):
  - Tabloda: talep başlığı, birim, kategori, tahmini tutar, durum, oluşturulma tarihi, teklif durumu
  - Filtreler: durum, birim, arama
  - Aksiyonlar: "Pazar araştırması başlat" (yalnızca `ONAYLANDI`), "Teklif kaydet", "Satın alma formu oluştur", "Amir onayı için gönder", "PDF indir"
  - PDF indirme: `window.print()` (tarayıcının native printerı) veya doğrudan dosya indirme (`window.location.href` / anchor download)
  - TR/EN, 375px mobil
- `frontend/src/App.tsx`: `/satin-alma/pazar-arastirma` rotası eklendi (ADMIN / SATIN_ALMA guard'u)
- `frontend/src/locales/tr.json`, `en.json`: `satinAlmaPazarArastirma` namespace'i eklendi (kod içinde sabit kullanıcı metni kalmayacak)

## Rol yetkisi
- `CALISAN`: pazar araştırma sayfasına erişemez (403 / rota guard)
- `BIRIM_AMIRI`: kendi birimindeki kuyruk satırlarını görür; pazar araştırma yapamaz (yalnızca SATIN_ALMA / ADMIN)
- `SATIN_ALMA`: pazar araştırma sayfasına erişir, teklif kaydeder, form oluşturur, amire gönderir
- `ADMIN`: tüm işlemleri yapabilir

## Kabul kriterleri
- **AC-1** Satın alma görevlisi, onaylanan talepleri görür ve pazar araştırması başlatabilir (`SATIN_ALMA_FORMU_OLUSTURULDU`).
- **AC-2** Tedarikçi seçimi yapılabilir ve her birine fiyat teklif formu gönderilebilir (`TEKLIF_GONDERILDI`).
- **AC-3** Tedarikçi fiyat ve teslim süresi kaydedilebilir (`TEKLIF_ALINDI`).
- **AC-4** Tüm teklifler tek "Satın Alma Formu" PDF'sinde toplanabilir ve indirilebilir (`AMIR_ONAYI_BEKLIYOR`).
- **AC-5** Form amire iletilir; amir onay veya red verir (gerekçeli) (`ONAYLANDI` / `REDDEDILDI`).
- **AC-6** Amir onay sonrası satın alma (sipariş / teslim alma) gerçekleştirilebilir (`TESLIM_EDILDI`).
- **AC-7** PDF indirme tarayıcının native print özelliği ile çalışır (`window.print()` veya doğrudan dosya indirme).
- **AC-8** `mvn test` 81+/81, `npm run build` hatasız.
- **AC-9** Playwright 5173 + 3000 mevcut 62 testi bozulmaz; yeni pazar araştırma akışı geçer.
- **AC-10** Yeni sayfa TR/EN + 375px mobilde çalışır.

## Değişen dosyalar (plan)
- `backend/src/main/resources/db/migration/V9__satinalma_pazar_arastirma.sql`
- `backend/src/main/java/com/musfar/talep/domain/Talep.java` (yeni alanlar)
- `backend/src/main/java/com/musfar/talep/dto/TalepYaniti.java` (yeni alanlar)
- `backend/src/main/java/com/musfar/talep/web/TalepController.java` (pazar araştırma uçları)
- `backend/src/main/java/com/musfar/talep/service/TalepService.java` (pazar araştırma servis metotları)
- `backend/src/main/java/com/musfar/talep/service/TalepOlayTuru.java` (enum)
- `backend/src/main/resources/messages{,_tr,_en}.properties` (yeni hata anahtarları)
- `frontend/src/api.ts` (pazar araştırma metodları)
- `frontend/src/pages/SatinAlmaPazarArastirma.tsx` (yeni sayfa)
- `frontend/src/App.tsx` (yeni rota + guard)
- `frontend/src/locales/tr.json`, `en.json` (yeni metinler)

## Not
- Kod yorumu eklenmemiştir.
- `.env` / sırlar commit edilmez, rapora yazılmaz.
- Seed kullanıcıları ve mevcut demo verisi korunur; veri silme yapılmaz.
- PDF indirme tarayıcının native `window.print()` ile veya doğrudan dosya indirme ile sağlanabilir.
- Bu görev kod seviyesinde tamamlandı; ek doğrulama yalnızca kullanıcı `test yap` derse yapılır.
