import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../api/api_client.dart';

class SessionState {
  final Map<String, dynamic>? user;
  final bool loading;
  final String? error;

  SessionState({this.user, this.loading = false, this.error});

  SessionState copyWith({Map<String, dynamic>? user, bool? loading, String? error}) {
    return SessionState(user: user ?? this.user, loading: loading ?? this.loading, error: error);
  }
}

class SessionController extends Notifier<SessionState> {
  @override
  SessionState build() => SessionState(loading: true);

  Future<void> initialize() async {
    try {
      await apiClient.bootstrapCsrf();
      final data = await apiClient.get<Map<String, dynamic>>('/auth/session');
      state = SessionState(user: data, loading: false);
    } catch (_) {
      state = SessionState(loading: false);
    }
  }

  Future<bool> login(String email, String password) async {
    state = state.copyWith(loading: true, error: null);
    try {
      final result = await apiClient.post<Map<String, dynamic>>('/auth/login', {
        'email': email,
        'password': password,
      });
      final data = asMap(result);
      final user = asMap(data['user']);
      state = SessionState(user: user, loading: false);
      return true;
    } on ApiException catch (e) {
      state = SessionState(loading: false, error: e.message);
      return false;
    }
  }

  Future<bool> register(String name, String email, String password) async {
    state = state.copyWith(loading: true, error: null);
    try {
      await apiClient.post('/auth/register', {
        'name': name,
        'email': email,
        'password': password,
        'taxRegime': 'MEI',
      });
      return login(email, password);
    } on ApiException catch (e) {
      state = SessionState(loading: false, error: e.message);
      return false;
    }
  }

  Future<void> logout() async {
    try {
      await apiClient.post('/auth/logout');
    } catch (_) {
      // limpa mesmo se a rede falhar
    }
    await apiClient.clearSession();
    state = SessionState(loading: false);
  }
}

final sessionProvider = NotifierProvider<SessionController, SessionState>(SessionController.new);
