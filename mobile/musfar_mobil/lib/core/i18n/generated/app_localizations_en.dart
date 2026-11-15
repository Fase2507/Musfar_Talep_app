// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for English (`en`).
class AppLocalizationsEn extends AppLocalizations {
  AppLocalizationsEn([String locale = 'en']) : super(locale);

  @override
  String get appTitle => 'Musfar Demand System';

  @override
  String get loginTitle => 'Sign In';

  @override
  String get loginUsernameLabel => 'Username';

  @override
  String get loginPasswordLabel => 'Password';

  @override
  String get loginSubmit => 'Sign In';

  @override
  String get loginErrorInvalidCredentials => 'Invalid username or password.';

  @override
  String get loginErrorNetwork => 'Could not reach the server.';

  @override
  String get loginErrorServer => 'A server error occurred.';

  @override
  String get loginErrorUnexpected => 'An unexpected error occurred.';

  @override
  String get homeTitle => 'Home';

  @override
  String get homeWelcome => 'Login successful.';

  @override
  String get logout => 'Log Out';
}
