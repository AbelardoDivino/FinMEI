"use client";

import { useState } from "react";
import { AppShell } from "@/components/layout/AppShell";
import { Alert, Button, EmptyState, Field, MetricCard, Skeleton } from "@/components/ui";
import { payTax, reserveTax, useTaxRules, useTaxes } from "@/services/api-finance";
import { formatBRL } from "@/lib/money";
import { toCents } from "@/lib/money";
import { formatDateBR } from "@/lib/date";

export default function TaxesPage() {
  const taxes = useTaxes();
  const rules = useTaxRules();
  const [amount, setAmount] = useState("");
  const [paidDate, setPaidDate] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const data = taxes.data;

  async function submit(action: "reserve" | "pay") {
    if (!data || busy) return;
    let cents = 0n;
    try { cents = toCents(amount); } catch { setError("Informe um valor válido."); return; }
    if (cents <= 0n) { setError("O valor deve ser maior que zero."); return; }
    setBusy(true);
    setError(null);
    try {
      if (action === "reserve") await reserveTax(data.competence, amount);
      else await payTax(data.competence, amount, paidDate || undefined);
      setAmount("");
      setPaidDate("");
      taxes.reload();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AppShell title="Cofre de impostos">
      <div className="page-head">
        <div>
          <h2>Reserva virtual para tributos</h2>
          <p>Ajuda a separar contabilmente valores destinados a impostos — sem guardar dinheiro.</p>
        </div>
      </div>

      <Alert tone="warning" title="Limitações importantes">
        Este é um cofre <strong>virtual</strong>: não é conta bancária nem custódia. Não prometemos
        cobrir todos os tributos, não emitimos guia oficial e não substituímos contador.
      </Alert>

      {error && <Alert tone="danger" title="Não foi possível registrar">{error}</Alert>}
      {taxes.error && <Alert tone="danger" title="Não foi possível carregar">{taxes.error}</Alert>}

      {taxes.loading && !data ? (
        <div className="grid grid-metrics"><div className="card"><Skeleton height="6rem" /></div></div>
      ) : data ? (
        <>
          {!data.ruleValidated && (
            <Alert tone="warning" title="Regra não validada">
              A regra vigente é ilustrativa (taxa 0) com origem: {data.ruleSource}. Nenhuma
              estimativa fiscal foi inventada; valide com contador antes de usar.
            </Alert>
          )}
          <div className="grid grid-metrics">
            <MetricCard title="Valor estimado" indicator={{ available: true, value: data.estimatedAmount }} />
            <MetricCard title="Valor reservado" indicator={{ available: true, value: data.reservedAmount }} />
            <MetricCard title="Imposto pago registrado" indicator={{ available: true, value: data.paidAmount }} />
          </div>
          <p className="card-note mt-4">
            Competência {data.competence} · vencimento {data.dueDate ? formatDateBR(data.dueDate) : "não informado"} ·
            regra {data.ruleVersion} ({data.ruleCode})
          </p>
          <p className="card-note">{data.note}</p>
        </>
      ) : null}

      <div className="grid grid-2 mt-6">
        <section className="card">
          <h2>Registrar reserva</h2>
          <p className="muted">Valor separado contabilmente pelo usuário (não movimenta dinheiro).</p>
          <Field label="Valor (R$)" htmlFor="reserve-amount">
            <input className="input" id="reserve-amount" inputMode="decimal" value={amount}
              onChange={(event) => setAmount(event.target.value)} placeholder="0,00" />
          </Field>
          <Button disabled={busy || !data} onClick={() => submit("reserve")}>
            Registrar reserva
          </Button>
        </section>
        <section className="card">
          <h2>Registrar pagamento</h2>
          <p className="muted">Pagamento efetivamente realizado, com data opcional.</p>
          <Field label="Valor (R$)" htmlFor="pay-amount">
            <input className="input" id="pay-amount" inputMode="decimal" value={amount}
              onChange={(event) => setAmount(event.target.value)} placeholder="0,00" />
          </Field>
          <Field label="Data do pagamento" htmlFor="pay-date">
            <input className="input" id="pay-date" type="date" value={paidDate}
              onChange={(event) => setPaidDate(event.target.value)} />
          </Field>
          <Button disabled={busy || !data} onClick={() => submit("pay")}>
            Registrar pagamento
          </Button>
        </section>
      </div>

      <section className="card mt-6">
        <h2>Histórico por competência</h2>
        {data?.history.length ? (
          <div className="table-wrap">
            <table>
              <caption className="sr-only">Histórico de competências</caption>
              <thead><tr>
                <th scope="col">Competência</th>
                <th scope="col" className="numeric">Estimado</th>
                <th scope="col" className="numeric">Reservado</th>
                <th scope="col" className="numeric">Pago</th>
              </tr></thead>
              <tbody>
                {data.history.map((item) => (
                  <tr key={item.competence}>
                    <td>{item.competence}</td>
                    <td className="numeric">{formatBRL(item.estimatedAmount)}</td>
                    <td className="numeric">{formatBRL(item.reservedAmount)}</td>
                    <td className="numeric">{formatBRL(item.paidAmount)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <EmptyState title="Nenhuma competência" description="Registre uma reserva para iniciar o histórico." />
        )}
      </section>

      <section className="card mt-6">
        <h2>Regras aplicáveis</h2>
        {rules.data?.length ? (
          <div className="list">
            {rules.data.map((rule) => (
              <div className="list-item" key={rule.id}>
                <div className="list-item-main">
                  <div className="list-item-title">{rule.description}</div>
                  <div className="list-item-sub">
                    {rule.source} · versão {rule.version} · vigência a partir de {formatDateBR(rule.effectiveFrom)}
                  </div>
                </div>
                <span className="badge badge-warning">{(Number(rule.rate) * 100).toFixed(2)}%</span>
              </div>
            ))}
          </div>
        ) : <Skeleton height="3rem" />}
      </section>
    </AppShell>
  );
}
