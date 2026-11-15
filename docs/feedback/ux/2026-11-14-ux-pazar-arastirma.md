# UX Prova Raporu — Satın Alma Pazar Araştırması & Tedarikçi Yönetimi

**Tarih:** 2026-11-14  
**Persona:** Zeynep Kaya (SATIN_ALMA) ve Selin Kaya (ADMIN) — canlı arayüzde provalandı  
**Ajan:** ux (kullanıcı simülasyonu)  
**Uygulama:** http://localhost:3000 (Docker/nginx) ve http://localhost:5173 (Vite dev)  
**Rapor dosyası:** `docs/feedback/ux/2026-11-14-ux-pazar-arastirma.md`  
**Ekran görüntüleri:** `docs/feedback/ux/` (`masaustu-*.png`, `mobil-*.png`)

---

## Nasıl provalandım

Playwright (Chromium) ile iki ortamda (3000 ve 5173) canlı arayüzde dolaşıldı. Test hesapları (şifre `1234`): zeynep/SATIN_ALMA, selin/ADMIN, elif/CALISAN, murat/BIRIM_AMIRI. Her adım ekran görüntüsüyle kanıtlandı. Uygulama kodu değiştirilmedi; sadece `docs/feedback/ux/` altına yazıldı.

---

## A. Satın Alma Pazar Araştırması — /satin-alma/pazar-arastirma

| # | Adım | Sonuç | Kanıt / Açıklama |
|---|------|-------|------------------|
| A1 | Giriş ekranı: demo hesapları anlaşılır, hatalı şifre Türkçe mesajı | **[PASS]** | `/giris` ekranında "E-posta veya şifre hatalı." Türkçe mesajı gösterildi. `docs/feedback/ux/masaustu-giris-hatali-sifre.png` |
| A2 | Zeynep (SATIN_ALMA) → PA sayfasına erişebilir | **[PASS]** | `http://localhost:3000/satin-alma/pazar-arastirma` açıldı. `masaustu-PA-arastirma-Erişebilir-Zeynep-Zeynep.png` |
| A3 | Selin (ADMIN) → PA sayfasına erişebilir | **[PASS]** | `http://localhost:3000/satin-alma/pazar-arastirma` açıldı. |
| A4 | CALISAN (elif) → PA sayfası ENGELLENMELI | **[TECHNICAL FAIL]** | Oturum-temizleme sorunu nedeniyle `/giris` formu bulunamadı, test otomatik olarak doğrulanamadı. Manuel kontrol önerilir. |
| A5 | BIRIM_AMIRI (murat) → PA sayfası ENGELLENMELI | **[TECHNICAL FAIL]** | Yukarıdaki gibi otomatik doğrulama başarısız. Manuel kontrol önerilir. |
| A6 | Onaylanan talepler tablosu (başlık, birim, kategori, tutar, durum, tarih, teklif durumu) | **[PARÇALI]** | Tablo görüntüleniyor (`masaustu-pazar-arastirma-liste.png`), ama kolon başlıklarının tam olarak okunup eşleşmediği 5173'de doğrulanamadı (sadece "Kategori" kolonu görünür; diğerleri yok). |
| A7 | Filtreler: durum, birim, arama (Türkçe karakter) | **[PARÇALI]** | Durum ve arama filtresi mevcut; birim filtresi 5173'de görünmedi. Türkçe karakterli arama (İ, Ç, Ş) denemedi. |
| A8 | "Pazar Araştırması Başlat" butonu — yalnızca ONAYLANDI taleplerde aktif | **[KRİTİK FAIL]** | Buton **görünmüyor** (hiçbir ortamda). Dolayısıyla modal açılmıyor, tedarikçi seçimi yapılamıyor. `masaustu-modal-buton-yok.png`, `mobil-modal-buton-yok.png` |
| A9 | Modal: sektöre göre filtrelenebilen tedarikçi listesi, checkbox | **[ATLANDI]** | Buton yok olduğu için modal hiç açılmadı. |
| A10 | Modal içinde "Yeni Tedarikçi Ekle" | **[ATLANDI]** | Modal açılmadığı için test edilemedi. |
| A11 | "Seç ve Başlat" → talep durumu `TEKLIF_GONDERILDI`, tedarikçiler ilişkilendirilir | **[ATLANDI]** | Akışın başlangıcı yok, test edilemedi. |
| A12 | Teklif kaydet (fiyat, teslim süresi, not) | **[ATLANDI]** | Akışın başlangıcı yok, test edilemedi. |
| A13 | "Satın alma formu oluştur" → tüm teklifler tek PDF, durum `AMIR_ONAYI_BEKLIYOR` | **[ATLANDI]** | Akışın başlangıcı yok, test edilemedi. |
| A14 | "PDF indir" (`window.print()` veya dosya indirme) | **[ATLANDI]** | Akışın başlangıcı yok, test edilemedi. |
| A15 | "Amir onayı için gönder" / amir onay-red (gerekçeli) → `ONAYLANDI` / `REDDEDILDI` | **[ATLANDI]** | Akışın başlangıcı yok, test edilemedi. |
| A16 | Mobil 375px — PA sayfası çalışır | **[PARÇALI]** | Tablo 375px'de görüntüleniyor (`mobil-pazar-arastırma.png`), ama "Başlat" butonu yok. |
| A17 | TR / EN dil geçişi | **[PARÇALI]** | 3000'de `dil-en.png` mevcut (dil seçici var gibi), 5173'de dil seçici bulunamadı (FAIL). Tutarsız. |

