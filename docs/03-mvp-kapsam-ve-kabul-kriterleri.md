# MVP Kapsamı ve Kabul Kriterleri — Görev 1: Talep Modülü

## Kapsam

Yapılacak:
- Demo giriş (8 seed kullanıcı, 4 rol; şifre doğrulama SHA-256 — MVP)
- Talep oluşturma: başlık, açıklama, kategori, tahmini tutar (opsiyonel), fotoğraf (opsiyonel)
- Talep listeleme: durum + kategori + metin araması filtreleri, en yeni önce
- Talep detayı: tüm alanlar ve fotoğraf görüntüleme
- Fotoğraf dosyaları kalıcı disk hacminde saklanır
- Docker: MySQL + backend + frontend
- Seed veri: 8 kullanıcı, 5 örnek talep

Yapılmayacak (faz 2):
- Onay/red akışı, satın alma kuyruğu, bildirimler, raporlama
- Gerçek kimlik doğrulama (JWT/oturum), şifre sıfırlama, kullanıcı yönetimi
- Kategori bazlı otomatik yönlendirme
- Otomatik sipariş modu
- Dosya tarama/antivirüs, çoklu dosya eki

## Kabul kriterleri

| ID | Kriter | Doğrulama |
|----|--------|-----------|
| AC-01 | `docker compose up --build` ile üç servis ayağa kalkar; MySQL sağlıklı olur | `docker compose ps` |
| AC-02 | Frontend Docker konteynerinde `http://localhost:3000`, yerel Vite geliştirmede `http://localhost:5173` adresinde açılır | Tarayıcı/Playwright |
| AC-03 | Demo hesapla giriş yapılabilir; hatalı şifre Türkçe hata verir | Playwright + API |
| AC-04 | Talep listesi açılır; seed 5 talep görünür | Playwright |
| AC-05 | Başlık, açıklama, kategori ile yeni talep oluşturulur; `YENI` durumunda döner | API + UI |
| AC-06 | Fotoğraflı talep oluşturulur; fotoğraf detayda görünür | UI + `GET /api/talepler/{id}/foto` |
| AC-07 | Başlık < 3 karakter → 400 ve alan hatası | API + UI |
| AC-08 | Açıklama < 5 karakter → 400 ve alan hatası | API + UI |
| AC-09 | Geçersiz kategori → 400 "Geçersiz kategori" | API |
| AC-10 | 5 MB üzeri dosya → 413; resim dışı dosya → 400 | API |
| AC-11 | `X-Kullanici-Id` olmadan talep oluşturma → 401 | API |
| AC-12 | Var olmayan talep detayı → 404 | API + UI |
| AC-13 | Durum/kategori filtreleri ve metin araması doğru sonuç verir | API + UI |
| AC-14 | Mobil görünümde (375px) form ve liste kullanılabilir | Playwright mobil |
| AC-15 | Türkçe karakterler bozulmadan saklanır/gösterilir (ş, ğ, ı, İ, ö, ü, ç) | API + UI |
| AC-16 | Backend `mvn -DskipTests package`, frontend `npm run build` hatasız | CI komutları |

## Teknik kararlar

| Konu | Karar |
|------|-------|
| Backend | Spring Boot 3 + Spring MVC + JPA, Java 17 |
| Frontend | React 19 + TypeScript + Vite |
| Veritabanı | MySQL 8.4, Flyway migration |
| Dosya | `uploads` Docker hacmi; UUID dosya adı; tür/boyut doğrulaması |
| Kimlik | MVP: `POST /api/auth/login` + `X-Kullanici-Id` başlığı (gerçek auth değil) |
| CORS | MVP/dev: yalnız `http://localhost:*` ve `http://127.0.0.1:*` origin'leri; diğerleri 403. Prod'da env/config ile daraltılacak |
| Portlar | Frontend konteyner 3000, Vite 5173 (strictPort), backend host 8081 (konteyner içi 8080), MySQL 3306 |
| Durumlar | `YENI, ONAY_BEKLIYOR, ONAYLANDI, REDDEDILDI, SATIN_ALINDI, TESLIM_EDILDI` |
| Kategoriler | `SARF_MALZEME, KIRTASIYE, IT_EKIPMAN, ATOLYE_IG, TEMIZLIK, DIGER` |
| Eşik | 5.000 TL ikinci onay — faz 2, config'de tutulacak |

