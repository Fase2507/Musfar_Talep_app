# Dev Raporu — Kalıcı Başlatma Akışı ve 500 Hatası

Durum: TAMAM

## Kök neden

Docker Desktop kapanınca konteynerler duruyordu; Vite süreci ayakta kalıyordu. Vite proxy'si
`/api/*` isteğini ölü backend'e yönlendiriyor, soket kopunca **gövdesiz 500** dönüyordu.
`api.ts` bu durumu ham `İstek başarısız oldu (500).` olarak gösteriyordu. Ayrıca konteynerlerde
`restart` politikası tanımlı olmadığından Docker Desktop yeniden açıldığında kendiliğinden
ayağa kalkmıyorlardı. Tek komutla başlatma akışı yoktu.

## Yapılanlar

- `docker-compose.yml`: `mysql`, `backend`, `frontend` servislerine `restart: unless-stopped`.
- `basla.ps1` (yeni, kök dizin): Docker engine kapalıysa Docker Desktop'ı başlatmayı dener ve
  engine hazır olana kadar en fazla 90 sn bekler; hazırsa `docker compose up -d --wait
  --wait-timeout 180` çalıştırır. Vite 5173'te dinlemiyorsa arka planda gizli pencerede
  başlatır ve 60 sn içinde portu bekler; dinliyorsa ikinci örnek açmaz. Sonunda 5173/3000/8081
  adreslerini ve demo girişi yazar. Tüm çıktı Türkçe, betik UTF-8 BOM'lu, kod yorumu yok.
- `frontend/src/api.ts`: `fetch` ağ hatası, gövdesiz/JSON olmayan 500/502/503 yanıtlarında
  "Sunucuya ulaşılamıyor. Servisler kapalı olabilir; kök dizinde basla.ps1 çalıştırın."
  gösterilir. Backend'in JSON `hata` gövdesi (400/401/404/413 ve kendi 500 mesajları) korunur;
  JSON'suz diğer durumlarda eski `İstek başarısız oldu (NNN).` kalır.
- `frontend/e2e/smoke.spec.ts`: ilk testteki `getByText('Tuvalet peçetesi bitti')` ifadesi
  `.first()` yapıldı. Gerekçe: DB'de bu başlıktan iki kayıt oluştu (kullanıcı/prova kayıtları
  birikiyor), Playwright strict mode iki eşleşmede testi kırıyordu; veri temizliği kapsam dışı.
  Aynı senaryo (seed talebi listede görünür) korunuyor, 6/6 smoke geçiyor.
- Frontend konteyner imajı yeniden derlendi (`docker compose build frontend`), böylece
  `http://localhost:3000` da yeni hata mesajını içeren paketi sunuyor.
- Kanıt ekran görüntüsü: `docs/feedback/ekranlar/dev-05-backend-kapali-mesaj.png`.

## Değişen / eklenen dosyalar

- `docker-compose.yml` — üç servise `restart: unless-stopped`.
- `basla.ps1` — yeni başlatma betiği.
- `frontend/src/api.ts` — 5xx/ağ hatası eşlemesi; yorumlar kaldırıldı.
- `frontend/e2e/smoke.spec.ts` — `.first()` (yinelenen başlık verisi için dayanıklılık).
- `docs/feedback/ekranlar/dev-05-backend-kapali-mesaj.png` — AC-5 kanıtı.
- `docs/feedback/dev/2026-10-31-kalici-baslatma.md` — bu rapor.

Geçici olarak oluşturulup silinenler (nihai değişiklik değil): backend kapalıyken mesajı ve
404 mesajının korunduğunu doğrulayan iki geçici Playwright spec'i.

## Doğrulama (komut + sonuç)

