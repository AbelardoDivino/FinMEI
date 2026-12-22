import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:google_sign_in/google_sign_in.dart';

/// Login com Google para Android/iOS e Flutter Web.
/// No Web o botão é renderizado pelo próprio SDK (ver google_sign_in_web_button.dart).
class GoogleSignInService {
  GoogleSignInService._();

  static final GoogleSignInService instance = GoogleSignInService._();

  /// Cliente OAuth do tipo Android (pacote + SHA-1 cadastrados no console).
  static const String androidClientId = String.fromEnvironment(
    'GOOGLE_ANDROID_CLIENT_ID',
    defaultValue:
        '294242701081-7gtd5k82nebe4eb7de6888go7sqae60u.apps.googleusercontent.com',
  );

  /// Cliente Web: é o audience (aud) do id_token validado no backend.
  static const String serverClientId = String.fromEnvironment(
    'GOOGLE_SERVER_CLIENT_ID',
    defaultValue:
        '442859075192-im3rufihri5rfgl8kqa3gjf8mpmpu2ql.apps.googleusercontent.com',
  );

  Future<void>? _initializing;
  StreamSubscription<GoogleSignInAuthenticationEvent>? _webSubscription;
  void Function(String idToken)? _webTokenListener;

  Future<void> _ensureInitialized() {
    return _initializing ??= GoogleSignIn.instance.initialize(
      clientId: kIsWeb ? serverClientId : androidClientId,
      serverClientId: kIsWeb ? null : serverClientId,
    );
  }

  /// Retorna o id_token assinado pelo Google (somente nativo).
  Future<String?> idToken() async {
    if (kIsWeb) return null;
    await _ensureInitialized();
    final account = await GoogleSignIn.instance.authenticate();
    return account.authentication.idToken;
  }

  /// No Web o botão do SDK dispara um evento; repassamos o id_token ao caller.
  void listenWebTokens(void Function(String idToken) onToken) {
    _webTokenListener = onToken;
    if (_webSubscription != null) return;
    unawaited(_ensureInitialized().then((_) {
      _webSubscription = GoogleSignIn.instance.authenticationEvents.listen((event) {
        if (event case GoogleSignInAuthenticationEventSignIn(:final user)) {
          final token = user.authentication.idToken;
          if (token != null && token.isNotEmpty) _webTokenListener?.call(token);
        }
      });
    }));
  }
}
