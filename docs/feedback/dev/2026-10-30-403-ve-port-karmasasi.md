# Dev Raporu — 403 ve Port Karmaşası

Durum: TAMAM

## Kök neden (kanıtla: URL, status, yanıt gövdesi/başlığı, PID)

403'ün kaynağı Vite değil, **backend'in CORS katmanı**. Tarayıcı `POST /api/auth/login`
isteğinde `Origin` başlığı gönderiyor; Vite proxy bu başlığı backend'e aynen aktarıyor.
Olay anındaki **çalışan backend imajı** (sha `546eb063d5e3`, 21 Eki) yalnız
`http://localhost:3000` ve `http://localhost:5173` origin'lerini kabul ediyordu;
`5174`/`5175` kaynaklı istekler Spring tarafından reddediliyordu. (Düzeltme: bu raporda
önce "yalnız 5173" yazıyordu; bağımsız denetim çalışan imajın `3000`'i de kabul ettiğini
gösterdi.)

Kaynak koddaki `WebConfig` ise `http://localhost:[*]` ve `http://127.0.0.1:[*]`
kalıplarını kabul ediyor; yani kaynak ile çalışan imajın CORS politikası farklıydı.

Playwright (chromium) kanıtı:

| Adres | İstek | Durum | Gövde |
|-------|-------|-------|-------|
| http://localhost:5173 | POST /api/auth/login | 200 | `{"id":1,"adSoyad":"Elif Yılmaz",...}` |
| http://localhost:5174 | POST /api/auth/login | 403 | `Invalid CORS request` (JSON değil, düz metin) |
| http://localhost:5175 | POST /api/auth/login | 403 | `Invalid CORS request` (JSON değil, düz metin) |

`curl` ile aynı istek (tarayıcı benzeri Origin başlığıyla):

```
POST http://localhost:5174/api/auth/login   Origin: http://localhost:5174
HTTP/1.1 403 Forbidden
Access-Control-Allow-Origin: http://localhost:5174
Vary: Origin, Access-Control-Request-Method, Access-Control-Request-Headers
<gövde> Invalid CORS request

POST http://localhost:5173/api/auth/login   Origin: http://localhost:5173
HTTP/1.1 200 OK
access-control-allow-origin: http://localhost:5173
```

Doğrudan backend (proxy'siz) aynı davranışı veriyor:

```
POST http://127.0.0.1:8081/api/auth/login  Origin: http://localhost:5173 -> 200
POST http://127.0.0.1:8081/api/auth/login  Origin: http://localhost:5174 -> 403
POST http://127.0.0.1:8081/api/auth/login  Origin: http://localhost:5175 -> 403
```

`api.ts` gövdeyi JSON olarak okuyamadığı için (`Invalid CORS request` düz metin)
kullanıcıya genel mesajı gösteriyor: `İstek başarısız oldu (403).` — belirti birebir eşleşiyor.

Not: `Origin` başlığı olmadan yapılan `curl` istekleri 403 almıyor (200). Bu yüzden
önceki `curl` kontrolleri 200 dönmüştü; 403 yalnız tarayıcı kaynaklı isteklerde ortaya çıkıyor.

Olay anında çalışan backend jar'ı 9 gün önceki imajdan (`/app/app.jar`, 21 Eki 08:46)
geliyordu; kaynak koddaki `WebConfig` ise `http://localhost:[*]` ve `http://127.0.0.1:[*]`
kabul ediyordu. Yani imaj yeniden derlenince 5174/5175 de çalışır. Bu düzeltme turunda imaj
yeniden derlendi ve konteyner yenilendi (aşağıdaki "Bu düzeltme turunda yapılanlar" ve
"Doğrulama" bölümleri). Yukarıdaki 5174/5175 → 403 satırları **yeniden derleme öncesi**
çalışan imajın kanıtıdır.

Üç Vite örneği (hepsi aynı proje: `...\musfar\frontend\node_modules\vite\bin\vite.js`):

| Port | Vite PID | Başlangıç | npm ebeveyn PID | Durum |
|------|----------|-----------|-----------------|-------|
| 5173 | 19092 | 21:50:36 | 23540 | korundu (kullanıcının kullandığı) |
| 5174 | 23212 | 21:50:13 | 23112 | kalıntı, kapatıldı |
| 5175 | 16860 | 21:52:25 | 24408 | kalıntı, kapatıldı |

5174/5175, 5173 doluyken art arda başlatılan `npm run dev` çağrılarının port atlamasıyla
(`strictPort` kapalı) açtığı ikinci/üçüncü örneklerdi.

Host başlığı testi (Vite `allowedHosts`): `Host: localhost`, `127.0.0.1` ve IP adresleri 200;
`Host: DESKTOP-3IU08HN`, `DESKTOP-3IU08HN.local`, `abc123.devtunnels.ms`, `musfar.local` 403
döndürüyor:

```
HTTP/1.1 403 Forbidden
Content-Type: text/plain
Blocked request. This host ("musfar.local") is not allowed.
To allow this host, add "musfar.local" to `server.allowedHosts` in vite.config.js.
```

Bu, kullanıcının durumu değil: bu senaryoda sayfanın kendisi de 403 alır, oysa kullanıcı
5173'te arayüze girebiliyor. Yalnız API isteğinin 403 alması CORS kaynaklı olduğunu doğruluyor.

## Yapılanlar

- Üç Vite örneği tespit edildi; 5174 (PID 23212) ve 5175 (PID 16860) ile npm ebeveynleri
  (23112, 24408) sonlandırıldı. 5173 (PID 19092) korundu.
- Kalıntılar kapatıldıktan sonra yalnız `::1:5173` dinliyor.
- `frontend/vite.config.ts` içine `server.strictPort: true` eklendi: port doluysa Vite artık
  sessizce 5174/5175'e kaymıyor, hata verip duruyor (CORS 403'ünün tekrar oluşmasını engeller).
