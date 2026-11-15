import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/network/api_client.dart';
import 'auth_repository.dart';

enum AuthStatus { initial, submitting, authenticated, failure }

class AuthState {
  const AuthState({
    required this.status,
    this.errorKind,
  });

  const AuthState.initial()
      : status = AuthStatus.initial,
        errorKind = null;

  final AuthStatus status;
  final AuthErrorKind? errorKind;
}

class AuthController extends Notifier<AuthState> {
  @override
  AuthState build() {
    _repository = AuthRepository(
      ref.watch(dioProvider),
      ref.watch(tokenStoreProvider),
    );
    return const AuthState.initial();
  }

  late final AuthRepository _repository;

  Future<void> login(String kullaniciAdi, String sifre) async {
    state = const AuthState(status: AuthStatus.submitting);
    try {
      await _repository.login(kullaniciAdi, sifre);
      state = const AuthState(status: AuthStatus.authenticated);
    } on AuthException catch (e) {
      state = AuthState(status: AuthStatus.failure, errorKind: e.kind);
    }
  }

  Future<void> logout() async {
    await _repository.logout();
    state = const AuthState.initial();
  }
}

final authControllerProvider =
    NotifierProvider<AuthController, AuthState>(AuthController.new);
