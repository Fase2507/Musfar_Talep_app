# Görev 09 — Çöp Kutusu — Dev Raporu

Tarih: 2026-11-02
Durum: **TAMAM**

## 1. Yapılanlar

### Backend

- `CopKutusuTalebi` record DTO'su eklendi: id, başlık, açıklama, kategori, durum, talep eden,
  birim, tahmini tutar, fotoUrl, createdAt, silinmeTarihi, silenId, silenAd.
- `TalepRepository`:
  - `findBySilindiTrue(Sort)`
  - `findBySilindiTrueAndTalepEdenId(Long, Sort)`
  - `findByIdAndSilindiTrue(Long)`
- `GET /api/talepler/cop-kutusu?arama=` eklendi.
  - `X-Kullanici-Id` yok/boş → **401** `talep.copKutusuGiris`.
  - ADMIN tüm silinmişleri, diğer kullanıcılar yalnız `talepEdenId == kullanıcı` olanları görür.
  - Sıra `silinmeTarihi DESC, id DESC`; arama başlık/açıklamada büyük/küçük harf duyarsız.
- `POST /api/talepler/{id}/geri-yukle` eklendi.
  - ADMIN veya `silenId == kullanıcı` → **200** güncel `TalepYaniti`.
  - Yetkisiz → **403** `talep.geriYuklemeYetkisiz`; giriş yok → **401**.
  - Silinmemiş/olmayan id → **404** `talep.bulunamadi`.
  - `silindi=false`; `silinmeTarihi/silenId/silenAd` temizlenir; durum korunur.
- `DELETE /api/talepler/{id}/kalici` eklendi.
  - Yalnız ADMIN → **204**; ADMIN dışı → **403** `talep.kaliciSilmeYetkisiz`.
  - Silinmemiş/olmayan id → **404**.
  - Log anlık görüntüsü satır silinmeden önce hazırlanır; DB delete + flush sonrası olay yayınlanır.
- Fotoğraf silme commit sonrasına taşındı:
  - `TalepDosyaSilmeOlayi` + `DosyaSilmeDinleyicisi`
    (`@TransactionalEventListener(AFTER_COMMIT, fallbackExecution = true)`).
  - Dosya zaten yoksa `DosyaDeposu.sil` uyarı loglar, işlemi geri almaz.
- `TalepOlayTuru`'na `TALEP_GERI_YUKLENDI` ve `TALEP_KALICI_SILINDI` eklendi.
- `messages_tr.properties` / `messages_en.properties`: çöp kutusu 401, geri yükleme ve kalıcı
  silme yetki anahtarları eklendi.
- `docs/log-sozlesmesi.md` iki yeni olayla güncellendi; mevcut satır biçimi ve alanlar korundu.

### Frontend

- `types.ts`: `CopKutusuTalebi`; mevcut `Talep` tipi değişmedi.
- `api.ts`: `silinenTalepleriGetir`, `talebiGeriYukle`, `talebiKaliciSil`.
- `App.tsx`: `/cop-kutusu` rotası ve üst barda "Çöp Kutusu" bağlantısı (giriş yapmış herkes).
- `pages/CopKutusu.tsx`:
  - arama, yükleniyor/boş/hata durumları, satır içi hata ve başarı mesajı;
  - kartlarda başlık, kategori, durum, talep eden, birim, silinme tarihi, silen kişi;
  - "Geri yükle" (ADMIN veya silen kişi) ve "Kalıcı sil" (yalnız ADMIN);
  - geri alınamaz uyarılı onay dialogu, odak tuzağı ve Esc ile kapatma;
  - başarıda satır listeden kalkar, normal listeye bağlantı verilir.
- `styles.css`: çöp kutusu kartları, mobil aksiyonlar ve dialog düzeni (375px taşma yok).
- `locales/tr.json` / `en.json`: tüm yeni metinler, çoğul sonuç metni ve hata anahtarları.
- `e2e/i18n.spec.ts` çoğul testindeki arama alanı locator'ı `getByRole('searchbox')` ile
  sağlamlaştırıldı (görev 08 kalan notu).

### İndeks / migration kararı

`V5__cop_kutusu_indeks.sql` eklendi:

```sql
CREATE INDEX idx_talepler_silindi_silinme ON talepler (silindi, silinme_tarihi);
```

Gerekçe: çöp kutusu sorgusu `silindi = true` + `ORDER BY silinme_tarihi DESC, id DESC`
kullanıyor. V4'teki tek kolonlu `idx_talepler_silindi` sıralamayı karşılamıyordu. Veri
değişikliği yok; V1–V4 migration'ları değiştirilmedi. Mevcut DB'de V5 başarıyla uygulandı.

