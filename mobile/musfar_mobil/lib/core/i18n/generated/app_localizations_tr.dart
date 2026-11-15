// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Turkish (`tr`).
class AppLocalizationsTr extends AppLocalizations {
  AppLocalizationsTr([String locale = 'tr']) : super(locale);

  @override
  String get appTitle => 'Musfar Talep Sistemi';

  @override
  String get loginTitle => 'Giriş Yap';

  @override
  String get loginUsernameLabel => 'Kullanıcı Adı';

  @override
  String get loginPasswordLabel => 'Şifre';

  @override
  String get loginSubmit => 'Giriş Yap';

  @override
  String get loginErrorInvalidCredentials => 'Kullanıcı adı veya şifre hatalı.';

  @override
  String get loginErrorNetwork => 'Sunucuya bağlanılamadı.';

  @override
  String get loginErrorServer => 'Sunucuda bir hata oluştu.';

  @override
  String get loginErrorUnexpected => 'Beklenmeyen bir hata oluştu.';

  @override
  String get homeTitle => 'Ana Sayfa';

  @override
  String get homeWelcome => 'Giriş başarılı.';

  @override
  String get logout => 'Çıkış Yap';
}
