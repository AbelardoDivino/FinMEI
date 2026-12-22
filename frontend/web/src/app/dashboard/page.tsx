"use client";

import Link from "next/link";
import { AppShell } from "@/components/layout/AppShell";
import { Alert, EmptyState, MetricCard, Skeleton, StatusBadge } from "@/components/ui";
import { useDashboard, useReceivables, useTransactions } from "@/services/api-finance";
import { formatBRL } from "@/lib/money";
import { formatDateBR } from "@/lib/date";

export default function DashboardPage() {
  const dashboard = useDashboard();
  const recent = useTransactions({ size: 5 });
  const receivables = useReceivables();
  const summary = dashboard.data;
  const transactions = recent.data?.items ?? [];

  const upcoming = (receivables.data ?? [])
    .filter((rec) => rec.status === "PENDING" || rec.status === "OVERDUE")
    .sort((a, b) => a.dueDate.localeCompare(b.dueDate))
    .slice(0, 5);

  const unavailable = (note: string) => ({ available: false, value: null, note });

  return (
    <AppShell title="Visão geral">
      <div className="page-head">
        <div>
          <h2>Sua visão financeira</h2>
          <p>
            Período: {summary?.periodLabel ?? "carregando…"} · movimentações reais do seu usuário.
          </p>
        </div>
        <div className="row">
          <Link className="btn btn-primary" href="/transactions/new?type=INCOME">+ Nova entrada</Link>
          <Link className="btn btn-secondary" href="/transactions/new?type=EXPENSE">+ Nova despesa</Link>
        </div>
      </div>

      {(dashboard.error || recent.error) && (
        <Alert tone="danger" title="Não foi possível carregar os indicadores">
          {dashboard.error ?? recent.error}. Verifique se o backend está em execução.
        </Alert>
      )}

      <Alert tone="info" title="Estimativas não são saldo bancário">
        Os números marcados como indisponíveis dependem de cálculo no backend e de regras ainda
        pendentes de decisão/validação. Nenhum valor foi inventado para preencher estes cartões.
      </Alert>

      {summary?.transactionCount?.value === 0 && (
        <section className="card onboarding">
          <p className="lp-kicker">PRIMEIROS PASSOS</p>
          <h2>Seu painel está pronto. Vamos começar?</h2>
          <p className="muted">
            Três passos para ter uma visão real do seu negócio. Nenhum valor é preenchido sem você registrar.
          </p>
          <div className="onboarding-steps">
            <div><span>1</span> Registre sua primeira entrada recebida</div>
            <div><span>2</span> Registre uma despesa paga</div>
            <div><span>3</span> Acompanhe os indicadores e suas cobranças aqui</div>
          </div>
          <Link className="btn btn-primary" href="/transactions/new?type=INCOME">
            Registrar primeira entrada
          </Link>
        </section>
      )}

      {dashboard.loading && !summary ? (
        <div className="grid grid-metrics">
          {[1, 2, 3, 4].map((n) => <div className="card" key={n}><Skeleton height="5rem" /></div>)}
        </div>
      ) : (
        <div className="grid grid-metrics">
          <MetricCard
            title="Entradas recebidas"
            indicator={summary?.income ?? unavailable("Carregando…")}
          />
          <MetricCard
            title="Saídas pagas"
            indicator={summary?.expense ?? unavailable("Carregando…")}
          />
          <MetricCard
            title="Movimentações registradas"
            indicator={summary?.transactionCount ?? unavailable("Carregando…")}
            hint="Inclui pendentes e futuras."
          />
          <MetricCard
            title="Salário virtual"
            indicator={summary?.virtualSalary ?? unavailable("Fórmula versionada a definir no backend.")}
          />
          <MetricCard
            title="Quanto posso gastar hoje"
            indicator={summary?.dailyBudget ?? unavailable("Requer saldo pessoal e compromissos.")}
          />
          <MetricCard
            title="Reserva virtual de impostos"
            indicator={summary?.taxReserve ?? unavailable("Regras tributárias pendentes de validação.")}
          />
        </div>
      )}

      <div className="grid grid-2 mt-6">
        <section className="card">
          <div className="row" style={{ justifyContent: "space-between" }}>
            <h2>Últimas movimentações</h2>
            <Link href="/transactions" className="btn btn-ghost btn-sm">Ver todas</Link>
          </div>
          {recent.loading && transactions.length === 0 ? (
            <Skeleton height="8rem" />
          ) : transactions.length === 0 ? (
            <EmptyState
              title="Nenhuma movimentação"
              description="Registre uma entrada ou despesa para ver o histórico aqui."
            />
          ) : (
            <div className="list">
              {transactions.map((tx) => (
                <div className="list-item" key={tx.id}>
                  <div className="list-item-main">
                    <div className="list-item-title">{tx.description}</div>
                    <div className="list-item-sub">
                      {formatDateBR(tx.transactionDate)} · {tx.categoryName}
                    </div>
                  </div>
                  <div style={{ textAlign: "right" }}>
                    <div style={{ fontWeight: 700, fontVariantNumeric: "tabular-nums" }}>
                      {tx.type === "INCOME" ? "+" : "−"} {formatBRL(tx.amount)}
                    </div>
                    <StatusBadge status={tx.status} />
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>

        <section className="card">
          <div className="row" style={{ justifyContent: "space-between" }}>
            <h2>Cobranças próximas</h2>
            <Link href="/receivables" className="btn btn-ghost btn-sm">Ver todas</Link>
          </div>
          {upcoming.length === 0 ? (
            <EmptyState
              title="Nenhuma cobrança pendente"
              description="Cobranças pendentes e vencidas aparecem aqui."
            />
          ) : (
            <div className="list">
              {upcoming.map((rec) => (
                <div className="list-item" key={rec.id}>
                  <div className="list-item-main">
                    <div className="list-item-title">{rec.description}</div>
                    <div className="list-item-sub">{rec.clientName} · vence em {formatDateBR(rec.dueDate)}</div>
                  </div>
                  <div style={{ textAlign: "right" }}>
                    <div style={{ fontWeight: 700 }}>{formatBRL(rec.amount)}</div>
                    <StatusBadge status={rec.status} />
                  </div>
                </div>
              ))}
            </div>
          )}
          <p className="card-note">
            Dados reais das suas cobranças. Valores a receber não são dinheiro recebido e não entram
            nas entradas acima.
          </p>
        </section>
      </div>
    </AppShell>
  );
}
