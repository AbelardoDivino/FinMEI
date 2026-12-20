"use client";

import { useState } from "react";
import Link from "next/link";
import { AppShell } from "@/components/layout/AppShell";
import { Alert, Button, ConfirmModal, EmptyState, Skeleton, StatusBadge } from "@/components/ui";
import { useSession } from "@/services/session";
import {
  exportMyData,
  requestAccountDeletion,
  requestPrivacy,
  updateConsent,
  useConsents,
  usePrivacyRequests,
} from "@/services/api-finance";
import { formatDateTimeBR } from "@/lib/date";

const RIGHTS = [
  { type: "ACCESS", label: "Confirmar tratamento e acessar dados", description: "Consulta do que é mantido sobre você." },
  { type: "CORRECTION", label: "Corrigir dados", description: "Dados incompletos, inexatos ou desatualizados." },
  { type: "EXPORT", label: "Portabilidade / exportação", description: "Exportação dos seus dados em formato legível." },
  { type: "DELETION", label: "Exclusão de conta", description: "Anonimização ou eliminação, observadas obrigações legais." },
] as const;

export default function ProfilePage() {
  const { user } = useSession();
  const consents = useConsents();
  const requests = usePrivacyRequests();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [pendingDeletion, setPendingDeletion] = useState(false);
  const [deletionRequested, setDeletionRequested] = useState(false);
  const [message, setMessage] = useState<string | null>(null);

  const analytics = consents.data?.find((item) => item.key === "analytics")?.enabled ?? false;
  const marketing = consents.data?.find((item) => item.key === "marketing")?.enabled ?? false;

  async function run(action: () => Promise<unknown>, success?: string) {
    if (busy) return;
    setBusy(true);
    setError(null);
    setMessage(null);
    try {
      await action();
      consents.reload();
      requests.reload();
      if (success) setMessage(success);
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function handleExport() {
    if (busy) return;
    setBusy(true);
    setError(null);
    try {
      const data = await exportMyData();
      const blob = new Blob([JSON.stringify(data, null, 2)], { type: "application/json" });
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = `finmei-export-${new Date().toISOString().slice(0, 10)}.json`;
      link.click();
      URL.revokeObjectURL(url);
      setMessage("Exportação gerada e baixada com sucesso.");
      requests.reload();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AppShell title="Perfil e privacidade">
      <div className="page-head">
        <div>
          <h2>Sua conta e seus dados</h2>
          <p>Veja como seus dados são tratados e exerça seus direitos de titular.</p>
        </div>
      </div>

      <Alert tone="info" title="Privacidade por design">
        Esta é uma diretriz de produto/engenharia, não parecer jurídico. Bases legais, prazos de
        retenção e obrigações devem ser validados pelo controlador com apoio jurídico/DPO.
      </Alert>

      {error && <Alert tone="danger" title="Não foi possível concluir">{error}</Alert>}
      {message && <Alert tone="info" title="Concluído">{message}</Alert>}
      {(user?.accountStatus === "PENDING_DELETION" || deletionRequested) && (
        <Alert tone="warning" title="Exclusão solicitada">
          Seu pedido de exclusão foi registrado. A purga seguirá a política de retenção definida
          pelo controlador.
        </Alert>
      )}

      <div className="grid grid-2">
        <section className="card">
          <h2>Dados da conta</h2>
          <div className="list">
            <div className="list-item">
              <div className="list-item-main">
                <div className="list-item-title">Nome</div>
                <div className="list-item-sub">{user?.name}</div>
              </div>
            </div>
            <div className="list-item">
              <div className="list-item-main">
                <div className="list-item-title">E-mail</div>
                <div className="list-item-sub">{user?.email}</div>
              </div>
            </div>
            <div className="list-item">
              <div className="list-item-main">
                <div className="list-item-title">Enquadramento</div>
                <div className="list-item-sub">{user?.taxRegime}</div>
              </div>
              <StatusBadge status={user?.accountStatus ?? "NONE"} />
            </div>
          </div>
          <div className="row mt-4">
            <Button variant="secondary" disabled={busy} onClick={handleExport}>
              {busy ? "Gerando…" : "Exportar meus dados"}
            </Button>
            <Link className="btn btn-ghost" href="/privacy">Política de privacidade</Link>
            <Link className="btn btn-ghost" href="/terms">Termos</Link>
          </div>
          <p className="card-note">
            A exportação inclui somente dados do seu workspace e não contém senhas ou tokens.
          </p>
        </section>

        <section className="card">
          <h2>Preferências opcionais</h2>
          <p className="muted">
            Desativadas por padrão. Nenhuma função essencial depende delas. Cada mudança registra
            versão, finalidade e data/hora.
          </p>
          {consents.loading ? <Skeleton height="6rem" /> : (
            <>
              <label className="checkbox-row">
                <input type="checkbox" checked={analytics}
                  disabled={busy}
                  onChange={(event) => run(() => updateConsent("analytics", event.target.checked))} />
                <span>
                  <strong>Analytics agregado</strong>
                  <span className="hint" style={{ display: "block" }}>
                    Métricas de uso sem campos financeiros.
                  </span>
                </span>
              </label>
              <label className="checkbox-row mt-4">
                <input type="checkbox" checked={marketing}
                  disabled={busy}
                  onChange={(event) => run(() => updateConsent("marketing", event.target.checked))} />
                <span>
                  <strong>Comunicações de marketing</strong>
                  <span className="hint" style={{ display: "block" }}>
                    Opcional; pode ser retirado a qualquer momento.
                  </span>
                </span>
              </label>
            </>
          )}
        </section>
      </div>

      <section className="card mt-6">
        <h2>Direitos do titular</h2>
        <div className="stack">
          {RIGHTS.map((right) => (
            <div className="list-item" key={right.type}>
              <div className="list-item-main">
                <div className="list-item-title">{right.label}</div>
                <div className="list-item-sub">{right.description}</div>
              </div>
              <Button
                variant="secondary"
                className="btn-sm"
                disabled={busy}
                onClick={() =>
                  right.type === "DELETION"
                    ? setPendingDeletion(true)
                    : run(() => requestPrivacy(right.type), "Solicitação registrada.")
                }
              >
                Solicitar
              </Button>
            </div>
          ))}
        </div>
        <p className="card-note">
          Não prometemos eliminação imediata quando houver obrigação legal de retenção. A limitação
          será explicada no atendimento da solicitação.
        </p>
      </section>

      <section className="card mt-6">
        <h2>Minhas solicitações</h2>
        {requests.loading ? <Skeleton height="5rem" /> : requests.data?.length ? (
          <div className="list">
            {requests.data.map((request) => (
              <div className="list-item" key={request.id}>
                <div className="list-item-main">
                  <div className="list-item-title">{request.type}</div>
                  <div className="list-item-sub">{formatDateTimeBR(request.createdAt)}</div>
                </div>
                <StatusBadge status={request.status === "OPEN" ? "PENDING" : request.status} />
              </div>
            ))}
          </div>
        ) : (
          <EmptyState title="Nenhuma solicitação" description="Solicitações e seu andamento aparecerão aqui." />
        )}
      </section>

      <ConfirmModal
        open={pendingDeletion}
        title="Solicitar exclusão da conta?"
        description="Revogamos as sessões e registramos o pedido. Dados sujeitos a obrigação legal podem ser retidos conforme a política de retenção."
        confirmLabel="Solicitar exclusão"
        onCancel={() => setPendingDeletion(false)}
        onConfirm={() => {
          setPendingDeletion(false);
          setDeletionRequested(true);
          run(() => requestAccountDeletion(), "Pedido de exclusão registrado.");
        }}
      />
    </AppShell>
  );
}
