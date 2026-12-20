import 'dart:convert';
import 'dart:io';

import 'package:dio/dio.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:path_provider/path_provider.dart';

/// Cliente HTTP único do app. Tokens ficam no armazenamento seguro do SO.
/// O backend usa cookies HttpOnly; no mobile guardamos os valores e enviamos o header Cookie.
class ApiException implements Exception {
  final String code;
  final String message;
  final int status;

  ApiException(this.code, this.message, this.status);

  @override
  String toString() => message;
}

class ApiClient {
  static const String baseUrl = String.fromEnvironment(
    'API_BASE',
    defaultValue: 'http://10.0.2.2:8081/api/v1',
  );

  final Dio _dio;
  final FlutterSecureStorage _storage;

  ApiClient({Dio? dio, FlutterSecureStorage? storage})
      : _dio = dio ?? Dio(BaseOptions(baseUrl: baseUrl, connectTimeout: const Duration(seconds: 15))),
        _storage = storage ?? const FlutterSecureStorage() {
    _dio.interceptors.add(InterceptorsWrapper(
      onRequest: (options, handler) async {
        final cookie = await _cookieHeader();
        if (cookie.isNotEmpty) options.headers['Cookie'] = cookie;
        final csrf = await _storage.read(key: 'csrf_token');
        final method = options.method.toUpperCase();
        if (csrf != null && ['POST', 'PUT', 'PATCH', 'DELETE'].contains(method)) {
          options.headers['X-CSRF-Token'] = csrf;
        }
        handler.next(options);
      },
      onError: (error, handler) async {
        if (error.response?.statusCode == 401 &&
            !error.requestOptions.path.contains('/auth/refresh')) {
          try {
            await refresh();
            final opts = error.requestOptions;
            final cookie = await _cookieHeader();
            opts.headers['Cookie'] = cookie;
            final response = await _dio.fetch(opts);
            handler.resolve(response);
            return;
          } catch (_) {
            // mantém o erro original
          }
        }
        handler.next(error);
      },
    ));
  }

  Future<String> _cookieHeader() async {
    final access = await _storage.read(key: 'access_token');
    final refresh = await _storage.read(key: 'refresh_token');
    final csrf = await _storage.read(key: 'csrf_token');
    final parts = <String>[];
    if (access != null) parts.add('access_token=$access');
    if (refresh != null) parts.add('refresh_token=$refresh');
    if (csrf != null) parts.add('csrf_token=$csrf');
    return parts.join('; ');
  }

  Future<void> _storeCookies(Response response) async {
    final headers = response.headers['set-cookie'];
    if (headers == null) return;
    for (final raw in headers) {
      final first = raw.split(';').first;
      final index = first.indexOf('=');
      if (index < 0) continue;
      final key = first.substring(0, index).trim();
      final value = first.substring(index + 1).trim();
      if (key == 'access_token' || key == 'refresh_token' || key == 'csrf_token') {
        if (value.isEmpty) {
          await _storage.delete(key: key);
        } else {
          await _storage.write(key: key, value: value);
        }
      }
    }
  }

  ApiException _exception(DioException error) {
    final data = error.response?.data;
    String message = 'Não foi possível conectar ao servidor';
    String code = 'NETWORK_ERROR';
    int status = 0;
    if (data is Map<String, dynamic>) {
      final err = data['error'];
      if (err is Map<String, dynamic>) {
        message = err['message']?.toString() ?? message;
        code = err['code']?.toString() ?? code;
      }
    }
    status = error.response?.statusCode ?? 0;
    return ApiException(code, message, status);
  }

  Future<T> get<T>(String path, {Map<String, dynamic>? query}) async {
    try {
      final response = await _dio.get(path, queryParameters: query);
      return _data<T>(response);
    } on DioException catch (e) {
      throw _exception(e);
    }
  }

  Future<T> post<T>(String path, [Object? body]) async {
    try {
      final response = await _dio.post(path, data: body);
      await _storeCookies(response);
      return _data<T>(response);
    } on DioException catch (e) {
      throw _exception(e);
    }
  }

  Future<T> put<T>(String path, Object body) async {
    try {
      final response = await _dio.put(path, data: body);
      await _storeCookies(response);
      return _data<T>(response);
    } on DioException catch (e) {
      throw _exception(e);
    }
  }

  Future<T> delete<T>(String path) async {
    try {
      final response = await _dio.delete(path);
      await _storeCookies(response);
      return _data<T>(response);
    } on DioException catch (e) {
      throw _exception(e);
    }
  }

  Future<void> bootstrapCsrf() async {
    try {
      final response = await _dio.get('/auth/csrf');
      await _storeCookies(response);
    } on DioException catch (_) {
      // segue sem CSRF; chamadas seguintes poderão falhar com erro claro
    }
  }

  Future<void> refresh() async {
    final response = await _dio.post('/auth/refresh');
    await _storeCookies(response);
  }

  Future<T> upload<T>(String path, List<File> files) async {
    try {
      final form = FormData();
      for (final file in files) {
        form.files.add(MapEntry('file', await MultipartFile.fromFile(file.path,
            filename: file.path.split(Platform.pathSeparator).last)));
      }
      final response = await _dio.post(path, data: form);
      return _data<T>(response);
    } on DioException catch (e) {
      throw _exception(e);
    }
  }

  String downloadUrl(String path) => '$baseUrl$path';

  /// Baixa um arquivo autenticado para o diretório temporário e devolve o caminho local.
  Future<String> download(String path, String fileName) async {
    try {
      final dir = await getTemporaryDirectory();
      final target = '${dir.path}/${fileName.replaceAll(RegExp(r'[\\/:*?"<>|]'), '_')}';
      await _dio.download(path, target);
      return target;
    } on DioException catch (e) {
      throw _exception(e);
    }
  }

  T _data<T>(Response response) {
    final body = response.data;
    if (body is Map<String, dynamic>) {
      final data = body['data'];
      if (data == null) return null as T;
      if (data is T) return data;
      return data as T;
    }
    return body as T;
  }

  Future<void> clearSession() async {
    await _storage.deleteAll();
  }

  Future<String?> csrf() => _storage.read(key: 'csrf_token');
}

final apiClient = ApiClient();

String decimalToBRL(String value) {
  final parsed = double.tryParse(value) ?? 0.0;
  return 'R\$ ${parsed.toStringAsFixed(2)}';
}

Map<String, dynamic> asMap(Object? value) {
  if (value is Map<String, dynamic>) return value;
  if (value is Map) return Map<String, dynamic>.from(value);
  return <String, dynamic>{};
}

List<Map<String, dynamic>> asList(Object? value) {
  if (value is List) {
    return value.map((e) => e is Map<String, dynamic>
        ? e
        : e is Map
            ? Map<String, dynamic>.from(e)
            : <String, dynamic>{}).toList();
  }
  return <Map<String, dynamic>>[];
}

String str(Map<String, dynamic> map, String key) => map[key]?.toString() ?? '';
