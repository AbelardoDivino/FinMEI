import 'package:flutter/material.dart';

import '../../core/api/api_client.dart';
import '../../core/utils/date.dart';
import '../../shared/widgets/app_scaffold.dart';
import '../../shared/widgets/common.dart';

class BudgetScreen extends StatefulWidget {
  const BudgetScreen({super.key});

  @override
  State<BudgetScreen> createState() => _BudgetScreenState();
}

class _BudgetScreenState extends State<BudgetScreen> {
  bool _loading = true;
  String? _error;
  Map<String, dynamic>? _data;
  final _start = TextEditingController(text: DateBR.todayISO());
  final _end = TextEditingController(text: DateBR.addDaysISO(DateBR.todayISO(), 29));

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final data = await apiClient.get<Map<String, dynamic>>('/daily-budget');
      setState(() => {_data = data, _error = null, _loading = false});
    } on ApiException catch (e) {
      setState(() => {_error = e.message, _loading = false});
    }
  }

  Future<void> _configure() async {
    setState(() => _loading = true);
    try {
      final data = await apiClient.put<Map<String, dynamic>>('/daily-budget/config', {
        'periodStart': _start.text.trim(),
        'periodEnd': _end.text.trim(),
      });
      setState(() => {_data = data, _error = null, _loading = false});
    } on ApiException catch (e) {
      setState(() => {_error = e.message, _loading = false});
    }
  }

  @override
  Widget build(BuildContext context) {
    return AppScaffold(
      title: 'Limite diário',
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            const Text('Estimativa de planejamento, não garantia de saldo bancário.'),
            const SizedBox(height: 12),
            TextField(
              controller: _start,
              decoration: const InputDecoration(labelText: 'Início do período', border: OutlineInputBorder()),
            ),
            const SizedBox(height: 12),
            TextField(
              controller: _end,
              decoration: const InputDecoration(labelText: 'Fim do período', border: OutlineInputBorder()),
            ),
            const SizedBox(height: 12),
            FilledButton(onPressed: _configure, child: const Text('Recalcular')),
            const SizedBox(height: 16),
            if (_loading)
              const LoadingView()
            else if (_error != null)
              ErrorView(_error!, onRetry: _load)
            else if (_data != null) ...[
              MetricTile(
                title: 'Limite diário estimado',
                icon: Icons.today,
                value: decimalToBRL(str(_data!, 'limit')),
              ),
              MetricTile(
                title: 'Saldo pessoal disponível',
                icon: Icons.account_balance_wallet,
                value: decimalToBRL(str(_data!, 'personalBalance')),
              ),
              MetricTile(
                title: 'Compromissos previstos',
                icon: Icons.event,
                value: decimalToBRL(str(_data!, 'plannedExpenses')),
              ),
              Text('Dias restantes: ${_data!['daysRemaining'] ?? '—'}'),
              const SizedBox(height: 8),
              Text(str(_data!, 'notes'), style: const TextStyle(fontSize: 12)),
            ],
          ],
        ),
      ),
    );
  }
}