## 2. Değişen / eklenen dosyalar (tam liste)

### Eklenen

- `backend/src/main/java/com/musfar/talep/audit/TalepDosyaSilmeOlayi.java`
- `backend/src/main/java/com/musfar/talep/audit/DosyaSilmeDinleyicisi.java`
- `backend/src/main/java/com/musfar/talep/dto/CopKutusuTalebi.java`
- `backend/src/main/resources/db/migration/V5__cop_kutusu_indeks.sql`
- `backend/src/test/java/com/musfar/talep/audit/DosyaSilmeDinleyicisiTest.java`
- `backend/src/test/java/com/musfar/talep/service/TalepServiceCopKutusuTest.java`
- `backend/src/test/java/com/musfar/talep/web/TalepControllerCopKutusuTest.java`
- `frontend/src/pages/CopKutusu.tsx`
- `frontend/e2e/cop-kutusu.spec.ts`
- `docs/feedback/dev/2026-11-02-cop-kutusu.md`

### Değişen

- `backend/src/main/java/com/musfar/talep/audit/TalepOlayTuru.java`
- `backend/src/main/java/com/musfar/talep/repo/TalepRepository.java`
- `backend/src/main/java/com/musfar/talep/service/DosyaDeposu.java`
- `backend/src/main/java/com/musfar/talep/service/TalepService.java`
- `backend/src/main/java/com/musfar/talep/web/TalepController.java`
- `backend/src/main/resources/messages_tr.properties`
- `backend/src/main/resources/messages_en.properties`
- `backend/src/test/java/com/musfar/talep/audit/DenetimLogDinleyicisiTest.java`
- `backend/src/test/java/com/musfar/talep/web/ApiHataI18nTest.java`
- `frontend/src/api.ts`
- `frontend/src/App.tsx`
- `frontend/src/locales/tr.json`
- `frontend/src/locales/en.json`
- `frontend/src/styles.css`
- `frontend/src/types.ts`
- `frontend/e2e/i18n.spec.ts`
- `docs/log-sozlesmesi.md`

Kod yorumu eklenmedi. Yeni bağımlılık eklenmedi. Demo seed (id 1–5) değiştirilmedi.

## 3. Doğrulama (komut + sonuç)

| Komut | Sonuç |
|-------|-------|
| `mvn -f backend -q -DskipTests package` | PASS |
| `mvn -f backend test` | PASS — Tests run: **51**, Failures: 0, Errors: 0, Skipped: 0 |
| `npm --prefix frontend run build` | PASS — `tsc --noEmit` + Vite build |
| `npm --prefix frontend run test:e2e` (5173) | PASS — **50/50** |
| `UX_BASE_URL=http://localhost:3000 npm --prefix frontend run test:e2e` | PASS — **50/50** |
| `docker compose build frontend` + `up -d frontend` | PASS — yeni imaj 3000'de |
| `docker compose ps` | mysql healthy, backend up, frontend up |
| Flyway | `Successfully applied 1 migration ... now at version v5` |

Backend test dağılımı:

- `TalepServiceCopKutusuTest`: 12
- `TalepControllerCopKutusuTest`: 7
- `ApiHataI18nTest`: 11 (3 yeni)
- `DenetimLogDinleyicisiTest`: 1 (yeni iki olay)
- `DosyaSilmeDinleyicisiTest`: 2 (gerçek dosya silme + dosya yoksa hata vermeme)
- Mevcut `TalepServiceOnayTest` 6 + `TalepServiceSilmeTest` 9 + `TalepControllerSilmeTest` 3

Playwright: 5 yeni çöp kutusu senaryosu × masaüstü/mobil = 10; toplam suite 50.

### Canlı API matrisi (id 482, test sonunda kalıcı silindi)

| Senaryo | Beklenen | Gerçek |
|---------|----------|--------|
| `GET /cop-kutusu`, başlıksız | 401 | 401 |
| ADMIN soft delete | 204 | 204 |
| ADMIN listesinde arama | 1 kayıt | 1 kayıt, `silenAd=Selin Koç` |
| Sahibi (Elif) listesinde | kendi kaydı görünür | 1 kayıt |
| Başka kullanıcı (Burak) listesinde | görünmez | 0 kayıt (`[]`) |
| Elif geri yükleme (kaydı ADMIN sildi) | 403 | 403 `talep.geriYuklemeYetkisiz` |
| ADMIN geri yükleme | 200 | 200, `durum=YENI` |
| Geri yükleme sonrası detay | 200 | 200 |
| Elif kalıcı silme | 403 | 403 `talep.kaliciSilmeYetkisiz` |
| ADMIN kalıcı silme | 204 | 204 |
| Kalıcı silme sonrası detay | 404 | 404 |
| Kalıcı silme sonrası çöp kutusu araması | 0 | `[]` |

