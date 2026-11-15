# Görev 02 — Vite Proxy IPv6 Düzeltmesi

Durum: TAMAM — dev uyguladı, Gilemcode doğruladı
Öncelik: kritik (ux provasını bloke ediyor)
Sorumlu: dev (uygulama), Gilemcode (doğrulama)

## Sorun

Docker Desktop (WSL2) port iletimi yalnızca IPv4 üzerinde çalışıyor. Windows'ta
`localhost` önce `::1` (IPv6) çözümleniyor. `frontend/vite.config.ts` içindeki
proxy hedefi `http://localhost:8081` olduğu için Vite isteği `::1:8081`'e gidiyor,
orada servis yok → giriş isteği yanıtsız kalıyor.

Teşhis kanıtı:

- `http://127.0.0.1:8081/api/talepler` → HTTP 200
- `http://[::1]:8081/api/talepler` → bağlantı yok
- `http://localhost:5173/api/auth/login` → başarısız

## Yapılacak

`frontend/vite.config.ts` içindeki proxy hedefini IPv4'e sabitle:

```ts
target: 'http://127.0.0.1:8081',
```

Başka dosyaya dokunma. `nginx.conf` değişmeyecek (konteyner ağında `backend:8080`
kullanıyor, doğru).

## Kabul kriterleri

| ID | Kriter |
|----|--------|
| AC-1 | `vite.config.ts` proxy hedefi `http://127.0.0.1:8081` olur; `localhost` kalmaz |
| AC-2 | `npm --prefix frontend run build` başarılı |
| AC-3 | Proxy çalışırken `POST http://localhost:5173/api/auth/login` 200 döner (doğrulama Gilemcode'da) |

## Not

- Backend ve MySQL Docker'da ayakta; backend host portu 8081.
- Vite şu an çalışmıyor; doğrulama için Gilemcode başlatacak.

## Doğrulama sonucu

- AC-1: `vite.config.ts` hedefi `http://127.0.0.1:8081` ✔
- AC-2: `npm run build` başarılı ✔
- AC-3: proxy üzerinden giriş ve liste 200 ✔
  - `GET http://localhost:5173/api/talepler` → 200
  - `POST http://localhost:5173/api/auth/login` → 200 (Elif Yılmaz / Çalışan)
- Not: İlk doğrulamada proxy 500 döndü; kök neden kod değil, Docker Desktop'ın
  kapanmış olmasıydı. Docker yeniden başlatılıp `mysql` + `backend` ayağa
  kaldırıldıktan sonra tüm testler geçti.
