import 'package:dio/dio.dart';
import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:go_router/go_router.dart';

import 'package:musfar_mobil/core/i18n/generated/app_localizations.dart';
import 'package:musfar_mobil/core/network/api_client.dart';
import 'package:musfar_mobil/features/auth/home_page.dart';
import 'package:musfar_mobil/features/auth/login_page.dart';

import 'support/fake_http_adapter.dart';
import 'support/fake_token_store.dart';

void main() {
  late FakeTokenStore tokenStore;

  setUp(() {
    tokenStore = FakeTokenStore();
  });

  Widget app(FakeHttpAdapter adapter) {
    final dio = Dio()..httpClientAdapter = adapter;
    final router = GoRouter(
      initialLocation: '/login',
      routes: [
        GoRoute(
          path: '/login',
          builder: (context, state) => const LoginPage(),
        ),
        GoRoute(
          path: '/home',
          builder: (context, state) => const HomePage(),
        ),
      ],
    );
    return ProviderScope(
      overrides: [
        dioProvider.overrideWithValue(dio),
        tokenStoreProvider.overrideWithValue(tokenStore),
      ],
      child: MaterialApp.router(
        routerConfig: router,
        localizationsDelegates: const [
          AppLocalizations.delegate,
          GlobalMaterialLocalizations.delegate,
          GlobalWidgetsLocalizations.delegate,
          GlobalCupertinoLocalizations.delegate,
        ],
        supportedLocales: AppLocalizations.supportedLocales,
        locale: const Locale('tr'),
      ),
    );
  }

  testWidgets('Login sayfası görünür ve giriş akışı çalışır', (tester) async {
    await tester.pumpWidget(
      app(FakeHttpAdapter(200, {'token': 'jwt-token'})),
    );
    await tester.pumpAndSettle();

    expect(find.text('Giriş Yap'), findsAtLeastNWidgets(1));
    expect(find.text('E-posta'), findsOneWidget);
    expect(find.text('Şifre'), findsOneWidget);

    await tester.enterText(find.byType(TextFormField).at(0), 'elif@musfar.local');
    await tester.enterText(find.byType(TextFormField).at(1), '1234');
    await tester.tap(find.byType(FilledButton));
    await tester.pumpAndSettle();

    expect(find.text('Giriş başarılı.'), findsOneWidget);
    expect(tokenStore.token, 'jwt-token');
  });

  testWidgets('401 durumunda TR hata mesajı gösterilir', (tester) async {
    await tester.pumpWidget(
      app(FakeHttpAdapter(401, {'message': 'hatalı'})),
    );
    await tester.pumpAndSettle();

    await tester.enterText(find.byType(TextFormField).at(0), 'elif@musfar.local');
    await tester.enterText(find.byType(TextFormField).at(1), 'yanlis');
    await tester.tap(find.byType(FilledButton));
    await tester.pumpAndSettle();

    expect(find.text('Kullanıcı adı veya şifre hatalı.'), findsOneWidget);
    expect(find.text('Giriş başarılı.'), findsNothing);
  });
}
