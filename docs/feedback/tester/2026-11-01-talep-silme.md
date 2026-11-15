# Tester Raporu — Görev 06 Talep Silme (Soft Delete)

Tarih: 2026-11-01
Denetçi: tester ajanı (kod/dosya değiştirmedi)
Ortam: MySQL + backend Docker (8081), Vite `::1:5173`, frontend konteyneri 3000
Test verisi: id 183–191, 215–221 (denetimde üretildi); seed id 1–5 dokunulmadı.

## SONUÇ: PASS

AC-1…AC-11 bağımsız doğrulandı. FAIL yok.

## AC denetimi

| AC | Sonuç | Kanıt |
|----|-------|-------|
| AC-1 | PASS | Sahip `YENI` siler → 204 gövdesiz; detay/foto 404; tüm liste filtrelerinde yok. |
| AC-2 | PASS | Sahip + ONAY_BEKLIYOR/ONAYLANDI/REDDEDILDI/SATIN_ALINDI → 409 `talep.silmeDurum`; kayıt değişmedi. |
| AC-3 | PASS | Başka çalışan, aynı birim amiri, satın alma → 403 `talep.silmeYetkisiz`. |
| AC-4 | PASS | ADMIN 6 durumun tamamında → 204. |
| AC-5 | PASS | Başlık yok/boş/sayı değil/geçersiz kullanıcı → 401 (yetki önce). |
| AC-6 | PASS | Olmayan ve silinmiş id → 404; ikinci DELETE → 404; `/abc` → 400. |
| AC-7 | PASS | Durum/kategori/arama/birim/talepEdenId ve kombinasyonlarda yok; API görünür sayısı (137) = DB `silindi=0` (137). |
| AC-8 | PASS | Satır duruyor: `silindi=1`, silinme_tarihi/silen_id/silen_ad dolu (76/76); fiziksel DELETE yok (212 satır); foto diskte; index mevcut. |
| AC-9 | PASS | Buton görünürlüğü doğru; dialog, Vazgeç, Sil → listeye dönüş + "Talep silindi."; silinmiş bağlantıda 404 bloğu; 375px taşma 0. |
| AC-10 | PASS | `mvn test` 18/18; package/build exit 0; Playwright 26/26 @5173 ve @3000; faz 1 + görev 05 regresyonu korunmuş. |
| AC-11 | PASS | mtime taraması dev listesiyle birebir; V1–V3 ve yapılandırma dosyaları dokunulmamış; yeni yorum yok. |

## Kapsam sapması değerlendirmesi

- `hataKodu` + `ApiException`/`HataYaniti` değişikliği **kapsam içi**: görev 06 metni silme 403/409
  için `hataKodu` şart koşuyor.
- Eski hata gövdeleri (400/401/403/404/409/413) yalnız `hata` içeriyor; `@JsonInclude(NON_NULL)`
  doğru çalışıyor, istemci bozulmadı.
- Görev 08 notu: `hataKodu` alanı erken geldi; görev 08 bunu yeniden tanımlamamalı, kalan uçlara
  uygulayıp `Accept-Language` + `MessageSource` işini yapmalı.

## Dev raporu doğrulaması

24 iddia DOĞRU, 1 DOĞRULANAMADI (Vite PID), YANLIŞ yok. Eksik gerekçe: `hataKodu` değişikliğinin
görev metninden kaynaklandığı raporda açıkça yazılmamış. `TalepListesi.tsx` değişikliğinin ne
olduğu (başarı mesajı için `location.state`) raporda açıklanmamış.

## Kapsam dışı gözlemler

1. `Origin: http://[::1]:5173` CORS 403 (Vite yalnız `::1`; B8 ailesi, günlük akış proxy'den etkilenmiyor).
2. Bozuk JSON → 500 (B5, görev 08).
3. Silme başarı mesajı history state'ten yenilemede geri gelebiliyor (küçük UX).
4. E2E ekran görüntüleri her koşuda eziliyor (artefakt).
5. DB: 212 satır / 76 soft-deleted; demo öncesi temizlik gerekli.
6. Fotoğraf dosyaları soft delete'te diskte kalıyor (bilinçli; görev 11 notu).

## Kalan risk

- Eşzamanlı iki DELETE için kilit yok; yarış yeniden üretilemedi (kanıtsız). B19 optimistic locking.
- Yetki kontrolünden önce `bul()` → 403/404 ayrımıyla varlık sorgulanabilir (düşük bilgi sızması).
- `silen_ad` anlık kopya (denetim için doğru tercih; bilinçli olduğu doğrulanmadı).
- Görev 08'de `hataKodu` alan adı korunmalı (`mesajKodu` vb. yapılmamalı).
