# Görev 11 - Çöp Kutusu Toplu / Seçmeli Silme

## Amaç
Kullanıcıyı çöp kutusunda talepleri tek tek silmekle uğratmak yerine, "tümünü seç" ve "seçili olanları kalıcı sil" / "hepsini kalıcı sil" seçenekleriyle toplu silme imkanı sunmak. Bu işlem yalnız ADMIN için geçerlidir; normal kullanıcı kendi silindiği işaretli taleplerini zaten sadece geri yükleyebilir.

## Bağımlılık
- Görev 09 (çöp kutusu) tamamlanmış (`docs/tasks/09-cop-kutusu.md`).
- Görev 10 (Bearer token kimlik doğrulaması) etkindir; uç noktalar token ile korumalıdır.

## Backend kapsamı
- `TalepService.copKutusuTopluSil(List<Long> talepIdleri, Long kullaniciId)`:
  - Yalnızca ADMIN çalıştırabilir (`talep.kaliciSilmeYetkisiz`).
  - `talepIdleri` null veya boş ise tüm silinmiş talepleri ("hepsini sil") siler.
  - Aksi halde listedeki her bir ID'yi `findByIdAndSilindiTrue` ile bulur, bulunamayan → `talep.bulunamadi` (404).
  - Her silinen talep için `TALEP_KALICI_SILINDI` olayı yayınlanır; fotoğrsa varsa `TalepDosyaSilmeOlayi` ile dosya silinir.
  - `talepler.flush()` ile tek işlemde bitirilir.
- `TalepController`:
  - `DELETE /talepler/cop-kutusu/toplu-silme`, `@ResponseStatus NO_CONTENT`.
  - `@RequestBody(required = false) Long[] talepIdleri` → gövde yoksa hepsi, varsa listedekiler.
  - Yetki `kullaniciId(request, "talep.kaliciSilmeGiris")` ile alınır.

## Frontend kapsamı
- `frontend/src/api.ts`:
  - `talepleriKaliciSil(ids: number[])` → `DELETE /talepler/cop-kutusu/toplu-silme` (JSON body).
  - `talepleriHepsiniKaliciSil()` → `DELETE /talepler/cop-kutusu/toplu-silme` (gövdesiz → hepsi).
- `frontend/src/pages/CopKutusu.tsx`:
  - Admin için satır başı onay kutusu (tek seçimi) + üstteki işlem çubuğunda "Tümünü seç" toggle'ı.
  - Admin işlem çubuğu: `seciliSayi` ("{{count}} seçili"), "Seçili olanları kalıcı sil", "Hepsini kalıcı sil" butonları.
  - Seçim yoksa "Seçili olanları kalıcı sil" devre dışı.
  - Toplu onay dialogu: "Seçili talepleri kalıcı sil" / "Tüm silinmiş talepleri kalıcı sil" başlığı; hepsi için ek uyarı; onay sonrası listedeki silinenler çıkarılır ve seçimi temizlenir.
  - `calisiyor` bayrağıyla işlem sırasında butonlar devre dışı bırakılır.
- `frontend/src/locales/tr.json` + `en.json`: `copKutusu` altına `tumunuSec`, `seciliSayi_one/other`, `seciliOlanlariSil`, `hepsiniSil`, `topluSeciliDialogBaslik/Metin/Onay`, `topluHepsiDialogBaslik/Metin/Onay/Uyari`, `siliniyor`, `seciliSilindi`, `hepsiSilindi`, `talebiSec` anahtarları eklendi (hiçbir kullanıcı metni kod içinde kalmadı).

## Kabul kriterleri
- **AC-1** Admin, çöp kutusunda birden fazla talebi işaretleyip tek işlemde kalıcı silebilmeli.
- **AC-2** Admin, "Hepsini kalıcı sil" ile tüm silinmiş talepleri tek işlemde silebilmeli.
- **AC-3** Normal kullanıcı (non-ADMIN) toplu silme butonlarını görmemeli / çağırması 403 dönmeli.
- **AC-4** Seçim yoksa "Seçili olanları kalıcı sil" devre dışı olmalı.
- **AC-5** Silinen talepler listeden düşmeli, başarı mesajı (`seciliSilindi` / `hepsiSilindi`) gösterilmeli.
- **AC-6** Fotoğraflı silinen taleplerin dosyaları da silinmeli (`TalepDosyaSilmeOlayi`).
- **AC-7** `TALEP_KALICI_SILINDI` log olayı her silinen talep için düşmeli.
- **AC-8** Backend `mvn test` 64/64, frontend `npm run build` hatasız.
- **AC-9** Playwright 5173 + 3000'de mevcut 62 testi bozulmamalı; yeni toplu-senaryo eklenirse geçmeli.

## Değişen dosyalar
- `backend/src/main/java/com/musfar/talep/service/TalepService.java` (`copKutusuTopluSil`)
- `backend/src/main/java/com/musfar/talep/web/TalepController.java` (`DELETE /talepler/cop-kutusu/toplu-silme`)
- `frontend/src/api.ts` (`talepleriKaliciSil`, `talepleriHepsiniKaliciSil`)
- `frontend/src/pages/CopKutusu.tsx` (seçim, işlem çubuğu, toplu dialog)
- `frontend/src/locales/tr.json`, `frontend/src/locales/en.json` (yeni anahtarlar)

## Doğrulama durumu
- `mvn -f backend test` → 64/64 PASS (BUILD SUCCESS).
- `npm --prefix frontend run build` → hatasız.
- `docker compose build frontend && docker compose up -d frontend` → 3000 imajı yenilendi.

## Not
- Kod yorumu eklenmemiştir.
- Sırlar/parolalar rapora işlenmemiştir; `.env` commit edilmemiştir.
- Seed kullanıcıları (id 1–5, 8) ve demo verisi korunmuştur.
- Bu görev kod seviyesinde tamamlanmıştır; bağımsız denetim için istenirse `tester start 11` tetiklenebilir.
