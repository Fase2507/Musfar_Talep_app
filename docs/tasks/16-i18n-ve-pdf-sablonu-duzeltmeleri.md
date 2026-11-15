# Görev 16 - i18n Karakter Düzeltmeleri ve Resmi PDF Satın Alma Formu

## Amaç
Tester bulgularına ve kullanıcı geri bildirimine göre: (1) TR/EN arayüz ve mesajlardaki Türkçe karakter bozulmalarını (mojibake) gidermek, (2) satın alma formu PDF çıktısını karşı kuruma gönderilecek resmi ve estetik bir belgeye dönüştürmek.

## Kaynaklar
- `docs/feedback/tester/2026-11-15-gorev15.md`
- Kullanıcı notu: "i18n hataları var bazı karakterlerde bozulma var, ayrıca pdf şablonu daha resmi ve estetik olmalı bu formu karşı kuruma gönderilecek olarak farz et ve fiyat, miktar, firma ve yetkili isimleri vs yer alsın"

## Kapsam ve düzeltmeler

### 1. [YÜKSEK] i18n / karakter bozulmaları (mojibake)
- `frontend/src/locales/tr.json` ve `frontend/src/locales/en.json` dosyalarında bozuk Türkçe karakterleri düzelt (UTF-8). Özellikle pazar araştırması (`satinAlmaPazarArastirma`), tedarikçi yönetimi/seçimi (`tedarikciYonetimi`, `tedarikciSecim`), menü, genel etiketler, hata/bildirim ve form metinleri.
- Backend tarafında `messages.properties`, `messages_tr.properties`, `messages_en.properties` ve ilgili hata kodu/metinlerinde (örn. pazar araştırmasıyla ilgili anahtarlar) bozuk karakter varsa düzelt.
- UI'da ve PDF ile ilgili kullanıcıya görünen metinlerde ı, İ, ş, Ş, ğ, Ğ, ü, Ü, ö, Ö, ç, Ç doğru görünmeli.
- Kod içinde sabit kullanıcı metni ekleme; metinler locale/message kaynaklarından gelmeli.

### 2. [YÜKSEK] Resmi ve estetik PDF satın alma formu şablonu
- "PDF indir" çıktısı karşı kuruma gönderilebilecek resmi bir form niteliğinde olmalı (daha düzenli, estetik, kurumsal görünüm).
- `backend/.../service/TalepService.java` içindeki PDF üretim mantığı (`pdfYaz` / `satinAlmaFormuPdfOlustur` vb.) ve gerekirse ilgili servis/dto akışını güncelle.
- Formda yer alması gereken/gösterilmesi iyileştirilecek bilgiler (mevcut veriye göre mümkün olanlar):
  - Belge başlığı ve kurumsal/form kimliği (örn. "Satın Alma / Teklif Değerlendirme Formu" benzeri, tarih/no alanları)
  - Talep bilgileri: talep no, başlık, açıklama, birim, kategori, talep eden, oluşturma tarihi, aciliyet/miktar/tahmini tutar (varsa)
  - Tedarikçi/firma bilgileri: firma adı, iletişim, yetkili kişi/yetkili isim (tedarikçi kaydından)
  - Teklif bilgileri: fiyat/teklif tutarı, miktar (ilgiliyse talep miktarı), teslim süresi, teklif notu
  - Onay/durum bilgileri: form durumu, amir onay tarihi/notu (varsa)
  - İmza/onay alanları (karşı kurum ve/veya dahili onay için boş imza satırları/ünvan alanları)
- PDF'de Türkçe karakterler doğru görüntülenmeli (uygun font/encoding; bozuk karakter çıkmamalı).
- Tablo/çerçeve veya düzenli blok yerleşimi ile okunabilirlik artırılmalı.
- Mevcut indirme akışı (blob, Content-Disposition) ve backend endpoint davranışı korunmalı/uyumlu olmalı.

### 3. [ORTA] Tedarikçi ekleme sonrası liste tutarlılığı
- Modal içi "Yeni Tedarikçi Ekle" ve `/tedarikciler` yönetim sayfasında kayıt sonrası listenin güvenilir şekilde güncellenmesini sağla (gerekirse sunucudan yeniden çekme). Başarı/hata kullanıcıya net gösterilmeli.

### 4. [DÜŞÜK] Mesaj anahtarı/encoding tutarlılığı
- Pazar araştırmasıyla ilgili hata kodu/mesaj anahtarlarında bozuk karakter varsa düzelt; kullanıcıya görünen mesajlar locale/message dosyalarından doğru gelsin.

## Bağımlılık
- Görev 15 tamamlandı (PDF indirme blob akışı, modal UI, durum geçişi düzeltmeleri mevcut).

## Teknik kurallar (dev.md / AGENTS)
- Kod yorumu ekleme.
- Yeni Flyway migration sadece şema değişikliği gerekirse; mevcut migration'ları değiştirme.
- `.env` / sırlar commit edilmez, rapora yazılmaz.
- Seed/demo veri korunur.
- TR/EN i18n, 375px mobil.
- `mvn -f backend -q -DskipTests package`, `mvn -f backend test`, `npm --prefix frontend run build` hatasız olmalı (mevcut 89+ test bozulmamalı).

## Kabul kriterleri (AC)
- **AC-1** `tr.json` ve `en.json` (ve ilgili backend message dosyaları) Türkçe karakterlerde mojibake içermeyecek şekilde düzeltilmiştir; pazar araştırması/tedarikçi/menü/bildirim metinleri doğru görünür.
- **AC-2** PDF çıktısı resmi ve estetik bir form düzenindedir (karşı kuruma gönderilebilir görünüm).
- **AC-3** PDF içinde fiyat, miktar (varsa), firma/tedarikçi adı ve yetkili isimleri ile teklif/talep temel bilgileri yer alır; imza/onay alanları bulunur.
- **AC-4** PDF'de Türkçe karakterler bozulmadan görüntülenir.
- **AC-5** Tedarikçi ekleme sonrası liste/modal görünümü tutarlı güncellenir; hata/başarı geri bildirimi net.
- **AC-6** `mvn test` 89+/89+ PASS, `mvn package` ve `npm run build` hatasız.

## Doğrulama komutları
```powershell
mvn -f backend -q -DskipTests package
mvn -f backend test
npm --prefix frontend run build
```

## Rapor formatı (sonunda)
```
TAMAM / KISMİ / BLOKE
Değişen dosyalar:
Çalıştırılan komutlar + sonuç:
Kök neden / düzeltme özeti (madde madde):
Riskler / notlar:
```