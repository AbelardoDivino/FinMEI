"use client";

/**
 * Provedor de dados em MEMÓRIA para o modo demonstração.
 *
 * AVISO: todos os valores abaixo são FICTÍCIOS e existem apenas para
 * permitir visualizar e testar a interface. Em produção, estes dados vêm
 * da API REST; nenhuma regra financeira/tributária é calculada aqui.
 */

import { createContext, useCallback, useContext, useMemo, useState } from "react";
import type { ReactNode } from "react";
import type {
  Category,
  Client,
  PrivacyRequest,
  Receivable,
  Subscription,
  Transaction,
  User,
} from "@/types";
import { add, fromCents, toCents } from "@/lib/money";
import { todayISO } from "@/lib/date";

export const DEMO_NOTICE =
  "Modo demonstração · todos os dados exibidos são fictícios e não representam saldo real.";

const DEMO_USER: User = {
  id: "demo-user",
  name: "Maria Silva (exemplo)",
  email: "maria.exemplo@naoexiste.test",
  taxRegime: "MEI",
  accountStatus: "ACTIVE",
};

const DEMO_CATEGORIES: Category[] = [
  { id: "cat-services", name: "Serviços", color: "#0b6e62", kind: "INCOME" },
  { id: "cat-consulting", name: "Consultoria", color: "#1d5d8f", kind: "INCOME" },
  { id: "cat-tools", name: "Ferramentas", color: "#9a5b00", kind: "EXPENSE" },
  { id: "cat-transport", name: "Transporte", color: "#6b4fa0", kind: "EXPENSE" },
  { id: "cat-personal", name: "Uso pessoal", color: "#b42318", kind: "EXPENSE" },
];

const DEMO_TRANSACTIONS: Transaction[] = [
  {
    id: "demo-tx-1",
    type: "INCOME",
    description: "Projeto de_site — cliente A",
    amount: "1200.00",
    currency: "BRL",
    categoryId: "cat-services",
    categoryName: "Serviços",
    status: "RECEIVED",
    transactionDate: "2026-12-02",
  },
  {
    id: "demo-tx-2",
    type: "INCOME",
    description: "Consultoria mensal — cliente B",
    amount: "800.00",
    currency: "BRL",
    categoryId: "cat-consulting",
    categoryName: "Consultoria",
    status: "RECEIVED",
    transactionDate: "2026-12-10",
  },
  {
    id: "demo-tx-3",
    type: "EXPENSE",
    description: "Assinatura de ferramenta",
    amount: "90.00",
    currency: "BRL",
    categoryId: "cat-tools",
    categoryName: "Ferramentas",
    status: "PAID",
    transactionDate: "2026-12-05",
  },
  {
    id: "demo-tx-4",
    type: "EXPENSE",
    description: "Combustível",
    amount: "120.50",
    currency: "BRL",
    categoryId: "cat-transport",
    categoryName: "Transporte",
    status: "PAID",
    transactionDate: "2026-12-12",
  },
  {
    id: "demo-tx-5",
    type: "INCOME",
    description: "Serviço a receber — cliente C",
    amount: "450.00",
    currency: "BRL",
    categoryId: "cat-services",
    categoryName: "Serviços",
    status: "TO_RECEIVE",
    transactionDate: "2026-12-28",
  },
];

const DEMO_CLIENTS: Client[] = [
  { id: "demo-client-1", name: "Cliente A (exemplo)", email: "cliente.a@naoexiste.test" },
  { id: "demo-client-2", name: "Cliente B (exemplo)" },
  { id: "demo-client-3", name: "Cliente C (exemplo)", phone: "(11) 90000-0000" },
];

const DEMO_RECEIVABLES: Receivable[] = [
  {
    id: "demo-rec-1",
    clientId: "demo-client-3",
    clientName: "Cliente C (exemplo)",
    description: "Entrega final do projeto",
    amount: "450.00",
    dueDate: "2026-12-28",
    status: "PENDING",
    updatedAt: "2026-12-15T12:00:00Z",
    linkedTransactionId: null,
    updatedBy: null,
    whatsappUrl: "",
    note: "",
  },
  {
    id: "demo-rec-2",
    clientId: "demo-client-2",
    clientName: "Cliente B (exemplo)",
    description: "Consultoria de dezembro",
    amount: "800.00",
    dueDate: "2026-12-10",
    status: "RECEIVED",
    updatedAt: "2026-12-10T12:00:00Z",
    linkedTransactionId: null,
    updatedBy: null,
    whatsappUrl: "",
    note: "",
  },
];

