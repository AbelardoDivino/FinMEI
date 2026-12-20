import 'package:flutter/material.dart';

import '../../core/api/api_client.dart';
import '../../core/utils/money.dart';
import '../../shared/widgets/app_scaffold.dart';
import '../../shared/widgets/common.dart';

class TaxesScreen extends StatefulWidget {
  const TaxesScreen({super.key});

  @override
  State<TaxesScreen> createState() => _TaxesScreenState();
}

class _TaxesScreenState extends State<TaxesScreen> {
  bool _loading = true;
  String? _error;
  Map<String, dynamic>? _data;
  final _amount = TextEditingController();

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final data = await apiClient.get<Map<String, dynamic>>('/taxes');
      setState(() => {_data = data, _error = null, _loading = false});
    } on ApiException catch (e) {
      setState(() => {_error = e.message, _loading = false});
    }
  }

  Future<void> _submit(String path) async {
    if (_amount.text.trim().isEmpty) return;
    try {
      await apiClient.post(path, {
        'competence': str(_data ?? {}, 'competence'),
        'amount': _amount.text.trim(),
      });
      _amount.clear();
      _load();
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  @override
  Widget build(BuildContext context) {
    return AppScaffold(
      title: 'Cofre de impostos',
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            const Text('Reserva virtual: não guarda nem movimenta dinheiro. Não substitui contador.'),
            const SizedBox(height: 12),
            if (_loading)
              const LoadingView()
            else if (_error != null)
              ErrorView(_error!, onRetry: _load)
            else if (_data != null) ...[
              MetricTile(title: 'Estimado', icon: Icons.calculate,
                  value: decimalToBRL(str(_data!, 'estimatedAmount'))),
              MetricTile(title: 'Reservado', icon: Icons.savings,
                  value: decimalToBRL(str(_data!, 'reservedAmount'))),
              MetricTile(title: 'Pago', icon: Icons.check_circle,
                  value: decimalToBRL(str(_data!, 'paidAmount'))),
              if (_data!['ruleValidated'] != true)
                const Card(
                  child: Padding(
                    padding: EdgeInsets.all(16),
                    child: Text('Regra ilustrativa, não validada por contador.'),
                  ),
                ),
            ],
            const SizedBox(height: 16),
            TextField(
              controller: _amount,
              keyboardType: const TextInputType.numberWithOptions(decimal: true),
              decoration: const InputDecoration(labelText: 'Valor (R$)', border: OutlineInputBorder()),
            ),
            const SizedBox(height: 12),
            Row(
              children: [
                Expanded(child: FilledButton(onPressed: () => _submit('/taxes/reservations'),
                    child: const Text('Reservar'))),
                const SizedBox(width: 8),
                Expanded(child: OutlinedButton(onPressed: () => _submit('/taxes/payments'),
                    child: const Text('Registrar pago'))),
              ],
            ),
          ],
        ),
      ),
    );
  }
}
