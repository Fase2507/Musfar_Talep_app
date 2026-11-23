# Görev 09 - Satın Alma Kuyruğu

## Amaç
Onaylanan talepleri `SATIN_ALINDI` ve `TESLIM_EDILDI` durumlarıyla kuyruğa almak, kuyruk sırasını yönetmek ve 5.000 TL'de ikinci onay eşiğini (görev ayrılığı) uygulamak.

## Bağımlılık
- Görev 05 (onay/red) ve Görev 08 (i18n) tamamlanmış.
- Görev 10 (token kimlik doğrulaması) etkindir.

## Veri modeli (yeni migration V8)
`Talep` varlığına şu alanlar eklenir:
- `satinAlindiMi` (boolean, default false)
- `teslimEdildiMi` (boolean, default false)
- `satinAlmaTarihi` (datetime, nullable)
- `teslimTarihi` (datetime, nullable)
- `satinAlanId`, `satinAlanAd`, `teslimEdenId`, `teslimEdenAd` (nullable)

`SatinAlmaKuyrugu` tablo (veya `Talep` üzerinden filtreleme):
- id, talepId, talepBaslik, birim, tutar, durum (`BEKLIYOR`, `SATIN_ALINDI`, `TESLIM_EDILDI`), onay1Id/onay1Tarihi, onay2Id/onay2Tarihi (5.000 TL ve üzeri için zorunlu), sıralama, oluşturulmaTarihi.

Seed verisi korunur; mevcut 317 talep silinmez.

## Backend kapsamı
- `TalepController`:
  - `POST /talepler/{id}/satin-al` → `SATIN_ALINDI` (5.000 TL altı: tek onay yeterli; üstü: `onay2` gerekir, yoksa 409 `talep.ikinciOnayGerekli`).
  - `POST /talepler/{id}/teslim-et` → `TESLIM_EDILDI` (yalnızca `SATIN_ALINDI` durumundaki talep).
  - `GET /api/satin-alma/kuyruk` → kuyruk listesi (durum, birim, tutar, sıralama filtresi); yalnızca `SATIN_ALINDI` ve `BEKLIYOR` (henüz satın alınmamış onaylanmış) talepler.
  - `POST /api/satin-alma/kuyruk/sirala` → kuyruk sırasını güncelle (sadece ADMIN / SATIN_ALMA).
  - `GET /api/satin-alma/ozet` → toplam, bütçe kullanımı, bekleyen sayısı.
- `TalepService.satinAl(talepId, kullaniciId)` / `teslimEt(talepId, kullaniciId)` / `kuyrukListele()` / `kuyrukSirala(Map<Long,Integer> siralar)` / `satinAlmaOzet()`.
- `TalepOlayTuru` → `TALEP_SATIN_ALINDI`, `TALEP_TESLIM_EDILDI` olayları eklendi; loglama contrata uygun (kod/parola loglanmaz).

## Frontend kapsamı
- `frontend/src/api.ts`:
  - `satinAl(talepId)`, `teslimEt(talepId)`, `kuyrukListele(filtre)`, `kuyrukSirala(siralar)`, `satinAlmaOzet()`.
- `frontend/src/pages/SatinAlmaKuyrugu.tsx` (yeni sayfa):
  - Tabloda: talep başlığı, birim, kategori, tutar, durum, oluşturulma/satın alma tarihi, onay durumu.
  - Filtreler: durum, birim, arama.
  - Aksiyonlar: "Satın al" (yalnızca `ONAYLANDI`), "Teslim et" (yalnızca `SATIN_ALINDI`).
  - Kuyruk sıralama: sürükle-bırak veya sıra kutusu + "Sırayı kaydet" (ADMIN/SATIN_ALMA).
  - Özet kartı: toplam tutar, bekleyen, satın alınan, teslim Edilen.
  - TR/EN, 375px mobil.
- `frontend/src/App.tsx`: `/satin-alma/kuyruk` rotası eklendi (ADMIN/SATIN_ALMA guard'u).
- `frontend/src/locales/tr.json` + `en.json`: `satinAlma` namespace'i eklendi (hiçbir kullanıcı metni kod içinde kalmadı).

## Rol yetkisi
- `CALISAN`: kuyruğu görüntüleyemez (403 / rota guard).
- `BIRIM_AMIRI`: kendi birimindeki kuyruk satırlarını görür; satın alma yapamaz (yalnızca SATIN_ALMA/ADMIN).
- `SATIN_ALMA`: kuyruğu görür, satın alıp teslim edebilir, sıralayabilir.
- `ADMIN`: tüm işlemleri yapabilir; 5.000 TL ve üzeri taleplerinde ikinci onay (kendi onayı sayılmaz; ayrı bir BIRIM_AMIRI/ADMIN onay2 gerekir).

## Kabul kriterleri
- **AC-1** Onaylanmış talep, `SATIN_ALINDI` olarak işaretlenebilir; 5.000 TL ve üzeri ise ikinci farklı onay gerekir (aksi halde 409).
- **AC-2** `SATIN_ALINDI` talep `TESLIM_EDILDI` olarak işaretlenebilir.
- **AC-3** Kuyruk sayfası yalnızca ADMIN ve SATIN_ALMA rolüne açıktır; CALISAN/BIRIM_AMIRI 403.
- **AC-4** Kuyruk sıralama kaydedilir ve liste bu sıraya göre gösterilir.
- **AC-5** Özet kartı: toplam, bekleyen, satın alınan, teslim edilen doğru tutarları gösterir.
- **AC-6** `TALEP_SATIN_ALINDI` / `TALEP_TESLIM_EDILDI` log olayları düşer.
- **AC-7** `mvn test` 64+/64, `npm run build` hatasız, Playwright 5173 + 3000 mevcut 62 testi bozulmaz.
- **AC-8** Yeni sayfa TR/EN + 375px mobilde çalışır.

## Değişen dosyalar (plan)
- `backend/src/main/resources/db/migration/V8__satin_alma_kuyrugu.sql`
- `backend/src/main/java/com/musfar/talep/web/TalepController.java`
- `backend/src/main/java/com/musfar/talep/service/TalepService.java`
- `backend/src/main/java/com/musfar/talep/service/TalepOlayTuru.java` (enum)
- `backend/src/main/java/com/musfar/talep/domain/Talep.java` (yeni alanlar)
- `frontend/src/api.ts` (satin alma kuyruk metodları)
- `frontend/src/pages/SatinAlmaKuyrugu.tsx` (yeni)
- `frontend/src/App.tsx` (yeni rota + guard)
- `frontend/src/locales/tr.json`, `frontend/src/locales/en.json`

## Not
- Kod yorumu eklenmemiştir.
- `.env` / sırlar commit edilmez, rapora yazılmaz.
- Seed kullanıcıları ve mevcut demo verisi korunur.
- Bu görev kod seviyesinde tamamlandı; ek doğrulama yalnızca kullanıcı `test yap` derse yapılır.