const initialSubscription: Subscription = {
  id: null,
  status: "NONE",
  planCode: null,
  provider: null,
  amount: null,
  currentPeriodStart: null,
  currentPeriodEnd: null,
  teamAccountLimit: 0,
};

export interface ConsentPreferences {
  analytics: boolean;
  marketing: boolean;
}

interface DemoStore {
  isDemo: true;
  user: User | null;
  categories: Category[];
  transactions: Transaction[];
  clients: Client[];
  receivables: Receivable[];
  subscription: Subscription;
  privacyRequests: PrivacyRequest[];
  consent: ConsentPreferences;
  toast: string | null;
  signIn: () => void;
  signOut: () => void;
  addTransaction: (tx: Omit<Transaction, "id">) => void;
  updateTransaction: (id: string, patch: Partial<Omit<Transaction, "id">>) => void;
  deleteTransaction: (id: string) => void;
  addClient: (client: Omit<Client, "id">) => void;
  updateClient: (id: string, patch: Partial<Omit<Client, "id">>) => void;
  deleteClient: (id: string) => void;
  addReceivable: (rec: Omit<Receivable, "id" | "updatedAt" | "status">) => void;
  markReceivableReceived: (id: string) => void;
  cancelReceivable: (id: string) => void;
  setConsent: (key: keyof ConsentPreferences, value: boolean) => void;
  requestPrivacy: (type: PrivacyRequest["type"]) => void;
  startCheckout: () => void;
  cancelSubscription: () => void;
  clearToast: () => void;
}

const DemoContext = createContext<DemoStore | null>(null);

function newId(prefix: string): string {
  return `${prefix}-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`;
}

