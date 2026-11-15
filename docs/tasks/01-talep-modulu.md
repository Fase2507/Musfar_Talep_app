# Görev 01 — Talep Modülü (MVP)

Durum: PM iskeleti kuruldu → tester ve UX doğrulaması bekleniyor
Tarih: 2026-10-21
Sorumlu: Gilemcode (orkestrasyon), dev (düzeltmeler), tester (denetim), ux (prova)

## Amaç

Çalışanların metin + fotoğrafla talep açabildiği, talepleri listeleyip
görüntüleyebildiği ilk çalışan sürüm.

## Kapsam

- Demo giriş (8 kullanıcı, 4 rol)
- Talep oluşturma: başlık, açıklama, kategori, tahmini tutar (opsiyonel), fotoğraf (opsiyonel)
- Talep listesi: arama + durum/kategori filtresi
- Talep detayı
- Docker ile çalıştırma (MySQL + backend + frontend)
- Flyway seed: 8 kullanıcı, 5 örnek talep

Kapsam dışı: onay akışı, satın alma kuyruğu, bildirim, raporlama, gerçek auth,
otomatik sipariş.

## Kabul kriterleri

`docs/03-mvp-kapsam-ve-kabul-kriterleri.md` → AC-01 … AC-16.

## Başlangıç durumu

- `backend/`: Spring Boot 3.3.5, Java 17, Flyway, MySQL; API:
  - `POST /api/auth/login`
  - `GET /api/talepler?durum=&kategori=&arama=`
  - `GET /api/talepler/{id}`
  - `POST /api/talepler` (multipart, `X-Kullanici-Id`)
  - `GET /api/talepler/{id}/foto`
- `frontend/`: React 19 + TS + Vite; giriş, liste, yeni talep, detay
- `docker-compose.yml`: mysql, backend, frontend
- Build doğrulaması: `mvn -DskipTests package` ve `npm run build` başarılı

## Denetim notları

- API doğrulaması `Invoke-RestMethod`/`curl` ile yapılmalı.
- Docker ayağa kalkmıyorsa ortam sorunu olarak raporlanmalı; kod değiştirilmeden önce
  orkestratöre bildirilmeli.
- UX provası üç persona ile ve mobil görünüm dahil yapılmalı.
- 5.000 TL eşiği bu fazda uygulanmıyor; yalnızca dokümanda tanımlı.
