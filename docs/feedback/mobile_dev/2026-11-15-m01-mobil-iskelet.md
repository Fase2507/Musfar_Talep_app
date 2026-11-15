# M01 — Mobil İskelet Raporu (mobile_dev)

Tarih: 2026-11-15
Görev: `docs/tasks/M01-mobil-iskelet.md`
Proje kökü: `mobile/musfar_mobil` (Flutter 3.44.8 / Dart 3.12.2)

## 1. Yapılanlar

### Klasör şeması

```
lib/
├── main.dart                     # ProviderScope + MaterialApp.router + GoRouter (/login, /home)
├── core/
│   ├── config/app_config.dart    # API base URL (--dart-define=API_BASE_URL, varsayılan http://10.0.2.2:8081)
│   ├── theme/app_theme.dart      # Minimal Material 3 tema (seed 0xFF1E3A5F, OutlineInputBorder input)
│   ├── i18n/
│   │   ├── arb/app_tr.arb        # Şablon (TR)
│   │   ├── arb/app_en.arb        # EN karşılıkları
│   │   └── generated/            # flutter gen-l10n çıktısı (l10n.yaml → output-dir)
│   └── network/
│       ├── token_store.dart      # TokenStore arayüzü + SecureTokenStore (flutter_secure_storage)
│       └── api_client.dart       # dioProvider (baseUrl + timeout) + Bearer token interceptor
└── features/auth/
    ├── auth_repository.dart      # POST /api/auth/login, token yazımı, hata türleri (enum)
    ├── auth_controller.dart      # Riverpod Notifier: initial/submitting/authenticated/failure
    ├── login_page.dart           # Form + hata mesajı (l10n'den) + başarıda context.go('/home')
    └── home_page.dart            # İskelet placeholder: "Giriş başarılı." + Çıkış

test/
├── auth_repository_test.dart     # 6 mock (HttpClientAdapter) tabanlı test
├── auth_controller_test.dart     # 3 Riverpod state testi
├── login_page_test.dart          # 2 widget testi (TR akış + 401 mesajı)
└── support/                      # FakeHttpAdapter / ThrowingHttpAdapter / FakeTokenStore
```

Android: `android/app/src/main/AndroidManifest.xml`'e `INTERNET` izni ve
`android:usesCleartextTraffic="true"` eklendi (emülatörden `http://10.0.2.2:8081`
cleartext erişimi için; üretimde HTTPS/network-security-config konusu M02+ notudur).

### Paketler + gerekçeleri

| Paket | Sürüm | Gerekçe |
|---|---|---|
| `dio` | 5.11.1 | Görev kararına göre ağ katmanı; interceptor ile token eklenmesi, timeout, tek merkezde hata yakalama. |
| `flutter_riverpod` | 3.5.0 | Görev kararına göre state yönetimi (Notifier/NotifierProvider); UI–mantık izolasyonu. |
| `go_router` | 18.1.4 | Deklaratif yönlendirme; login→home geçişi. |
| `flutter_secure_storage` | 11.2.0 | Bearer token'ın Android Keystore tabanlı güvenli saklanması. |
| `flutter_localizations` (sdk) | — | TR/EN material/widget yerelleştirme desteği; gen-l10n ile birlikte i18n iskeleti. |

Sürüm çakışması yok (`pub get` temiz). 16 transitive pakette daha yeni sürüm
mevcut ama mevcut constraint'lerle uyumsuz; iskelet için engel değil.

### i18n

`l10n.yaml` ile `lib/core/i18n/arb/{app_tr,app_en}.arb` →
`lib/core/i18n/generated/`. Şablon TR; EN ikinci dil. Uygulama içinde kod içi
sabit kullanıcı metni bırakılmadı: tüm etiket/buton/hata mesajları
`AppLocalizations` üzerinden; repository'de hata mesajı değil **hata türü**
(`AuthErrorKind`) taşınır, metin UI'da l10n'den seçilir. Fiziksel/otomatik
prova (emülatörde canlı login) yapılmadı; bu kapsamda `ux`/tester provası ve
gerçek backend ile demo hesap provası ayrı tetiklemeye bırakılmıştır (bkz. bölüm 4).

## 2. Doğrulama çıktı özetleri

| Komut | Sonuç | Özet |
|---|---|---|
| `flutter analyze` | PASS | `No issues found!` (0 issue, 29.1 sn) |
| `flutter test` | PASS | `All tests passed!` — 11/11 (6 repo + 3 controller + 2 widget; çevrimdışı, mock tabanlı) |
| `flutter build apk --debug` | PASS | `✓ Built build\app\outputs\flutter-apk\app-debug.apk` (assembleDebug 44.1 sn) |

Kabul kriteri notları: AC-1..AC-5, AC-7..AC-9 sağlandı; AC-6 (demo hesapla canlı
giriş provası) bu turda emülatör prova gerektirdiğinden yalnızca kod/akış
hazırlandığı için yapılır (mock tabanlı testler login→token→yönlendirme akışını
kapsıyor; canlı backend provası emülatör + ayakta backend ile yapılmalı).

## 3. Karşılaşılan sorunlar + çözümler

1. **`flutter build apk --debug` ilk denemede 15 dk'da timeout** — NDK 28.2 ve
   CMake 3.22.1 kurulumu + Gradle dependency indirmesi ilk build'i uzattı.
   Çözüm: komutu daha uzun timeout ile tekrar çalıştırmak; ikinci denemede
   44.1 sn'de tamamlandı (artifacts cache'lendi).
2. **`pub add` sonrası "Building with plugins requires symlink support / Developer Mode" uyarısı** —
   `flutter_secure_storage` plugin'lerinin Windows platform köprüsü içindi;
   Android build ve testleri etkilemedi. Windows masaüstü hedefi M01 kapsamında yok.
3. **Design kararı (hatayı önleme):** `Form.of(context)` state context'i ile
   Form'u bulamayacağı için validasyon `_formKey.currentState!.validate()` ile yapıldı.

## 4. Emülatörde çalıştırma örneği

Ön koşul: Backend host makinede 8081'de ayakta olmalı (`basla.ps1`).

```powershell
cd mobile\musfar_mobil
flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8081
```

- Emülatörde `dart-define` verilmezse varsayılan yine `http://10.0.2.2:8081`'dir
  (`lib/core/config/app_config.dart`).
- Fiziksel cihaz için: `--dart-define=API_BASE_URL=http://<geliştirici-LAN-IP>:8081`
- Demo hesaplar (yalnızca manuel prova; kod içine yazılmadı): elif / zeynep / selin
- Yanlış şifrede TR mesaj ("Kullanıcı adı veya şifre hatalı."), backend erişilemezse
  ("Sunucuya bağlanılamadı.") gösterilir.
- Bu turda canlı emülatör provası yapılmadı (denetlenmedi/prova edilmedi);
  istenirse `ux start 01` ile persona provası tetiklenebilir.

## 5. M02+ için notlar

- 401'de oturum düşürme + go_router redirect (token kontrolü) eklenmeli.
- `dioProvider` interceptor'ı hazır; talep listesi M02'de aynı client'ı kullanır.