- `backend/src/main/java/com/musfar/talep/config/WebConfig.java` CORS allowlist'i
  `allowedOriginPatterns("http://localhost:[*]", "http://127.0.0.1:[*]")` olarak genişletildi
  (önceki dar allowlist yerine). Bu değişiklik ilk raporda **bildirilmemişti**; bu düzeltme
  turunda kapsama alındı. Gerekçe: dev ortamında Vite farklı portlardan (5173/5174/5175)
  açılabiliyor; her port için elle allowlist bakımı yerine yalnız localhost/127.0.0.1
  kalıplarına izin verildi. Prod'da env ile daraltılacak (karar: Gilemcode).

## Bu düzeltme turunda yapılanlar

- Bağımsız denetim bulgusu doğrultusunda bu rapor düzeltildi: `WebConfig.java` "Değişen dosyalar"
  listesine eklendi ve gerekçesi yazıldı.
- Yanlış iddialar düzeltildi: olay anındaki çalışan imajın allowlist'i **3000 + 5173**
  (yalnız 5173 değil); kaynak allowlist'i **localhost:[*] + 127.0.0.1:[*]**.
- Backend imajı yeniden derlendi, konteyner yenilendi: `docker compose up -d --build backend`.
  Build cache'ten geldi (kaynak değişmediği için), konteyner yeni imajla yeniden oluşturuldu.
- Kaynak ile çalışan imajın CORS politikası eşitlendi; 5174/5175 artık kabul ediliyor,
  harici origin (`https://kotu-ornek.example`) hâlâ 403.
- Kod değişikliği yapılmadı (WebConfig zaten istenen durumdaydı); yalnız bu rapor güncellendi.

## Değişen dosyalar

- `frontend/vite.config.ts` — `server.strictPort: true` eklendi.
- `backend/src/main/java/com/musfar/talep/config/WebConfig.java` — CORS allowlist
  `allowedOriginPatterns("http://localhost:[*]", "http://127.0.0.1:[*]")` olarak genişletildi.
  Gerekçe: dev'de Vite farklı portlardan açılabiliyor; yalnız localhost/127.0.0.1 kalıplarına
  izin verilerek port bakımı ortadan kaldırıldı. Harici origin'ler reddedilmeye devam ediyor.
  Prod'da env ile daraltılacak (Gilemcode kararı).

## Doğrulama (komut + sonuç)

