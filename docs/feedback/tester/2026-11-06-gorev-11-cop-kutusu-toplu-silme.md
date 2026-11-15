# Tester Denetim Raporu — Görev 11: Çöp Kutusu Toplu / Seçmeli Silme

**Tarih:** 2026-11-06 | **Ajan:** tester (bağımsız denetim, kod değişikliği yok) | **Ortam:** Windows 11, PowerShell 5.1  
**Sunucu durumu denetim sırasında:** Docker musfar-talep-backend-1 (8081), musfar-talep-frontend-1 (3000), musfar-talep-mysql-1 (3306) hepsi Up; yerel Vite dev sunucusu 5173'de zaten çalışıyordu.

## SONUÇ: PASS

Tüm kabul kriterleri (AC-1 … AC-9) karşılanmıştır. FAIL yok; dev'e iletilecek hata listesi yok.

## Kabul Kriterleri Denetim Tablosu

| AC | Durum | Kanıt Özeti |
|----|-------|-------------|
| AC-1 | **PASS** | Admin 3 seçili talep (id 1829, 1830, 1831) tek DELETE .../toplu-silme gövdesi [1829,1830,1831] ile **204** döndü; listedeki 3 satır düştü (çöp kutusu 934 → 931); detay sorguları 404. |
| AC-2 | **PASS (statik kod denetimi)** | TalepController.copKutusuTopluSil: @RequestBody(required = false) Long[] talepIdleri; 
ull/oş → 	alepler.findBySilintiTrue(...) = tüm silinmiş talepler; @ResponseStatus NO_CONTENT = 204; 	alepler.flush() tek işlem. Gövdesiz canlı çağrı **yürütülmedi** (aşağıdaki "Not" bakınız), çünkü o an çöp kutusunda 931 önceden soft-deleted satır vardı ve gövdesi silme hepsini silerdi → kapsam dışı veri silimi olacaktı. |
| AC-3 | **PASS** | Non-ADMIN (elif, CALISAN) token ile 	oplu-silme (gövdesiz) → **403** 	alep.kaliciSilmeYetkisiz; aynı istek gövde ile [99,100] → **403**. |
| AC-4 | **PASS (kod denetimi)** | CopKutusu.tsx: "Seçili olanları kalıcı sil" butonu disabled={calisiyor || seciliIds.size === 0}; işlem çubuğu yalnız dmin && liste.length > 0 ile render edilir. |
| AC-5 | **PASS** | Seçili silme sonrası listedeki 3 satır düştü (AC-1 kanıtı); başarı kodu copKutusu.seciliSilindi / copKutusu.hepsiSilindi hem 	r.json hem en.json locale dosyalarında var (kod dışında kullanıcı metni yok). |
| AC-6 | **PASS** | Fotoğraflı talep (id 1831, otoAdi: tiny.png) yüklendi; /app/uploads/73b38b767a0d44c7b19b9c73893fe167.png mevcuttu; toplu silme sonrası dosya **YOK** (docker exec … test -f = false). |
| AC-7 | **PASS** | 	alep.log (docker /app/logs/talep.log) içinde 3 adet TALEP_KALICI_SILINDI (talepId 1829/1830/1831), aynı işlem zamanı 13:27:50.313, acteur Selin Koç (ADMIN). Toplamda log'da 246 TALEP_KALICI_SILINDI kaydı var. |
| AC-8 | **PASS** | mvn -f backend test: **76/76**, 0 failure/error, BUILD SUCCESS (EXIT=0). 
pm --prefix frontend run build: hatasız, dist/ üretildi (EXIT=0). |
| AC-9 | **PASS** | Playwright 5173: **62 passed** (masaüstü + mobil). Playwright 3000 (UX_BASE_URL=http://localhost:3000): **62 passed**. Mevcut 62 test bozulmadı (cop-kutusu.spec.ts dahil). Yeni toplu-senaryo e2e eklenmemiş; regression temiz. |

## Canlı API Denetim Kanıtları (curl, http://localhost:8081)

Tokenlar: POST /api/auth/login (elif@musfar.local / selin@musfar.local, şifre demo 1234).

1. **Tokensiz istek** DELETE /api/talepler/cop-kutusu/toplu-silme → **401** {"hataKodu":"talep.kaliciSilmeGiris"}.
2. **Non-ADMIN (elif)** govdesiz → **403**; govdeli [99,100] → **403** (	alep.kaliciSilmeYetkisiz).
3. **ADMIN (selin)** govdeli [1829,1830,1831] → **204**; GET /api/talepler/cop-kutusu içinde bu 3 id **0** kayıt; GET /api/talepler/1829 → **404**.
4. **Fotoğrafo dosya silimi:** 73b38b767a0d44c7b19b9c73893fe167.png uploads'tan **yok**.
5. **Log:** TALEP_KALICI_SILINDI ×3 (1829/1830/1831) var.

## Veri Temizleme (Kalabalık Önleme)

- Test sırasında oluşturulan 3 talep (id 1829 "Tester AC-11 secili-1", 1830 "Tester AC-11 secili-2", 1831 "Tester AC-11 fotografli") kalıcı silindi → DB'de **0** artık bıraktı (?arama=Tester%20AC-11 liste ve çöp kutusu sorguları 0 döndü).
- Fotoğraf dosyası uploads klasöründen silindi; yerel 	iny.png testi dosyası silindi; denetim çıkış metin dosyaları temizlendi.
- Seed kullanıcıları (id 1–5, 8; diğerleri de) ve gerçek kullanıcı verileri **hiç touch edilmedi** (yalınca giriş yapıldı).
- Önceden mevcut 931 soft-deleted satır (çöp kutusu) **hiç touch edilmedi**; gövdesiz "hepsini sil" canlı çağrısı bu yüzden yapılmadı (AC-2 notu).
- **Temizlenen veri miktarı:** 3 talep satırı + 1 fotoğraf dosyası (tümünde kendi denetim artığım).
- **Temizleme sonrası durum:** DB'de denetim artığı kalmadı; kalabalık (931 önceden soft-deleted satır) değişikliğe uğramadı.

## Kapsam Dışı Gözlemler

Yok. (AC-4, AC-2'nin canlı gövdesi-silme kısmı kod denetimiyle onaylandı; AC-9'de yeni toplu-senaryo e2e yok — mevcut 62 regression testi geçti.)

## Dev'e İletilecek Hata Listesi

Yok (FAIL yok).
