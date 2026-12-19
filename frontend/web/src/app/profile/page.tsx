"use client";

import { useState } from "react";
import Link from "next/link";
import { AppShell } from "@/components/layout/AppShell";
import { Alert, Button, ConfirmModal, EmptyState, StatusBadge } from "@/components/ui";
import { useDemoData } from "@/services/store";
import { formatDateTimeBR } from "@/lib/date";
import type { PrivacyRequest } from "@/types";

const RIGHTS: { type: PrivacyRequest["type"]; label: string; description: string }[] = [
  { type: "ACCESS", label: "Confirmar tratamento e acessar dados", description: "Consulta do que é mantido sobre você." },
  { type: "CORRECTION", label: "Corrigir dados", description: "Dados incompletos, inexatos ou desatualizados." },
  { type: "EXPORT", label: "Portabilidade / exportação", description: "Exportação dos seus dados em formato legível." },
  { type: "DELETION", label: "Exclusão de conta", description: "Anonimização ou eliminação, observadas obrigações legais." },
];

export default function ProfilePage() {
  const store = useDemoData();
  const [pendingDeletion, setPendingDeletion] = useState(false);

  return (
    <AppShell title="Perfil e privacidade">
      <div className="page-head">
        <div>
          <h2>Sua conta e seus dados</h2>
          <p>Veja como seus dados são tratados e exerça seus direitos de titular.</p>
        </div>
      </div>

      <Alert tone="info" title="Privacidade desde a concepção">
        Esta é uma diretriz de produto/engenharia, não parecer jurídico. Bases legais, prazos de
        retenção e obrigações devem ser validados pelo controlador com apoio jurídico/DPO.
      </Alert>

      <div className="grid grid-2">
        <section className="card">
          <h2>Dados da conta</h2>
          <div className="list">
            <div className="list-item">
              <div className="list-item-main">
                <div className="list-item-title">Nome</div>
                <div className="list-item-sub">{store.user?.name}</div>
              </div>
            </div>
            <div className="list-item">
              <div className="list-item-main">
                <div className="list-item-title">E-mail</div>
                <div className="list-item-sub">{store.user?.email}</div>
              </div>
            </div>
            <div className="list-item">
              <div className="list-item-main">
                <div className="list-item-title">Enquadramento</div>
                <div className="list-item-sub">{store.user?.taxRegime}</div>
              </div>
              <StatusBadge status={store.user?.accountStatus ?? "NONE"} />
            </div>
          </div>
          <p className="card-note">Dados fictícios de demonstração. Não coletamos CPF/CNPJ por conveniência.</p>
          <div className="row mt-4">
            <Link className="btn btn-secondary btn-sm" href="/privacy">Política de privacidade</Link>
            <Link className="btn btn-secondary btn-sm" href="/terms">Termos de uso</Link>
          </div>
        </section>

        <section className="card">
          <h2>Preferências opcionais</h2>
          <p className="muted">
            Desativadas por padrão. Nenhuma função essencial depende delas.
          </p>
          <label className="checkbox-row">
            <input
              type="checkbox"
              checked={store.consent.analytics}
              onChange={(event) => store.setConsent("analytics", event.target.checked)}
            />
            <span>
              <strong>Analytics agregado</strong>
              <span className="hint" style={{ display: "block" }}>
                Nesta demonstração nenhum analítico é instalado. A preferência registra apenas a
                escolha do titular.
              </span>
            </span>
          </label>
          <label className="checkbox-row mt-4">
            <input
              type="checkbox"
              checked={store.consent.marketing}
              onChange={(event) => store.setConsent("marketing", event.target.checked)}
            />
            <span>
              <strong>Comunicações de marketing</strong>
              <span className="hint" style={{ display: "block" }}>
                Opcional; pode ser retirado a qualquer momento.
              </span>
            </span>
          </label>
          <p className="card-note">
            Quando consentimento for a base legal, serão registrados versão do texto, finalidade,
            data/hora e ação afirmativa do titular.
          </p>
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
                onClick={() =>
                  right.type === "DELETION" ? setPendingDeletion(true) : store.requestPrivacy(right.type)
                }
              >
                Solicitar
              </Button>
            </div>
          ))}
        </div>
        <p className="card-note">
          Não prometemos eliminação imediata quando houver obrigação legal de retenção. A limitação
          será explicada no fluxo de atendimento.
        </p>
      </section>

      <section className="card mt-6">
        <h2>Minhas solicitações</h2>
        {store.privacyRequests.length === 0 ? (
          <EmptyState
            title="Nenhuma solicitação"
            description="Solicitações de privacidade e seu andamento aparecerão aqui."
          />
        ) : (
          <div className="list">
            {store.privacyRequests.map((request) => (
              <div className="list-item" key={request.id}>
                <div className="list-item-main">
                  <div className="list-item-title">{request.type}</div>
                  <div className="list-item-sub">{formatDateTimeBR(request.createdAt)}</div>
                </div>
                <StatusBadge status={request.status === "OPEN" ? "PENDING" : request.status} />
              </div>
            ))}
          </div>
        )}
      </section>

      <ConfirmModal
        open={pendingDeletion}
        title="Solicitar exclusão da conta?"
        description="Explique o que será excluído, anonimizado ou retido e por quê. Ações sensíveis exigem reautenticação no ambiente real."
        confirmLabel="Solicitar exclusão"
        onCancel={() => setPendingDeletion(false)}
        onConfirm={() => {
          store.requestPrivacy("DELETION");
          setPendingDeletion(false);
        }}
      />
    </AppShell>
  );
}