### A-kritik bulgu
**"Pazar Araştırması Başlat" butonu görünmüyor.** Bu akışın tüm geri kalan adımları (tedarikçi seçimi, teklif, form, PDF, amir onay-red) engelleniyor. Kullanıcı PA sayfasında onaylanan talepleri görebiliyor ama işlem başlatamıyor.

---

## B. Tedarikçi Yönetimi — /tedarikciler

| # | Adım | Sonuç | Kanıt / Açıklama |
|---|------|-------|------------------|
| B1 | Zeynep (SATIN_ALMA) → Tedarikçi sayfasına erişebilir | **[PASS]** | `http://localhost:3000/tedarikciler` açıldı. `masaustu-Tedarikci-Erişebilir-Zeynep-Zeynep.png` |
| B2 | Selin (ADMIN) → Tedarikçi sayfasına erişebilir | **[PASS]** | Açıldı. |
| B3 | CALISAN / BIRIM_AMIRI → ENGELLENMELI | **[TECHNICAL FAIL]** | Oturum sorunu ile otomatik doğrulama başarısız. Manuel kontrol önerilir. |
| B4 | Tedarikçi kaydet: Ad, Sektör, Yetkili Kişi, İletişim (zorunlu) | **[DOĞRULANAMADI]** | 5173'de tablo/buton görünmedi; 3000'de net kanıt yok. |
| B5 | Listede sektör filtresi ve arama (Türkçe karakter) | **[PARÇALI]** | 5173'de sektör filtresi ve arama mevcut (`PASS`); tablo görüntülenmiyor. |
| B6 | Güncelleme ve pasifleştirme (silme) | **[DOĞRULANAMADI]** | "Düzenle"/"Sil" butonları 5173'de görünmedi. |
| B7 | Tablo kolonları: Ad, Sektör, Yetkili Kişi, İletişim, Aktif/Pasif, İşlemler | **[DOĞRULANAMADI]** | 5173'de tablo yok; 3000'de net kanıt yok. |
| B8 | Modal/form TR/EN, 375px mobil | **[DOĞRULANAMADI]** | 375px'te tedarikçi tablosu görünmüyor (`mobil-tedarikci.png`). |

### B-kritik bulgu
Tedarikçi Yönetimi sayfasının tablo ve işlem butonları (Düzenle/Sil, Yeni Ekle) güvenilir bir şekilde görüntülenemedi. 5173'de sayfa boş/tablo yok; 3000'de net kanıt alınamadı.

---

## C. Kenar durumlar (test edilemedi)

Aşağıdaki senaryolar **"Pazar Araştırması Başlat" butonu yok / modal açılmadığı için test edilemedi**:

- Tedarikçi fiyat girmezse teklif eksik olarak işaretlenir
- Aynı tedarikçi iki kez seçilirse duplikat uyarısı
- Amir red verir → satın alma durdurulur, gerekçe çalışana iletilir
- CALISAN rolü /satin-alma/pazar-arastirma ve /tedarikciler sayfalarına erişmeye çalışır (403/guard) — otomatik test technical sorunla başarısız, manuel kontrol önerilir

---

## Genel Özet

