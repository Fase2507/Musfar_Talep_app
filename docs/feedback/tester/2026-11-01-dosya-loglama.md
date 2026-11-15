# Tester Raporu — Görev 07 Dosya Loglama (Audit)

Tarih: 2026-11-01
Denetçi: tester ajanı (kod/dosya değiştirmedi)
Ortam: MySQL + backend Docker (8081), Vite `::1:5173`, frontend konteyneri 3000
DB: max id 289 (285 satır, 118 soft-deleted); seed 1–5 korundu.

## SONUÇ: FAIL

AC-1…AC-9, AC-11 PASS. **AC-10 FAIL:** `@Transactional` eklenmesi onay/red yanıtlarında
`updatedAt` alanını bayat bıraktı.

## AC sonuçları

| AC | Sonuç | Kanıt |
|----|-------|-------|
| AC-1 | PASS | Oluşturma logu API/DB ile birebir; `talepId/aktorId/aktorAd/rol/durum/birim/ozet` doğru. |
| AC-2 | PASS | Onay ve red satırları; `ayrinti` yalnız redde ve DB gerekçesiyle birebir. |
| AC-3 | PASS | `TALEP_SILINDI` satırı; durum işlem sonrası değer. |
| AC-4 | PASS | 401/403/404/400/409/413 ve 500 (DB hatası) sonrası satır sayısı 61→61. |
| AC-5 | PASS | UTF-8; CR=0; tek satır; `\n`, `"`, `=` kaçışlı; 80 karakter kırpma; 106/106 satır format regex'ten geçti. |
| AC-6 | PASS | Restart öncesi/sonrası md5 ve 61 satır aynı; sonra yeni olay 62. |
| AC-7 | PASS | Docker `/app/logs/talep.log` + `TALEP_LOG_DIR`; yerelde `TALEP_LOG_DIR` tanımsızken `logs/talep.log` oluştu (jar, 8082). |
| AC-8 | PASS | Şifre/hash/base64/data:image/token vb. 0 eşleşme; yalnız tanımlı alanlar. |
| AC-9 | PASS | Konsolda audit satırı 0 (`additivity=false`); uygulama log biçimi bozulmadı. |
| AC-10 | **FAIL** | İşlevsel regresyon temiz; ancak onay/red yanıtındaki `updatedAt` işlem öncesi değer. |
| AC-11 | PASS | Dosya listesi mtime ile birebir; yeni yorum yok. |

### AC-10 bulgusu

- Talep 261 onay yanıtı: `updatedAt == createdAt` (`20:06:07.060703`); DB `updated_at=23:06:34.534941`; GET doğru.
- Talep 262 red için aynı.
- Neden: metotlar dış `@Transactional` içinde; `@PreUpdate` commit anında çalışıyor, DTO öncesi değil.
- Etki: detayda "Son güncelleme" onay/red sonrası oluşturma zamanı görünüyor; F5 ile düzeliyor.
- Öneri: `saveAndFlush` + DTO'yu flush sonrası kur (veya eşdeğer).

## Log örnekleri (maskeli)

```
ts=2026-11-01T20:06:07.067Z event=TALEP_OLUSTURULDU talepId=261 aktorId=1 aktorAd="E**** Y*****" rol=CALISAN durum=YENI birim="İdari İşler" ozet="Log07 çok\nsatırlı \"tırnak\" = test"
ts=2026-11-01T20:06:34.540Z event=TALEP_ONAYLANDI talepId=261 aktorId=5 aktorAd="M**** D****" rol=BIRIM_AMIRI durum=ONAYLANDI birim="İdari İşler" ozet="Log07 çok\nsatırlı \"tırnak\" = test"
ts=2026-11-01T20:06:37.088Z event=TALEP_REDDEDILDI talepId=262 aktorId=5 aktorAd="M**** D****" rol=BIRIM_AMIRI durum=REDDEDILDI birim="İdari İşler" ozet="Log07 red talebi ÇĞİÖŞÜ" ayrinti="Bütçe\nyetersiz \"kaldı\" = 07"
ts=2026-11-01T20:06:37.276Z event=TALEP_SILINDI talepId=263 aktorId=1 aktorAd="E**** Y*****" rol=CALISAN durum=YENI birim="İdari İşler" ozet="Log07 silme talebi"
```

## Dev raporu doğrulaması

18 iddia DOĞRU; 2 YANLIŞ: "`@Transactional` API davranışını değiştirmedi" ve "API sözleşmesi değişmedi"
(updatedAt). Bir eksik: `TalepServiceOnayTest.java` bozuk kodlamayla kaydedilmiş (mojibake), raporda yok.

## Regresyon

mvn test 18/18; package/npm build exit 0; Playwright 26/26 @5173 ve @3000; API durum kodları korundu;
filtreler ve rol kapsamları geçti; rollback'te log yazılmadı.

## Kapsam dışı gözlemler

1. `TalepServiceOnayTest.java` mojibake (Ä°dari Ä°ÅŸler…) — test gerçek Türkçe eşleşmeyi doğrulamıyor.
2. Bozuk JSON → 500 (B5, görev 08).
3. Onay notu logda yok (yalnız red gerekçesi `ayrinti`); sözleşmeye uygun, denetim açısından not.
4. 413 curl'de `Expect: 100-continue` takılması (ortam).
5. DB kirliliği: id 261–289 eklendi (max 289).
6. E2E ekran görüntüleri eziliyor (test artefaktı).
7. Rotasyon/boyut yok (bilinçli; görev 11).

## Kalan risk

- Rotasyon yok; disk dolarsa audit kaydı sessizce kaybolabilir (görev 11).
- Audit yazma hatası yutuluyor; sayaç/metrik yok.
- `fallbackExecution=true`: transaction dışı publish ileride risk.
- AC-10 düzeltilmezse "Son güncelleme" yanlış görünür.
