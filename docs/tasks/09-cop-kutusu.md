# Görev 09 — Çöp Kutusu (Silinen Talepler)

Durum: Açık
Öncelik: Orta
Bağımlılık: Görev 06 (soft delete) tamam; görev 08'in i18n altyapısı mevcut (kalan 08 işleri
kapanmadan başlanması önerilmez — yeni metinler iki locale dosyasına birlikte eklenir).
Numara notu: Bu görev satın alma kuyruğundan önce ele alınır; satın alma kuyruğu 10,
sonraki görevler birer artar.

## Amaç

Soft delete ile veritabanında zaten saklanan silinmiş talepleri, kullanıcıların görebildiği ve
yönetebildiği bir **çöp kutusu** bölümüne taşımak: listeleme, arama, geri yükleme ve (yalnız
ADMIN) kalıcı silme.

Veri hâli hazır: `talep.silindi`, `silinme_tarihi`, `silen_id`, `silen_ad` alanları görev 06'da
eklendi. Bu görev **veri modeli değişikliği gerektirmez**; yalnız sorgu, uç, arayüz ve log
eklenir. (İsteğe bağlı tek migration: performans indeksi.)

## Kararlar

- **Görünürlük:** ADMIN tüm silinmiş talepleri; diğer kullanıcılar yalnız kendi taleplerini
  (`talepEdenId == kullanıcı`) görür. Başka birim/kişinin silinmiş talebi görünmez.
- **Geri yükleme:** ADMIN veya talebi silen kişi (`silenId == kullanıcı`) yapabilir.
  Talep sahibi olup talebi başkası sildiyse görebilir ama geri yükleyemez (403) — silme kararı
  yetkili tarafından verilmiş olur.
- **Kalıcı silme:** Yalnız ADMIN. Bu, önceki "fiziksel silme yok" kararının **bilinçli istisnasıdır**
  ve yalnız çöp kutusundan, açık onayla yapılır. Normal akışta fiziksel silme yoktur.
- **Durum korunur:** Geri yükleme talebin durumunu değiştirmez; silinmeden önceki `durum` neyse
  o olur. `ONAY_BEKLIYOR` geri yüklenirse yeniden onay kuyruğuna düşer.
- **Otomatik temizlik yok:** Saklama süresi/cron/otomatik purge kapsam dışı. Kalıcı silme yalnız
  elle, ADMIN tarafından.
- **Fotoğraf:** Geri yüklemede dosya korunur. Kalıcı silmede DB satırı ve fotoğraf dosyası
  kaldırılır; dosya zaten yoksa işlem başarısız olmaz, uyarı loglanır.
- **Log:** `TALEP_GERI_YUKLENDI` ve `TALEP_KALICI_SILINDI` olayları eklenir; olay adları sabittir,
  i18n'e girmez. Kalıcı silmede satır silinmeden önce olay anlık görüntüsü (id, başlık, silen)
  hazırlanır; commit sonrası yazılır.

## Backend kapsamı

1. **DTO:** `CopKutusuTalebi` (veya `TalepYaniti`'na nullable `silinmeTarihi/silenId/silenAd`
   eklenerek) — en az: id, baslik, aciklama, kategori, durum, talepEdenId/Ad, birim,
   tutarTahmini, createdAt, silinmeTarihi, silenId, silenAd, fotoUrl.
2. **Repository:** silinmişleri `silinmeTarihi DESC, id DESC` sıralı getiren sorgu;
   `findByIdAndSilindiTrue`, gerekirse `findBySilindiTrueAndTalepEdenId`.
3. **Uçlar:**
   - `GET /api/talepler/cop-kutusu?arama=` — `X-Kullanici-Id` zorunlu (401 `talep.silmeGiris`
     veya mevcut uygun anahtar). ADMIN tümü; diğerleri kendi talepleri. `arama` başlık/açıklamada
     büyük/küçük harf duyarsız (mevcut arama davranışıyla tutarlı; B4 ayrı iş).
   - `POST /api/talepler/{id}/geri-yukle` — ADMIN veya `silenId == kullanıcı`; 200 güncel talep.
     Bulunamayan/silinmemiş id → 404 `talep.bulunamadi`; yetkisiz → 403 `talep.geriYuklemeYetkisiz`;
     giriş yok → 401.
   - `DELETE /api/talepler/{id}/kalici` — yalnız ADMIN; 204. Bulunamayan/silinmemiş → 404;
     yetkisiz → 403 `talep.kaliciSilmeYetkisiz`.
4. **Servis:** geri yüklemede `silindi=false`, silme alanları (`silinmeTarihi/silenId/silenAd`)
   temizlenir, `updatedAt` güncellenir ve yanıt flush sonrası üretilir (görev 07 dersi).
   Kalıcı silmede önce log anlık görüntüsü, sonra DB delete, commit sonrası dosya silme.
5. **Mesajlar:** `talep.geriYuklemeYetkisiz`, `talep.kaliciSilmeYetkisiz`,
   `talep.zatenSilinmis` (gerekirse) anahtarları `messages_tr/en` + frontend locale'lere.
   Hata gövdesi mevcut sözleşme: `{hata, hataKodu}` + `Accept-Language`.
6. **Log:** `TalepOlayTuru`'na iki olay; `docs/log-sozlesmesi.md` güncellenir; mevcut satır biçimi
   ve alan adları korunur. Log yazımı işlemi geri almaz.
