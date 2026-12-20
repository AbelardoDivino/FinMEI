"use client";

import { useState } from "react";
import { AppShell } from "@/components/layout/AppShell";
import { Alert, Button, EmptyState, MetricCard, Skeleton, StatusBadge } from "@/components/ui";
import {
  cancelSubscription,
  simulateSandboxWebhook,
  startCheckout,
  usePlans,
  useSubscription,
} from "@/services/api-finance";
import type { CheckoutResult } from "@/services/api-finance";
import { formatBRL } from "@/lib/money";

export default function PlansPage() {
  const plans = usePlans();
  const subscription = useSubscription();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [checkout, setCheckout] = useState<CheckoutResult | null>(null);
  const sub = subscription.data;

  async function handleCheckout(planCode: string) {
    if (busy) return;
    setBusy(true);
    setError(null);
    try {
      const result = await startCheckout(planCode);
      if (result.checkoutUrl.includes("sandbox=")) {
        // Sandbox de desenvolvimento: confirmação apenas por webhook assinado.
        setCheckout(result);
      } else {
        window.location.href = result.checkoutUrl; // checkout real do provedor
      }
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function confirmSandbox() {
    if (!checkout || busy) return;
    setBusy(true);
    setError(null);
    try {
      await simulateSandboxWebhook(checkout.providerSubscriptionId);
      setCheckout(null);
      subscription.reload();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function handleCancel() {
    if (busy) return;
    setBusy(true);
    setError(null);
    try {
      await cancelSubscription();
      subscription.reload();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AppShell title="Plano e assinatura">
      <div className="page-head">
        <div>
          <h2>Planos</h2>
          <p>
            Preços, recursos e limites vêm do catálogo no backend. A ativação depende da
            confirmação do provedor — o retorno do navegador não libera acesso.
          </p>
        </div>
      </div>

      <Alert tone="info" title="Como funciona a contratação">
        O checkout é criado no backend. O acesso Premium só é liberado após um webhook validado e
        idempotente. Nunca liberamos acesso apenas porque a página de pagamento retornou.
      </Alert>

      {error && <Alert tone="danger" title="Não foi possível concluir">{error}</Alert>}
      {subscription.error && (
        <Alert tone="danger" title="Não foi possível carregar a assinatura">{subscription.error}</Alert>
      )}

      <div className="grid grid-metrics">
        <MetricCard
          title="Situação da assinatura"
          indicator={{ available: true, value: sub?.status ?? "NONE" }}
          monetary={false}
        />
        <MetricCard
          title="Plano atual"
          indicator={{
            available: sub?.planCode !== null && sub?.planCode !== undefined,
            value: sub?.planCode ?? null,
            note: sub?.planCode ? undefined : "Nenhuma assinatura ativa.",
          }}
          monetary={false}
        />
      </div>
      <div className="row mt-4"><StatusBadge status={sub?.status ?? "NONE"} /></div>

      {checkout && (
        <section className="card mt-6">
          <h2>Checkout {checkout.provider} iniciado</h2>
          <p className="muted">
            Status: <strong>{checkout.status}</strong> · ID: {checkout.providerSubscriptionId}
          </p>
          <Alert tone="warning" title="Confirmação de desenvolvimento">
            Este é o sandbox: nenhum pagamento real foi feito. Clique abaixo para simular o
            webhook <strong>assinado</strong> que confirma a assinatura.
          </Alert>
          <Button onClick={confirmSandbox} disabled={busy}>
            {busy ? "Confirmando…" : "Simular webhook e ativar"}
          </Button>
        </section>
      )}

      <div className="grid grid-2 mt-6">
        {plans.loading && plans.data === null ? (
          <div className="card"><Skeleton height="10rem" /></div>
        ) : plans.data?.length ? (
          plans.data.map((plan) => {
            const team = plan.teamAccountLimit > 1;
            const atual = sub?.planCode === plan.code && sub?.status === "ACTIVE";
            return (
              <section className="card" key={plan.code}>
                <div className="row" style={{ justifyContent: "space-between" }}>
                  <h2>{plan.name}</h2>
                  {team && <span className="badge badge-info">Equipe</span>}
                  {atual && <span className="badge badge-success">Atual</span>}
                </div>
                <p className="card-value">{formatBRL(plan.amount)}</p>
                <p className="muted">por mês · plano {plan.code}</p>
                <div className="stack mt-4">
                  {plan.features.map((feature) => (
                    <div className="list-item" key={feature}>
                      <div className="list-item-main">
                        <div className="list-item-title">{feature}</div>
                      </div>
                    </div>
                  ))}
                </div>
                {team && (
                  <p className="card-note">
                    Limite de equipe: <strong>{plan.teamAccountLimit} contas</strong> operando no
                    mesmo espaço de trabalho.
                  </p>
                )}
                {!atual && (
                  <Button className="mt-4" disabled={busy} onClick={() => handleCheckout(plan.code)}>
                    {busy ? "Abrindo checkout…" : "Contratar"}
                  </Button>
                )}
              </section>
            );
          })
        ) : (
          <EmptyState
            title="Nenhum plano disponível"
            description="Verifique se o backend está em execução."
          />
        )}
      </div>

      {sub && (sub.status === "ACTIVE" || sub.status === "PENDING") && (
        <section className="card mt-6">
          <h2>Cancelamento</h2>
          <p className="muted">
            O cancelamento pode ser solicitado a qualquer momento, sem etapas ocultas.
          </p>
          <Button variant="secondary" disabled={busy} onClick={handleCancel}>
            Solicitar cancelamento
          </Button>
        </section>
      )}
    </AppShell>
  );
}
