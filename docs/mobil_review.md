# Görev M01: Musfar Mobil Uygulaması (Flutter) Başlangıç ve İskelet Kurulumu

## Bağlam ve Mevcut Durum

Merhaba Mobile Dev Ajanı, ekibe hoş geldin.

Şu anda **Musfar Otomotiv A.Ş.** (kurgusal prova ortamı) için şirket içi satın alma, talep, onay ve pazar araştırması süreçlerini dijitalleştiren bir web sistemimiz mevcut. 
Sistemimizin backend kısmı (Spring Boot 3.3.5, MySQL, REST API) tamamen hazır ve çalışır durumdadır. JWT Bearer Token ile yetkilendirme yapılmaktadır.

Şimdi bu web sisteminin **mobil uygulamasını** sıfırdan geliştireceğiz. Kullanıcılarımız saha çalışanları, servis yetkilileri ve sık sık hareket halinde olan yöneticiler olduğu için; uygulamanın hızlı, akıcı ve kamera/dosya gibi donanım özelliklerine tam entegre olması kritik önem taşıyor.

**Kullanılacak Teknoloji:** Flutter (Dart). Hem iOS hem Android'de tek kod tabanıyla "pixel-perfect" ve yüksek performanslı bir çıktı bekliyoruz.

## Mobil Kapsam (Faz 1 - MVP)

Uygulamanın ilk aşamada şu temel senaryoları desteklemesi gerekmektedir:

1. **Kimlik Doğrulama:** `POST /api/auth/login` üzerinden Bearer token alınması ve cihazda güvenli saklanması (ör. `flutter_secure_storage`).
2. **Talep Listesi ve Filtreleme:** Kullanıcının rolüne göre atanan/kendi açtığı talepleri kart (Card) tasarımıyla listelemesi.
3. **Yeni Talep Açma (Kamera Entegrasyonu):** Sahadaki bir çalışanın (örneğin biten bir malzemenin) fotoğrafını çekerek/galeriden seçerek 30 saniye içinde yeni talep açabilmesi. (Multipart request)
4. **Talep Detayı ve Onay/Red:** Yöneticilerin (Birim Amiri) yoldayken bile talepleri görüp, kaydırma (swipe) veya basit butonlarla onay/red (gerekçeli) verebilmesi.
5. **Satın Alma PDF Görüntüleme:** Satın Alma süreçleri sonucunda oluşan "Pazar Araştırması ve Satın Alma Formu" PDF'lerinin cihazda açılabilmesi.

## Mimari ve Geliştirme Beklentileri

* **State Management:** Riverpod veya BLoC kullanmalısın. Projenin ölçeklenebilir olması için state ve UI mantığını birbirinden kesin çizgilerle ayırmalısın.
* **Ağ Katmanı (Network):** API çağrıları ve interceptor yönetimi (Token ekleme, 401 durumunda log out, hata yönetimi) için `Dio` paketini kullanmanı tavsiye ediyoruz.
* **Çoklu Dil (i18n):** Uygulama TR ve EN dillerini desteklemeli. Flutter'ın yerleşik localization yeteneklerini veya `easy_localization` kullanabilirsin.
* **Temiz Kod / Clean Architecture:** Modeller (DTO), Servisler, View/Widget katmanları belirli bir klasör yapısında (ör. `lib/features/...` veya `lib/core/...`) organize edilmelidir.
* **Responsive ve Native Hissiyat:** iPhone (iOS) cihazlar hedeflendiği için kaydırma geçişleri, bottom sheet kullanımları ve klavye davranışları (ör. `SafeArea`) işletim sisteminin doğal akışına uygun olmalıdır.

## Kabul Kriterleri (İlk Adım İçin)

Aşağıdaki adımları tamamlayarak projeyi başlat ve rapor ver:

1. [ ] Flutter projesinin (`musfar_mobil` adıyla) sıfırdan oluşturulması.
2. [ ] Temel klasör yapısının (core, features, shared vb.) kurulması.
3. [ ] Gerekli temel paketlerin (`dio`, `flutter_riverpod`, `go_router` veya `auto_route`, `flutter_secure_storage`) `pubspec.yaml` dosyasına eklenmesi.
4. [ ] API base URL, tema ve i18n konfigürasyonlarının iskelet olarak ayarlanması.
5. [ ] Sadece test amaçlı çalışan basit bir "Login" arayüzü çizilip ağ katmanının test edilmesi.

Bağımlılıkları ve temel yapıyı kurduktan sonra süreci, karşılaştığın sorunları ve tercih ettiğin state-management mimarisini kısa bir raporla bildir. Başarılar!