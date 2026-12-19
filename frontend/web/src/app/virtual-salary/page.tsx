"use client";

import { useState } from "react";
import { AppShell } from "@/components/layout/AppShell";
import { Alert, Button, EmptyState, MetricCard, Skeleton } from "@/components/ui";
import { calculateSalary, useVirtualSalary } from "@/services/api-finance";
import { formatBRL } from "@/lib/money";
import { formatDateBR } from "@/lib/date";

export default function VirtualSalaryPage() {
  const result = useVirtualSalary();
  const [busy, setBusy] = useState(false);
  const [actionError, setActionError] = useState<string | null>(null);
  const data = result.data;

  async function handleCalculate() {
    if (busy) return;
    setBusy(true);
    setActionError(null);
    try {
      await calculateSalary();
      result.reload();
    } catch (error) {
      setActionError((error as Error).message);
    } finally {
      setBusy(false);
    }
  }

  const notCalculated = !result.loading && !data;

  return (
    <AppShell title="Salário virtual">
      <div className="page-head">
        <div>
          <h2>Quanto você pode retirar</h2>
          <p>Estimativa calculada no backend, versionada e reproduzível com os mesmos dados.</p>
        </div>
        <Button onClick={handleCalculate} disabled={busy}>
          {busy ? "Calculando…" : data ? "Recalcular" : "Calcular salário"}
        </Button>
      </div>

      <Alert tone="info" title="Isto é uma estimativa, não saldo bancário">
        O cálculo usa receitas efetivamente recebidas, despesas operacionais pagas, reserva de
        segurança e estimativa tributária configurável. Não prometemos que o valor estará disponível
        no banco.
      </Alert>

      {actionError && <Alert tone="danger" title="Não foi possível calcular">{actionError}</Alert>}

      {result.loading && !data ? (
        <div className="grid grid-metrics"><div className="card"><Skeleton height="6rem" /></div></div>
      ) : notCalculated ? (
        <EmptyState
          title="Nenhum cálculo realizado"
          description="Registre movimentações e calcule seu salário virtual para ver a estimativa e seus componentes."
          action={<Button onClick={handleCalculate} disabled={busy}>Calcular agora</Button>}
        />
      ) : data ? (
        <>
          {data.lowHistory && (
            <Alert tone="warning" title="Histórico insuficiente">
              Foram encontrados {data.inputs.monthsWithIncome} meses com receita nos últimos{" "}
              {data.monthsConsidered} meses. Meses sem receita reduzem a média considerada.
            </Alert>
          )}

          <div className="grid grid-metrics">
            <MetricCard
              title="Salário virtual estimado"
              indicator={{
                available: true,
                value: data.result,
                note: `Fórmula ${data.formulaVersion} · calculado em ${data.calculatedAt.slice(0, 10)}`,
              }}
            />
            <MetricCard
              title="Receita média considerada"
              indicator={{ available: true, value: data.averageIncome }}
              hint={`${data.monthsConsidered} meses considerados`}
            />
            <MetricCard
              title="Reserva de segurança"
              indicator={{ available: true, value: data.safetyReserve }}
            />
          </div>

          <section className="card mt-6">
            <h2>Componentes do cálculo</h2>
            <p className="muted">
              Período: {formatDateBR(data.periodStart)} a {formatDateBR(data.periodEnd)} · versão da
              fórmula {data.formulaVersion}.
            </p>
            <div className="table-wrap mt-4">
              <table>
                <caption className="sr-only">Componentes do salário virtual</caption>
                <thead><tr><th scope="col">Componente</th><th scope="col" className="numeric">Valor</th></tr></thead>
                <tbody>
                  <tr><td>Receitas efetivamente recebidas</td><td className="numeric">{formatBRL(data.inputs.receivedIncome)}</td></tr>
                  <tr><td>Despesas operacionais pagas</td><td className="numeric">− {formatBRL(data.operationalExpenses)}</td></tr>
                  <tr><td>Impostos estimados</td><td className="numeric">− {formatBRL(data.estimatedTaxes)}</td></tr>
                  <tr><td>Reserva de segurança</td><td className="numeric">− {formatBRL(data.safetyReserve)}</td></tr>
                  <tr><td>Caixa disponível (limite)</td><td className="numeric">{formatBRL(data.availableCash)}</td></tr>
                  <tr><td><strong>Salário virtual</strong></td><td className="numeric"><strong>{formatBRL(data.result)}</strong></td></tr>
                </tbody>
              </table>
            </div>
            <p className="card-note mt-4">{data.notes}</p>
            <p className="card-note">
              Origem da estimativa de impostos: {data.inputs.estimatedTaxSource}. Regras fiscais
              pendentes de validação por profissional habilitado.
            </p>
          </section>
        </>
      ) : null}
    </AppShell>
  );
}
