import 'package:dio/dio.dart';

import '../../core/network/token_store.dart';

enum AuthErrorKind { invalidCredentials, network, server, invalidResponse }

class AuthException implements Exception {
  const AuthException(this.kind);

  final AuthErrorKind kind;
}

class AuthRepository {
  AuthRepository(this._dio, this._tokenStore);

  final Dio _dio;
  final TokenStore _tokenStore;

  Future<void> login(String kullaniciAdi, String sifre) async {
    late final Response<Map<String, dynamic>> response;
    try {
      response = await _dio.post<Map<String, dynamic>>(
        '/api/auth/login',
        data: <String, String>{
          'kullaniciAdi': kullaniciAdi,
          'sifre': sifre,
        },
      );
    } on DioException catch (e) {
      throw AuthException(_kindOf(e));
    }
    final token = response.data?['token'];
    if (token is! String || token.isEmpty) {
      throw const AuthException(AuthErrorKind.invalidResponse);
    }
    await _tokenStore.write(token);
  }

  Future<void> logout() => _tokenStore.clear();

  AuthErrorKind _kindOf(DioException e) {
    final statusCode = e.response?.statusCode;
    if (statusCode == null) return AuthErrorKind.network;
    if (statusCode == 401 || statusCode == 403) {
      return AuthErrorKind.invalidCredentials;
    }
    return AuthErrorKind.server;
  }
}
