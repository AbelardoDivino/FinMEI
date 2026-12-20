import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

class AppScaffold extends StatelessWidget {
  final String title;
  final Widget child;
  final List<Widget>? actions;
  final Widget? floatingActionButton;

  const AppScaffold({
    super.key,
    required this.title,
    required this.child,
    this.actions,
    this.floatingActionButton,
  });

  static const _routes = [
    ('/dashboard', 'Visão geral', Icons.dashboard_outlined),
    ('/transactions', 'Movimentações', Icons.swap_horiz),
    ('/virtual-salary', 'Salário virtual', Icons.calculate_outlined),
    ('/daily-budget', 'Limite diário', Icons.today_outlined),
    ('/taxes', 'Cofre de impostos', Icons.savings_outlined),
    ('/mei', 'Radar MEI', Icons.insights_outlined),
    ('/clients', 'Clientes', Icons.people_outline),
    ('/receivables', 'Contas a receber', Icons.receipt_long_outlined),
    ('/plans', 'Planos', Icons.workspace_premium_outlined),
    ('/team', 'Equipe', Icons.groups_outlined),
    ('/profile', 'Perfil e privacidade', Icons.settings_outlined),
  ];

  @override
  Widget build(BuildContext context) {
    final location = GoRouterState.of(context).uri.toString();

    return Scaffold(
      appBar: AppBar(
        title: Text(title),
        actions: actions,
      ),
      drawer: Drawer(
        child: SafeArea(
          child: ListView(
            children: [
              const DrawerHeader(
                decoration: BoxDecoration(color: Color(0xFF0D2B2A)),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  mainAxisAlignment: MainAxisAlignment.end,
                  children: [
                    Icon(Icons.account_balance_wallet, color: Colors.white, size: 36),
                    SizedBox(height: 8),
                    Text('FinMEI', style: TextStyle(color: Colors.white, fontSize: 22, fontWeight: FontWeight.bold)),
                    Text('nome provisório', style: TextStyle(color: Colors.white70)),
                  ],
                ),
              ),
              ..._routes.map((route) => ListTile(
                    leading: Icon(route.$3),
                    title: Text(route.$2),
                    selected: location.startsWith(route.$1),
                    onTap: () {
                      Navigator.of(context).pop();
                      context.go(route.$1);
                    },
                  )),
            ],
          ),
        ),
      ),
      bottomNavigationBar: BottomNavigationBar(
        type: BottomNavigationBarType.fixed,
        currentIndex: _bottomIndex(location),
        onTap: (index) => context.go(_routes[index].$1),
        items: const [
          BottomNavigationBarItem(icon: Icon(Icons.dashboard_outlined), label: 'Início'),
          BottomNavigationBarItem(icon: Icon(Icons.swap_horiz), label: 'Lançamentos'),
          BottomNavigationBarItem(icon: Icon(Icons.receipt_long_outlined), label: 'Cobranças'),
          BottomNavigationBarItem(icon: Icon(Icons.settings_outlined), label: 'Perfil'),
        ],
      ),
      floatingActionButton: floatingActionButton,
      body: SafeArea(child: SingleChildScrollView(child: child)),
    );
  }

  int _bottomIndex(String location) {
    if (location.startsWith('/transactions')) return 1;
    if (location.startsWith('/receivables')) return 2;
    if (location.startsWith('/profile')) return 3;
    return 0;
  }
}
