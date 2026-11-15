# Görev 05 — Onay / Red Akışı (Faz 2a)

Önkoşul: Faz 1 tamam (AC-01…AC-16 PASS). Mevcut durum: `docs/current_situation.md`.

## Amaç

Birim amiri, biriminden gelen talepleri görüp onaylayabilsin veya gerekçeli reddedebilsin.
Çalışan ve satın alma bu kararı verememeli. Karar bilgisi (kim, ne zaman, not/gerekçe) kalıcı olsun.

## Kapsam

- Birim/kişi bazlı filtreleme (API + arayüz)
- Onay ve red endpoint'leri + yetki ve durum kuralları
- Talep üzerinde karar alanlarının saklanması (Flyway V3)
- Detay ekranında role göre onay/red aksiyonu ve karar bilgisi
- Rol bazlı varsayılan görünüm ve menü
- Testler + regresyon

Kapsam dışı: satın alma kuyruğu/sipariş durumları (faz 2b), 5.000 TL eşik, bildirim,
yorum/ek dosya, gerçek auth (JWT), demo veri silme.

## İş kuralları

1. Karar verilebilir durumlar: `YENI`, `ONAY_BEKLIYOR`.
2. `onayla` → `ONAYLANDI`; `reddet` → `REDDEDILDI`.
3. Yetki:
   - `X-Kullanici-Id` yok/geçersiz → **401**
   - Kullanıcı `BIRIM_AMIRI` ve talebin `birim` alanı kullanıcının birimiyle aynı → izinli
   - `ADMIN` → her birimde izinli
   - Diğer roller (CALISAN, SATIN_ALMA) veya farklı birim amiri → **403**
   (Kıyaslama `birim` metni üzerinden; MVP'de birim tablosu yok.)
4. Uygun olmayan durumda karar → **409** `{"hata":"Talep bu durumda onaylanamaz."}`
5. Red gerekçesi zorunlu, 5–500 karakter → aksi **400**.
6. Onay notu opsiyonel, en fazla 500 karakter → aşılırsa **400**.
7. Karar alanları: `karar_veren_id`, `karar_veren_ad`, `karar_tarihi`, `karar_notu`,
   `red_gerekcesi`. Onayda `red_gerekcesi` null; redde `karar_notu` null.
8. Aynı talep için ikinci karar → 409 (durum artık uygun değil).

## API

| Metot | Yol | Gövde | Başarı |
|-------|-----|-------|--------|
| POST | `/api/talepler/{id}/onayla` | `{"not": "opsiyonel"}` | 200, güncel `TalepYaniti` |
| POST | `/api/talepler/{id}/reddet` | `{"gerekce": "zorunlu"}` | 200, güncel `TalepYaniti` |

`GET /api/talepler` yeni opsiyonel parametreler:
- `birim` (metin, birebir)
- `talepEdenId` (Long)
Mevcut `durum`, `kategori`, `arama` korunur; varsayılan davranış (parametresiz tümü) değişmez.

`TalepYaniti` yeni alanlar (null olabilir): `kararVerenId`, `kararVerenAd`, `kararTarihi`,
`kararNotu`, `redGerekcesi`.

## Arayüz

- Giriş sonrası rol etiketi üst barda görünür (mevcut).
- Varsayılan liste kapsamı:
  - `CALISAN`: yalnız kendi talepleri (`talepEdenId` = kullanıcı)
  - `BIRIM_AMIRI`: kendi birimi + varsayılan durum `YENI, ONAY_BEKLIYOR` (iki durum birleşik
    gösterilemiyorsa "Karar bekleyenler" anahtarı; iki durum ayrı ayrı da listelenebilir)
  - `SATIN_ALMA`: tümü (faz 2b'de kuyruk gelecek), "+ Yeni Talep" **gizli**
  - `ADMIN`: tümü
  - Her rol için "Tüm talepler" seçeneği bulunur (mevcut davranış kaybolmaz).
- Detayda, kullanıcı yetkiliyse ve durum uygunsa "Onayla" ve "Reddet" butonları görünür.
  - Onayla: onay notu alanı (opsiyonel) + onayla.
  - Reddet: gerekçe alanı (zorunlu, min 5) + reddet.
  - İşlem sonrası detay güncellenir; başarı mesajı görünür; liste dönüşünde durum günceldir.
- Yetkisiz kullanıcıda butonlar görünmez; doğrudan API çağrısı 403 alır.
- Karar verilmiş talepte detayda "Onaylayan / Karar tarihi / Not / Gerekçe" gösterilir.
- Onay/red sırasında çift tıklama 409 üretmemeli (buton istek sırasında pasif).

## Veritabanı

- Flyway `V3__onay_karari.sql`: yukarıdaki 5 kolon (nullable), `talep_eden_id` benzeri tipler.
- Mevcut kayıtlar etkilenmez; migration geriye dönük uyumlu olmalı.
- Demo veri silinmez/yeniden yazılmaz.

## Kabul kriterleri

- **AC-1** Yetki matrisi: amir aynı birim → 200; farklı birim amiri → 403; CALISAN → 403;
  SATIN_ALMA → 403; ADMIN → 200; başlık yok → 401; geçersiz kullanıcı → 401.
- **AC-2** Onay `YENI` ve `ONAY_BEKLIYOR` için çalışır; durum `ONAYLANDI`, karar alanları dolu.
- **AC-3** Red gerekçesi 5 karakterden kısa → 400; geçerli gerekçe → `REDDEDILDI` + gerekçe kayıtlı.
- **AC-4** `ONAYLANDI`, `REDDEDILDI`, `SATIN_ALINDI`, `TESLIM_EDILDI` durumlarında karar → 409.
- **AC-5** İkinci karar denemesi → 409; veri değişmez.
- **AC-6** Onay notu 500 karakteri aşarsa 400; tam 500 kabul.
- **AC-7** `GET /api/talepler?birim=...` ve `?talepEdenId=...` doğru filtreler; mevcut
  durum/kategori/arama ile birlikte çalışır.
- **AC-8** UI: amir girişinde yalnız biriminin karar bekleyenleri varsayılan; çalışan kendi
  talepleri; satın almada "+ Yeni Talep" yok; "Tüm talepler" seçilebilir.
- **AC-9** UI: yetkili amir detayda onaylar; durum rozeti ve karar bilgisi anında güncellenir.
  Red akışında gerekçe boşken gönderilemez; Türkçe hata görünür.
- **AC-10** UI: yetkisiz rolde buton yok; API'den zorlanırsa 403 mesajı anlaşılır gösterilir.
- **AC-11** Regresyon: AC-01…AC-16 davranışı bozulmaz; Playwright smoke 6/6;
  `mvn -f backend -q -DskipTests package` ve `npm --prefix frontend run build` hatasız.
- **AC-12** Durum geçişi için en az bir backend birim testi (mevcut bağımlılıklarla; Mockito
  varsa servis seviyesinde, yoksa saf geçiş kuralı testi) ve `mvn -f backend test` sonucu raporlanır.
- **AC-13** Değişen/eklenen dosyaların tam listesi raporda; kod yorumu yok.

## Doğrulama örnekleri

```powershell
# Onay (murat amir, aynı birim)
curl.exe -s -o - -w "`n%{http_code}`n" -X POST "http://127.0.0.1:8081/api/talepler/6/onayla" `
  -H "Content-Type: application/json" -H "X-Kullanici-Id: 2" -d '{"not":"Uygun"}'

# Yetkisiz (elif çalışan)
curl.exe -s -o - -w "`n%{http_code}`n" -X POST "http://127.0.0.1:8081/api/talepler/6/onayla" `
  -H "Content-Type: application/json" -H "X-Kullanici-Id: 1" -d '{}'

# Filtre
curl.exe -s "http://127.0.0.1:8081/api/talepler?birim=%C4%B0dari%20%C4%B0%C5%9Fler"
```

UI doğrulaması: `http://localhost:5173` (Vite) ve `http://localhost:3000` (konteyner) ikisinde de
giriş/onay akışı; 375px mobilde butonlar erişilebilir.

## Rapor

`docs/feedback/dev/2026-11-01-onay-akisi.md`
Durum, yapılanlar, değişen/eklenen dosyalar, doğrulama (komut+sonuç), kullanıcı adımları, riskler.
