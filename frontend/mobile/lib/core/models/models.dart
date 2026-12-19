/// Modelos de domínio. Valores monetários são String decimal, nunca double.

enum TxType { income, expense }

enum TxStatus { received, pending, paid, toReceive }

enum ReceivableStatus { pending, overdue, received, cancelled }

enum SubscriptionStatus { none, pending, active, pastDue, paused, cancelled, expired, refunded }

class DemoUser {
  final String id;
  final String name;
  final String email;
  final String taxRegime;

  const DemoUser({
    required this.id,
    required this.name,
    required this.email,
    required this.taxRegime,
  });
}

class Category {
  final String id;
  final String name;

  const Category({required this.id, required this.name});
}

class Tx {
  final String id;
  final TxType type;
  final String description;
  final String amount;
  final String categoryId;
  final String categoryName;
  final TxStatus status;
  final String transactionDate;
  final String? linkedReceivableId;

  const Tx({
    required this.id,
    required this.type,
    required this.description,
    required this.amount,
    required this.categoryId,
    required this.categoryName,
    required this.status,
    required this.transactionDate,
    this.linkedReceivableId,
  });

  bool get isCounted =>
      status == TxStatus.received || status == TxStatus.paid;
}

class Client {
  final String id;
  final String name;
  final String? email;
  final String? phone;

  const Client({
    required this.id,
    required this.name,
    this.email,
    this.phone,
  });
}

class Receivable {
  final String id;
  final String clientId;
  final String clientName;
  final String description;
  final String amount;
  final String dueDate;
  final ReceivableStatus status;

  const Receivable({
    required this.id,
    required this.clientId,
    required this.clientName,
    required this.description,
    required this.amount,
    required this.dueDate,
    required this.status,
  });

  Receivable copyWith({ReceivableStatus? status}) => Receivable(
        id: id,
        clientId: clientId,
        clientName: clientName,
        description: description,
        amount: amount,
        dueDate: dueDate,
        status: status ?? this.status,
      );
}

class AppState {
  final DemoUser? user;
  final List<Category> categories;
  final List<Tx> transactions;
  final List<Client> clients;
  final List<Receivable> receivables;
  final bool analyticsConsent;
  final bool marketingConsent;
  final SubscriptionStatus subscription;
  final String? toast;

  const AppState({
    this.user,
    this.categories = const [],
    this.transactions = const [],
    this.clients = const [],
    this.receivables = const [],
    this.analyticsConsent = false,
    this.marketingConsent = false,
    this.subscription = SubscriptionStatus.none,
    this.toast,
  });

  AppState copyWith({
    DemoUser? user,
    bool clearUser = false,
    List<Category>? categories,
    List<Tx>? transactions,
    List<Client>? clients,
    List<Receivable>? receivables,
    bool? analyticsConsent,
    bool? marketingConsent,
    SubscriptionStatus? subscription,
    String? toast,
    bool clearToast = false,
  }) {
    return AppState(
      user: clearUser ? null : user ?? this.user,
      categories: categories ?? this.categories,
      transactions: transactions ?? this.transactions,
      clients: clients ?? this.clients,
      receivables: receivables ?? this.receivables,
      analyticsConsent: analyticsConsent ?? this.analyticsConsent,
      marketingConsent: marketingConsent ?? this.marketingConsent,
      subscription: subscription ?? this.subscription,
      toast: clearToast ? null : toast ?? this.toast,
    );
  }
}
