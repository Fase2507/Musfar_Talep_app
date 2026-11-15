import 'package:flutter_test/flutter_test.dart';

import 'package:musfar_mobil/core/network/token_store.dart';

class FakeTokenStore implements TokenStore {
  String? token;

  @override
  Future<String?> read() async => token;

  @override
  Future<void> write(String value) async {
    token = value;
  }

  @override
  Future<void> clear() async {
    token = null;
  }
}
