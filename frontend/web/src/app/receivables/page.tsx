"use client";

import { useState } from "react";
import { AppShell } from "@/components/layout/AppShell";
import { Alert, Button, ConfirmModal, EmptyState, Field, Skeleton, StatusBadge } from "@/components/ui";
import {
  cancelReceivable,
  createReceivable,
  markReceivableReceived,
  useClients,
  useReceivables,
} from "@/services/api-finance";
import { formatBRL } from "@/lib/money";
import { formatDateBR, todayISO } from "@/lib/date";

export default function ReceivablesPage() {
  const clients = useClients();
  const receivables = useReceivables();
  const [clientId, setClientId] = useState("");
  const [description, setDescription] = useState("");
  const [amount, setAmount] = useState("");
  const [dueDate, setDueDate] = useState(todayISO());
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [pendingReceive, setPendingReceive] = useState<string | null>(null);
  const [pendingCancel, setPendingCancel] = useState<string | null>(null);

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!clientId || !description.trim() || busy) return;
    setBusy(true);
    setError(null);
    try {
      await createReceivable({ clientId, description: description.trim(), amount, dueDate });
      setDescription(""); setAmount(""); setClientId("");
      receivables.reload();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function confirm(action: "receive" | "cancel") {
    const id = action === "receive" ? pendingReceive : pendingCancel;
    if (!id || busy) return;
    setBusy(true);
    setError(null);
    try {
      if (action === "receive") await markReceivableReceived(id);
      else await cancelReceivable(id);
      setPendingReceive(null); setPendingCancel(null);
      receivables.reload();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AppShell title="Contas a receber">
      <div className="page-head">
        <div>
          <h2>Cobranças e recebimentos</h2>
          <p>
            Acompanhe o que os clientes devem. Ao marcar como recebido, a entrada é vinculada à
            cobrança para não duplicar receita.
          </p>
        </div>
      </div>

      <Alert tone="info" title="Link do WhatsApp">
        O link abre uma conversa com mensagem preparada. O aplicativo <strong>não envia</strong> a
        mensagem automaticamente.
      </Alert>

      {error && <Alert tone="danger" title="Não foi possível concluir">{error}</Alert>}
      {(clients.error || receivables.error) && (
        <Alert tone="danger" title="Não foi possível carregar">
          {clients.error ?? receivables.error}
        </Alert>
      )}

      <div className="grid grid-2">
        <section className="card">
          <h2>Nova cobrança</h2>
          <form onSubmit={handleSubmit} noValidate>
            <Field label="Cliente" htmlFor="rec-client">
              <select className="select" id="rec-client" value={clientId}
                onChange={(event) => setClientId(event.target.value)}>
                <option value="">Selecione…</option>
                {clients.data?.map((client) => (
                  <option key={client.id} value={client.id}>{client.name}</option>
                ))}
              </select>
            </Field>
            <Field label="Descrição" htmlFor="rec-description">
              <input className="input" id="rec-description" value={description}
                onChange={(event) => setDescription(event.target.value)} />
            </Field>
            <div className="grid grid-2">
              <Field label="Valor (R$)" htmlFor="rec-amount">
                <input className="input" id="rec-amount" inputMode="decimal" value={amount}
                  onChange={(event) => setAmount(event.target.value)} placeholder="0,00" />
              </Field>
              <Field label="Vencimento" htmlFor="rec-due">
                <input className="input" id="rec-due" type="date" value={dueDate}
                  onChange={(event) => setDueDate(event.target.value)} />
              </Field>
            </div>
            <Button type="submit" disabled={busy || !clientId}>
              {busy ? "Salvando…" : "Criar cobrança"}
            </Button>
          </form>
        </section>

        <section className="card">
          <h2>Cobranças</h2>
          {receivables.loading && !receivables.data ? (
            <Skeleton height="8rem" />
          ) : !receivables.data?.length ? (
            <EmptyState title="Nenhuma cobrança" description="Crie uma cobrança para acompanhar prazos." />
          ) : (
            <div className="list">
              {receivables.data.map((rec) => (
                <div className="list-item" key={rec.id}>
                  <div className="list-item-main">
                    <div className="list-item-title">{rec.description}</div>
                    <div className="list-item-sub">
                      {rec.clientName} · vence em {formatDateBR(rec.dueDate)}
                    </div>
                    <div className="row mt-4">
                      <strong>{formatBRL(rec.amount)}</strong>
                      <StatusBadge status={rec.status} />
                    </div>
                    {rec.linkedTransactionId && <div className="hint">Entrada vinculada ✓</div>}
                  </div>
                  <div className="stack" style={{ alignItems: "flex-end" }}>
                    <a className="btn btn-secondary btn-sm" href={rec.whatsappUrl}
                      target="_blank" rel="noopener noreferrer"
                      aria-label={`Abrir WhatsApp para ${rec.clientName}`}>
                      WhatsApp
                    </a>
                    {(rec.status === "PENDING" || rec.status === "OVERDUE") && (
                      <>
                        <Button className="btn-sm" onClick={() => setPendingReceive(rec.id)}>
                          Marcar recebido
                        </Button>
                        <Button variant="secondary" className="btn-sm"
                          onClick={() => setPendingCancel(rec.id)}>
                          Cancelar cobrança
                        </Button>
                      </>
                    )}
                    <span className="hint">{rec.note}</span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>
      </div>

      <ConfirmModal
        open={pendingReceive !== null}
        title="Marcar como recebido?"
        description="Será criada uma movimentação de entrada vinculada a esta cobrança. O vínculo evita duplicidade."
        confirmLabel="Marcar recebido"
        onCancel={() => setPendingReceive(null)}
        onConfirm={() => confirm("receive")}
      />
      <ConfirmModal
        open={pendingCancel !== null}
        title="Cancelar cobrança?"
        description="A cobrança deixará de estar pendente. Nenhuma entrada será criada."
        confirmLabel="Cancelar cobrança"
        onCancel={() => setPendingCancel(null)}
        onConfirm={() => confirm("cancel")}
      />
    </AppShell>
  );
}
