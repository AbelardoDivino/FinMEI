import 'package:flutter/material.dart';

import '../../core/api/api_client.dart';
import '../../shared/widgets/app_scaffold.dart';
import '../../shared/widgets/common.dart';

class TeamScreen extends StatefulWidget {
  const TeamScreen({super.key});

  @override
  State<TeamScreen> createState() => _TeamScreenState();
}

class _TeamScreenState extends State<TeamScreen> {
  bool _loading = true;
  String? _error;
  Map<String, dynamic>? _team;
  final _email = TextEditingController();

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final data = await apiClient.get<Map<String, dynamic>>('/teams/me');
      setState(() => {_team = data, _error = null, _loading = false});
    } on ApiException catch (e) {
      setState(() => {_error = e.message, _loading = false});
    }
  }

  Future<void> _create() async {
    try {
      await apiClient.post('/teams', {'name': 'Minha equipe'});
      _load();
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  Future<void> _add() async {
    if (_email.text.trim().isEmpty) return;
    try {
      await apiClient.post('/teams/members', {'email': _email.text.trim()});
      _email.clear();
      _load();
    } on ApiException catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message)));
    }
  }

  @override
  Widget build(BuildContext context) {
    return AppScaffold(
      title: 'Equipe',
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            const Text('Premium Plus: até 10 contas operando no mesmo workspace.'),
            const SizedBox(height: 16),
            if (_loading)
              const LoadingView()
            else if (_error != null && _team == null)
              Column(children: [
                ErrorView(_error!, onRetry: _load),
                const SizedBox(height: 12),
                FilledButton(onPressed: _create, child: const Text('Criar equipe')),
              ])
            else if (_team == null)
              FilledButton(onPressed: _create, child: const Text('Criar equipe'))
            else ...[
              Card(child: ListTile(
                title: Text(str(_team!, 'name')),
                subtitle: Text('${asList(_team!['members']).length}/${_team!['limit']} contas'),
              )),
              TextField(controller: _email,
                  decoration: const InputDecoration(labelText: 'E-mail do usuário', border: OutlineInputBorder())),
              const SizedBox(height: 12),
              FilledButton(onPressed: _add, child: const Text('Adicionar conta')),
              const SizedBox(height: 16),
              ...asList(_team!['members']).map((m) => ListTile(
                    leading: const Icon(Icons.person),
                    title: Text(str(m, 'name')),
                    subtitle: Text(str(m, 'email')),
                  )),
            ],
          ],
        ),
      ),
    );
  }
}
