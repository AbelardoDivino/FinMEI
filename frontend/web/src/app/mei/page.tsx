"use client";

import { AppShell } from "@/components/layout/AppShell";
import { Alert, MetricCard, Skeleton } from "@/components/ui";
import { useMeiDashboard, useMeiRevenue } from "@/services/api-finance";
import { formatBRL } from "@/lib/money";

export default function MeiPage() {
  const dashboard = useMeiDashboard();
  const revenue = useMeiRevenue();
  const data = dashboard.data;

  return (
    <AppShell title="Radar MEI">
      <div className="page-head">
        <div>
          <h2>Acompanhamento do exercício</h2>
          <p>Faturamento realizado, limite configurado e projeção anual aproximada.</p>
        </div>
      </div>

      <Alert tone="info" title="Projeção não é declaração fiscal">
        A projeção depende dos registros informados e de regra versionada por exercício. Ela não é
        uma declaração nem orientação fiscal oficial.
      </Alert>

      {(dashboard.error || revenue.error) && (
        <Alert tone="danger" title="Não foi possível carregar">
          {dashboard.error ?? revenue.error}
        </Alert>
      )}

      {dashboard.loading && !data ? (
        <div className="grid grid-metrics"><div className="card"><Skeleton height="6rem" /></div></div>
      ) : data ? (
        <>
          {!data.limitConfigured && (
            <Alert tone="warning" title="Limite não configurado">
              O limite anual deste exercício não foi informado no ambiente. Defina `MEI_ANNUAL_LIMIT`
              e valide a regra com contador antes de usar a projeção.
            </Alert>
          )}
          <div className="grid grid-metrics">
            <MetricCard
              title="Faturamento acumulado"
              indicator={{ available: true, value: data.accumulated }}
              hint={`Exercício ${data.taxYear}`}
            />
            <MetricCard
              title="Limite configurado"
              indicator={{
                available: data.limitConfigured,
                value: data.annualLimit,
                note: data.limitConfigured ? undefined : "Não configurado para o exercício.",
              }}
            />
            <MetricCard
              title="Percentual do limite"
              indicator={{ available: data.limitConfigured, value: `${data.percent}%` }}
              monetary={false}
            />
            <MetricCard
              title="Projeção anual"
              indicator={{
                available: data.projection !== null,
                value: data.projection,
                note: data.projection === null ? "Requer limite configurado." : "Estimativa, não garantia.",
              }}
            />
          </div>
          <p className="card-note mt-4">
            Origem da regra: {data.source} · versão {data.version}. {data.note}
          </p>
          <div className="row mt-4">
            {data.alerts.map((alert) => (
              <span key={alert.threshold}
                className={`badge ${alert.reached ? "badge-danger" : "badge-neutral"}`}>
                {alert.threshold}% {alert.reached ? "atingido" : "não atingido"}
              </span>
            ))}
          </div>
        </>
      ) : null}

      <section className="card mt-6">
        <h2>Faturamento mensal ({new Date().getUTCFullYear()})</h2>
        {revenue.loading && !revenue.data ? (
          <Skeleton height="8rem" />
        ) : revenue.data?.length ? (
          <div className="table-wrap">
            <table>
              <caption className="sr-only">Faturamento mensal do exercício</caption>
              <thead><tr>
                <th scope="col">Mês</th>
                <th scope="col" className="numeric">Faturamento recebido</th>
              </tr></thead>
              <tbody>
                {revenue.data.map((month) => (
                  <tr key={month.month}>
                    <td>{month.month}</td>
                    <td className="numeric">{formatBRL(month.amount)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : null}
        <p className="card-note mt-4">
          Apenas entradas efetivamente recebidas entram no faturamento.
        </p>
      </section>
    </AppShell>
  );
}
