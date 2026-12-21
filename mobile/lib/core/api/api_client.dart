import 'dart:io';

import 'package:dio/dio.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:path_provider/path_provider.dart';

/// Cliente HTTP único do app. Tokens ficam no armazenamento seguro do SO.
/// Apps nativos usam Bearer token — sem cookies e sem CSRF (não aplicável).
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

  // Espelho em memória: garante o header na mesma sessão mesmo se o
  // armazenamento seguro do navegador não responder a tempo (Flutter Web).
  static String? _memoryAccess;
  static String? _memoryRefresh;

  ApiClient({Dio? dio, FlutterSecureStorage? storage})
      : _dio = dio ?? Dio(BaseOptions(baseUrl: baseUrl, connectTimeout: const Duration(seconds: 15))),
        _storage = storage ?? const FlutterSecureStorage() {
    _dio.interceptors.add(InterceptorsWrapper(
      onRequest: (options, handler) async {
        final access = _memoryAccess ?? await _storage.read(key: 'access_token');
        if (access != null && access.isNotEmpty) {
          _memoryAccess = access;
          options.headers['Authorization'] = 'Bearer $access';
        }
        handler.next(options);
      },
      onError: (error, handler) async {
        if (error.response?.statusCode == 401
            && !error.requestOptions.path.contains('/auth/mobile-refresh')) {
          try {
            await refresh();
            final opts = error.requestOptions;
            final access = _memoryAccess ?? await _storage.read(key: 'access_token');
            opts.headers['Authorization'] = 'Bearer $access';
            handler.resolve(await _dio.fetch(opts));
            return;
          } catch (_) {
            // mantém o erro original
          }
        }
        handler.next(error);
      },
    ));
  }

  ApiException _exception(DioException error) {
    final data = error.response?.data;
    String message = 'Não foi possível conectar ao servidor';
    String code = 'NETWORK_ERROR';
    if (data is Map<String, dynamic>) {
      final err = data['error'];
      if (err is Map<String, dynamic>) {
        message = err['message']?.toString() ?? message;
        code = err['code']?.toString() ?? code;
      }
    }
    return ApiException(code, message, error.response?.statusCode ?? 0);
  }

  Future<void> _storeTokens(Map<String, dynamic> data) async {
    final access = data['accessToken']?.toString();
    final refresh = data['refreshToken']?.toString();
    if (access != null) {
      _memoryAccess = access;
      await _storage.write(key: 'access_token', value: access);
    }
    if (refresh != null) {
      _memoryRefresh = refresh;
      await _storage.write(key: 'refresh_token', value: refresh);
    }
  }

  Future<T> get<T>(String path, {Map<String, dynamic>? query}) async {
    try {
      return _data<T>(await _dio.get(path, queryParameters: query));
    } on DioException catch (e) {
      throw _exception(e);
    }
  }

  Future<T> post<T>(String path, [Object? body]) async {
    try {
      final response = await _dio.post(path, data: body);
      final data = asMap(response.data is Map<String, dynamic>
          ? (response.data as Map<String, dynamic>)['data']
          : null);
      if (data.containsKey('accessToken')) await _storeTokens(data);
      return _data<T>(response);
    } on DioException catch (e) {
      throw _exception(e);
    }
  }

  Future<T> put<T>(String path, Object body) async {
    try {
      return _data<T>(await _dio.put(path, data: body));
    } on DioException catch (e) {
      throw _exception(e);
    }
  }

  Future<T> delete<T>(String path) async {
    try {
      return _data<T>(await _dio.delete(path));
    } on DioException catch (e) {
      throw _exception(e);
    }
  }

  Future<void> refresh() async {
    final token = _memoryRefresh ?? await _storage.read(key: 'refresh_token');
    if (token == null || token.isEmpty) throw ApiException('NO_REFRESH', 'Sessão expirada', 401);
    _memoryRefresh = token;
    final response = await _dio.post('/auth/mobile-refresh', data: {'refreshToken': token});
    final data = asMap(asMap(response.data)['data']);
    await _storeTokens(data);
  }

  Future<T> upload<T>(String path, List<File> files) async {
    try {
      final form = FormData();
      for (final file in files) {
        form.files.add(MapEntry('file', await MultipartFile.fromFile(file.path,
            filename: file.path.split(Platform.pathSeparator).last)));
      }
      return _data<T>(await _dio.post(path, data: form));
    } on DioException catch (e) {
      throw _exception(e);
    }
  }

  String downloadUrl(String path) => '$baseUrl$path';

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
    final Object? data = body is Map<String, dynamic> ? body['data'] : body;
    if (data == null) return null as T;

    // No Flutter Web o JSON decodificado vira JSArray<dynamic>/LinkedHashMap,
    // e um cast direto `List<dynamic> as List<Map<String, dynamic>>` falha
    // porque listas Dart são invariantes. Normalizamos os elementos antes.
    if (data is List) return asList(data) as T;
    if (data is Map) return asMap(data) as T;
    return data as T;
  }

  Future<void> clearSession() async {
    _memoryAccess = null;
    _memoryRefresh = null;
    await _storage.deleteAll();
  }
}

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

final apiClient = ApiClient();