| Komut | Sonuç |
|-------|-------|
| `npm --prefix frontend run build` | Başarılı (`tsc --noEmit` + `vite build`, 49 modül) |
| `mvn -f backend -q -DskipTests package` | Başarılı (çıktı yok, hata yok) |
| `node node_modules/vite/bin/vite.js` (5173 doluyken) | `Error: Port 5173 is already in use`, exit=1 — strictPort beklendiği gibi çalışıyor |
| Playwright: http://localhost:5173/giris, elif@musfar.local / 1234 | `POST /api/auth/login` → 200, "Talepler" başlığı göründü, hata kutusu boş |
| Playwright: 5174 / 5175 (öncesi) | `POST /api/auth/login` → 403 `Invalid CORS request` |
| `Get-NetTCPConnection` (sonrası) | Yalnız `::1:5173` PID 19092 |

### Düzeltme turu — yeniden derleme sonrası doğrulama

| Komut / istek | Sonuç |
|---------------|-------|
| `docker compose up -d --build backend` | Build + recreate başarılı; imaj `musfar-talep-backend:latest` |
| `docker compose ps` | `backend` Up, `mysql` Up (healthy), port `0.0.0.0:8081->8080` |
| `POST http://127.0.0.1:8081/api/auth/login` (Origin yok) | **200** |
| Aynı istek `Origin: http://localhost:5173` | **200**, `Access-Control-Allow-Origin: http://localhost:5173` |
| Aynı istek `Origin: http://localhost:5174` | **200**, `Access-Control-Allow-Origin: http://localhost:5174` |
| Aynı istek `Origin: http://localhost:5175` | **200**, `Access-Control-Allow-Origin: http://localhost:5175` |
| Aynı istek `Origin: http://127.0.0.1:5173` | **200**, `Access-Control-Allow-Origin: http://127.0.0.1:5173` |
| Aynı istek `Origin: http://localhost:3000` | **200**, `Access-Control-Allow-Origin: http://localhost:3000` |
| Aynı istek `Origin: https://kotu-ornek.example` | **403** (harici origin reddedildi) |
| `GET http://localhost:5173/api/talepler` (Vite proxy) | **200** |
| `GET http://localhost:5173/` | **200** (Vite çalışıyor, dokunulmadı) |

## Kullanıcı için adımlar

1. Tarayıcıda **http://localhost:5173/** adresini kullan. 5174/5175 artık kapalı.
2. Açık sekmede eski 5174/5175 adresi varsa kapat; 5173 sekmesini yenile (Ctrl+F5).
3. Giriş: `elif@musfar.local` / `1234`.
4. `npm run dev` çalıştırırken 5173 doluysa artık "Port 5173 is already in use" hatası alırsın;
   bu durumda eski Vite sürecini kapat, farklı porta geçmesine izin verme.
5. Makine adı (`http://DESKTOP-3IU08HN:5173`) veya tünel adresi üzerinden girme; bu
   adreslerde Vite sayfayı da 403 ile engeller. Gerekiyorsa ayrı görevle `server.allowedHosts`
   eklenebilir.

## Riskler / notlar

- Backend imajı bu düzeltme turunda yeniden derlendi; kaynak ile çalışan imaj artık aynı
  CORS politikasında (localhost:[*] + 127.0.0.1:[*]). 5174/5175 sorunu giderildi.
- CORS politikası dev için bilinçli olarak geniş: yalnız localhost/127.0.0.1 kalıpları;
  harici origin'ler 403. Prod'da env ile daraltılacak (Gilemcode dokümanı yazacak).
- Build cache kullanıldı (kaynak değişmedi); konteyner yeni imajla yeniden oluşturuldu.
- Vite yalnız `::1` üzerinde dinliyor; `http://127.0.0.1:5173` çalışmaz, LAN IP'sinden de
  erişilemez. Bu değişmedi.
- `frontend/vite.log` içindeki 21:52:13/21:52:16 `http proxy error: socket hang up` kayıtları
  backend'in o an yeniden başlamasıyla ilgili; 403 ile ilgisi yok, 500 üretir.
- `strictPort` değişikliği çalışan 5173 sürecine etki etmez; bir sonraki `npm run dev`
  başlatmasında geçerli olur.
