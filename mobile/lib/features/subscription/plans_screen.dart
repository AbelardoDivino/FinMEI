import 'package:flutter/material.dart';
import 'package:url_launcher/url_launcher.dart';

import '../../core/api/api_client.dart';
import '../../shared/widgets/app_scaffold.dart';
import '../../shared/widgets/common.dart';

class PlansScreen extends StatefulWidget {
  const PlansScreen({super.key});

  @override
  State<PlansScreen> createState() => _PlansScreenState();
}

class _PlansScreenState extends State<PlansScreen> {
  bool _loading = true;
  String? _error;
  List<Map<String, dynamic>> _plans = [];
  Map<String, dynamic>? _subscription;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final results = await Future.wait([
        apiClient.get<List<Map<String, dynamic>>>('/plans'),
        apiClient.get<Map<String, dynamic>>('/subscriptions/me'),
      ]);
      setState(() {
        _plans = results[0] ?? <Map<String, dynamic>>[];
        _subscription = asMap(results[1]);
        _error = null;
        _loading = false;
      });
    } on ApiException catch (e) {
      setState(() => {_error = e.message, _loading = false});
    }
  }

  Future<void> _checkout(String planCode) async {
    try {
      final data = await apiClient.post<Map<String, dynamic>>('/subscriptions/checkout', {
        'planCode': planCode,
      });
      final result = asMap(data);
      final url = str(result, 'checkoutUrl');
      if (url.contains('sandbox=')) {
        await apiClient.post('/payments/sandbox/simulate-webhook', {
          'providerSubscriptionId': str(result, 'providerSubscriptionId'),
        });
        _load();
      } else {
        final uri = Uri.tryParse(url);
        if (uri != null && await canLaunchUrl(uri)) {
          await launchUrl(uri, mode: LaunchMode.externalApplication);
        }
      }
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  Future<void> _cancel() async {
    try {
      await apiClient.post('/subscriptions/cancel');
      _load();
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  @override
  Widget build(BuildContext context) {
    return AppScaffold(
      title: 'Planos',
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Card(
              child: ListTile(
                title: const Text('Assinatura atual'),
                subtitle: Text('${str(_subscription ?? {}, 'status')} · ${str(_subscription ?? {}, 'planCode')}'),
              ),
            ),
            const SizedBox(height: 8),
            const Text('A ativação depende do webhook validado; o retorno do checkout não libera acesso.'),
            const SizedBox(height: 16),
            if (_loading)
              const LoadingView()
            else if (_error != null)
              ErrorView(_error!, onRetry: _load)
            else
              ..._plans.map((plan) => Card(
                    child: Padding(
                      padding: const EdgeInsets.all(16),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(str(plan, 'name'), style: Theme.of(context).textTheme.titleLarge),
                          Text(decimalToBRL(str(plan, 'amount'))),
                          const SizedBox(height: 8),
                          ...((plan['features'] as List?) ?? const [])
                              .map((f) => Text('• $f')),
                          if ((plan['teamAccountLimit'] ?? 0) > 1)
                            Text('Até ${plan['teamAccountLimit']} contas em equipe'),
                          const SizedBox(height: 8),
                          FilledButton(
                            onPressed: () => _checkout(str(plan, 'code')),
                            child: const Text('Contratar'),
                          ),
                        ],
                      ),
                    ),
                  )),
            if (_subscription != null && ['ACTIVE', 'PENDING'].contains(str(_subscription!, 'status'))) ...[
              const SizedBox(height: 16),
              OutlinedButton(onPressed: _cancel, child: const Text('Solicitar cancelamento')),
            ],
          ],
        ),
      ),
    );
  }
}
