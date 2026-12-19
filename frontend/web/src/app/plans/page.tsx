"use client";

import { AppShell } from "@/components/layout/AppShell";
import { Alert, Button, EmptyState, MetricCard, Skeleton, StatusBadge } from "@/components/ui";
import { useDemoData } from "@/services/store";
import { usePlans } from "@/services/api-finance";
import { formatBRL } from "@/lib/money";

export default function PlansPage() {
  const store = useDemoData();
  const plans = usePlans();

  return (
    <AppShell title="Plano e assinatura">
      <div className="page-head">
        <div>
          <h2>Planos</h2>
          <p>
            Preços, recursos e limites vêm da configuração centralizada no backend — o frontend
            não é fonte de verdade.
          </p>
        </div>
      </div>

      <Alert tone="warning" title="Pagamentos ainda não integrados">
        Nenhum pagamento real é processado nesta fase. O Premium <strong>nunca</strong> é liberado
        apenas pelo retorno do navegador: a confirmação virá do webhook validado pelo backend na
        Fase 6.
      </Alert>

      {plans.error && (
        <Alert tone="danger" title="Não foi possível carregar os planos">
          {plans.error}
        </Alert>
      )}

      <div className="grid grid-metrics">
        <MetricCard
          title="Situação da assinatura"
          indicator={{ available: true, value: store.subscription.status }}
          monetary={false}
        />
        <MetricCard
          title="Plano atual"
          indicator={{
            available: store.subscription.planCode !== null,
            value: store.subscription.planCode,
            note: "Nenhum plano ativo nesta demonstração.",
          }}
          monetary={false}
        />
      </div>
      <div className="row mt-4"><StatusBadge status={store.subscription.status} /></div>

      <div className="grid grid-2 mt-6">
        {plans.loading && plans.data === null ? (
          <div className="card"><Skeleton height="10rem" /></div>
        ) : plans.data?.length ? (
          plans.data.map((plan) => {
            const team = plan.teamAccountLimit > 1;
            return (
              <section className="card" key={plan.code}>
                <div className="row" style={{ justifyContent: "space-between" }}>
                  <h2>{plan.name}</h2>
                  {team && <span className="badge badge-info">Equipe</span>}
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
                <Button className="mt-4" onClick={store.startCheckout}>
                  Iniciar checkout (demonstração)
                </Button>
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

      {(store.subscription.status === "ACTIVE" || store.subscription.status === "PENDING") && (
        <section className="card mt-6">
          <h2>Cancelamento</h2>
          <p className="muted">
            O cancelamento pode ser solicitado a qualquer momento, sem etapas ocultas.
          </p>
          <Button variant="secondary" onClick={store.cancelSubscription}>
            Solicitar cancelamento
          </Button>
        </section>
      )}
    </AppShell>
  );
}
