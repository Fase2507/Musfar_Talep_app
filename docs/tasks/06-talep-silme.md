# Görev 06 — Talep Silme (Soft Delete)

Bağımlılık: Görev 05 (onay/red) tamamlandıktan sonra.
Mevcut durum: `docs/current_situation.md`.

## Amaç

Kullanıcı kendi yeni talebini silebilsin; yönetici (ADMIN) gerekli durumlarda talebi
kaldırabilsin. Kayıt fiziksel olarak silinmez (denetim ve log bütünlüğü için soft delete).

## İş kuralları

1. Silme **soft delete**: satır kalır, `silindi = true` işaretlenir.
2. Yetki:
   - `X-Kullanici-Id` yok/geçersiz → **401**
   - Talep sahibi ve talep `YENI` durumunda → izinli
   - `ADMIN` → her durumda izinli
   - Diğer herkes (amir/satın alma/diğer çalışan) → **403** `{"hataKodu":"talep.silmeYetkisiz"}`
3. Sahibi `YENI` dışındaki talebi silmeye çalışırsa → **409** `{"hataKodu":"talep.silmeDurum"}`
   (ADMIN bu kısıttan muaf).
4. Zaten silinmiş veya olmayan talep → **404** (ikinci silme de 404; idempotent davranış).
5. Silinen talep:
   - Listede görünmez (tüm filtre/arama kombinasyonlarında)
   - Detayda 404 döner
   - Fotoğraf uç noktası 404 döner (foto dosyası diskte kalır; fiziksel temizlik kapsam dışı)
6. Silme tarihi ve silen kişi saklanır: `silinme_tarihi`, `silen_id`, `silen_ad`.
7. Geri alma (restore) ve çöp kutusu arayüzü bu görevde yok.

## API

| Metot | Yol | Başarı |
|-------|-----|--------|
| DELETE | `/api/talepler/{id}` | **204** (gövdesiz) |

`TalepYaniti`'ya silme alanları eklenmez (silinen kayıt zaten dönmez). Gerekirse yalnız
`HataYaniti` kullanılır.

## Veritabanı

Flyway `V4__talep_soft_delete.sql`:
- `silindi BOOLEAN NOT NULL DEFAULT FALSE`
- `silinme_tarihi DATETIME NULL`
- `silen_id BIGINT NULL`
- `silen_ad VARCHAR(100) NULL`
- `INDEX idx_talepler_silindi (silindi)`
Mevcut satırlar `FALSE` olur; migration geriye dönük uyumlu.

## Arayüz

- Detay sayfasında, kullanıcı yetkiliyse "Talebi Sil" butonu (ikincil/tehlike stili).
- Onay dialogu: "Bu talebi silmek istediğinize emin misiniz? Bu işlem listeden kaldırır."
  (metin i18n anahtarıyla; görev 08'de çevrilecek).
- Silme sonrası listeye dönülür, başarı mesajı görünür, kayıt listede yoktur.
- Yetkisiz kullanıcıda buton görünmez; doğrudan API çağrısı 403 alır ve mesaj gösterilir.
- Silinmiş talebin eski bağlantısı açılırsa mevcut 404 bloğu görünür.
- Mobilde buton/dialog erişilebilir (375px).

## Kabul kriterleri

- **AC-1** Sahibi kendi `YENI` talebini siler → 204; liste ve detayda görünmez.
- **AC-2** Sahibi `ONAY_BEKLIYOR`/`ONAYLANDI`/`REDDEDILDI` talebini silmeye çalışır → 409.
- **AC-3** Başka çalışan, amir (sahibi değilse) ve satın alma → 403.
- **AC-4** ADMIN her durumdaki talebi silebilir → 204.
- **AC-5** Başlık yok → 401; geçersiz kullanıcı → 401.
- **AC-6** Olmayan/silinmiş id → 404; ikinci DELETE → 404.
- **AC-7** Silinen talep `GET /api/talepler` (tüm filtreler), `GET /api/talepler/{id}` ve
  `/foto` yanıtlarında yok/404.
- **AC-8** DB'de satır duruyor; `silindi=true`, `silinme_tarihi`, `silen_id`, `silen_ad` dolu.
  (Doğrulama: `docker compose exec mysql mysql ... -e "select ..."`)
- **AC-9** UI: sahibi detayda siler, listede kayıt kalmaz; iptal ederse hiçbir şey olmaz.
  Yetkisiz rolde buton yok.
- **AC-10** Regresyon: AC-01…AC-16 + görev 05 davranışı bozulmaz; Playwright smoke 6/6 +
  yeni silme senaryosu; `mvn -f backend -q -DskipTests package`, `npm --prefix frontend run build`
  hatasız.
- **AC-11** Değişen/eklenen dosyaların tam listesi raporda; kod yorumu yok.

## Kapsam dışı

- Fiziksel silme, fotoğraf dosyası temizliği, çöp kutusu/geri alma
- Toplu silme, silme nedeni zorunluluğu
- Log dosyasına yazma (görev 07'de o olay da eklenecek)

## Rapor

`docs/feedback/dev/2026-11-01-talep-silme.md`
