# Görev 14 - Tedarikçi Yönetimi ve Pazar Araştırması (Tedarikçi Seçimi)

## Amaç
Satın alma görevlisinin pazar araştırması yapabilmesi için öncelikle sisteme tedarikçi kaydedebilmesini, sektörlerine göre listeleyebilmesini ve onaylanmış bir talep için bu tedarikçilerden uygun olanları seçerek (veya yeni ekleyerek) süreci başlatabilmesini sağlamak.
*(Not: Bu aşamada otomatik online pazar araştırması, web kazıma veya dış API entegrasyonu YAPILMAYACAKTIR. Süreç tamamen manuel kayıt ve seçim üzerinden yürüyecektir.)*

## Bağımlılık
- Görev 05 (Onay/Red) tamamlanmış.
- Görev 09 (Satın alma kuyruğu) tamamlanmış.
- Görev 13'teki (Pazar Araştırması) UI ve akış revize edilecek.

## 1. Veri Modeli (Yeni Migration V10)

### Yeni Tablo: `Tedarikci`
- `id` (UUID / Long, PK)
- `ad` (string, zorunlu)
- `sektor` (string, zorunlu - örn: Kırtasiye, IT, Temizlik, Atölye)
- `yetkiliKisi` (string, nullable)
- `iletisimBilgisi` (string, zorunlu - telefon veya e-posta)
- `aktif` (boolean, default true)
- `olusturulmaTarihi` (datetime)

### İlişki Tablosu: `TalepTedarikci` (Many-to-Many)
- `talep_id` (FK -> Talep)
- `tedarikci_id` (FK -> Tedarikci)
- `teklifIstemeTarihi` (datetime)
*(Not: Görev 13'te planlanan `tedarikciListesi` JSON alanı iptal edilmiş olup, ilişkisel veritabanı yapısına geçilmiştir.)*

## 2. Backend Kapsamı
- **`Tedarikci` Entity, Repository ve Service:** CRUD operasyonları.
- **`TedarikciController`:**
  - `GET /api/tedarikciler` (Listeleme, filtreleme: sektör, arama)
  - `POST /api/tedarikciler` (Yeni tedarikçi ekleme)
  - `PUT /api/tedarikciler/{id}` (Güncelleme)
  - `DELETE /api/tedarikciler/{id}` (Pasife alma / Silme)
- **`TalepController` (Güncelleme):**
  - `POST /api/talepler/{id}/pazar-arastirma-baslat` 
    - *Body:* `{ tedarikciIdList: number[] }`
    - *İşlev:* Seçilen tedarikçileri `TalepTedarikci` tablosuna kaydeder, talep durumunu `TEKLIF_GONDERILDI` yapar ve `SATIN_ALMA_FORMU_OLUSTURULDU` olayını fırlatır.

## 3. Frontend Kapsamı

### A. Tedarikçi Yönetim Sayfası (Yeni Sayfa)
- `frontend/src/pages/TedarikciYonetimi.tsx`
- Sadece `ADMIN` ve `SATIN_ALMA` rollerinin erişimine açık.
- Tablo kolonları: Ad, Sektör, Yetkili Kişi, İletişim, Aktif/Pasif Durumu, İşlemler (Düzenle/Sil).
- "Yeni Tedarikçi Ekle" butonu ve form modalı.

### B. Pazar Araştırması Sayfası Güncellemesi (Görev 13 Revizyonu)
- `frontend/src/pages/SatinAlmaPazarArastirma.tsx`
- "Pazar Araştırmasını Başlat" butonuna tıklandığında **yeni bir Modal** açılmalıdır.
- **Modal İçeriği:**
  - Sektöre göre filtrelenebilen bir tedarikçi listesi.
  - Kullanıcı, o talep için teklif isteyeceği tedarikçileri seçebilmeli (checkbox).
  - Listede olmayan bir tedarikçi gerekliyse modal içinden hızlıca "Yeni Tedarikçi Ekle" yapabilmeli.
  - "Seç ve Başlat" butonuna basıldığında API'ye `tedarikciIdList` gönderilir.
- İşlem başladıktan sonra, talep detayında veya satırında "Hangi tedarikçilere gönderildi?" bilgisi listelenmelidir.

## 4. Kabul Kriterleri (AC)
- **AC-01** Tedarikçiler sisteme kaydedilebilir, sektöre göre listelenebilir ve güncellenebilir.
- **AC-02** Onaylanmış bir talebe "Pazar Araştırması Başlat" denildiğinde, tedarikçi seçim modalı açılır.
- **AC-03** Modal üzerinden mevcut tedarikçiler seçilebilir VEYA yeni tedarikçi eklenebilir.
- **AC-04** Seçim onaylandığında `satinAlmaFormuDurumu = TEKLIF_GONDERILDI` olur ve seçilen tedarikçiler `TalepTedarikci` tablosu ile ilişkilendirilir.
- **AC-05** Backend `mvn test` ve frontend `npm run build` hatasız tamamlanır.
- **AC-06** Arayüz TR/EN destekli ve 375px mobil uyumlu olmalıdır.

## 5. Değişecek / Eklenecek Dosyalar
- `backend/.../db/migration/V10__tedarikci_yonetimi.sql`
- `backend/.../domain/Tedarikci.java` (Yeni)
- `backend/.../domain/TalepTedarikci.java` (Yeni)
- `backend/.../web/TedarikciController.java` (Yeni)
- `backend/.../web/TalepController.java` (Güncelleme)
- `frontend/src/pages/TedarikciYonetimi.tsx` (Yeni)
- `frontend/src/pages/SatinAlmaPazarArastirma.tsx` (Güncelleme)
- `frontend/src/components/TedarikciSecimModal.tsx` (Yeni)
- `frontend/src/App.tsx` (Yeni rota: `/tedarikciler`)
- Dil dosyaları (`tr.json`, `en.json`)

## Notlar
- Mevcut `V9` migration'ı ve Görev 13'te yazılan `tedarikciListesi` JSON alanı iptal edilecek; veri modeli ilişkisel (M2M) yapıya çevrilecektir.
- Kod yorumu eklenmeyecektir.
- Test (tester) aşamasına geçmeden önce manuel olarak UI üzerinden bir tedarikçi ekleyip, talep üzerinden seçme işlemi doğrulanmalıdır.