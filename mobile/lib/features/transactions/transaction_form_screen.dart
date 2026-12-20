import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

import '../../core/api/api_client.dart';
import '../../core/utils/date.dart';
import '../../shared/widgets/app_scaffold.dart';
import '../../shared/widgets/common.dart';

class TransactionFormScreen extends StatefulWidget {
  const TransactionFormScreen({super.key});

  @override
  State<TransactionFormScreen> createState() => _TransactionFormScreenState();
}

class _TransactionFormScreenState extends State<TransactionFormScreen> {
  final _amount = TextEditingController();
  final _description = TextEditingController();
  String _type = 'INCOME';
  String? _categoryId;
  String _status = 'RECEIVED';
  String _date = DateBR.todayISO();
  bool _loading = true;
  bool _saving = false;
  String? _error;
  List<Map<String, dynamic>> _categories = [];

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    try {
      final data = await apiClient.get<List<Map<String, dynamic>>>('/categories');
      setState(() {
        _categories = (data ?? <Map<String, dynamic>>[])
            .where((c) => str(c, 'kind') == _type)
            .toList();
        if (_categories.isNotEmpty) _categoryId = str(_categories.first, 'id');
        _loading = false;
      });
    } on ApiException catch (e) {
      setState(() => {_error = e.message, _loading = false});
    }
  }

  void _changeType(String value) {
    setState(() {
      _type = value;
      _status = value == 'INCOME' ? 'RECEIVED' : 'PAID';
      _categories = _categories.where((c) => str(c, 'kind') == value).toList();
      _categoryId = _categories.isEmpty ? null : str(_categories.first, 'id');
    });
  }

  Future<void> _submit() async {
    if (_categoryId == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Selecione uma categoria.')),
      );
      return;
    }
    setState(() => _saving = true);
    try {
      await apiClient.post('/transactions', {
        'type': _type,
        'description': _description.text.trim(),
        'amount': _amount.text.trim(),
        'categoryId': _categoryId,
        'status': _status,
        'transactionDate': _date,
      });
      if (mounted) context.go('/transactions');
    } on ApiException catch (e) {
      setState(() => {_error = e.message, _saving = false});
    }
  }

  @override
  Widget build(BuildContext context) {
    return AppScaffold(
      title: 'Nova movimentação',
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: _loading
            ? const LoadingView()
            : Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  SegmentedButton<String>(
                    segments: const [
                      ButtonSegment(value: 'INCOME', label: Text('Entrada'), icon: Icon(Icons.arrow_downward)),
                      ButtonSegment(value: 'EXPENSE', label: Text('Saída'), icon: Icon(Icons.arrow_upward)),
                    ],
                    selected: {_type},
                    onSelectionChanged: (values) => _changeType(values.first),
                  ),
                  const SizedBox(height: 16),
                  TextField(
                    controller: _amount,
                    keyboardType: const TextInputType.numberWithOptions(decimal: true),
                    decoration: const InputDecoration(labelText: 'Valor (R$)', border: OutlineInputBorder()),
                  ),
                  const SizedBox(height: 16),
                  TextField(
                    controller: _description,
                    decoration: const InputDecoration(labelText: 'Descrição', border: OutlineInputBorder()),
                  ),
                  const SizedBox(height: 16),
                  DropdownButtonFormField<String>(
                    value: _categoryId,
                    items: _categories.map((c) => DropdownMenuItem(
                          value: str(c, 'id'),
                          child: Text(str(c, 'name')),
                        )).toList(),
                    onChanged: (value) => setState(() => _categoryId = value),
                    decoration: const InputDecoration(labelText: 'Categoria', border: OutlineInputBorder()),
                  ),
                  const SizedBox(height: 16),
                  ListTile(
                    title: Text('Data: $_date'),
                    trailing: IconButton(
                      icon: const Icon(Icons.calendar_today),
                      onPressed: () async {
                        final picked = await showDatePicker(
                          context: context,
                          initialDate: DateTime.tryParse(_date) ?? DateTime.now(),
                          firstDate: DateTime(2020),
                          lastDate: DateTime(2100),
                        );
                        if (picked != null) {
                          setState(() => _date = picked.toIso8601String().substring(0, 10));
                        }
                      },
                    ),
                  ),
                  const SizedBox(height: 8),
                  DropdownButtonFormField<String>(
                    value: _status,
                    items: (_type == 'INCOME'
                            ? ['RECEIVED', 'TO_RECEIVE', 'PENDING']
                            : ['PAID', 'PENDING'])
                        .map((s) => DropdownMenuItem(value: s, child: Text(s)))
                        .toList(),
                    onChanged: (value) => setState(() => _status = value ?? 'RECEIVED'),
                    decoration: const InputDecoration(labelText: 'Status', border: OutlineInputBorder()),
                  ),
                  if (_error != null) ...[
                    const SizedBox(height: 12),
                    Text(_error!, style: const TextStyle(color: Colors.red)),
                  ],
                  const SizedBox(height: 24),
                  FilledButton(
                    onPressed: _saving ? null : _submit,
                    child: Text(_saving ? 'Salvando…' : 'Salvar movimentação'),
                  ),
                ],
              ),
      ),
    );
  }
}
