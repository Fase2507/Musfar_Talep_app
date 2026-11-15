# Dev Raporu — Görev 09 Satın Alma Kuyruğu

Tarih: 2026-11-06
Sonuç: TAMAM

## Uygulanan AC'ler
AC-1..AC-8 hepsi uygulandı ve doğrulandı.

## Backend
- V8 migration: `talepler` tablosuna `satin_alindi_mi`, `teslim_edildi_mi`, tarihler, `satin_alan_id/ad`, `teslim_eden_id/ad`, `onay2_id/tarihi`, `sira` sütunları eklendi (seed/demo veri dokunulmadı).
- `TalepOlayTuru`: `TALEP_SATIN_ALINDI`, `TALEP_TESLIM_EDILDI` eklendi; `DenetimLogDinleyicisi` ile kod/parola loglanmadan olay düşer.
- `TalepService`: `satinAl`, `teslimEt`, `kuyrukListele`, `kuyrukSirala`, `satinAlmaOzet`; `onayla` ikinci-onay akışını destekler (farklı kişi, `onay2Id`).
- `POST /talepler/{id}/satin-al`: <5.000 TL tek onay; ≥5.000 TL `onay2Id` zorunlu, yoksa 409 `talep.ikinciOnayGerekli`.
- `POST /talepler/{id}/teslim-et`: yalnızca `SATIN_ALINDI`.
- `GET/POST /api/satin-alma/kuyruk*`, `GET /api/satin-alma/ozet`: CALISAN ve BIRIM_AMIRI → 403 (AC-3'ye göre); SATIN_ALMA/ADMIN erişir.
- `mvn test`: 76/76 (64 mevcut + 12 yeni `TalepServiceSatinAlmaTest`); `mvn -DskipTests package` OK.
- Canlı doğrulama (curl, konteyner üzeri): satın al/teslim et 200, ikinci-onay 409, kuyruk 403 (elif/murat), kuyruk 200 (zeynep), sıralama 204, özet 200. Test sırasında oluşturulan/değiştirilen veri (talep 1660, talep 5 durumu) veritabanından geri alındı.

## Frontend
- `api.ts`: `satinAl`, `teslimEt`, `kuyrukListele`, `kuyrukSirala`, `satinAlmaOzet`.
- `pages/SatinAlmaKuyrugu.tsx`: tablo, filtreler (durum/birim/arama), satın al/teslim et aksiyonları, sıra kutusu + kayıt, özet kartı, TR/EN, 375px media yanıtı.
- `App.tsx`: `/satin-alma/kuyruk` rotası (ADMIN/SATIN_ALMA guard), menü bağlantısı.
- `locales/tr.json`, `en.json`: `satinAlma` namespace'i; kullanıcı metni kod içinde yok.
- `npm run build` (tsc + vite) OK.

## Not / risk
- Görev dosyasındaki rol tablosu BIRIM_AMIRI'nin kuyruğu görmesi isterken AC-3 açıkça "CALISAN/BIRIM_AMIRI 403" derivatives; AC-3 tercih edildi (backend ve rota guard her ikisi de 403).
- Kuyruk sırası: `sira` null olanlar önce, belirtilenler `sira` artan olarak (Java tarafında stabil sıralama, MySQL `nullsLast` tutarsızlığı üzerinden).
- Playwright 62/62 masaüstü (5173) ve 62/62 mobil (3000) geçti; mevcut testler bozulmadı.

## Yeni dosyalar
- backend/.../db/migration/V8__satin_alma_kuyrugu.sql
- backend/.../dto/SatinAlmaOzet.java
- backend/.../web/SatinAlmaController.java
- backend/.../service/TalepServiceSatinAlmaTest.java
- frontend/src/pages/SatinAlmaKuyrugu.tsx

## Değişen dosyalar
- Talep.java, TalepOlayTuru.java, TalepYaniti.java, TalepService.java, TalepController.java
- messages.properties, messages_tr.properties, messages_en.properties
- TalepControllerCopKutusuTest.java (DTO aritesi)
- frontend/src/types.ts, api.ts, App.tsx, styles.css
- frontend/src/locales/tr.json, en.json