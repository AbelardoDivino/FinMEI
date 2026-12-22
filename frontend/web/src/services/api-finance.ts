"use client";

import { useCallback, useEffect, useState } from "react";
import { apiFetch } from "@/lib/api";
import type {
  Attachment,
  Category,
  Client,
  Consent,
  DailyBudget,
  MeiDashboard,
  MonthlyRevenue,
  DashboardSummary,
  Plan,
  PrivacyRequest,
  Receivable,
  Subscription,
  TaxRule,
  TaxSummary,
  Team,
  Transaction,
  User,
  VirtualSalary,
  TransactionStatus,
  TransactionType,
} from "@/types";

export interface Paged<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface TransactionPayload {
  type: TransactionType;
  description: string;
  amount: string;
  categoryId: string;
  status: TransactionStatus;
  transactionDate: string;
  clientId?: string;
  notes?: string;
}

type IndicatorApi = { available: boolean; value: string | null; note: string };
type DashboardApi = {
  periodLabel: string;
  income: string;
  expense: string;
  transactionCount: number;
  salary: IndicatorApi;
  dailyBudget: IndicatorApi;
  taxReserve: IndicatorApi;
  calculatedAt: string;
};

function useResource<T>(path: string | null) {
  const [data, setData] = useState<T | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [version, setVersion] = useState(0);
  const reload = useCallback(() => setVersion((v) => v + 1), []);

  useEffect(() => {
    if (!path) return;
    let active = true;
    setLoading(true);
    apiFetch<T>(path)
      .then((result) => { if (active) { setData(result); setError(null); } })
      .catch((err: Error) => { if (active) setError(err.message); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [path, version]);

  return { data, loading, error, reload };
}

export function useCategories() {
  return useResource<Category[]>("/categories");
}

export function usePlans() {
  return useResource<Plan[]>("/plans");
}

export interface CheckoutResult {
  provider: string;
  providerSubscriptionId: string;
  checkoutUrl: string;
  status: string;
}

export async function exportMyData(): Promise<Record<string, unknown>> {
  return apiFetch<Record<string, unknown>>("/users/me/export");
}

export function useConsents() {
  return useResource<Consent[]>("/users/me/consents");
}

export function updateConsent(key: string, enabled: boolean): Promise<Consent> {
  return apiFetch<Consent>("/users/me/consents", {
    method: "PUT",
    body: JSON.stringify({ key, enabled }),
  });
}

export function usePrivacyRequests() {
  return useResource<PrivacyRequest[]>("/users/me/privacy-requests");
}

export function requestPrivacy(type: "ACCESS" | "EXPORT" | "CORRECTION" | "DELETION"): Promise<PrivacyRequest> {
  return apiFetch<PrivacyRequest>("/users/me/privacy-requests", {
    method: "POST",
    body: JSON.stringify({ type }),
  });
}

export function requestAccountDeletion(): Promise<unknown> {
  return apiFetch<unknown>("/users/me", { method: "DELETE" });
}

export function useSubscription() {
  return useResource<Subscription>("/subscriptions/me");
}

export function startCheckout(planCode: string): Promise<CheckoutResult> {
  return apiFetch<CheckoutResult>("/subscriptions/checkout", {
    method: "POST",
    body: JSON.stringify({ planCode }),
  });
}

export function cancelSubscription(): Promise<Subscription> {
  return apiFetch<Subscription>("/subscriptions/cancel", { method: "POST" });
}

/** Confirmação SIMULADA em desenvolvimento, via webhook assinado — nunca em produção. */
export function simulateSandboxWebhook(providerSubscriptionId: string): Promise<{
  duplicate: boolean;
  result: string;
  outcome: string;
}> {
  return apiFetch("/payments/sandbox/simulate-webhook", {
    method: "POST",
    body: JSON.stringify({ providerSubscriptionId }),
  });
}

export function useClients() {
  return useResource<Client[]>("/clients");
}

export function createClient(payload: {
  name: string; document?: string; email?: string; phone?: string;
}): Promise<Client> {
  return apiFetch<Client>("/clients", { method: "POST", body: JSON.stringify(payload) });
}

export function updateClient(id: string, payload: {
  name: string; document?: string; email?: string; phone?: string;
}): Promise<Client> {
  return apiFetch<Client>(`/clients/${id}`, { method: "PUT", body: JSON.stringify(payload) });
}

export function deleteClient(id: string): Promise<null> {
  return apiFetch<null>(`/clients/${id}`, { method: "DELETE" });
}

export function useReceivables() {
  return useResource<Receivable[]>("/receivables");
}

export function createReceivable(payload: {
  clientId: string; description: string; amount: string; dueDate: string;
}): Promise<Receivable> {
  return apiFetch<Receivable>("/receivables", { method: "POST", body: JSON.stringify(payload) });
}

export function markReceivableReceived(id: string): Promise<Receivable> {
  return apiFetch<Receivable>(`/receivables/${id}/mark-received`, { method: "POST" });
}

export function cancelReceivable(id: string): Promise<Receivable> {
  return apiFetch<Receivable>(`/receivables/${id}/cancel`, { method: "POST" });
}

export function deleteReceivable(id: string): Promise<null> {
  return apiFetch<null>(`/receivables/${id}`, { method: "DELETE" });
}

export function useTaxes() {
  return useResource<TaxSummary>("/taxes");
}

export function useTaxRules() {
  return useResource<TaxRule[]>("/taxes/rules");
}

export function reserveTax(competence: string, amount: string): Promise<null> {
  return apiFetch<null>("/taxes/reservations", {
    method: "POST",
    body: JSON.stringify({ competence, amount }),
  });
}

export function payTax(competence: string, amount: string, paidDate?: string): Promise<null> {
  return apiFetch<null>("/taxes/payments", {
    method: "POST",
    body: JSON.stringify({ competence, amount, paidDate }),
  });
}

export function useMeiDashboard() {
  return useResource<MeiDashboard>("/mei/dashboard");
}

export function useMeiRevenue() {
  return useResource<MonthlyRevenue[]>("/mei/revenue");
}

export function useAttachments(transactionId: string | null) {
  return useResource<Attachment[]>(transactionId ? `/transactions/${transactionId}/attachments` : null);
}

export function uploadAttachment(transactionId: string, file: File): Promise<Attachment> {
  const body = new FormData();
  body.append("file", file);
  return apiFetch<Attachment>(`/transactions/${transactionId}/attachments`, {
    method: "POST",
    body,
  });
}

export function deleteAttachment(id: string): Promise<null> {
  return apiFetch<null>(`/attachments/${id}`, { method: "DELETE" });
}

export function useVirtualSalary() {
  return useResource<VirtualSalary>("/virtual-salary");
}

export function useDailyBudget() {
  return useResource<DailyBudget>("/daily-budget");
}

export function useTeam() {
  return useResource<Team>("/teams/me");
}

export function createTeam(name: string): Promise<Team> {
  return apiFetch<Team>("/teams", { method: "POST", body: JSON.stringify({ name }) });
}

export function addTeamMember(email: string): Promise<Team> {
  return apiFetch<Team>("/teams/members", { method: "POST", body: JSON.stringify({ email }) });
}

export function removeTeamMember(userId: string): Promise<Team> {
  return apiFetch<Team>(`/teams/members/${encodeURIComponent(userId)}`, { method: "DELETE" });
}

/** Helper de desenvolvimento: altera o plano para testar direitos sem pagamento real. */
export function assignDevPlan(planCode: string): Promise<User> {
  return apiFetch<User>("/users/dev-plan", { method: "POST", body: JSON.stringify({ planCode }) });
}

export function calculateSalary(): Promise<VirtualSalary> {
  return apiFetch<VirtualSalary>("/virtual-salary/calculate", { method: "POST" });
}

export function configureDailyBudget(periodStart: string, periodEnd: string): Promise<DailyBudget> {
  return apiFetch<DailyBudget>("/daily-budget/config", {
    method: "PUT",
    body: JSON.stringify({ periodStart, periodEnd }),
  });
}

export interface TransactionFilters {
  type?: TransactionType | "ALL";
  status?: TransactionStatus | "ALL";
  categoryId?: string;
  /** Datas no formato ISO (yyyy-mm-dd), enviadas ao backend como from/to. */
  from?: string;
  to?: string;
  page?: number;
  size?: number;
}

export function useTransactions(filters: TransactionFilters = {}) {
  const { type, status, categoryId, from, to, page = 0, size = 10 } = filters;
  const params = new URLSearchParams({ page: String(page), size: String(size) });
  if (type && type !== "ALL") params.set("type", type);
  if (status && status !== "ALL") params.set("status", status);
  if (categoryId && categoryId !== "ALL") params.set("categoryId", categoryId);
  if (from) params.set("from", from);
  if (to) params.set("to", to);
  return useResource<Paged<Transaction>>(`/transactions?${params.toString()}`);
}

export function useDashboard() {
  const result = useResource<DashboardApi>("/dashboard");
  const mapped: DashboardSummary | null = result.data
    ? {
        periodLabel: result.data.periodLabel,
        income: {
          available: true,
          value: result.data.income,
          note: "Apenas movimentações recebidas. Valores a receber não entram.",
        },
        expense: {
          available: true,
          value: result.data.expense,
          note: "Apenas despesas pagas. Compromissos futuros não entram.",
        },
        transactionCount: { available: true, value: result.data.transactionCount },
        virtualSalary: result.data.salary,
        dailyBudget: result.data.dailyBudget,
        taxReserve: result.data.taxReserve,
      }
    : null;
  return { ...result, data: mapped };
}

export function createTransaction(payload: TransactionPayload): Promise<Transaction> {
  return apiFetch<Transaction>("/transactions", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function updateTransaction(id: string, payload: TransactionPayload): Promise<Transaction> {
  return apiFetch<Transaction>(`/transactions/${id}`, {
    method: "PUT",
    body: JSON.stringify(payload),
  });
}

export function deleteTransaction(id: string): Promise<null> {
  return apiFetch<null>(`/transactions/${id}`, { method: "DELETE" });
}
