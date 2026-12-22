import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../api/api_client.dart';
import 'google_sign_in_service.dart';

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
      final data = await apiClient.get<Map<String, dynamic>>('/auth/session');
      state = SessionState(user: data, loading: false);
    } catch (_) {
      state = SessionState(loading: false);
    }
  }

  Future<bool> login(String email, String password) async {
    state = state.copyWith(loading: true, error: null);
    try {
      final result = await apiClient.post<Map<String, dynamic>>('/auth/mobile-login', {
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

  Future<bool> googleSignIn() async {
    final idToken = await GoogleSignInService.instance.idToken();
    if (idToken == null || idToken.isEmpty) return false;
    return googleSignInWithToken(idToken);
  }

  /// Envia o id_token recebido do botão do Google (nativo ou Web) ao backend.
  Future<bool> googleSignInWithToken(String idToken) async {
    state = state.copyWith(loading: true, error: null);
    try {
      final result = await apiClient.post<Map<String, dynamic>>('/auth/google', {
        'idToken': idToken,
      });
      final data = asMap(result);
      state = SessionState(user: asMap(data['user']), loading: false);
      return true;
    } on ApiException catch (e) {
      state = SessionState(loading: false, error: e.message);
      return false;
    } catch (_) {
      state = SessionState(loading: false, error: 'Não foi possível entrar com Google');
      return false;
    }
  }

  /// Flutter Web: troca o ticket de uso único recebido do backend pelos tokens.
  Future<bool> googleExchange(String exchangeToken) async {
    state = state.copyWith(loading: true, error: null);
    try {
      final result = await apiClient.post<Map<String, dynamic>>('/auth/google-exchange', {
        'exchangeToken': exchangeToken,
      });
      final data = asMap(result);
      state = SessionState(user: asMap(data['user']), loading: false);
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
      return await login(email, password);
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
