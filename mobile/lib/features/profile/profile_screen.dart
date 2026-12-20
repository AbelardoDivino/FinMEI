import 'dart:convert';
import 'dart:io';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:open_filex/open_filex.dart';
import 'package:path_provider/path_provider.dart';

import '../../core/api/api_client.dart';
import '../../core/auth/session.dart';
import '../../shared/widgets/app_scaffold.dart';
import '../../shared/widgets/common.dart';

class ProfileScreen extends ConsumerStatefulWidget {
  const ProfileScreen({super.key});

  @override
  ConsumerState<ProfileScreen> createState() => _ProfileScreenState();
}

class _ProfileScreenState extends ConsumerState<ProfileScreen> {
  bool _loading = true;
  String? _error;
  List<Map<String, dynamic>> _consents = [];
  List<Map<String, dynamic>> _requests = [];
  bool _deletionRequested = false;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final results = await Future.wait([
        apiClient.get<List<Map<String, dynamic>>>('/users/me/consents'),
        apiClient.get<List<Map<String, dynamic>>>('/users/me/privacy-requests'),
      ]);
      setState(() {
        _consents = results[0] ?? <Map<String, dynamic>>[];
        _requests = results[1] ?? <Map<String, dynamic>>[];
        _error = null;
        _loading = false;
      });
    } on ApiException catch (e) {
      setState(() => {_error = e.message, _loading = false});
    }
  }

  bool _enabled(String key) => _consents.any((c) => str(c, 'key') == key && c['enabled'] == true);

  Future<void> _consent(String key, bool value) async {
    try {
      await apiClient.put('/users/me/consents', {'key': key, 'enabled': value});
      _load();
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  Future<void> _export() async {
    try {
      final data = await apiClient.get<Map<String, dynamic>>('/users/me/export');
      final dir = await getTemporaryDirectory();
      final file = File('${dir.path}/finmei-export-${DateTime.now().toIso8601String().substring(0, 10)}.json');
      await file.writeAsString(jsonEncode(data));
      await OpenFilex.open(file.path);
      _load();
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  Future<void> _request(String type) async {
    if (type == 'DELETION') {
      final ok = await showDialog<bool>(
        context: context,
        builder: (context) => AlertDialog(
          title: const Text('Solicitar exclusão?'),
          content: const Text('Revogamos as sessões e registramos o pedido. A purga segue a retenção.'),
          actions: [
            TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Cancelar')),
            FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Solicitar')),
          ],
        ),
      );
      if (ok != true) return;
      setState(() => _deletionRequested = true);
    }
    try {
      if (type == 'DELETION') {
        await apiClient.delete('/users/me');
      } else {
        await apiClient.post('/users/me/privacy-requests', {'type': type});
      }
      _load();
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  @override
  Widget build(BuildContext context) {
    final user = ref.watch(sessionProvider).user ?? {};
    return AppScaffold(
      title: 'Perfil e privacidade',
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Card(child: ListTile(
              leading: const Icon(Icons.person),
              title: Text(str(user, 'name')),
              subtitle: Text(str(user, 'email')),
            )),
            if (_deletionRequested || str(user, 'accountStatus') == 'PENDING_DELETION')
              const Card(child: Padding(
                padding: EdgeInsets.all(16),
                child: Text('Exclusão solicitada. A purga segue a política de retenção.'),
              )),
            FilledButton.icon(
              onPressed: _export,
              icon: const Icon(Icons.download),
              label: const Text('Exportar meus dados'),
            ),
            const SizedBox(height: 16),
            Text('Preferências opcionais', style: Theme.of(context).textTheme.titleLarge),
            SwitchListTile(
              title: const Text('Analytics agregado'),
              value: _enabled('analytics'),
              onChanged: (value) => _consent('analytics', value),
            ),
            SwitchListTile(
              title: const Text('Comunicações de marketing'),
              value: _enabled('marketing'),
              onChanged: (value) => _consent('marketing', value),
            ),
            const SizedBox(height: 8),
            Text('Direitos do titular', style: Theme.of(context).textTheme.titleLarge),
            ...['ACCESS', 'CORRECTION', 'EXPORT', 'DELETION'].map((type) => ListTile(
                  title: Text(type),
                  trailing: TextButton(onPressed: () => _request(type), child: const Text('Solicitar')),
                )),
            const SizedBox(height: 16),
            if (_loading)
              const LoadingView()
            else if (_error != null)
              ErrorView(_error!, onRetry: _load)
            else if (_requests.isEmpty)
              const EmptyView('Nenhuma solicitação', 'Solicitações e andamento aparecem aqui.')
            else
              ..._requests.map((r) => ListTile(
                    title: Text(str(r, 'type')),
                    subtitle: Text(str(r, 'status')),
                  )),
            const SizedBox(height: 24),
            OutlinedButton.icon(
              onPressed: () => ref.read(sessionProvider.notifier).logout(),
              icon: const Icon(Icons.logout),
              label: const Text('Sair'),
            ),
          ],
        ),
      ),
    );
  }
}
