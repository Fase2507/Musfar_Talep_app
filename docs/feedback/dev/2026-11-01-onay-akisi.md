# Görev 05 — Onay / Red Akışı — Dev Raporu

Tarih: 2026-11-01
Durum: **TAMAM**

## 1. Yapılanlar

### Backend

- Flyway `V3__onay_karari.sql` eklendi: `karar_veren_id`, `karar_veren_ad`,
  `karar_tarihi`, `karar_notu`, `red_gerekcesi` (hepsi nullable). V1/V2 değiştirilmedi.
- `Talep` entity'sine karar alanları; `TalepYaniti` DTO'suna `kararVerenId`,
  `kararVerenAd`, `kararTarihi`, `kararNotu`, `redGerekcesi` eklendi.
- `POST /api/talepler/{id}/onayla` ve `POST /api/talepler/{id}/reddet` eklendi.
  - `X-Kullanici-Id` yok/geçersiz → 401
  - Aynı birim `BIRIM_AMIRI` veya `ADMIN` → izinli; CALISAN, SATIN_ALMA, farklı birim amiri → 403
  - `YENI` / `ONAY_BEKLIYOR` dışındaki durumlar → 409 `{"hata":"Talep bu durumda onaylanamaz."}`
  - Red gerekçesi zorunlu 5–500 karakter; onay notu opsiyonel, en fazla 500 karakter.
- Onayda `red_gerekcesi`, redde `karar_notu` null bırakılıyor.
- `GET /api/talepler` için opsiyonel `birim` (birebir) ve `talepEdenId` filtreleri eklendi;
  mevcut `durum`, `kategori`, `arama` ve parametresiz tümü davranışı korundu.
- Durum geçişleri için Mockito/JUnit servis testleri eklendi.
- `spring-boot-starter-test` (test scope) eklendi; sürüm Spring Boot BOM'undan geliyor.

### Frontend

- `Talep` tipi ve `api.ts` yeni karar alanları ve yeni filtre/aksiyon çağrılarıyla güncellendi.
- Liste ekranında role göre varsayılan kapsam:
  - `CALISAN`: kendi talepleri
  - `BIRIM_AMIRI`: kendi birimi + `YENI`/`ONAY_BEKLIYOR` (iki API çağrısı birleştirilir)
  - `SATIN_ALMA`: tümü, "+ Yeni Talep" gizli
  - `ADMIN`: tümü
  - Tüm rollerde "Tüm talepler" seçeneği var.
- Detay ekranında yetkili ve uygun durumdaki kullanıcıya "Onayla" / "Reddet" kartı:
  onay notu, zorunlu red gerekçesi, istek sırasında pasif butonlar, Türkçe hata mesajları.
- İşlem sonrası detay güncel `TalepYaniti` ile yenilenir; durum rozeti ve karar bilgisi
  (karar veren, tarih, not/gerekçe) anında gösterilir.
- Yetkisiz rolde karar butonları render edilmez.
- `+ Yeni Talep` bağlantısı SATIN_ALMA için üst menüde, liste başlığında ve boş durumda gizlendi.

### Test / Doğrulama

- Backend durum geçişi testleri: 6 test.
- Playwright: mevcut 3 smoke testi (masaüstü + mobil = 6) korundu; onay/red ve rol kapsamı
  senaryoları eklendi. Toplam 10 test × 2 cihaz = 20 test.
- API yetki matrisi ve durum/filtre kontrolleri canlı backend'e karşı çalıştırıldı.

## 2. Gerçek seed eşleşmesi (DB'den doğrulandı)

Görev metnindeki örnek `murat@musfar.local (id 2)` ve `talepler/6` bilgisi gerçek seed ile
uyuşmuyor. Gerçek eşleşme:

| id | Kullanıcı | Rol | Birim |
|----|-----------|-----|-------|
| 1 | Elif Yılmaz | CALISAN | İdari İşler |
| 2 | Burak Şen | CALISAN | Servis Koordinasyon |
| 3 | Merve Aydın | CALISAN | Muhasebe |
| 4 | Onur Çelik | CALISAN | IT |
| 5 | Murat Demir | BIRIM_AMIRI | İdari İşler |
| 6 | Zeynep Kaya | SATIN_ALMA | Satın Alma |
| 7 | Hakan Arslan | BIRIM_AMIRI | Servis Koordinasyon |
| 8 | Selin Koç | ADMIN | Yönetim |

