import type { Decimal } from "@/lib/money";

export type TransactionType = "INCOME" | "EXPENSE";
export type TransactionStatus = "RECEIVED" | "PENDING" | "PAID" | "TO_RECEIVE";

export interface Transaction {
  id: string;
  type: TransactionType;
  description: string;
  amount: Decimal;
  currency: "BRL";
  categoryId: string;
  categoryName: string;
  status: TransactionStatus;
  transactionDate: string; // YYYY-MM-DD
  clientId?: string;
  /** Vínculo com a cobrança de origem; impede receita duplicada. */
  linkedReceivableId?: string;
  notes?: string;
}

export interface Category {
  id: string;
  name: string;
  color: string;
  kind: TransactionType | "BOTH";
}

export interface User {
  id: string;
  name: string;
  email: string;
  taxRegime: "MEI" | "AUTONOMO" | "NAO_INFORMADO";
  accountStatus: "ACTIVE" | "PENDING_DELETION";
  planCode?: "PREMIUM_MONTHLY" | "PREMIUM_PLUS_MONTHLY";
}

export interface Client {
  id: string;
  name: string;
  document?: string;
  email?: string;
  phone?: string;
}

export type ReceivableStatus = "PENDING" | "OVERDUE" | "RECEIVED" | "CANCELLED";

export interface Receivable {
  id: string;
  clientId: string;
  clientName: string;
  description: string;
  amount: Decimal;
  dueDate: string;
  status: ReceivableStatus;
  linkedTransactionId: string | null;
  updatedBy: string | null;
  updatedAt: string;
  whatsappUrl: string;
  note: string;
}

export interface Plan {
  code: "PREMIUM_MONTHLY" | "PREMIUM_PLUS_MONTHLY";
  name: string;
  amount: Decimal;
  currency: "BRL";
  interval: "MONTHLY";
  features: string[];
  /** Premium Plus permite até 10 contas para operar em equipe. */
  teamAccountLimit: number;
}

export type SubscriptionStatus =
  | "NONE"
  | "PENDING"
  | "ACTIVE"
  | "PAST_DUE"
  | "PAUSED"
  | "CANCELLED"
  | "EXPIRED"
  | "REFUNDED";

export interface Subscription {
  id: string | null;
  status: SubscriptionStatus;
  planCode: Plan["code"] | null;
  provider: string | null;
  amount: string | null;
  currentPeriodStart: string | null;
  currentPeriodEnd: string | null;
  teamAccountLimit: number;
}

/**
 * Indicadores derivados são sempre acompanhados de `available`.
 * Quando o backend não fornece o valor, `available=false` e o valor é null:
 * a interface exibe "indisponível" em vez de inventar um número.
 */
export interface Indicator<T> {
  available: boolean;
  value: T | null;
  calculatedAt?: string;
  note?: string;
}

export interface DashboardSummary {
  periodLabel: string;
  income: Indicator<Decimal>;
  expense: Indicator<Decimal>;
  transactionCount: Indicator<number>;
  virtualSalary: Indicator<Decimal>;
  dailyBudget: Indicator<Decimal>;
  taxReserve: Indicator<Decimal>;
}

export interface TaxSummary {
  competence: string;
  estimatedAmount: string;
  reservedAmount: string;
  paidAmount: string;
  ruleCode: string;
  ruleVersion: string;
  ruleSource: string;
  effectiveFrom: string | null;
  effectiveTo: string | null;
  dueDate: string | null;
  ruleValidated: boolean;
  note: string;
  history: {
    competence: string;
    estimatedAmount: string;
    reservedAmount: string;
    paidAmount: string;
  }[];
}

export interface TaxRule {
  id: string;
  code: string;
  description: string;
  rate: string;
  source: string;
  version: string;
  effectiveFrom: string;
  effectiveTo: string | null;
  active: boolean;
}

export interface MeiDashboard {
  taxYear: number;
  accumulated: string;
  annualLimit: string | null;
  percent: string;
  projection: string | null;
  source: string;
  version: string;
  limitConfigured: boolean;
  alerts: { threshold: number; reached: boolean }[];
  note: string;
}

export interface MonthlyRevenue {
  month: string;
  amount: string;
}

export interface Attachment {
  id: string;
  originalName: string;
  contentType: string | null;
  size: number;
  downloadUrl: string;
  createdAt: string;
}

export interface Team {
  id: string;
  name: string;
  ownerId: string;
  members: User[];
  limit: number;
  availableSlots: number;
}

export interface VirtualSalary {
  id: string;
  formulaVersion: string;
  periodStart: string;
  periodEnd: string;
  averageIncome: string;
  operationalExpenses: string;
  estimatedTaxes: string;
  safetyReserve: string;
  availableCash: string;
  result: string;
  monthsConsidered: number;
  lowHistory: boolean;
  inputs: Record<string, string>;
  notes: string;
  calculatedAt: string;
}

export interface DailyBudget {
  periodStart: string;
  periodEnd: string;
  personalBalance: string;
  plannedExpenses: string;
  daysRemaining: number;
  limit: string;
  notes: string;
  calculatedAt: string;
}

export interface Consent {
  key: string;
  enabled: boolean;
  version: string;
  purpose: string;
  updatedAt: string;
}

export interface PrivacyRequest {
  id: string;
  type: "EXPORT" | "DELETION" | "ACCESS" | "CORRECTION";
  status: "OPEN" | "IN_PROGRESS" | "DONE";
  createdAt: string;
}