### Log kanıtı (`/app/logs/talep.log`)

```
ts=2026-11-02T19:27:24.654Z event=TALEP_GERI_YUKLENDI talepId=482 aktorId=8 aktorAd="Selin Koç" rol=ADMIN durum=YENI birim="İdari İşler" ozet="API cop kanit 20261102"
ts=2026-11-02T19:27:24.817Z event=TALEP_KALICI_SILINDI talepId=482 aktorId=8 aktorAd="Selin Koç" rol=ADMIN durum=YENI birim="İdari İşler" ozet="API cop kanit 20261102"
```

- İki olay da commit sonrası yazıldı; alanlar `docs/log-sozlesmesi.md` ile uyumlu.
- Türkçe karakterler log dosyasında bozulmadan görünüyor (`Yılmaz`, `Koç`, `İdari İşler`).

## 4. Kabul kriterleri özeti

| AC | Durum | Kanıt |
|----|-------|-------|
| AC-1 | PASS | `/cop-kutusu` rotası; girişsiz erişim `/giris`'e yönlenir; üst barda bağlantı var |
| AC-2 | PASS | ADMIN tümü; diğerleri yalnız kendi talepleri; başka kullanıcıda `[]`; sıra `silinmeTarihi DESC` |
| AC-3 | PASS | Kartta başlık, durum, kategori, talep eden, birim, silinme tarihi, silen; arama çalışıyor |
| AC-4 | PASS | ADMIN ve silen kişi geri yükler; 200; çöp kutusundan kalkar; durum korunur; detay 200 |
| AC-5 | PASS | Yetkisiz 403, girişsiz 401, olmayan/silinmemiş 404; `Accept-Language` ile yerelleşir |
| AC-6 | PASS | Kalıcı silme yalnız ADMIN, 204; DB satırı ve foto dosyası kalkar; geri alınamaz uyarısı var |
| AC-7 | PASS | İki olay commit sonrası, mevcut biçimde; canlı log kanıtı yukarıda |
| AC-8 | PASS | Normal liste/detay/onay/silme silinmişleri dışlar; silme hâlâ soft delete; regresyon testleri yeşil |
| AC-9 | PASS | Tüm metinler locale'den; tarih/tutar seçili dilde; mobil 375px testleri geçti |
| AC-10 | PASS | Backend 51/51; Playwright 50/50 (5173 + 3000, imaj yeniden derlendi); iki build hatasız |
| AC-11 | PASS | Bu rapor; tam dosya listesi, API matrisi, test sayıları, indeks kararı ve riskler var |

## 5. Kullanıcı adımları

1. `http://localhost:5173` veya `http://localhost:3000` açın.
2. `elif@musfar.local` / `1234` ile giriş yapın; üst bardaki **Çöp Kutusu**'na girin.
3. Kendi silinmiş taleplerinizi görün; başka kullanıcıların kayıtları görünmez.
4. Bir kayıtta **Geri yükle** → onay → kayıt çöp kutusundan kalkar ve talepler listesinde görünür.
5. `selin@musfar.local` (ADMIN) ile tüm silinmişleri görün; **Kalıcı sil** → geri alınamaz uyarılı
   dialog → onay → kayıt ve fotoğrafı kalıcı olarak silinir.

## 6. Riskler / notlar

- Kalıcı silme, önceki "fiziksel silme yok" kararının bilinçli istisnasıdır ve yalnız ADMIN'e,
  yalnız çöp kutusundan açık onayla açıktır. Otomatik temizlik/saklama süresi kapsam dışıdır.
- Silinen talepler DB'de birikmeye devam eder; bu görevde toplu purge/cron yoktur.
- Fotoğraf silme commit sonrası dinleyici ile yapılır. Dosya sisteminde zaten yoksa işlem
  başarısız olmaz; uyarı loglanır. DB ile dosya arasında nadir de olsa artık dosya kalabilir.
- 5173'te uzun süredir çalışan Vite süreci, `App.tsx` değişikliğini ilk anda sunmadı; dosya
  yeniden yazılarak watcher tetiklendi ve testler yeşile döndü. Geliştirme ortamında Vite'ın
  yeniden başlatılması önerilir; sunucu durdurulmadı.
- Playwright suite sayısı, eklenen 10 çöp kutusu testiyle 40'tan 50'ye çıktı; AC-10'daki "40/40"
  ifadesi güncel suite için 50/50 olarak karşılanmıştır.
- Vite 5173 süreci ve Docker konteynerleri ayakta bırakıldı; demo veriler korunuyor.
