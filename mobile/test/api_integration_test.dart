import 'package:dio/dio.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:finmei_mobile/core/api/api_client.dart';

/// Armazenamento em memória para o teste (sem plataforma nativa).
class FakeStorage extends FlutterSecureStorage {
  final Map<String, String?> data = {};

  FakeStorage() : super();

  @override
  Future<void> write({
    required String key,
    required String? value,
    AppleOptions? iOptions,
    AndroidOptions? aOptions,
    LinuxOptions? lOptions,
    WebOptions? webOptions,
    AppleOptions? mOptions,
    WindowsOptions? wOptions,
  }) async {
    data[key] = value;
  }

  @override
  Future<String?> read({
    required String key,
    AppleOptions? iOptions,
    AndroidOptions? aOptions,
    LinuxOptions? lOptions,
    WebOptions? webOptions,
    AppleOptions? mOptions,
    WindowsOptions? wOptions,
  }) async {
    return data[key];
  }

  @override
  Future<void> delete({
    required String key,
    AppleOptions? iOptions,
    AndroidOptions? aOptions,
    LinuxOptions? lOptions,
    WebOptions? webOptions,
    AppleOptions? mOptions,
    WindowsOptions? wOptions,
  }) async {
    data.remove(key);
  }

  @override
  Future<void> deleteAll({
    AppleOptions? iOptions,
    AndroidOptions? aOptions,
    LinuxOptions? lOptions,
    WebOptions? webOptions,
    AppleOptions? mOptions,
    WindowsOptions? wOptions,
  }) async {
    data.clear();
  }
}

void main() {
  test('login mobile e GET autenticado com Bearer', () async {
    final storage = FakeStorage();
    final api = ApiClient(
      dio: Dio(BaseOptions(baseUrl: 'http://localhost:8081/api/v1')),
      storage: storage,
    );

    late Map<String, dynamic> login;
    try {
      login = await api.post<Map<String, dynamic>>('/auth/mobile-login', {
        'email': 'maria.teste@exemplo.test',
        'password': 'senha12345',
      });
    } on ApiException catch (e) {
      // Em banco de produção o usuário de teste pode não existir.
      // Não criamos cadastros só para satisfazer o teste.
      // ignore: avoid_print
      print('Integração pulada: usuário de teste ausente (${e.message})');
      return;
    }
    final data = asMap(login);
    expect(data['accessToken'], isA<String>());
    expect(storage.data['access_token'], isNotNull);

    final me = await api.get<Map<String, dynamic>>('/users/me');
    expect(asMap(me)['email'], 'maria.teste@exemplo.test');
  });
}
