import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../core/api/api_client.dart';
import '../../core/auth/external_navigator.dart';
import '../../core/auth/session.dart';

class LoginScreen extends ConsumerStatefulWidget {
  const LoginScreen({super.key});

  @override
  ConsumerState<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends ConsumerState<LoginScreen> {
  final _email = TextEditingController();
  final _password = TextEditingController();
  bool _obscure = true;

  @override
  void initState() {
    super.initState();
    _consumeGoogleExchange();
  }

  Future<void> _consumeGoogleExchange() async {
    if (!kIsWeb) return;
    // Com hash routing, os parâmetros ficam no fragment: #/login?googleExchange=...
    final ticket = Uri.parse(Uri.base.fragment).queryParameters['googleExchange'];
    if (ticket == null || ticket.isEmpty) return;
    final ok = await ref.read(sessionProvider.notifier).googleExchange(ticket);
    if (ok && mounted) context.go('/dashboard');
  }

  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    final ok = await ref.read(sessionProvider.notifier).login(
          _email.text.trim(),
          _password.text,
        );
    if (ok && mounted) context.go('/dashboard');
  }

  Future<void> _googleSignIn() async {
    final ok = await ref.read(sessionProvider.notifier).googleSignIn();
    if (ok && mounted) context.go('/dashboard');
  }

  void _startWebGoogle() {
    final origin = Uri.base.origin;
    final url = '${ApiClient.baseUrl.replaceFirst(RegExp(r'/api/v1$'), '')}'
        '/oauth2/authorization/google?redirect=$origin';
    navigateToExternal(url);
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(sessionProvider);
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                const Icon(Icons.account_balance_wallet, size: 64, color: Color(0xFF0B6E62)),
                const SizedBox(height: 16),
                Text('Entrar', style: Theme.of(context).textTheme.headlineMedium,
                    textAlign: TextAlign.center),
                const SizedBox(height: 8),
                const Text(
                  'Sessão via API REST. Tokens armazenados com segurança no dispositivo.',
                  textAlign: TextAlign.center,
                ),
                const SizedBox(height: 28),
                TextField(
                  controller: _email,
                  keyboardType: TextInputType.emailAddress,
                  decoration: const InputDecoration(
                    labelText: 'E-mail',
                    border: OutlineInputBorder(),
                  ),
                ),
                const SizedBox(height: 16),
                TextField(
                  controller: _password,
                  obscureText: _obscure,
                  decoration: InputDecoration(
                    labelText: 'Senha',
                    border: const OutlineInputBorder(),
                    suffixIcon: IconButton(
                      icon: Icon(_obscure ? Icons.visibility : Icons.visibility_off),
                      onPressed: () => setState(() => _obscure = !_obscure),
                    ),
                  ),
                ),
                if (state.error != null) ...[
                  const SizedBox(height: 12),
                  Text(state.error!, style: const TextStyle(color: Colors.red)),
                ],
                const SizedBox(height: 24),
                FilledButton(
                  onPressed: state.loading ? null : _submit,
                  child: state.loading
                      ? const SizedBox(height: 20, width: 20, child: CircularProgressIndicator())
                      : const Text('Entrar'),
                ),
                const SizedBox(height: 12),
                if (kIsWeb)
                  OutlinedButton(
                    onPressed: _startWebGoogle,
                    style: OutlinedButton.styleFrom(
                      minimumSize: const Size.fromHeight(48),
                    ),
                    child: const Text('Continuar com Google'),
                  )
                else
                  OutlinedButton(
                    onPressed: state.loading ? null : _googleSignIn,
                    style: OutlinedButton.styleFrom(
                      minimumSize: const Size.fromHeight(48),
                    ),
                    child: const Text('Continuar com Google'),
                  ),
                TextButton(
                  onPressed: () => context.go('/register'),
                  child: const Text('Criar conta'),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
