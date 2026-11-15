# Görev 03 — "İstek başarısız oldu (403)" İncelemesi

Durum: dev ajanına devredildi
Öncelik: yüksek (giriş akışını bloke ediyor olabilir)
Sorumlu: dev (teşhis + düzeltme), Gilemcode (doğrulama)

## Belirti

Kullanıcı arayüzde giriş/istek sırasında şu mesajı görüyor:

```
İstek başarısız oldu (403).
```

Bu metin `frontend/src/api.ts` içindeki genel hata yolundan geliyor: yanıt
`ok` değil ve gövdesinde JSON `hata` alanı yok. Yani bir katman HTTP 403
döndürüyor; backend kodunda 403 üreten bir yol yok (401/400/404/413/500 var).

Kullanıcı notu: "5175 portunda karışıklık var, 403 alıyorum; ama
http://localhost:5173/ ile sisteme girebiliyorum."

## Ek bulgu (Gilemcode, 2026-10-30)

Aynı anda **üç Vite örneği** dinliyor: `::1:5173`, `::1:5174`, `::1:5175`
(hepsi node, eski/arka plan başlatmaların artığı). `curl` ile 5175 ana sayfa ve
`/api/talepler` 200 dönüyor; yani 403 tek başına porta bağlı değil. Kalıntı
örneklerin hangi yapılandırmayla (proxy hedefi, allowedHosts) çalıştığı ve
tarayıcı oturumunun hangi örneğe gittiği araştırılmalı.

## Ortam (bu görev yazıldığı anda)

- MySQL + backend Docker'da ayakta; backend host portu `8081`
- Frontend konteyneri durdurulmuş; Vite lokalde çalışıyor: `http://localhost:5173`
  (Vite yalnız `::1` üzerinde dinliyor — `127.0.0.1:5173` çalışmaz)
- Proxy hedefi: `http://127.0.0.1:8081`
- Doğrudan ve proxy üzerinden API çağrıları önceki testte 200 dönüyordu:
  - `GET  http://127.0.0.1:8081/api/talepler` → 200
  - `GET  http://localhost:5173/api/talepler` → 200
  - `POST http://localhost:5173/api/auth/login` → 200

## Şüpheliler (kanıtla doğrulanacak, sırayla)

1. Vite dev sunucusunun **Host doğrulaması** (yanlış Host başlığında Vite 403
   döndürür; tarayıcı erişim adresi `localhost` dışında bir şeyse tetiklenebilir)
2. Araya giren proxy/tünel (VS Code port forwarding, VPN, kurumsal proxy)
3. Backend önünde farklı bir katman/konteyner yanlışlıkla aynı porta cevap veriyor
4. Tarayıcı eklentisi veya eski oturum/kalıntı istek

## Yapılacak

1. `AGENTS.md` ve bu görev dosyasını oku.
2. Ortamı doğrula: `docker compose ps`, doğrudan ve proxy üzerinden `curl` ile
   login + liste; Vite `frontend/vite.log` ve `docker compose logs backend`.
3. 403'ü **yeniden üret**: Playwright (chromium kurulu) ile `http://localhost:5173`
   üzerinden giriş yap; network isteklerini/yanıt gövdelerini kaydet. Hangi istek
   hangi katmandan 403 alıyor, yanıt gövdesi ne (HTML mi, JSON mu)?
4. Farklı erişim adresleriyle karşılaştır (`localhost` / `127.0.0.1` / makine IP'si)
   ve Host başlığı kaynaklı Vite reddini test et.
5. Kök nedeni kanıtla raporla. Düzeltme kod/yapılandırma gerekiyorsa en küçük
   değişiklikle uygula (örn. Vite `server.allowedHosts`), `npm run build` çalıştır.
   Ortam/kullanıcı tarafı sorunsa kodu değiştirme; kanıt + öneri dön.

## Kabul kriterleri

| ID | Kriter |
|----|--------|
| AC-1 | 403'ün kaynağı (katman + HTTP yanıt gövdesi) kanıtla gösterilir |
| AC-2 | Yeniden üretim adımı raporda net (komut/URL/adres) |
| AC-3 | Kod/yapılandırma kaynaklıysa düzeltme uygulanır ve `npm run build` geçer |
| AC-4 | Düzeltme sonrası `http://localhost:5173` üzerinden giriş başarılı (200) |
| AC-5 | Ortam kaynaklıysa kod değiştirilmez; öneri ve kullanıcı adımı raporlanır |

## Kapsam dışı

- Yeni özellik, refactor, tasarım değişikliği
- Docker/DB verisi değiştirme

## Rapor yeri

`docs/feedback/dev/2026-10-30-403-ve-port-karmasasi.md`
