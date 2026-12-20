import 'package:flutter/material.dart';

import '../../core/api/api_client.dart';
import '../../shared/widgets/app_scaffold.dart';
import '../../shared/widgets/common.dart';

class SalaryScreen extends StatefulWidget {
  const SalaryScreen({super.key});

  @override
  State<SalaryScreen> createState() => _SalaryScreenState();
}

class _SalaryScreenState extends State<SalaryScreen> {
  bool _loading = true;
  String? _error;
  Map<String, dynamic>? _data;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final data = await apiClient.get<Map<String, dynamic>>('/virtual-salary');
      setState(() { _data = data; _error = null; _loading = false; });
    } on ApiException catch (e) {
      setState(() { _error = e.message; _loading = false; });
    }
  }

  Future<void> _calculate() async {
    setState(() => _loading = true);
    try {
      final data = await apiClient.post<Map<String, dynamic>>('/virtual-salary/calculate');
      setState(() { _data = data; _error = null; _loading = false; });
    } on ApiException catch (e) {
      setState(() { _error = e.message; _loading = false; });
    }
  }

  @override
  Widget build(BuildContext context) {
    return AppScaffold(
      title: 'Salário virtual',
      floatingActionButton: FloatingActionButton(onPressed: _calculate, child: const Icon(Icons.calculate)),
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            const Text('Estimativa calculada no backend, versionada e reproduzível. Não é saldo bancário.'),
            const SizedBox(height: 12),
            if (_loading)
              const LoadingView()
            else if (_error != null && _data == null)
              ErrorView(_error!, onRetry: _load)
            else if (_data == null)
              const EmptyView('Nenhum cálculo', 'Toque no botão para calcular seu salário virtual.')
            else ...[
              MetricTile(
                title: 'Salário virtual estimado',
                icon: Icons.calculate,
                value: decimalToBRL(str(_data!, 'result')),
                note: 'Fórmula ${str(_data!, 'formulaVersion')}',
              ),
              MetricTile(
                title: 'Receita média',
                icon: Icons.trending_up,
                value: decimalToBRL(str(_data!, 'averageIncome')),
              ),
              MetricTile(
                title: 'Reserva de segurança',
                icon: Icons.security,
                value: decimalToBRL(str(_data!, 'safetyReserve')),
              ),
              if (_data!['lowHistory'] == true)
                const Card(
                  child: Padding(
                    padding: EdgeInsets.all(16),
                    child: Text('Histórico insuficiente: meses sem receita reduzem a média.'),
                  ),
                ),
              const SizedBox(height: 8),
              Text('Componentes', style: Theme.of(context).textTheme.titleLarge),
              Text('Receitas: ${decimalToBRL(str(_data!, 'averageIncome'))}'),
              Text('Despesas pagas: ${decimalToBRL(str(_data!, 'operationalExpenses'))}'),
              Text('Impostos estimados: ${decimalToBRL(str(_data!, 'estimatedTaxes'))}'),
              Text('Caixa disponível: ${decimalToBRL(str(_data!, 'availableCash'))}'),
              const SizedBox(height: 8),
              Text(str(_data!, 'notes'), style: const TextStyle(fontSize: 12)),
            ],
          ],
        ),
      ),
    );
  }
}
