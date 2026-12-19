"use client";

import { useState } from "react";
import { AppShell } from "@/components/layout/AppShell";
import { Alert, Button, Field, MetricCard, Skeleton } from "@/components/ui";
import { configureDailyBudget, useDailyBudget } from "@/services/api-finance";
import { formatBRL } from "@/lib/money";
import { formatDateBR, todayISO, addDaysISO } from "@/lib/date";

export default function DailyBudgetPage() {
  const result = useDailyBudget();
  const [start, setStart] = useState(todayISO());
  const [end, setEnd] = useState(addDaysISO(todayISO(), 29));
  const [busy, setBusy] = useState(false);
  const [actionError, setActionError] = useState<string | null>(null);
  const data = result.data;

  async function handleConfigure(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    setBusy(true);
    setActionError(null);
    try {
      await configureDailyBudget(start, end);
      result.reload();
    } catch (error) {
      setActionError((error as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AppShell title="Limite diário">
      <div className="page-head">
        <div>
          <h2>Quanto posso gastar hoje</h2>
          <p>Um limite de planejamento, não uma garantia de saldo em conta.</p>
        </div>
      </div>

      <Alert tone="info" title="Estimativa de planejamento">
        O limite considera saldo pessoal disponível, despesas pessoais previstas e dias restantes.
        Valores reservados para impostos ou para a operação do negócio não são dinheiro livre e
        não entram neste cálculo.
      </Alert>

      {(result.error || actionError) && (
        <Alert tone="danger" title="Não foi possível carregar o limite">
          {actionError ?? result.error}
        </Alert>
      )}

      {result.loading && !data ? (
        <div className="grid grid-metrics"><div className="card"><Skeleton height="6rem" /></div></div>
      ) : data ? (
        <>
          <div className="grid grid-metrics">
            <MetricCard
              title="Limite diário estimado"
              indicator={{ available: true, value: data.limit, note: data.notes }}
            />
            <MetricCard
              title="Saldo pessoal disponível"
              indicator={{ available: true, value: data.personalBalance }}
              hint="Derivado do salário virtual."
            />
            <MetricCard
              title="Dias restantes no período"
              indicator={{ available: true, value: data.daysRemaining }}
              hint={`${formatDateBR(data.periodStart)} a ${formatDateBR(data.periodEnd)}`}
            />
            <MetricCard
              title="Compromissos pessoais previstos"
              indicator={{ available: true, value: data.plannedExpenses }}
              hint="Reduzem o limite diário."
            />
          </div>
          <p className="card-note mt-4">Atualizado em {data.calculatedAt.slice(0, 10)}.</p>
        </>
      ) : null}

      <section className="card mt-6">
        <h2>Configuração do período</h2>
        <p className="muted">Ajuste o período e recalcule o limite com os dados atuais.</p>
        <form onSubmit={handleConfigure} noValidate>
          <div className="grid grid-2">
            <Field label="Início do período" htmlFor="period-start">
              <input className="input" id="period-start" type="date" value={start}
                onChange={(event) => setStart(event.target.value)} />
            </Field>
            <Field label="Fim do período" htmlFor="period-end">
              <input className="input" id="period-end" type="date" value={end}
                onChange={(event) => setEnd(event.target.value)} />
            </Field>
          </div>
          <Button type="submit" disabled={busy}>{busy ? "Recalculando…" : "Recalcular limite"}</Button>
        </form>
      </section>
    </AppShell>
  );
}