## Çalıştırma

```powershell
# Tümü Docker ile — arayüz: http://localhost:3000, API: http://localhost:8081
docker compose up --build

# Önerilen: MySQL + backend Docker'da, frontend yerel (Vite 5173)
powershell -ExecutionPolicy Bypass -File .\basla.ps1
# basla.ps1: Docker Desktop kapalıysa açar, mysql+backend'i bekler, Vite 5173'ü başlatır
# Arayüz: http://localhost:5173 (Vite proxy -> 127.0.0.1:8081)

# Elle geliştirme (backend + frontend ayrı)
# MySQL: docker compose up -d mysql backend
mvn -f backend spring-boot:run -Dspring-boot.run.arguments=--server.port=8081
npm --prefix frontend install; npm --prefix frontend run dev
```

Port özeti: 3000 = Docker'daki frontend, 5173 = yerel Vite (strictPort), 8081 = backend (host), 3306 = MySQL.

Demo giriş: `elif@musfar.local` / `1234` (tüm hesaplar aynı şifre).

## Faz yol haritası

1. **Faz 1 (bu görev):** talep oluşturma/listeleme/detay + altyapı
2. **Faz 2:** onay/red akışı, satın alma kuyruğu, bildirimler, 5.000 TL eşik
3. **Faz 3:** raporlama, tekrarlayan talep tespiti, otomatik sipariş modu
4. **Faz 4:** gerçek kimlik doğrulama, rol bazlı yetkilendirme, denetim kaydı

---

## Güncelleme — 2026-11-17 (faz yol haritası durumu)

Bu bölüm, 2026-11-17 itibarıyla yol haritasındaki gerçekleşmeleri kaydeder;
yukarıdaki Görev 1 tanımı tarihî belge olarak korunmuştur. Güncel ayrıntı:
`docs/current_situation.md`.

**Harita durumu:**

| Faz | Karar | Durum (2026-11-17) |
|-----|-------|--------------------|
| Faz 1 (talep modülü) | — | **TAMAM** (Görev 1–8: talep, silme, loglama, i18n, hesap yönetimi) |
| Faz 2 (onay/red, kuyruk, eşik) | bildirimler hariç | **TAMAM** (Görev 5, 9, 11, 12; 5.000 TL eşiği çalışıyor). **Bildirim altyapısı hâlâ yok** — UX bulgularında "bekleyen iş sayacı" eksikliği de bu. |
| Faz 2b (pazar araştırması + tedarikçi) | yol haritasında yoktu, eklendi | **TAMAM** (Görev 13–20: pazar araştırması, tedarikçi yönetimi, form e-posta akışı, ortak onay sekmesi) |
| Faz 3 (raporlama, otomatik sipariş) | — | **Yapılmadı** (özet uçları var: satin-alma/ozet; raporlama yok) |
| Faz 4 (gerçek kimlik, rol yetki, denetim) | — | **TAMAM** (Görev 10: Bearer token + BCrypt + rol guard + audit log `MUSFAR_AUDIT`) |

**Teknik kararlar tablosundaki değişenler (güncel gerçek):**

| Konu | Başlangıç kararı | Güncel gerçek |
|------|------------------|---------------|
| Kimlik | `X-Kullanici-Id` başlığı (gerçek auth değil) | **Bearer token oturumu + BCrypt** (Görev 10) — `X-Kullanici-Id` kaldırıldı |
| Eşik | 5.000 TL faz 2, config'te | 5.000 TL uygulandı (koddan konfigürasyona geçişi 19b önerilerinde) |
| Durumlar | 6 talep durumu | Talep 6 + form 7 (sadeleştirme adayı) + amir form 3 |
| Kategoriler | 6 değer | Aynı 6 değer + aciliyet (V9) |
| Migration | Flyway (V1) | **V1–V14** uygulandı |
| Test | JUnit ilk kurulum | Backend 107, Playwright 62, Flutter 11 |

**Yeni paralel çizgi (yol haritasında yoktu):** Mobil — Flutter iskeleti (M01)
kuruldu (`mobile/musfar_mobil`); hedef: saha çalışanları için talep açma (kamera),
amir için mobil onay. M02+ görevleri `docs/tasks/M*.md` serisinde.

**Bilinçli ertelenenler (değişmedi):** bildirimler, raporlama, otomatik sipariş,
dosya tarama/antivirüs, çoklu dosya eki.
