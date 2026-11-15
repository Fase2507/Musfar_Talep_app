import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:musfar_mobil/core/network/api_client.dart';
import 'package:musfar_mobil/features/auth/auth_controller.dart';
import 'package:musfar_mobil/features/auth/auth_repository.dart';

import 'support/fake_http_adapter.dart';
import 'support/fake_token_store.dart';

void main() {
  late FakeTokenStore tokenStore;

  setUp(() {
    tokenStore = FakeTokenStore();
  });

  ProviderContainer containerFor(FakeHttpAdapter adapter) {
    final dio = Dio()..httpClientAdapter = adapter;
    final container = ProviderContainer(
      overrides: [
        dioProvider.overrideWithValue(dio),
        tokenStoreProvider.overrideWithValue(tokenStore),
      ],
    );
    addTearDown(container.dispose);
    return container;
  }

  test('giriş başarılıysa state authenticated olur', () async {
    final container =
        containerFor(FakeHttpAdapter(200, {'token': 'jwt-token'}));

    await container
        .read(authControllerProvider.notifier)
        .login('elif', '1234');

    expect(container.read(authControllerProvider).status,
        AuthStatus.authenticated);
    expect(tokenStore.token, 'jwt-token');
  });

  test('giriş başarısızsa state failure olur', () async {
    final container = containerFor(FakeHttpAdapter(401, {'message': 'x'}));

    await container
        .read(authControllerProvider.notifier)
        .login('elif', 'yanlıs');

    final state = container.read(authControllerProvider);
    expect(state.status, AuthStatus.failure);
    expect(state.errorKind, AuthErrorKind.invalidCredentials);
    expect(tokenStore.token, isNull);
  });

  test('logout sonrası state initial olur', () async {
    final container =
        containerFor(FakeHttpAdapter(200, {'token': 'jwt-token'}));
    final controller = container.read(authControllerProvider.notifier);

    await controller.login('elif', '1234');
    await controller.logout();

    expect(container.read(authControllerProvider).status, AuthStatus.initial);
    expect(tokenStore.token, isNull);
  });
}
