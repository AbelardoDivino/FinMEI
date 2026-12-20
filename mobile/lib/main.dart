import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import 'core/auth/session.dart';
import 'core/theme/app_theme.dart';
import 'features/auth/login_screen.dart';
import 'features/auth/register_screen.dart';
import 'features/clients/clients_screen.dart';
import 'features/dashboard/dashboard_screen.dart';
import 'features/planning/budget_screen.dart';
import 'features/planning/salary_screen.dart';
import 'features/profile/profile_screen.dart';
import 'features/receivables/receivables_screen.dart';
import 'features/subscription/plans_screen.dart';
import 'features/subscription/team_screen.dart';
import 'features/taxes/mei_screen.dart';
import 'features/taxes/taxes_screen.dart';
import 'features/transactions/attachments_screen.dart';
import 'features/transactions/transaction_form_screen.dart';
import 'features/transactions/transactions_screen.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const ProviderScope(child: FinMeiApp()));
}

class FinMeiApp extends ConsumerStatefulWidget {
  const FinMeiApp({super.key});

  @override
  ConsumerState<FinMeiApp> createState() => _FinMeiAppState();
}

class _FinMeiAppState extends ConsumerState<FinMeiApp> {
  @override
  void initState() {
    super.initState();
    Future.microtask(() => ref.read(sessionProvider.notifier).initialize());
  }

  @override
  Widget build(BuildContext context) {
    final session = ref.watch(sessionProvider);

    final router = GoRouter(
      initialLocation: '/login',
      redirect: (context, state) {
        if (session.loading) return null;
        final loggedIn = session.user != null;
        final path = state.matchedLocation;
        final isAuth = path == '/login' || path == '/register';
        if (!loggedIn && !isAuth) return '/login';
        if (loggedIn && isAuth) return '/dashboard';
        return null;
      },
      routes: [
        GoRoute(path: '/login', builder: (context, state) => const LoginScreen()),
        GoRoute(path: '/register', builder: (context, state) => const RegisterScreen()),
        GoRoute(path: '/dashboard', builder: (context, state) => const DashboardScreen()),
        GoRoute(path: '/transactions', builder: (context, state) => const TransactionsScreen()),
        GoRoute(path: '/transactions/new', builder: (context, state) => const TransactionFormScreen()),
        GoRoute(
          path: '/transactions/:id/attachments',
          builder: (context, state) => AttachmentsScreen(
            transactionId: state.pathParameters['id'] ?? '',
          ),
        ),
        GoRoute(path: '/virtual-salary', builder: (context, state) => const SalaryScreen()),
        GoRoute(path: '/daily-budget', builder: (context, state) => const BudgetScreen()),
        GoRoute(path: '/taxes', builder: (context, state) => const TaxesScreen()),
        GoRoute(path: '/mei', builder: (context, state) => const MeiScreen()),
        GoRoute(path: '/clients', builder: (context, state) => const ClientsScreen()),
        GoRoute(path: '/receivables', builder: (context, state) => const ReceivablesScreen()),
        GoRoute(path: '/plans', builder: (context, state) => const PlansScreen()),
        GoRoute(path: '/team', builder: (context, state) => const TeamScreen()),
        GoRoute(path: '/profile', builder: (context, state) => const ProfileScreen()),
      ],
      errorBuilder: (context, state) => Scaffold(
        appBar: AppBar(title: const Text('Página não encontrada')),
        body: Center(child: Text(state.error.toString())),
      ),
    );

    return MaterialApp.router(
      title: 'FinMEI',
      theme: AppTheme.light,
      locale: const Locale('pt', 'BR'),
      supportedLocales: const [Locale('pt', 'BR'), Locale('en', 'US')],
      localizationsDelegates: const [
        GlobalMaterialLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
      ],
      routerConfig: router,
    );
  }
}
