"use client";

import { useState } from "react";
import { AppShell } from "@/components/layout/AppShell";
import { Alert, Button, ConfirmModal, EmptyState, Field, Skeleton } from "@/components/ui";
import { createClient, deleteClient, useClients } from "@/services/api-finance";

export default function ClientsPage() {
  const result = useClients();
  const [name, setName] = useState("");
  const [document, setDocument] = useState("");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [pendingDelete, setPendingDelete] = useState<string | null>(null);
  const clients = result.data ?? [];

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!name.trim() || busy) return;
    setBusy(true);
    setError(null);
    try {
      await createClient({
        name: name.trim(),
        document: document.trim() || undefined,
        email: email.trim() || undefined,
        phone: phone.trim() || undefined,
      });
      setName(""); setDocument(""); setEmail(""); setPhone("");
      result.reload();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function confirmDelete() {
    if (!pendingDelete || busy) return;
    setBusy(true);
    try {
      await deleteClient(pendingDelete);
      setPendingDelete(null);
      result.reload();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AppShell title="Clientes">
      <div className="page-head">
        <div>
          <h2>Cadastro de clientes</h2>
          <p>Clientes são usados para vincular cobranças e movimentações do seu workspace.</p>
        </div>
      </div>

      <Alert tone="info" title="Privacidade e minimização">
        Documento, e-mail e telefone são opcionais e devem ter finalidade clara. Coletamos apenas o
        necessário para identificar o cliente e permitir contato.
      </Alert>

      {error && <Alert tone="danger" title="Não foi possível concluir">{error}</Alert>}
      {result.error && <Alert tone="danger" title="Não foi possível carregar">{result.error}</Alert>}

      <div className="grid grid-2">
        <section className="card">
          <h2>Novo cliente</h2>
          <form onSubmit={handleSubmit} noValidate>
            <Field label="Nome" htmlFor="client-name">
              <input className="input" id="client-name" value={name}
                onChange={(event) => setName(event.target.value)} autoComplete="off" />
            </Field>
            <Field label="Documento (opcional)" htmlFor="client-document">
              <input className="input" id="client-document" value={document}
                onChange={(event) => setDocument(event.target.value)} autoComplete="off" />
            </Field>
            <Field label="E-mail (opcional)" htmlFor="client-email">
              <input className="input" id="client-email" type="email" value={email}
                onChange={(event) => setEmail(event.target.value)} autoComplete="off" />
            </Field>
            <Field label="Telefone (opcional)" htmlFor="client-phone">
              <input className="input" id="client-phone" type="tel" value={phone}
                onChange={(event) => setPhone(event.target.value)} autoComplete="off" />
            </Field>
            <Button type="submit" disabled={busy}>{busy ? "Salvando…" : "Cadastrar cliente"}</Button>
          </form>
        </section>

        <section className="card">
          <h2>Clientes cadastrados</h2>
          {result.loading && clients.length === 0 ? (
            <Skeleton height="8rem" />
          ) : clients.length === 0 ? (
            <EmptyState title="Nenhum cliente" description="Cadastre um cliente para criar cobranças." />
          ) : (
            <div className="list">
              {clients.map((client) => (
                <div className="list-item" key={client.id}>
                  <div className="list-item-main">
                    <div className="list-item-title">{client.name}</div>
                    <div className="list-item-sub">
                      {[client.email, client.phone, client.document].filter(Boolean).join(" · ") || "Sem contato informado"}
                    </div>
                  </div>
                  <Button variant="secondary" className="btn-sm"
                    onClick={() => setPendingDelete(client.id)}
                    aria-label={`Excluir ${client.name}`}>Excluir</Button>
                </div>
              ))}
            </div>
          )}
        </section>
      </div>

      <ConfirmModal
        open={pendingDelete !== null}
        title="Excluir cliente?"
        description="Cobranças já vinculadas podem ser afetadas. Confirme somente se tiver certeza."
        confirmLabel="Excluir"
        onCancel={() => setPendingDelete(null)}
        onConfirm={confirmDelete}
      />
    </AppShell>
  );
}
