# Görev M01: Musfar Mobil Uygulaması (Flutter) İskelet Kurulumu

> Bu dosya `docs/mobil_review.md` içeriğinin son halidir; mobil görev serisi
> **M** önekiyle numaralanır (M01, M02, ...). Web görevleri NN serisini kullanmaya
> devam eder.

## Bağlam ve Mevcut Durum

Musfar Otomotiv A.Ş. için şirket içi talep → onay → satın alma web sistemi
çalışır durumda. Backend (Spring Boot 3.3.5, MySQL, REST API) stabil:
81/81 test PASS. Kimlik doğrulama Bearer token ile yapılır
(`POST /api/auth/login` → `{ token }`).

Şimdi bu sistemin **mobil uygulamasını** sıfırdan geliştiriyoruz. Kullanıcılar
saha çalışanları, servis yetkilileri ve hareket halindeki yöneticiler; hız,
akıcılık ve kamera/dosya entegrasyonu kritik.

## Ortam Durumu (doğrulandı — 2026-11-15, `flutter doctor`)

- Flutter 3.44.8 stable, Dart 3.12.2 → sorun yok
- Android SDK 36.1.0, lisanslar kabul edilmiş, emulator 36.4.9 mevcut
- JDK 21 (Android Studio bundled)
- **Platform stratejisi: Android önce.** Windows makinede iOS derlenemez;
  iOS (iPhone hedefi) sonraki fazda macOS/CI ile ele alınır.

## Proje Konumu

- Flutter projesi `mobile/musfar_mobil` adıyla oluşturulur
  (`flutter create mobile/musfar_mobil`).
- `mobile/` dışındaki hiçbir dizine (backend, frontend) dokunulmaz.

## Faz 1 (MVP) Mobil Kapsam — sıradaki görevler için çerçeve

1. Kimlik doğrulama: `POST /api/auth/login` → Bearer token, güvenli saklama
   (`flutter_secure_storage`).
2. Talep listesi ve filtreleme: role göre kart (Card) tasarımıyla listeleme.
3. Yeni talep açma: kamera/galeri ile fotoğraf (multipart, max 5 MB).
4. Talep detayı ve onay/red: swipe veya butonlarla, gerekçeli.
5. Satın Alma Formu PDF görüntüleme: **backend PDF üretimine bağlıdır**
   (bkz. Bağımlılık notu).

## Bağımlılık notu (M05 PDF)

Web tarafında PDF `window.print()` ile çözülmüş durumda; mobilde tarayıcı
yok. PDF görüntüleme görevi (M05) ancak backend gerçek PDF dosyası üretince
yapılabilir (ör. OpenPDF ile `GET /talepler/{id}/satinalma-formu.pdf`).
Bu backend işi, web görev 13 kapsamında dev'e devredilecektir. M01'i etkilemez.

## Mimari ve Geliştirme Beklentileri

- **State management: Riverpod (karar).** UI ve iş mantığı kesin çizgilerle
  ayrılır. (BLoC ile görev yönergesinde başka karar verilmedikçe Riverpod.)
- **Ağ katmanı: `Dio`** — interceptor ile token ekleme, 401'de login ekranına
  dönüş, tek merkezde hata yönetimi.
- **Yönlendirme: `go_router`.**
- **Temiz mimari:** `lib/core/` (network, config, theme, i18n) ve
  `lib/features/` (auth, talepler, ... şeklinde feature klasörleri).
- **Çoklu dil:** Flutter yerelleştirmesi (`.arb`), TR + EN. Web tarafındaki
  `frontend/src/locales/{tr,en}.json` anahtarlarıyla **anlamsal olarak uyumlu**
  olmalı; iki kaynağın sapması teknik borç olarak izlenir.
- **Base URL yapılandırması:** `--dart-define` ile verilir.
  - Android emülatör: `http://10.0.2.2:8081` (host makinenin 8081'i)
  - Fiziksel cihaz: geliştirici makinesinin LAN IP'si (ör. `http://192.168.x.x:8081`)
  - `localhost:8081` cihaz üzerinde çalışmaz; buna dair konfig varsayılanı
    emülatör değeri olmalı.
- **Backend erişimi:** Backend Docker'da 8081'de dinler (host). CORS native
  uygulamayı etkilemez.

## Kabul Kriterleri (M01)

1. [ ] `flutter create` ile `mobile/musfar_mobil` projesi sıfırdan oluşturulmuş;
       `mobile/musfar_mobil/.gitignore` Flutter varsayılanı ile build/artifact
       dosyalarını dışlıyor.
2. [ ] Klasör yapısı kurulmuş: `lib/core/` ve `lib/features/` (ör. `lib/features/auth/`).
3. [ ] `pubspec.yaml`'a temel paketler eklenmiş: `dio`, `flutter_riverpod`,
       `go_router`, `flutter_secure_storage`. Eklenen her paketin gerekçesi
       raporda yazılı; sürüm çakışması yok.
4. [ ] API base URL (`--dart-define=API_BASE_URL=...`), tema ve i18n (tr/en)
       konfigürasyonları iskelet olarak kurulmuş.
5. [ ] Test amaçlı çalışan bir **Login ekranı** çizilmiş; gerçek backend'e
       karşı `POST /api/auth/login` çağrısı çalışıyor, token
       `flutter_secure_storage`'a yazılıyor, 401/hata durumunda TR/EN
       mesaj gösteriliyor.
6. [ ] Demo hesaplarla giriş doğrulanır (şifre `1234`; ör. elif, zeynep, selin).
       Sır/parola kodun içine yazılmaz.
7. [ ] `flutter analyze` hatasız (0 issue).
8. [ ] `flutter test` PASS.
9. [ ] `flutter build apk --debug` başarılı.

## Doğrulama Komutları

```bash
flutter analyze
flutter test
flutter build apk --debug
```

Android emülatörde manuel prova: `flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8081`
(backend'in host makinede 8081'de ayakta olması gerekir — `basla.ps1`).

## Rapor

Tamamlandığında rapor `docs/feedback/mobile_dev/` altına yazılır:
- Tercih edilen mimari (klasör şeması), eklenen paketler + gerekçeleri,
  karşılaşılan sorunlar, `flutter doctor`/analyze/test/build çıktı özetleri.
