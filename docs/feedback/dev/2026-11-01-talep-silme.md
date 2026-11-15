# Görev 06 — Talep Silme (Soft Delete) — Dev Raporu

Tarih: 2026-11-01
Durum: **TAMAM**

## 1. Yapılanlar

### Backend

- Flyway `V4__talep_soft_delete.sql` eklendi. V1/V2/V3 değiştirilmedi.
  - `silindi BOOLEAN NOT NULL DEFAULT FALSE`
  - `silinme_tarihi DATETIME NULL`
  - `silen_id BIGINT NULL`
  - `silen_ad VARCHAR(100) NULL`
  - `idx_talepler_silindi (silindi)`
- `Talep` entity'sine `silindi`, `silinmeTarihi`, `silenId`, `silenAd` alanları eklendi.
- `TalepRepository`:
  - `findBySilindiFalse(Sort)` → liste
  - `findByIdAndSilindiFalse(Long)` → detay, silme, foto
- `DELETE /api/talepler/{id}` eklendi; başarı **204** gövdesiz.
  - `X-Kullanici-Id` yok/boş/geçersiz (sayı olmayan veya DB'de olmayan) → **401**
  - Talep sahibi + `YENI` → **204**
  - Talep sahibi + diğer durum → **409** `hataKodu: talep.silmeDurum`
  - ADMIN → her durumda **204**
  - Diğer çalışan/amir/satın alma → **403** `hataKodu: talep.silmeYetkisiz`
  - Olmayan/silinmiş id ve ikinci DELETE → **404**
- Soft delete alanları silme anında dolduruluyor; fiziksel `DELETE` ve fotoğraf dosyası
  silme yok.
- `HataYaniti`'ya nullable `hataKodu` eklendi. `@JsonInclude(NON_NULL)` sayesinde mevcut
  hata gövdeleri (`{"hata":"..."}`) değişmedi; yalnız silme 403/409 yanıtlarında kod döner.
- Mevcut `durum`, `kategori`, `arama`, `birim`, `talepEdenId` filtreleri korundu; tüm
  listeleme sorguları artık `silindi = false` üzerinden çalışıyor.

### Frontend

- `api.ts` içine `talebiSil(id, kullaniciId)` eklendi (`DELETE`, `X-Kullanici-Id`).
- Detay ekranında yetkili kullanıcıya tehlike stilinde **"Talebi Sil"** butonu:
  - sahibi + `YENI`
  - ADMIN (her durum)
- Onay dialogu: başlık, `"Bu talebi silmek istediğinize emin misiniz? Bu işlem listeden
  kaldırır."` metni, **Vazgeç** ve **Sil** butonları.
- Silme sonrası listeye dönülür, `"Talep silindi."` başarı mesajı görünür, kayıt listede yoktur.
- Hata durumunda API mesajı gösterilir; dialog kapanır.
- Silinmiş/eski bağlantı mevcut **"Talep açılamadı"** 404 bloğunu gösterir.
- Yetkisiz kullanıcıda buton render edilmez.
- Dialog ve buton için 375px mobil uyum eklendi (tam genişlik butonlar, dikey aksiyonlar).

### Testler

- Backend:
  - `TalepServiceSilmeTest`: 9 test (sahip/ADMIN/çalışan/amir/satın alma, 409, 404,
    ikinci silme, geçersiz kullanıcı).
  - `TalepControllerSilmeTest`: 3 test (başlık yok 401, sayı olmayan başlık 401, geçerli 204).
  - Mevcut `TalepServiceOnayTest` repository metodu değişikliğine uyarlandı; 6 test korundu.
- Playwright `e2e/silme.spec.ts`: 3 senaryo × masaüstü/mobil = 6 test.
  - sahibi siler, başarı mesajı + listede kalmama + detay/foto 404
  - iptal ederse talep korunur
  - yetkisiz kullanıcıda buton yok + doğrudan API 403

## 2. Değişen / eklenen dosyalar (tam liste)

### Eklenen

- `backend/src/main/resources/db/migration/V4__talep_soft_delete.sql`
- `backend/src/test/java/com/musfar/talep/service/TalepServiceSilmeTest.java`
- `backend/src/test/java/com/musfar/talep/web/TalepControllerSilmeTest.java`
- `frontend/e2e/silme.spec.ts`
- `docs/feedback/ekranlar/masaustu-05-silme.png`
- `docs/feedback/ekranlar/mobil-05-silme.png`
- `docs/feedback/dev/2026-11-01-talep-silme.md`

### Değişen

- `backend/src/main/java/com/musfar/talep/domain/Talep.java`
- `backend/src/main/java/com/musfar/talep/repo/TalepRepository.java`
- `backend/src/main/java/com/musfar/talep/service/TalepService.java`
- `backend/src/main/java/com/musfar/talep/web/TalepController.java`
- `backend/src/main/java/com/musfar/talep/web/ApiHataYakalayici.java`
- `backend/src/main/java/com/musfar/talep/common/ApiException.java`
- `backend/src/main/java/com/musfar/talep/dto/HataYaniti.java`
- `backend/src/test/java/com/musfar/talep/service/TalepServiceOnayTest.java`
- `frontend/src/api.ts`
- `frontend/src/pages/TalepDetay.tsx`
- `frontend/src/pages/TalepListesi.tsx`
- `frontend/src/styles.css`

Kod yorumu eklenmedi. V1/V2/V3 migration'ları ve demo seed değiştirilmedi.

## 3. Doğrulama (komut + sonuç)

| Komut | Sonuç |
|-------|-------|
| `mvn -f backend -q -DskipTests package` | PASS |
| `mvn -f backend test` | PASS — Tests run: **18**, Failures: 0, Errors: 0, Skipped: 0 |
| `npm --prefix frontend run build` | PASS — `tsc --noEmit` + Vite build |
| `npm --prefix frontend run test:e2e` (5173) | PASS — **26/26** (smoke 6/6 dahil) |
| `UX_BASE_URL=http://localhost:3000 npm --prefix frontend run test:e2e` | PASS — **26/26** |
| `docker compose up -d --build backend` | PASS — Flyway V4 uygulandı, Hibernate validate geçti |
| `docker compose build frontend` + `up -d frontend` | PASS |
| `docker compose ps` | mysql healthy, backend up, frontend up |
| Vite 5173 dinleme | PASS — PID 24028 çalışır bırakıldı |

### API matrisi (canlı, kendi oluşturulan test kayıtları)

Test kayıtları: id 94–98 (id 1–5 demo seed'e dokunulmadı).

| Senaryo | Beklenen | Gerçek |
|---------|----------|--------|
| `X-Kullanici-Id` yok | 401 | 401 |
| Geçersiz kullanıcı `999999` | 401 | 401 |
| Sayı olmayan başlık `abc` | 401 | 401 |
| Başka çalışan (id 2) | 403 | 403 `talep.silmeYetkisiz` |
| Amir, sahip değil (id 5) | 403 | 403 `talep.silmeYetkisiz` |
| Satın alma, sahip değil (id 6) | 403 | 403 `talep.silmeYetkisiz` |
| Sahip + `ONAY_BEKLIYOR` | 409 | 409 `talep.silmeDurum` |
| Sahip + `YENI` | 204 | 204 |
| Aynı id'ye ikinci DELETE | 404 | 404 |
| Olmayan id + ADMIN | 404 | 404 |
| ADMIN + `ONAYLANDI` | 204 | 204 |
| Sahip + fotoğraflı `YENI` | 204 | 204 |

### Liste / detay / fotoğraf

| Kontrol | Sonuç |
|---------|-------|
| Fotoğraf silme öncesi `GET /foto` | 200 |
| Fotoğraf silme sonrası `GET /foto` | 404 |
| Silinen talep `GET /api/talepler/{id}` | 404 |
| `?durum=YENI&kategori=KIRTASIYE&arama=...&birim=İdari İşler&talepEdenId=1` | HTTP 200; silinen kayıtlar yok |
| Arama sonrası kalan kayıt | `[]` |
| Fotoğraf dosyası diskte | `VAR` (`/app/uploads/8e7aa6a7...png`) |

### DB kanıtı

```
id  silindi  silinme_tarihi           silen_id  silen_ad
94  1        2026-11-01 20:47:24     1         Elif Yılmaz
95  1        2026-11-01 20:47:25     8         Selin Koç
96  1        2026-11-01 20:47:25     8         Selin Koç
97  1        2026-11-01 20:47:24     8         Selin Koç
98  1        2026-11-01 20:47:24     1         Elif Yılmaz
```

- Satırlar fiziksel olarak silinmedi.
- `silindi=1` satırlarda `silinme_tarihi`, `silen_id`, `silen_ad` dolu.
- 95 ve 96 numaralı kayıtlar önce 409/403 kontrollerinde `silindi=0` olarak doğrulandı;
  kanıt alındıktan sonra ADMIN ile temizlendi.
- V4 kolonları: `silindi tinyint(1) NOT NULL DEFAULT 0`, `silinme_tarihi datetime NULL`,
  `silen_id bigint NULL`, `silen_ad varchar(100) NULL`.
- `idx_talepler_silindi` indeksi mevcut.
- Demo seed id 1–5: 5/5 kayıt `silindi=0`, başlıklar korunuyor.
- UTF-8 API yanıtı doğrulandı (`Kırtasiye`, `için`, `peçetesi` bozulmadan).
- Test sonrası görünür `Silme%` kaydı: 0. Silme testleri kendi kayıtlarını soft delete etti.

## 4. Kullanıcı adımları

1. `http://localhost:5173` veya `http://localhost:3000` adresini açın.
2. `elif@musfar.local` / `1234` ile giriş yapın.
3. Kendi `Yeni` durumundaki bir talebi açın.
4. Sağ üstteki **Talebi Sil** butonuna basın.
5. Dialogda **Vazgeç** → hiçbir şey olmaz; **Sil** → listeye dönülür, `"Talep silindi."`
   görünür ve kayıt listede olmaz.
6. Silinmiş talebin eski bağlantısını açarsanız **"Talep açılamadı"** bloğu görünür.
7. `burak@musfar.local` gibi sahibi olmayan bir hesapla aynı detayda buton görünmez;
   doğrudan API çağrısı 403 döner.
8. `selin@musfar.local` (ADMIN) her durumdaki talebi silebilir.

## 5. Kabul kriterleri özeti

| AC | Durum | Kanıt |
|----|-------|-------|
| AC-1 | PASS | Sahip `YENI` → 204; liste/detayda yok |
| AC-2 | PASS | Sahip `ONAY_BEKLIYOR` → 409 `talep.silmeDurum` |
| AC-3 | PASS | Çalışan/amir/satın alma → 403 `talep.silmeYetkisiz` |
| AC-4 | PASS | ADMIN `ONAYLANDI` dahil her durumda 204 |
| AC-5 | PASS | Başlık yok/geçersiz kullanıcı/sayı olmayan başlık → 401 |
| AC-6 | PASS | Olmayan/silinmiş id ve ikinci DELETE → 404 |
| AC-7 | PASS | Liste filtre kombinasyonu, detay ve fotoğraf 404 / kayıt yok |
| AC-8 | PASS | DB satırı duruyor; `silindi=true`, tarih/kullanıcı alanları dolu |
| AC-9 | PASS | Playwright sahip siler, iptal, yetkisizde buton yok (masaüstü + mobil) |
| AC-10 | PASS | 26/26 Playwright (5173 + 3000), 18 backend testi, iki build hatasız |
| AC-11 | PASS | Dosya listesi yukarıda; kod yorumu yok |

## 6. Riskler / notlar

- MySQL `BOOLEAN` tipi `tinyint(1)` olarak saklanır; beklenen MySQL davranışıdır.
  `silinme_tarihi` diğer zaman kolonlarından farklı olarak `DATETIME` (mikrosaniyesiz)
  tanımlandı; görev metnindeki tip korundu.
- `HataYaniti`'ya nullable `hataKodu` eklendi. `@JsonInclude(NON_NULL)` sayesinde görev
  05 ve önceki hata gövdeleri değişmedi; yalnız silme 403/409 yanıtlarında kod dolu.
- Silme testleri ve tekrarlanan Playwright turları DB'de soft-deleted test satırları
  biriktirdi (fiziksel silme yok). Demo seed id 1–5 korunuyor; görünür `Silme%` kaydı yok.
- Vite 5173 süreci ve Docker konteynerleri ayakta bırakıldı.
- Geri alma/çöp kutusu, fiziksel silme, fotoğraf dosyası temizliği ve loglama bu göreve
  dahil edilmedi (görev 07 kapsamı).