export function DemoProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(DEMO_USER);
  const [transactions, setTransactions] = useState(DEMO_TRANSACTIONS);
  const [clients, setClients] = useState(DEMO_CLIENTS);
  const [receivables, setReceivables] = useState(DEMO_RECEIVABLES);
  const [subscription, setSubscription] = useState<Subscription>(initialSubscription);
  const [privacyRequests, setPrivacyRequests] = useState<PrivacyRequest[]>([]);
  const [consent, setConsentState] = useState<ConsentPreferences>({
    analytics: false,
    marketing: false,
  });
  const [toast, setToast] = useState<string | null>(null);

  const notify = useCallback((message: string) => setToast(message), []);

  const resetPrivateState = useCallback(() => {
    setTransactions([]);
    setClients([]);
    setReceivables([]);
    setPrivacyRequests([]);
    setConsentState({ analytics: false, marketing: false });
    setSubscription(initialSubscription);
  }, []);

  const value = useMemo<DemoStore>(
    () => ({
      isDemo: true,
      user,
      categories: DEMO_CATEGORIES,
      transactions,
      clients,
      receivables,
      subscription,
      privacyRequests,
      consent,
      toast,
      signIn: () => {
        setUser(DEMO_USER);
        notify("Sessão de demonstração iniciada.");
      },
      signOut: () => {
        setUser(null);
        resetPrivateState();
        notify("Sessão encerrada. Dados privados removidos da interface.");
      },
      addTransaction: (tx) => {
        setTransactions((current) => [...current, { ...tx, id: newId("tx") }]);
        notify("Movimentação registrada (dados fictícios).");
      },
      updateTransaction: (id, patch) => {
        setTransactions((current) =>
          current.map((tx) => (tx.id === id ? { ...tx, ...patch } : tx)),
        );
        notify("Movimentação atualizada (dados fictícios).");
      },
      deleteTransaction: (id) => {
        setTransactions((current) => current.filter((tx) => tx.id !== id));
        notify("Movimentação excluída (dados fictícios).");
      },
      addClient: (client) => {
        setClients((current) => [...current, { ...client, id: newId("client") }]);
        notify("Cliente cadastrado (dados fictícios).");
      },
      updateClient: (id, patch) => {
        setClients((current) =>
          current.map((client) => (client.id === id ? { ...client, ...patch } : client)),
        );
        notify("Cliente atualizado (dados fictícios).");
      },
      deleteClient: (id) => {
        setClients((current) => current.filter((client) => client.id !== id));
        notify("Cliente excluído (dados fictícios).");
      },
      addReceivable: (rec) => {
        setReceivables((current) => [
          ...current,
          { ...rec, id: newId("rec"), status: "PENDING", updatedAt: new Date().toISOString() },
        ]);
        notify("Cobrança criada (dados fictícios).");
      },
      markReceivableReceived: (id) => {
        const target = receivables.find((rec) => rec.id === id);
        if (!target || target.status === "RECEIVED") return;
        const alreadyLinked = transactions.some((tx) => tx.linkedReceivableId === id);
        setReceivables((current) =>
          current.map((rec) =>
            rec.id === id
              ? { ...rec, status: "RECEIVED", updatedAt: new Date().toISOString() }
              : rec,
          ),
        );
        if (!alreadyLinked) {
          setTransactions((current) => [
            ...current,
            {
              id: newId("tx"),
              type: "INCOME",
              description: `Recebimento: ${target.description}`,
              amount: target.amount,
              currency: "BRL",
              categoryId: "cat-services",
              categoryName: "Serviços",
              status: "RECEIVED",
              transactionDate: todayISO(),
              clientId: target.clientId,
              linkedReceivableId: id,
            },
          ]);
        }
        notify("Cobrança marcada como recebida. Entrada vinculada sem duplicidade.");
      },
      cancelReceivable: (id) => {
        setReceivables((current) =>
          current.map((rec) =>
            rec.id === id
              ? { ...rec, status: "CANCELLED", updatedAt: new Date().toISOString() }
              : rec,
          ),
        );
        notify("Cobrança cancelada.");
      },
      setConsent: (key, enabled) => {
        setConsentState((current) => ({ ...current, [key]: enabled }));
        notify("Preferência de privacidade atualizada.");
      },
      requestPrivacy: (type) => {
        setPrivacyRequests((current) => [
          {
            id: newId("req"),
            type,
            status: "OPEN",
            createdAt: new Date().toISOString(),
          },
          ...current,
        ]);
        notify("Solicitação registrada. Em produção, seria enviada ao backend.");
      },
      startCheckout: () => {
        setSubscription({ ...initialSubscription, status: "PENDING", planCode: "PREMIUM_MONTHLY" });
        notify("Checkout de demonstração: nenhum pagamento real foi feito.");
      },
      cancelSubscription: () => {
        setSubscription({ ...initialSubscription, status: "CANCELLED" });
        notify("Assinatura cancelada nesta demonstração.");
      },
      clearToast: () => setToast(null),
    }),
    [
      user,
      transactions,
      clients,
      receivables,
      subscription,
      privacyRequests,
      consent,
      toast,
      notify,
      resetPrivateState,
    ],
  );

  return <DemoContext.Provider value={value}>{children}</DemoContext.Provider>;
}

export function useDemoData(): DemoStore {
  const context = useContext(DemoContext);
  if (!context) throw new Error("useDemoData deve ser usado dentro de DemoProvider");
  return context;
}

/** Soma apenas movimentações efetivamente recebidas/pagas. */
export function sumReceived(store: DemoStore): { income: string; expense: string } {
  return store.transactions.reduce<{ income: string; expense: string }>(
    (acc, tx) => {
      if (tx.status !== "RECEIVED" && tx.status !== "PAID") return acc;
      if (tx.type === "INCOME") acc.income = add(acc.income, tx.amount);
      else acc.expense = add(acc.expense, tx.amount);
      return acc;
    },
    { income: fromCents(0n), expense: fromCents(0n) },
  );
}

export function isReceived(tx: Transaction): boolean {
  return tx.status === "RECEIVED" || tx.status === "PAID";
}

export function centsOf(amount: string): bigint {
  return toCents(amount);
}