| Komut / istek | Sonuç |
|---------------|-------|
| `docker compose config --quiet` | exit 0; config'te 3 × `restart: unless-stopped` |
| `docker inspect` (3 konteyner) | `restart=unless-stopped` (mysql, backend, frontend) |
| `docker compose down` | Tüm konteyner/ağ kaldırıldı, exit 0 |
| `powershell -ExecutionPolicy Bypass -File .\basla.ps1` (down sonrası) | exit 0; mysql **healthy**, backend/frontend healthy; Türkçe mesajlar |
| `docker compose ps` | backend/frontend `Up`, mysql `Up (healthy)` |
| `POST http://127.0.0.1:8081/api/auth/login` (elif@musfar.local / 1234) | **200** |
| `POST http://localhost:5173/api/auth/login` (Origin: http://localhost:5173) | **200** |
| `docker compose stop backend` + `POST http://localhost:5173/api/auth/login` | 500, gövde boş; Playwright: "Sunucuya ulaşılamıyor… basla.ps1 çalıştırın." görünür, `(500)` metni yok |
| Backend durdurulmuşken tekrar `basla.ps1` | backend yeniden `Up`, login **200** (Vite'a dokunulmadı) |
| Playwright: `/talep/999999` | "Talep bulunamadı." görünür, `(404)` metni yok (404 mesajı korunuyor) |
| Playwright smoke: `$env:UX_BASE_URL='http://localhost:5173'; npx playwright test` | **6/6 passed** (hatalı şifre → "E-posta veya şifre hatalı." korunuyor) |
| `basla.ps1` 2. ve 3. çalıştırma (üst üste) | exit 0, tüm servis `Running`; node PID'leri değişmedi (4644, 8168, 24028), 5173 PID 24028, yeni Vite yok |
| Vite başlatma dalı (5173'e dokunmadan, aynı `Start-Process cmd /c npm …` kalıbı boş portta) | 5199 yanıt **200**, sonra kapatıldı; 5199 dinleme 0, 5173 PID 24028 korundu |
| `docker compose build frontend` + `up -d frontend` | Başarılı; `http://localhost:3000/` 200, `/api/auth/login` 200, bundle `basla.ps1` metnini içeriyor |
| `mvn -f backend -q -DskipTests package` | exit 0 |
| `npm --prefix frontend run build` | exit 0 (49 modül, `tsc --noEmit` + `vite build`) |

## Kullanıcı için adımlar

1. Projeyi açtıktan sonra kök dizinde:
   `powershell -ExecutionPolicy Bypass -File .\basla.ps1`
2. Arayüz: **http://localhost:5173** (Vite) veya **http://localhost:3000** (konteyner).
3. Giriş: `elif@musfar.local` / `1234`.
4. Docker Desktop kapalıysa betik açar ve en fazla 90 sn bekler; açılmazsa yönlendirici hata verir.
5. "Sunucuya ulaşılamıyor…" mesajı görürsen `basla.ps1` çalıştırıp sayfayı yenile.

## Riskler / notlar

- Docker Desktop'ı başlatma dalı canlı test edilemedi (engine zaten açıktı); yol mevcutsa
  `Start-Process` + 90 sn polling uygulanıyor.
- Mevcut 5173 Vite süreci öldürülmedi; "Vite yoksa başlat" dalı aynı komut kalıbıyla boş
  portta doğrulandı, betiğin 5173 dalı üç kez "zaten çalışıyor" ile test edildi.
- 500 eşlemesi: proxy'nin gövdesiz 500/502/503 yanıtı anlaşılır mesaja çevrilir; backend'in
  JSON `hata` gövdesi döndürdüğü 5xx'te backend mesajı korunur (servis ayakta demektir).
- `docker compose up -d` imajları yeniden derlemez; kaynak değişince
  `docker compose build` (veya `up -d --build`) gerekir. Bu turda frontend imajı elle derlendi.
- `--wait --wait-timeout` Docker Compose v2+ gerektirir (burada v5.1.1).
- Vite yalnız `::1:5173` dinliyor; `http://127.0.0.1:5173` çalışmaz (önceki durum, değişmedi).
- Smoke testindeki `.first()` veri birikimine karşı dayanıklılık içindir; DB temizliği yapılmadı.