7. **İndeks (opsiyonel):** `V5__cop_kutusu_indeks.sql` ile
   `CREATE INDEX idx_talepler_silindi_silinme ON talepler (silindi, silinme_tarihi);`
   Veri değişikliği yok; gereksizse eklenmez, gerekçe raporda belirtilir.

## Frontend kapsamı

1. `src/pages/CopKutusu.tsx` + rota `/cop-kutusu`; üst barda "Çöp Kutusu" bağlantısı
   (giriş yapmış tüm kullanıcılar; ADMIN tümünü, diğerleri kendi silinmişlerini görür).
2. Liste: başlık, kategori, durum, talep eden, birim, silinme tarihi, silen kişi; arama kutusu;
   `silinmeTarihi` azalan sıra. Boş durum metni.
3. Aksiyonlar:
   - "Geri yükle" (ADMIN veya silen kişi) → onay dialogu → başarıda satır kalkar, normal listeye
     döner; hata satır içinde gösterilir.
   - "Kalıcı sil" yalnız ADMIN → geri alınamaz uyarılı dialog (talep başlığı gösterilir, yıkıcı
     buton mobilde altta) → başarıda satır kalkar. Dialog odak tuzağı + Esc ile kapanır.
4. `api.ts`: `silinenTalepleriGetir`, `talebiGeriYukle`, `talebiKaliciSil`; `hata.ts` ile
   `hataKodu` çevirisi.
5. `types.ts`: çöp kutusu tipi; mevcut `Talep` tipi bozulmaz.
6. Tüm metinler `t()` ile TR/EN; tarih `Intl.DateTimeFormat`, tutar `Intl.NumberFormat`.
7. Mobil 375px: taşma yok, aksiyonlar erişilebilir; `aria-label`/`title` metinleri çevrili.

## Testler

- **Backend:** 401; ADMIN tümü; çalışan yalnız kendi; başka kullanıcının kaydı görünmez;
  geri yükleme (ADMIN + silen) 200 ve normal listede görünür; sahibi ama silmeyen 403;
  silinmemiş id 404; kalıcı silme ADMIN 204 + DB'de yok + foto dosyası yok; ADMIN dışı 403;
  normal liste/detay/onay/silme uçları silinmişleri dışlar; iki log olayı doğru alanlarla yazılır.
- **Playwright (masaüstü + 375px):** ADMIN çöp kutusunda silinmişi görür ve geri yükler;
  kayıt normal listede yeniden görünür; çalışan yalnız kendi silinmişini görür; boş durum;
  kalıcı silme (ADMIN) + geri alınamaz dialog; TR/EN metinleri; dil kalıcılığı; 404.
- Test verileri kendi oluşturduğu kayıtları temizler; seed 1–5'e dokunulmaz.

## Kabul kriterleri

- **AC-1** `/cop-kutusu` giriş yapmış kullanıcıya açılır; girişsiz erişim girişe yönlenir;
  üst barda bağlantı görünür.
- **AC-2** ADMIN tüm silinmiş talepleri, diğer kullanıcılar yalnız kendi taleplerini görür;
  başka kullanıcının silinmiş talebi API'de ve arayüzde yoktur; sıra `silinmeTarihi` azalan.
- **AC-3** Satırda başlık, durum, kategori, talep eden, birim, silinme tarihi ve silen kişi
  görünür; arama başlık/açıklamada çalışır.
- **AC-4** Geri yükleme ADMIN veya silen kişi tarafından yapılır; 200 döner; kayıt çöp
  kutusundan kalkar, normal listede/detayda görünür; durum korunur.
- **AC-5** Yetkisiz geri yükleme 403 `talep.geriYuklemeYetkisiz`, girişsiz 401,
  silinmemiş/olmayan id 404 `talep.bulunamadi`; hata `Accept-Language` ile yerelleşir.
- **AC-6** Kalıcı silme yalnız ADMIN'de görünür ve 204 döner; DB satırı ve fotoğraf dosyası
  kaldırılır; ADMIN dışı 403; silinmemiş id 404; işlem geri alınamaz uyarısı vardır.
- **AC-7** `TALEP_GERI_YUKLENDI` ve `TALEP_KALICI_SILINDI` olayları commit sonrası, mevcut
  log biçimine uygun yazılır; alanlar `docs/log-sozlesmesi.md` ile uyumludur.
- **AC-8** Normal akış değişmez: silinmiş talepler liste/detay/onay/red/silme uçlarında
  görünmez; silme yine soft delete'dir.
- **AC-9** TR/EN tüm metinler locale dosyalarından gelir; hardcoded kullanıcı metni yok;
  tarih/tutar seçili dile göre biçimlenir; 375px'te taşma yok.
- **AC-10** Regresyon: backend testleri (mevcut 26 + yeni) ve Playwright 40/40 (5173 + 3000,
  imaj yeniden derlenmiş) geçer; `mvn test`, `npm run build` hatasız.
- **AC-11** Rapor `docs/feedback/dev/2026-11-02-cop-kutusu.md`: değişen dosyaların tam listesi,
  API örnekleri, test sayıları, migration/indeks kararı, riskler; kod yorumu yok.

## Kapsam dışı

- Otomatik saklama süresi, cron, 30 gün kuralı, toplu purge/geri yükleme
- Silme geçmişi/undo, denetim arayüzü, geri dönüşüm istatistikleri
- Sayfalama/sonsuz kaydırma (mevcut liste gibi tam liste)
- Silinen talebin fotoğrafını ayrı uçtan görüntüleme (liste/detay yeterli)
- Log rotasyonu/arşivleme

## Rapor

`docs/feedback/dev/2026-11-02-cop-kutusu.md`
