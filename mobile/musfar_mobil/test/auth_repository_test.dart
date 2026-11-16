import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:musfar_mobil/features/auth/auth_repository.dart';

import 'support/fake_http_adapter.dart';
import 'support/fake_token_store.dart';

void main() {
  late FakeTokenStore tokenStore;

  setUp(() {
    tokenStore = FakeTokenStore();
  });

  AuthRepository repositoryFor(HttpClientAdapter adapter) {
    final dio = Dio()..httpClientAdapter = adapter;
    return AuthRepository(dio, tokenStore);
  }

  test('başarılı girişte token secure storage a yazılır', () async {
    final repository =
        repositoryFor(FakeHttpAdapter(200, {'token': 'jwt-token'}));

    await repository.login('elif@musfar.local', '1234');

    expect(tokenStore.token, 'jwt-token');
  });

  test('401 cevabında invalidCredentials hatası döner', () async {
    final repository =
        repositoryFor(FakeHttpAdapter(401, {'message': 'hatalı'}));

    await expectLater(
      repository.login('elif', 'yanlıs'),
      throwsA(
        isA<AuthException>()
            .having((e) => e.kind, 'kind', AuthErrorKind.invalidCredentials),
      ),
    );
    expect(tokenStore.token, isNull);
  });

  test('token içermeyen cevapta invalidResponse hatası döner', () async {
    final repository = repositoryFor(FakeHttpAdapter(200, {'message': 'ok'}));

    await expectLater(
      repository.login('elif@musfar.local', '1234'),
      throwsA(
        isA<AuthException>()
            .having((e) => e.kind, 'kind', AuthErrorKind.invalidResponse),
      ),
    );
  });

  test('ağ hatasında network hatası döner', () async {
    final repository = repositoryFor(ThrowingHttpAdapter());

    await expectLater(
      repository.login('elif@musfar.local', '1234'),
      throwsA(
        isA<AuthException>()
            .having((e) => e.kind, 'kind', AuthErrorKind.network),
      ),
    );
  });

  test('5xx cevabında server hatası döner', () async {
    final repository =
        repositoryFor(FakeHttpAdapter(500, {'message': 'hata'}));

    await expectLater(
      repository.login('elif@musfar.local', '1234'),
      throwsA(
        isA<AuthException>().having((e) => e.kind, 'kind', AuthErrorKind.server),
      ),
    );
  });

  test('logout tokenı temizler', () async {
    final repository =
        repositoryFor(FakeHttpAdapter(200, {'token': 'jwt-token'}));
    await repository.login('elif@musfar.local', '1234');
    expect(tokenStore.token, 'jwt-token');

    await repository.logout();

    expect(tokenStore.token, isNull);
  });
}
