# Görev 04 — Kalıcı Başlatma Akışı ve 500 Hatası

## Belirti

Kullanıcı projeyi her yeni açtığında arayüzde `İstek başarısız oldu (500).` alıyor;
`http://localhost:5173` açılıyor ama giriş yapılamıyor.

## Kanıt (2026-10-30, Gilemcode)

- `docker compose ps -a` → `backend Exited (255)`, `mysql Exited (255)`, `frontend Exited (0)`.
- `docker info` → engine ayakta (29.4.0), yani Docker Desktop açık ama konteynerler kapalı.
- `http://127.0.0.1:8081/api/talepler` → bağlantı yok.
- `http://localhost:5173/` → 200 (Vite eski oturumdan hâlâ çalışıyor).
- `frontend/vite.log` → `http proxy error: /api/auth/login ... Error: socket hang up`.
- `frontend/src/api.ts` → proxy 500'ü ham `İstek başarısız oldu (500).` olarak gösteriyor.

## Kök neden

Docker Desktop kapanınca konteynerler duruyor; Vite süreci ayakta kalıyor. Kullanıcı projeyi
açtığında yalnız Vite çalıştığı için `/api/*` istekleri backend'e ulaşamıyor ve Vite proxy
500 döndürüyor. Kalıcı çözüm: konteynerlerin otomatik ayağa kalkması + tek komutla başlatma
+ backend yokken anlaşılır hata mesajı.

## Kabul kriterleri

- **AC-1** `docker-compose.yml` içinde `mysql`, `backend`, `frontend` servislerinde
  `restart: unless-stopped` tanımlı olmalı; `docker compose config` hatasız geçmeli.
- **AC-2** Kök dizinde `basla.ps1` olmalı. Davranış:
  - Docker engine kapalıysa: net Türkçe mesaj + Docker Desktop'ı başlatmayı dener (varsa yol)
    ve engine hazır olana kadar bekler (maks 90 sn); olmazsa yönlendirici hata verir.
  - Engine hazırsa: `docker compose up -d --wait` çalıştırır (mysql healthy + backend + frontend).
  - Vite 5173'te çalışmıyorsa arka planda başlatır; çalışıyorsa ikinci örnek açmaz.
  - Sonunda erişim adreslerini yazar: `http://localhost:5173` (Vite) ve `http://localhost:3000` (konteyner).
  - Script idempotent olmalı: iki kez çalıştırınca hata vermemeli.
- **AC-3** Backend erişilemezken arayüz ham `(500)` yerine anlaşılır mesaj göstermeli:
  "Sunucuya ulaşılamıyor. Servisler kapalı olabilir; kök dizinde `basla.ps1` çalıştırın."
  (401/400/404 gibi iş kuralı hataları mevcut mesajlarını korumalı.)
- **AC-4** `docker compose down` sonrası `basla.ps1` çalıştırıldığında login `200` dönmeli;
  Vite üzerinden `http://localhost:5173/api/auth/login` → 200.
- **AC-5** Backend kapalıyken (Vite açık) giriş denemesi AC-3'teki mesajı göstermeli; ham 500 kalmamalı.
- **AC-6** `mvn -f backend -q -DskipTests package`, `npm --prefix frontend run build` ve
  Playwright smoke (`$env:UX_BASE_URL='http://localhost:5173'; npx playwright test`) geçmeli.
- **AC-7** Değişen/eklenen dosyalar raporlanmalı; kod yorumu eklenmemeli.

## Kapsam dışı

- Gerçek kimlik doğrulama, onay/satın alma akışı, yeni iş özellikleri.
- Prod dağıtımı (yalnız dev/MVP başlatma deneyimi).
- DB verisi temizliği.

## Rapor

`docs/feedback/dev/2026-10-31-kalici-baslatma.md`
