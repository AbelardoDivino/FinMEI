import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../core/models/models.dart';
import '../core/utils/money.dart';

/// Dados FICTÍCIOS de demonstração. Em produção, source of truth é a API REST.
/// Nenhuma regra tributária é calculada aqui.
class AppController extends Notifier<AppState> {
  @override
  AppState build() => AppState(
        user: const DemoUser(
          id: 'demo-user',
          name: 'Maria Silva (exemplo)',
          email: 'maria.exemplo@naoexiste.test',
          taxRegime: 'MEI',
        ),
        categories: const [
          Category(id: 'cat-services', name: 'Serviços'),
          Category(id: 'cat-consulting', name: 'Consultoria'),
          Category(id: 'cat-tools', name: 'Ferramentas'),
          Category(id: 'cat-transport', name: 'Transporte'),
        ],
        transactions: const [
          Tx(
            id: 't1', type: TxType.income, description: 'Projeto de site — cliente A',
            amount: '1200.00', categoryId: 'cat-services', categoryName: 'Serviços',
            status: TxStatus.received, transactionDate: '2026-12-02',
          ),
          Tx(
            id: 't2', type: TxType.income, description: 'Consultoria mensal — cliente B',
            amount: '800.00', categoryId: 'cat-consulting', categoryName: 'Consultoria',
            status: TxStatus.received, transactionDate: '2026-12-10',
          ),
          Tx(
            id: 't3', type: TxType.expense, description: 'Assinatura de ferramenta',
            amount: '90.00', categoryId: 'cat-tools', categoryName: 'Ferramentas',
            status: TxStatus.paid, transactionDate: '2026-12-05',
          ),
          Tx(
            id: 't4', type: TxType.expense, description: 'Combustível',
            amount: '120.50', categoryId: 'cat-transport', categoryName: 'Transporte',
            status: TxStatus.paid, transactionDate: '2026-12-12',
          ),
          Tx(
            id: 't5', type: TxType.income, description: 'Serviço a receber — cliente C',
            amount: '450.00', categoryId: 'cat-services', categoryName: 'Serviços',
            status: TxStatus.toReceive, transactionDate: '2026-12-28',
          ),
        ],
        clients: const [
          Client(id: 'c1', name: 'Cliente A (exemplo)'),
          Client(id: 'c2', name: 'Cliente B (exemplo)'),
          Client(id: 'c3', name: 'Cliente C (exemplo)', phone: '(11) 90000-0000'),
        ],
        receivables: const [
          Receivable(
            id: 'r1', clientId: 'c3', clientName: 'Cliente C (exemplo)',
            description: 'Entrega final do projeto', amount: '450.00',
            dueDate: '2026-12-28', status: ReceivableStatus.pending,
          ),
        ],
      );

  static final provider = NotifierProvider<AppController, AppState>(AppController.new);

  String _id(String prefix) => '$prefix-${DateTime.now().microsecondsSinceEpoch}';

  void _notify(String message) => state = state.copyWith(toast: message);

  void clearToast() => state = state.copyWith(clearToast: true);

  void signIn() {
    state = state.copyWith(
      user: const DemoUser(
        id: 'demo-user', name: 'Maria Silva (exemplo)',
        email: 'maria.exemplo@naoexiste.test', taxRegime: 'MEI',
      ),
    );
    _notify('Sessão de demonstração iniciada.');
  }

  void signOut() {
    // Remove dados privados da memória/interface ao encerrar sessão.
    state = AppState(toast: 'Sessão encerrada. Dados privados removidos.');
  }

  void addTx({
    required TxType type,
    required String description,
    required String amount,
    required String categoryId,
    required String categoryName,
    required TxStatus status,
    required String date,
  }) {
    final tx = Tx(
      id: _id('tx'),
      type: type,
      description: description,
      amount: Money.normalizeInput(amount),
      categoryId: categoryId,
      categoryName: categoryName,
      status: status,
      transactionDate: date,
    );
    state = state.copyWith(transactions: [...state.transactions, tx]);
    _notify('Movimentação registrada (dados fictícios).');
  }

  void deleteTx(String id) {
    state = state.copyWith(
      transactions: state.transactions.where((tx) => tx.id != id).toList(),
    );
    _notify('Movimentação excluída (dados fictícios).');
  }

  void addClient({required String name, String? email, String? phone}) {
    state = state.copyWith(
      clients: [...state.clients, Client(id: _id('c'), name: name, email: email, phone: phone)],
    );
    _notify('Cliente cadastrado (dados fictícios).');
  }

  void deleteClient(String id) {
    state = state.copyWith(clients: state.clients.where((c) => c.id != id).toList());
    state = state.copyWith(
      receivables: state.receivables.where((r) => r.clientId != id).toList(),
    );
    _notify('Cliente excluído (dados fictícios).');
  }

  void addReceivable({
    required String clientId,
    required String clientName,
    required String description,
    required String amount,
    required String dueDate,
  }) {
    final rec = Receivable(
      id: _id('r'),
      clientId: clientId,
      clientName: clientName,
      description: description,
      amount: Money.normalizeInput(amount),
      dueDate: dueDate,
      status: ReceivableStatus.pending,
    );
    state = state.copyWith(receivables: [...state.receivables, rec]);
    _notify('Cobrança criada (dados fictícios).');
  }

  void markReceivableReceived(String id) {
    final target = state.receivables.where((r) => r.id == id).toList();
    if (target.isEmpty || target.first.status == ReceivableStatus.received) return;

    state = state.copyWith(
      receivables: state.receivables
          .map((r) => r.id == id ? r.copyWith(status: ReceivableStatus.received) : r)
          .toList(),
    );

    final alreadyLinked = state.transactions.any((tx) => tx.linkedReceivableId == id);
    if (!alreadyLinked) {
      final rec = target.first;
      state = state.copyWith(
        transactions: [
          ...state.transactions,
          Tx(
            id: _id('tx'),
            type: TxType.income,
            description: 'Recebimento: ${rec.description}',
            amount: rec.amount,
            categoryId: 'cat-services',
            categoryName: 'Serviços',
            status: TxStatus.received,
            transactionDate: DateTime.now().toUtc().toIso8601String().substring(0, 10),
            linkedReceivableId: id,
          ),
        ],
      );
    }
    _notify('Cobrança marcada como recebida. Entrada vinculada sem duplicidade.');
  }

  void cancelReceivable(String id) {
    state = state.copyWith(
      receivables: state.receivables
          .map((r) => r.id == id ? r.copyWith(status: ReceivableStatus.cancelled) : r)
          .toList(),
    );
    _notify('Cobrança cancelada.');
  }

  void setConsent(bool analytics, bool marketing) {
    state = state.copyWith(analyticsConsent: analytics, marketingConsent: marketing);
    _notify('Preferência de privacidade atualizada.');
  }

  void startCheckout() {
    state = state.copyWith(subscription: SubscriptionStatus.pending);
    _notify('Checkout de demonstração: nenhum pagamento real foi feito.');
  }

  void cancelSubscription() {
    state = state.copyWith(subscription: SubscriptionStatus.cancelled);
    _notify('Assinatura cancelada nesta demonstração.');
  }

  /// Soma somente movimentações efetivamente recebidas/pagas.
  ({String income, String expense}) totals() {
    var income = '0.00';
    var expense = '0.00';
    for (final tx in state.transactions) {
      if (!tx.isCounted) continue;
      if (tx.type == TxType.income) {
        income = Money.add(income, tx.amount);
      } else {
        expense = Money.add(expense, tx.amount);
      }
    }
    return (income: income, expense: expense);
  }
}

final appProvider = AppController.provider;
