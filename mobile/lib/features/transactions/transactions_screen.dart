import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

import '../../core/api/api_client.dart';
import '../../shared/widgets/app_scaffold.dart';
import '../../shared/widgets/common.dart';

class TransactionsScreen extends StatefulWidget {
  const TransactionsScreen({super.key});

  @override
  State<TransactionsScreen> createState() => _TransactionsScreenState();
}

class _TransactionsScreenState extends State<TransactionsScreen> {
  bool _loading = true;
  String? _error;
  List<Map<String, dynamic>> _items = [];
  int _page = 0;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final data = await apiClient.get<Map<String, dynamic>>('/transactions?page=$_page&size=10');
      setState(() {
        _items = asList(asMap(data)['items']);
        _error = null;
        _loading = false;
      });
    } on ApiException catch (e) {
      setState(() { _error = e.message; _loading = false; });
    }
  }

  Future<void> _delete(String id) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Excluir movimentação?'),
        content: const Text('Esta ação não pode ser desfeita.'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Cancelar')),
          FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Excluir')),
        ],
      ),
    );
    if (confirmed != true) return;
    try {
      await apiClient.delete('/transactions/$id');
      _load();
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  @override
  Widget build(BuildContext context) {
    return AppScaffold(
      title: 'Movimentações',
      floatingActionButton: FloatingActionButton(
        onPressed: () => context.go('/transactions/new'),
        child: const Icon(Icons.add),
      ),
      child: Padding(
        // Espaço extra abaixo para o FAB não cobrir a última movimentação.
        padding: const EdgeInsets.fromLTRB(16, 16, 16, 88),
        child: Column(
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                IconButton(
                  onPressed: _page == 0 ? null : () { setState(() => _page--); _load(); },
                  icon: const Icon(Icons.chevron_left),
                ),
                Text('Página ${_page + 1}'),
                IconButton(
                  onPressed: () { setState(() => _page++); _load(); },
                  icon: const Icon(Icons.chevron_right),
                ),
              ],
            ),
            if (_loading)
              const LoadingView()
            else if (_error != null)
              ErrorView(_error!, onRetry: _load)
            else if (_items.isEmpty)
              const EmptyView('Nenhuma movimentação', 'Registre uma entrada ou despesa.')
            else
              ..._items.map((tx) {
                final income = str(tx, 'type') == 'INCOME';
                return Card(
                  child: ListTile(
                    leading: Icon(income ? Icons.arrow_downward : Icons.arrow_upward,
                        color: income ? Colors.green : Colors.red),
                    title: Text(str(tx, 'description')),
                    subtitle: Text('${str(tx, 'transactionDate')} · ${str(tx, 'categoryName')}'),
                    trailing: Column(
                      mainAxisAlignment: MainAxisAlignment.center,
                      crossAxisAlignment: CrossAxisAlignment.end,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Text(decimalToBRL(str(tx, 'amount')),
                            style: const TextStyle(fontWeight: FontWeight.w600)),
                        Row(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            IconButton(
                              icon: const Icon(Icons.attach_file, size: 18),
                              visualDensity: VisualDensity.compact,
                              padding: EdgeInsets.zero,
                              constraints: const BoxConstraints(),
                              onPressed: () => context.go('/transactions/${str(tx, 'id')}/attachments'),
                            ),
                            IconButton(
                              icon: const Icon(Icons.delete_outline, size: 18),
                              visualDensity: VisualDensity.compact,
                              padding: EdgeInsets.zero,
                              constraints: const BoxConstraints(),
                              onPressed: () => _delete(str(tx, 'id')),
                            ),
                          ],
                        ),
                      ],
                    ),
                  ),
                );
              }),
          ],
        ),
      ),
    );
  }
}