Doğrulama bu gerçek id'lerle yapıldı. Demo V1 seed kayıtları silinmedi/yeniden yazılmadı.

## 3. Değişen / eklenen dosyalar (tam liste)

### Eklenen

- `backend/src/main/resources/db/migration/V3__onay_karari.sql`
- `backend/src/main/java/com/musfar/talep/dto/OnayIstegi.java`
- `backend/src/main/java/com/musfar/talep/dto/RedIstegi.java`
- `backend/src/test/java/com/musfar/talep/service/TalepServiceOnayTest.java`
- `frontend/e2e/onay.spec.ts`
- `frontend/e2e/kapsam.spec.ts`
- `docs/feedback/dev/2026-11-01-onay-akisi.md`

### Değişen

- `backend/pom.xml`
- `backend/src/main/java/com/musfar/talep/domain/Talep.java`
- `backend/src/main/java/com/musfar/talep/dto/TalepYaniti.java`
- `backend/src/main/java/com/musfar/talep/service/TalepService.java`
- `backend/src/main/java/com/musfar/talep/web/TalepController.java`
- `frontend/src/api.ts`
- `frontend/src/types.ts`
- `frontend/src/pages/TalepListesi.tsx`
- `frontend/src/pages/TalepDetay.tsx`
- `frontend/src/App.tsx`
- `frontend/src/styles.css`
- `frontend/e2e/smoke.spec.ts`

### Otomatik üretilen doğrulama çıktıları

- `docs/feedback/ekranlar/masaustu-03-onay.png`
- `docs/feedback/ekranlar/masaustu-04-red.png`
- `docs/feedback/ekranlar/mobil-03-onay.png`
- `docs/feedback/ekranlar/mobil-04-red.png`
- `frontend/dist/` üretim çıktısı (`npm run build` ile yenilendi)

Kod yorumu eklenmedi.

## 4. Doğrulama (komut + sonuç)

| Komut | Sonuç |
|-------|-------|
| `mvn -f backend -q -DskipTests package` | PASS |
| `mvn -f backend test` | PASS — Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 |
| `npm --prefix frontend run build` | PASS — `tsc --noEmit` + Vite build |
| `npm --prefix frontend run test:e2e` (5173) | PASS — 20/20 (smoke 6/6 dahil) |
| `UX_BASE_URL=http://localhost:3000 npm --prefix frontend run test:e2e` | PASS — 20/20 |
| `docker compose up -d --build backend` | PASS — V3 migration uygulandı |
| `docker compose build frontend` + `up -d frontend` | PASS |
| `docker compose ps` | mysql healthy, backend up, frontend up |

### API yetki matrisi (canlı)

Test talepleri API ile oluşturuldu; demo seed'e dokunulmadı.

| Senaryo | Beklenen | Gerçek |
|---------|----------|--------|
| `X-Kullanici-Id` yok | 401 | 401 |
| Geçersiz kullanıcı (999999) | 401 | 401 |
| CALISAN (id 1) | 403 | 403 |
| SATIN_ALMA (id 6) | 403 | 403 |
| Farklı birim amiri (id 7) | 403 | 403 |
| Aynı birim amiri (id 5) | 200 | 200 |
| ADMIN (id 8) | 200 | 200 |

### Durum ve alan doğrulamaları

| Kontrol | Sonuç |
|---------|-------|
| `YENI` onay | 200, `ONAYLANDI`, `kararVerenId=5`, `kararVerenAd=Murat Demir`, `kararTarihi` dolu, `kararNotu` dolu, `redGerekcesi` null |
| `ONAY_BEKLIYOR` onay | 200, `ONAYLANDI` |
| Kısa red gerekçesi (`kisa`) | 400 |
| Geçerli red gerekçesi | 200, `REDDEDILDI`, gerekçe kayıtlı, `kararNotu` null |
| 501 karakterlik red gerekçesi | 400 |
| `ONAYLANDI` / `REDDEDILDI` tekrar karar | 409 |
| `SATIN_ALINDI` / `TESLIM_EDILDI` karar | 409 |
| İkinci karar sonrası veri | değişmedi |
| Onay notu 501 karakter | 400 |
| Onay notu tam 500 karakter | 200 |
| `?birim=İdari İşler` | sadece o birim |
| `?talepEdenId=1` | sadece kullanıcı 1 |
| `birim + talepEdenId + kategori + arama` | birlikte doğru |
| `durum + kategori + arama` (mevcut davranış) | korundu |
| Bilinmeyen talep id | 404 |