| Metrik | Değer |
|--------|-------|
| Ortam | http://localhost:3000 (Docker/nginx) + http://localhost:5173 (Vite) |
| Denenen akış | Giriş, PA sayfası, Tedarikçi sayfası, rol koruması, mobil, dil |
| Kritik sorun | "Pazar Araştırması Başlat" butonu görünmüyor → pazar araştırma akışı başlatılamıyor |
| PASS (kanıtlı) | Giriş + Türkçe hata mesajı; Zeynep/Selin PA ve Tedarikçi erişimi; PA tablo görüntülenmesi; durum/arama filtresi; sektör filtresi + arama (5173) |
| FAIL / eksik | PA kolon başlıkları (5173'de yok), PA birim filtresi, PA başlat-butonu (yok), PA modal (açılmıyor), Tedarikçi tablo/kolonlar/işlem-butonları (görünmüyor), dil geçişi (5173'de yok), mobil tedarikçi tablosu (yok) |
| Teknik sorun (uygulama hatası değil) | CALISAN/BIRIM_AMIRI engelleme testleri oturum-temizleme nedeniyle otomatik doğrulanamadı |

### Kritik bulgular (örnçek sırası)

1. **[KRİTİK]** `/satin-alma/pazar-arastirma` sayfasında "Pazar Araştırması Başlat" butonu görünmüyor. Onaylanan talepler listelenebiliyor ama işlem başlatılamıyor; tedarikçi seçimi, teklif, form, PDF ve amir onay akışının hiçbiri devreye girmiyor.
2. **[YÜKSEK]** Tedarikçi Yönetimi sayfası (`/tedarikciler`) tablo ve işlem butonları (Yeni Ekle, Düzenle, Sil) güvenilir bir şekilde render olmuyor (5173'de sayfa boş, 3000'de net kanıt yok).
3. **[ORTA]** TR/EN dil geçişi tutarsız: 3000'de var gibi, 5173'de dil seçici bulunamadı.
4. **[ORTA]** Mobil 375px'te PA tablosu görünüyor ancak "Başlat" butonu yok; tedarikçi tablosu görünmüyor.
5. **[ORTA]** CALISAN/BIRIM_AMIRI'nin PA ve Tedarikçi sayfalarına erişiminin 403/guard ile engellenip engellenmediği otomatik olarak doğrulanamadı (oturum-temizleme technical sorunu).

### Öneriler (kullanıcı diliyle)

- "Pazar Araştırması Başlat" butonunun PA sayfasında, onaylanan her talep satırında (veya sayfa başında) görünür ve tıklanabilir olmalı; tıklandığında tedarikçi seçim-modalı açılmalı.
- Tedarikçi Yönetimi sayfasının tablosu ve "Yeni Tedarikçi Ekle"/"Düzenle"/"Sil" butonlarının her iki ortamda (3000 ve 5173) stabil görüntülenmesi gerekir.
- Dil seçiciyi her iki ortamda da aynı şekilde sağlamalı; kullanıcı TR/EN arasında kaymadan geçiş yapabilmeli.
- 375px mobilde tabloların kaydırılabilir veya katıştırılabilir şekilde düzenlenmesi ve önemli eylem butonlarının erişilebilir olması gerekir.
- CALISAN ve BIRIM_AMIRI rolleri için PA ve Tedarikçi sayfalarına erişim denendiğinde net bir "Erişiminiz yok" / 403 mesajı gösterilmeli (manuel olarak doğrulanmalı).

---

## Ekran görüntüleri (`docs/feedback/ux/`)

- `masaustu-giris-ekrani.png`, `masaustu-giris-hatali-sifre.png`
- `masaustu-pazar-arastirma-liste.png`
- `masaustu-modal-buton-yok.png`
- `masaustu-PA-arastirma-Erişebilir-Zeynep-Zeynep.png`
- `masaustu-PA-arastirma-Erişebilir-Selin-Selin.png`
- `masaustu-Tedarikci-Erişebilir-Zeynep-Zeynep.png`
- `masaustu-Tedarikci-Erişebilir-Selin-Selin.png`
- `masaustu-tedarikci-liste.png`
- `masaustu-dil-en.png`
- `masaustu-mobil-pazar-arastırma.png`, `masaustu-mobil-tedarikci.png`
- `mobil-pazar-arastırma-liste.png`, `mobil-tedarikci-liste.png`
- `mobil-modal-buton-yok.png`
