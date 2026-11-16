import 'package:flutter/foundation.dart';

class AppConfig {
  const AppConfig._();

  static const String _envUrl = String.fromEnvironment('API_BASE_URL');

  static String get apiBaseUrl => _envUrl.isNotEmpty
      ? _envUrl
      : (defaultTargetPlatform == TargetPlatform.android
          ? 'http://10.0.2.2:8081'
          : 'http://localhost:8081');
}
