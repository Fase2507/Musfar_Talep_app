# musfar_mobil

Musfar Talep Sistemi mobil istemcisi (Flutter).

## Backend API adresi

`lib/core/config/app_config.dart` platforma göre varsayılan base URL seçer (dart-define yoksa):

- **Android (emülatör):** `http://10.0.2.2:8081` (emülatörün host alias'ı)
- **Windows / diğer non-Android hedefler:** `http://localhost:8081`

Farklı bir adrese bağlanmak için `API_BASE_URL` verin:

```bash
# Windows (host'ta backend)
flutter run -d windows

# Android emülatör
flutter run -d <emulator-id>

# Fiziksel cihaz / LAN / tünel
flutter run -d <device-id> --dart-define=API_BASE_URL=http://<HOST_IP>:8081
```

Not: Backend host'ta `0.0.0.0:8081` üzerinden erişilebilir olmalıdır. Config değişikliği sonrası tam yeniden çalıştırma (`flutter run`) gerekir.

## Geliştirme

```bash
flutter pub get
flutter analyze
flutter test
```
