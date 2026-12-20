import 'package:flutter/material.dart';

import '../../core/api/api_client.dart';
import '../../shared/widgets/app_scaffold.dart';
import '../../shared/widgets/common.dart';

class ClientsScreen extends StatefulWidget {
  const ClientsScreen({super.key});

  @override
  State<ClientsScreen> createState() => _ClientsScreenState();
}

class _ClientsScreenState extends State<ClientsScreen> {
  bool _loading = true;
  String? _error;
  List<Map<String, dynamic>> _items = [];
  final _name = TextEditingController();
  final _email = TextEditingController();

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final data = await apiClient.get<List<Map<String, dynamic>>>('/clients');
      setState(() => {_items = data ?? <Map<String, dynamic>>[], _error = null, _loading = false});
    } on ApiException catch (e) {
      setState(() => {_error = e.message, _loading = false});
    }
  }

  Future<void> _create() async {
    if (_name.text.trim().isEmpty) return;
    try {
      await apiClient.post('/clients', {
        'name': _name.text.trim(),
        'email': _email.text.trim().isEmpty ? null : _email.text.trim(),
      });
      _name.clear();
      _email.clear();
      _load();
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  Future<void> _delete(String id) async {
    final ok = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Excluir cliente?'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Cancelar')),
          FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Excluir')),
        ],
      ),
    );
    if (ok != true) return;
    try {
      await apiClient.delete('/clients/$id');
      _load();
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  @override
  Widget build(BuildContext context) {
    return AppScaffold(
      title: 'Clientes',
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            TextField(controller: _name,
                decoration: const InputDecoration(labelText: 'Nome', border: OutlineInputBorder())),
            const SizedBox(height: 12),
            TextField(controller: _email,
                decoration: const InputDecoration(labelText: 'E-mail (opcional)', border: OutlineInputBorder())),
            const SizedBox(height: 12),
            FilledButton(onPressed: _create, child: const Text('Cadastrar cliente')),
            const SizedBox(height: 16),
            if (_loading)
              const LoadingView()
            else if (_error != null)
              ErrorView(_error!, onRetry: _load)
            else if (_items.isEmpty)
              const EmptyView('Nenhum cliente', 'Cadastre um cliente para criar cobranças.')
            else
              ..._items.map((c) => Card(
                    child: ListTile(
                      leading: const Icon(Icons.person_outline),
                      title: Text(str(c, 'name')),
                      subtitle: Text(str(c, 'email').isEmpty ? 'Sem e-mail' : str(c, 'email')),
                      trailing: IconButton(
                        icon: const Icon(Icons.delete_outline),
                        onPressed: () => _delete(str(c, 'id')),
                      ),
                    ),
                  )),
          ],
        ),
      ),
    );
  }
}