### Arayüz doğrulaması

- 5173 (Vite) ve 3000 (Docker nginx) üzerinde 20/20 Playwright testi geçti.
- Masaüstü + 375px mobil projelerinde onay, red, boş gerekçe uyarısı, karar bilgisi ve
  rol kapsamları doğrulandı.
- Vite süreci (PID 24028) çalışır bırakıldı; konteynerler ayakta.

## 5. Kullanıcı adımları

1. `http://localhost:5173` veya `http://localhost:3000` adresini açın.
2. `murat@musfar.local` / `1234` ile giriş yapın. Varsayılan liste "Birimim (karar bekleyenler)"
   olarak İdari İşler biriminin `Yeni` ve `Onay Bekliyor` taleplerini gösterir.
3. Bir talebi açın; "Onayla" veya "Reddet" kartını kullanın.
   - Onay: not opsiyonel.
   - Red: en az 5 karakter gerekçe zorunlu.
4. İşlem sonrası durum rozeti ve "Karar bilgisi" bölümü güncellenir.
5. `elif@musfar.local` (CALISAN) ile kendi taleplerini, `zeynep@musfar.local` (SATIN_ALMA)
   ile tüm talepleri görün; karar butonları ve "+ Yeni Talep" görünmez.
6. "Tüm talepler" seçeneğiyle her rolde eski geniş liste görünümüne dönülebilir.

## 6. Kabul kriterleri özeti

| AC | Durum | Kanıt |
|----|-------|-------|
| AC-1 | PASS | Yetki matrisi 401/403/200 |
| AC-2 | PASS | `YENI` + `ONAY_BEKLIYOR` → `ONAYLANDI`, alanlar dolu |
| AC-3 | PASS | Kısa gerekçe 400; geçerli gerekçe `REDDEDILDI` |
| AC-4 | PASS | `ONAYLANDI`, `REDDEDILDI`, `SATIN_ALINDI`, `TESLIM_EDILDI` → 409 |
| AC-5 | PASS | İkinci karar 409, veri değişmedi |
| AC-6 | PASS | 501 → 400, 500 → 200 |
| AC-7 | PASS | `birim`, `talepEdenId`, mevcut filtrelerle birlikte |
| AC-8 | PASS | Playwright rol kapsamı testleri |
| AC-9 | PASS | Onay/red e2e, boş gerekçe Türkçe uyarı, anlık güncelleme |
| AC-10 | PASS | CALISAN'da buton yok; API 403 mesajı |
| AC-11 | PASS | Smoke 6/6 + regresyon 20/20, iki build hatasız |
| AC-12 | PASS | 6 backend birim testi |
| AC-13 | PASS | Dosya listesi yukarıda, kod yorumu yok |

## 7. Riskler / notlar

- Görev metnindeki örnek kullanıcı/talep id'leri gerçek seed ile uyuşmuyordu; gerçek id'ler
  kullanıldı ve yukarıda belgelendi (Murat id 5, id 2 Burak/ÇALIŞAN).
- API doğrulaması ve Playwright testleri yeni test talepleri oluşturdu (id 23 ve sonrası).
  V1 demo kayıtları silinmedi/değiştirilmedi; biriken test verisi görev 06/11 kapsamında
  temizlenebilir.
- Amir varsayılan görünümü iki ayrı `durum` çağrısını birleştirir; API tek `durum` parametresi
  sözleşmesi bozulmadı.
- Bozuk JSON gövdesi halen 500 döndürüyor (mevcut B5, görev 08 kapsamı). Bu görevde
  değiştirilmedi.
- SATIN_ALMA için yalnız "+ Yeni Talep" bağlantıları gizlendi; `/yeni` doğrudan URL koruması
  bu görevin kapsamına alınmadı.
- `spring-boot-starter-test` eklendi; gerekçe: AC-12 durum geçişi testi için JUnit/Mockito.
