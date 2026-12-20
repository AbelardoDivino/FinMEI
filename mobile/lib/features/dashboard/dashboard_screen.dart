import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

import '../../core/api/api_client.dart';
import '../../shared/widgets/app_scaffold.dart';
import '../../shared/widgets/common.dart';

class DashboardScreen extends StatefulWidget {
  const DashboardScreen({super.key});

  @override
  State<DashboardScreen> createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen> {
  bool _loading = true;
  String? _error;
  Map<String, dynamic> _summary = {};
  List<Map<String, dynamic>> _recent = [];
  List<Map<String, dynamic>> _upcoming = [];

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final results = await Future.wait([
        apiClient.get<Map<String, dynamic>>('/dashboard'),
        apiClient.get<Map<String, dynamic>>('/transactions?size=5'),
        apiClient.get<List<Map<String, dynamic>>>('/receivables'),
      ]);
      final page = asMap(results[1]);
      final receivables = asList(results[2]);
      setState(() {
        _summary = asMap(results[0]);
        _recent = asList(page['items']);
        _upcoming = receivables
            .where((r) => ['PENDING', 'OVERDUE'].contains(str(r, 'status')))
            .take(5)
            .toList();
        _error = null;
        _loading = false;
      });
    } on ApiException catch (e) {
      setState(() { _error = e.message; _loading = false; });
    }
  }

  String _money(Object? value) => decimalToBRL(value?.toString() ?? '0.00');

  Widget _indicator(String title, String key, IconData icon) {
    final raw = _summary[key];
    final available = key == 'income' || key == 'expense' || key == 'transactionCount'
        ? true
        : raw is Map && raw['available'] == true;
    final value = raw is Map ? raw['value']?.toString() : raw?.toString();
    return MetricTile(
      title: title,
      icon: icon,
      available: available && value != null,
      value: key == 'transactionCount' ? value : value == null ? null : _money(value),
      note: raw is Map ? raw['note']?.toString() : null,
    );
  }

  @override
  Widget build(BuildContext context) {
    return AppScaffold(
      title: 'Visão geral',
      actions: [
        IconButton(icon: const Icon(Icons.refresh), onPressed: _load),
      ],
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Row(
              children: [
                Expanded(
                  child: FilledButton.icon(
                    onPressed: () => context.go('/transactions/new'),
                    icon: const Icon(Icons.add),
                    label: const Text('Nova entrada'),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 16),
            if (_loading)
              const LoadingView()
            else if (_error != null)
              ErrorView(_error!, onRetry: _load)
            else ...[
              _indicator('Entradas recebidas', 'income', Icons.arrow_downward),
              _indicator('Saídas pagas', 'expense', Icons.arrow_upward),
              _indicator('Movimentações', 'transactionCount', Icons.receipt_long),
              _indicator('Salário virtual', 'salary', Icons.calculate),
              _indicator('Limite diário', 'dailyBudget', Icons.today),
              _indicator('Reserva de impostos', 'taxReserve', Icons.savings),
              const SizedBox(height: 16),
              Text('Últimas movimentações', style: Theme.of(context).textTheme.titleLarge),
              if (_recent.isEmpty)
                const EmptyView('Nenhuma movimentação', 'Registre uma entrada ou despesa.')
              else
                ..._recent.map((tx) => ListTile(
                      title: Text(str(tx, 'description')),
                      subtitle: Text('${str(tx, 'transactionDate')} · ${str(tx, 'categoryName')}'),
                      trailing: Text(_money(tx['amount'])),
                    )),
              const SizedBox(height: 16),
              Text('Cobranças próximas', style: Theme.of(context).textTheme.titleLarge),
              if (_upcoming.isEmpty)
                const EmptyView('Nenhuma cobrança pendente', 'Cobranças pendentes e vencidas aparecem aqui.')
              else
                ..._upcoming.map((rec) => ListTile(
                      title: Text(str(rec, 'description')),
                      subtitle: Text('${str(rec, 'clientName')} · vence em ${str(rec, 'dueDate')}'),
                      trailing: Text(_money(rec['amount'])),
                    )),
            ],
          ],
        ),
      ),
    );
  }
}
