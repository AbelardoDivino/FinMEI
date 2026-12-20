import 'package:flutter/material.dart';
import 'package:url_launcher/url_launcher.dart';

import '../../core/api/api_client.dart';
import '../../core/utils/date.dart';
import '../../shared/widgets/app_scaffold.dart';
import '../../shared/widgets/common.dart';

class ReceivablesScreen extends StatefulWidget {
  const ReceivablesScreen({super.key});

  @override
  State<ReceivablesScreen> createState() => _ReceivablesScreenState();
}

class _ReceivablesScreenState extends State<ReceivablesScreen> {
  bool _loading = true;
  String? _error;
  List<Map<String, dynamic>> _items = [];
  List<Map<String, dynamic>> _clients = [];
  String? _clientId;
  final _description = TextEditingController();
  final _amount = TextEditingController();
  final _due = TextEditingController(text: DateBR.todayISO());

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final results = await Future.wait([
        apiClient.get<List<Map<String, dynamic>>>('/receivables'),
        apiClient.get<List<Map<String, dynamic>>>('/clients'),
      ]);
      setState(() {
        _items = results[0] ?? <Map<String, dynamic>>[];
        _clients = results[1] ?? <Map<String, dynamic>>[];
        _clientId ??= _clients.isEmpty ? null : str(_clients.first, 'id');
        _error = null;
        _loading = false;
      });
    } on ApiException catch (e) {
      setState(() => {_error = e.message, _loading = false});
    }
  }

  Future<void> _create() async {
    if (_clientId == null || _description.text.trim().isEmpty) return;
    try {
      await apiClient.post('/receivables', {
        'clientId': _clientId,
        'description': _description.text.trim(),
        'amount': _amount.text.trim(),
        'dueDate': _due.text.trim(),
      });
      _description.clear();
      _amount.clear();
      _load();
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  Future<void> _action(String id, String action) async {
    try {
      await apiClient.post('/receivables/$id/$action');
      _load();
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  Future<void> _whatsapp(String url) async {
    final uri = Uri.tryParse(url);
    if (uri != null && await canLaunchUrl(uri)) {
      await launchUrl(uri, mode: LaunchMode.externalApplication);
    }
  }

  @override
  Widget build(BuildContext context) {
    return AppScaffold(
      title: 'Contas a receber',
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            DropdownButtonFormField<String>(
              value: _clientId,
              items: _clients.map((c) => DropdownMenuItem(
                    value: str(c, 'id'), child: Text(str(c, 'name')))).toList(),
              onChanged: (value) => setState(() => _clientId = value),
              decoration: const InputDecoration(labelText: 'Cliente', border: OutlineInputBorder()),
            ),
            const SizedBox(height: 12),
            TextField(controller: _description,
                decoration: const InputDecoration(labelText: 'Descrição', border: OutlineInputBorder())),
            const SizedBox(height: 12),
            Row(children: [
              Expanded(child: TextField(controller: _amount,
                  decoration: const InputDecoration(labelText: 'Valor', border: OutlineInputBorder()))),
              const SizedBox(width: 8),
              Expanded(child: TextField(controller: _due,
                  decoration: const InputDecoration(labelText: 'Vencimento', border: OutlineInputBorder()))),
            ]),
            const SizedBox(height: 12),
            FilledButton(onPressed: _create, child: const Text('Criar cobrança')),
            const SizedBox(height: 8),
            const Text('O link do WhatsApp abre mensagem preparada; não envia automaticamente.'),
            const SizedBox(height: 16),
            if (_loading)
              const LoadingView()
            else if (_error != null)
              ErrorView(_error!, onRetry: _load)
            else if (_items.isEmpty)
              const EmptyView('Nenhuma cobrança', 'Crie uma cobrança para acompanhar prazos.')
            else
              ..._items.map((r) => Card(
                    child: ListTile(
                      title: Text(str(r, 'description')),
                      subtitle: Text('${str(r, 'clientName')} · vence em ${str(r, 'dueDate')} · ${str(r, 'status')}'),
                      trailing: Row(mainAxisSize: MainAxisSize.min, children: [
                        Text(decimalToBRL(str(r, 'amount'))),
                        IconButton(icon: const Icon(Icons.chat),
                            onPressed: () => _whatsapp(str(r, 'whatsappUrl'))),
                        if (['PENDING', 'OVERDUE'].contains(str(r, 'status')))
                          IconButton(icon: const Icon(Icons.check),
                              onPressed: () => _action(str(r, 'id'), 'mark-received')),
                      ]),
                    ),
                  )),
          ],
        ),
      ),
    );
  }
}
