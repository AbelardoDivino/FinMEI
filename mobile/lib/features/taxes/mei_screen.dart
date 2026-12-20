import 'package:flutter/material.dart';

import '../../core/api/api_client.dart';
import '../../shared/widgets/app_scaffold.dart';
import '../../shared/widgets/common.dart';

class MeiScreen extends StatefulWidget {
  const MeiScreen({super.key});

  @override
  State<MeiScreen> createState() => _MeiScreenState();
}

class _MeiScreenState extends State<MeiScreen> {
  bool _loading = true;
  String? _error;
  Map<String, dynamic>? _data;
  List<Map<String, dynamic>> _revenue = [];

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final results = await Future.wait([
        apiClient.get<Map<String, dynamic>>('/mei/dashboard'),
        apiClient.get<List<Map<String, dynamic>>>('/mei/revenue'),
      ]);
      setState(() {
        _data = asMap(results[0]);
        _revenue = results[1] ?? <Map<String, dynamic>>[];
        _error = null;
        _loading = false;
      });
    } on ApiException catch (e) {
      setState(() => {_error = e.message, _loading = false});
    }
  }

  @override
  Widget build(BuildContext context) {
    return AppScaffold(
      title: 'Radar MEI',
      actions: [IconButton(icon: const Icon(Icons.refresh), onPressed: _load)],
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            const Text('Projeção aproximada, não declaração nem orientação fiscal oficial.'),
            const SizedBox(height: 12),
            if (_loading)
              const LoadingView()
            else if (_error != null)
              ErrorView(_error!, onRetry: _load)
            else if (_data != null) ...[
              MetricTile(title: 'Faturamento acumulado', icon: Icons.trending_up,
                  value: decimalToBRL(str(_data!, 'accumulated'))),
              MetricTile(title: 'Limite configurado', icon: Icons.flag,
                  value: _data!['annualLimit'] == null ? null : decimalToBRL(str(_data!, 'annualLimit')),
                  available: _data!['limitConfigured'] == true,
                  note: 'Limite não configurado para o exercício.'),
              MetricTile(title: 'Percentual do limite', icon: Icons.percent,
                  value: '${str(_data!, 'percent')}%'),
              MetricTile(title: 'Projeção anual', icon: Icons.insights,
                  value: _data!['projection'] == null ? null : decimalToBRL(str(_data!, 'projection')),
                  available: _data!['projection'] != null,
                  note: 'Requer limite configurado.'),
              Wrap(
                spacing: 8,
                children: (asList(_data!['alerts']))
                    .map((a) => Chip(label: Text('${a['threshold']}%')))
                    .toList(),
              ),
              const SizedBox(height: 8),
              Text(str(_data!, 'note'), style: const TextStyle(fontSize: 12)),
              const SizedBox(height: 16),
              Text('Faturamento mensal', style: Theme.of(context).textTheme.titleLarge),
              ..._revenue.map((m) => ListTile(
                    title: Text('Mês ${str(m, 'month')}'),
                    trailing: Text(decimalToBRL(str(m, 'amount'))),
                  )),
            ],
          ],
        ),
      ),
    );
  }
}
