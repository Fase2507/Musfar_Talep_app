# Tester Raporu — Görev 05 Onay/Red Akışı

Tarih: 2026-11-01
Denetçi: tester ajanı (kod/dosya değiştirmedi)
Ortam: MySQL + backend Docker (host 8081), Vite `::1:5173`, frontend konteyneri 3000
Test verisi: id 57–91 (denetim sırasında üretildi); seed id 1–5 bozulmadı.

## SONUÇ: PASS

AC-1…AC-13 bağımsız olarak doğrulandı. FAIL yok.

## AC denetimi

| AC | Sonuç | Kanıt |
|----|-------|-------|
| AC-1 | PASS | 401 (başlık yok/geçersiz kullanıcı), 403 (CALISAN, SATIN_ALMA, farklı birim amiri), 200 (aynı birim amiri, ADMIN). Çapraz: ADMIN her birimde 200; Murat (İdari) → Servis talebi 403. |
| AC-2 | PASS | YENI ve ONAY_BEKLIYOR → 200, ONAYLANDI; kararVerenId/Ad, kararTarihi, kararNotu dolu; redGerekcesi null. |
| AC-3 | PASS | 4 karakter gerekçe 400; 501 400; 5 karakter 200 → REDDEDILDI + gerekçe kayıtlı. |
| AC-4 | PASS | ONAYLANDI/REDDEDILDI/SATIN_ALINDI/TESLIM_EDILDI → 409 "Talep bu durumda onaylanamaz." |
| AC-5 | PASS | İkinci karar 409; durum/not/tarih değişmedi. |
| AC-6 | PASS | 501 karakter not 400; tam 500 kabul. |
| AC-7 | PASS | `birim`, `talepEdenId`, durum/kategori/arama ve kombinasyonları doğru; parametresiz tümü korunuyor. |
| AC-8 | PASS | Amir: birim + YENI/ONAY_BEKLIYOR varsayılan, "Tüm talepler" var; çalışan kendi; SATIN_ALMA'da "+ Yeni Talep" yok; ADMIN tümü. |
| AC-9 | PASS | Onay/red UI akışı, başarı mesajı, karar kartı; boş gerekçe uyarısı; çift tıklamada tek karar (409/hata yok). |
| AC-10 | PASS | Çalışan detayında buton yok; API 403 mesajı anlaşılır. |
| AC-11 | PASS | Playwright 5173 → 20/20, 3000 → 20/20 (smoke 6/6 dahil); `mvn package`, `npm run build` exit 0. |
| AC-12 | PASS | `mvn -f backend test` → 6/6 (surefire). |
| AC-13 | PASS | Değişen dosya listesi mtime taramasıyla birebir; V1/V2 dokunulmamış; yeni yorum yok. |

## Dev raporu doğrulaması

| İddia | Sonuç |
|-------|-------|
| V3 5 nullable kolon; V1/V2 değişmedi | DOĞRU |
| Entity + DTO yeni alanlar | DOĞRU |
| 401/403/409/400 kuralları | DOĞRU |
| `birim` + `talepEdenId` filtreleri | DOĞRU |
| Rol kapsamları ve menü gizleme | DOĞRU |
| Karar kartı, pasif buton, TR hata | DOĞRU |
| 6 backend testi; 20/20 e2e (iki ortam) | DOĞRU |
| Gerçek seed eşleşmesi (id 1–8) | DOĞRU |
| Değişen dosya listesi tam | DOĞRU |
| Vite PID 24028 korundu | DOĞRULANAMADI (Vite ayakta; PID teyidi yok, önemsiz) |

## Kapsam dışı gözlemler

1. **Eksik multipart alanı → 500:** `baslik` gönderilmezse 500; 400 olmalı (B5 ailesi, görev 08).
2. **Bozuk JSON → 500:** onayla/reddet gövdesi geçersiz JSON'da 500 (B5, görev 08).
3. **`/yeni` doğrudan URL:** SATIN_ALMA URL ile açabiliyor; rota/menü dışında API rol koruması yok.
4. **Test verisi birikimi:** id 57–91; demo öncesi temizlik gerekli (06/11).
5. **Konsol mojibake:** yalnız PowerShell kod sayfası; API/DB UTF-8 doğru.

## Kalan risk

- Onay/red için eşzamanlı istek yarışı: `@Version`/optimistic locking yok; farklı istemcilerden gelen iki karar aynı anda yazılabilir. Tek kullanıcı demosunda düşük risk.
- Seed dışı test verisi temizlenmezse demo listesi gürültülü.
- Vite yalnız `::1`; `127.0.0.1:5173` çalışmaz.
