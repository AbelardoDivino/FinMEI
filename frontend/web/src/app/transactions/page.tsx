"use client";

import { useState } from "react";
import Link from "next/link";
import { AppShell } from "@/components/layout/AppShell";
import { Alert, Button, ConfirmModal, EmptyState, Field, Skeleton, StatusBadge } from "@/components/ui";
import { deleteTransaction, useAttachments, useCategories, useTransactions } from "@/services/api-finance";
import { apiUrl } from "@/lib/api";
import { formatBRL } from "@/lib/money";
import { formatDateBR } from "@/lib/date";
import type { TransactionStatus, TransactionType } from "@/types";

function DocumentsCell({ transactionId }: { transactionId: string }) {
  const { data } = useAttachments(transactionId);
  if (!data?.length) return <span className="hint">—</span>;
  return (
    <div className="stack">
      {data.map((item) => (
        <a key={item.id} href={apiUrl(item.downloadUrl)} className="btn btn-ghost btn-sm"
          style={{ justifyContent: "flex-start" }} download>
          ⇩ {item.originalName}
        </a>
      ))}
    </div>
  );
}

const STATUS_LABEL: Record<TransactionStatus, string> = {
  RECEIVED: "Recebido",
  PAID: "Pago",
  PENDING: "Pendente",
  TO_RECEIVE: "A receber",
};

export default function TransactionsPage() {
  const [type, setType] = useState<"ALL" | TransactionType>("ALL");
  const [status, setStatus] = useState<"ALL" | TransactionStatus>("ALL");
  const [categoryId, setCategoryId] = useState("ALL");
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const [page, setPage] = useState(0);
  const [pendingDelete, setPendingDelete] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [actionError, setActionError] = useState<string | null>(null);

  const categories = useCategories();
  const result = useTransactions({ type, status, categoryId, from, to, page, size: 8 });
  const data = result.data;
  const rows = data?.items ?? [];
  const totalPages = data?.totalPages ?? 1;

  async function confirmDelete() {
    if (!pendingDelete || busy) return;
    setBusy(true);
    setActionError(null);
    try {
      await deleteTransaction(pendingDelete);
      result.reload();
      setPendingDelete(null);
    } catch (error) {
      setActionError((error as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AppShell title="Movimentações">
      <div className="page-head">
        <div>
          <h2>Histórico de entradas e saídas</h2>
          <p>
            Movimentações <strong>recebidas/pagas</strong> contam nos indicadores. Pendentes e
            futuras não contam como dinheiro já disponível.
          </p>
        </div>
        <div className="row">
          <Link className="btn btn-primary" href="/transactions/new?type=INCOME">+ Entrada</Link>
          <Link className="btn btn-secondary" href="/transactions/new?type=EXPENSE">+ Despesa</Link>
        </div>
      </div>

      {(result.error || actionError) && (
        <Alert tone="danger" title="Não foi possível concluir">
          {actionError ?? result.error}
        </Alert>
      )}

      <div className="toolbar">
        <Field label="Tipo" htmlFor="filter-type">
          <select
            className="select"
            id="filter-type"
            value={type}
            onChange={(event) => { setType(event.target.value as typeof type); setPage(0); }}
          >
            <option value="ALL">Todos</option>
            <option value="INCOME">Entradas</option>
            <option value="EXPENSE">Saídas</option>
          </select>
        </Field>
        <Field label="Status" htmlFor="filter-status">
          <select
            className="select"
            id="filter-status"
            value={status}
            onChange={(event) => { setStatus(event.target.value as typeof status); setPage(0); }}
          >
            <option value="ALL">Todos</option>
            {(Object.keys(STATUS_LABEL) as TransactionStatus[]).map((key) => (
              <option key={key} value={key}>{STATUS_LABEL[key]}</option>
            ))}
          </select>
        </Field>
        <Field label="Categoria" htmlFor="filter-category">
          <select
            className="select"
            id="filter-category"
            value={categoryId}
            onChange={(event) => { setCategoryId(event.target.value); setPage(0); }}
          >
            <option value="ALL">Todas</option>
            {(categories.data ?? []).map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </select>
        </Field>
        <Field label="De" htmlFor="filter-from">
          <input
            className="input"
            id="filter-from"
            type="date"
            value={from}
            onChange={(event) => { setFrom(event.target.value); setPage(0); }}
          />
        </Field>
        <Field label="Até" htmlFor="filter-to">
          <input
            className="input"
            id="filter-to"
            type="date"
            value={to}
            onChange={(event) => { setTo(event.target.value); setPage(0); }}
          />
        </Field>
        <span className="hint" style={{ marginLeft: "auto" }}>
          {data?.totalElements ?? 0} resultado(s) · página {page + 1} de {Math.max(1, totalPages)}
        </span>
      </div>

      {result.loading && rows.length === 0 ? (
        <div className="card"><Skeleton height="12rem" /></div>
      ) : rows.length === 0 ? (
        <EmptyState
          title="Nenhuma movimentação encontrada"
          description="Ajuste os filtros ou registre uma nova movimentação."
          action={<Link className="btn btn-primary" href="/transactions/new?type=INCOME">Registrar entrada</Link>}
        />
      ) : (
        <>
          <div className="table-wrap">
            <table>
              <caption className="sr-only">Lista de movimentações financeiras</caption>
              <thead>
                <tr>
                  <th scope="col">Data</th>
                  <th scope="col">Descrição</th>
                  <th scope="col">Categoria</th>
                  <th scope="col">Status</th>
                  <th scope="col" className="numeric">Valor</th>
                  <th scope="col">Documentos</th>
                  <th scope="col"><span className="sr-only">Ações</span></th>
                </tr>
              </thead>
              <tbody>
                {rows.map((tx) => (
                  <tr key={tx.id}>
                    <td>{formatDateBR(tx.transactionDate)}</td>
                    <td>
                      <strong>{tx.description}</strong>
                      {tx.linkedReceivableId && <div className="hint">Vinculada a cobrança</div>}
                    </td>
                    <td>{tx.categoryName}</td>
                    <td><StatusBadge status={tx.status} /></td>
                    <td className="numeric">
                      <span style={{ color: tx.type === "INCOME" ? "var(--success)" : "var(--text)" }}>
                        {tx.type === "INCOME" ? "+" : "−"} {formatBRL(tx.amount)}
                      </span>
                      {!["RECEIVED", "PAID"].includes(tx.status) && (
                        <div className="hint">não contabilizado</div>
                      )}
                    </td>
                    <td><DocumentsCell transactionId={tx.id} /></td>
                    <td className="numeric">
                      <div className="row" style={{ justifyContent: "flex-end" }}>
                        <Link
                          className="btn btn-ghost btn-sm"
                          href={`/transactions/${tx.id}/attachments`}
                          aria-label={`Anexos de ${tx.description}`}
                        >
                          Anexos
                        </Link>
                        <Button
                          variant="secondary"
                          className="btn-sm"
                          onClick={() => setPendingDelete(tx.id)}
                          aria-label={`Excluir ${tx.description}`}
                        >
                          Excluir
                        </Button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="row mt-4" style={{ justifyContent: "space-between" }}>
            <Button variant="secondary" disabled={page <= 0} onClick={() => setPage((p) => p - 1)}>
              Anterior
            </Button>
            <Button
              variant="secondary"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
            >
              Próxima
            </Button>
          </div>
        </>
      )}

      <ConfirmModal
        open={pendingDelete !== null}
        title="Excluir movimentação?"
        description="Esta ação não pode ser desfeita. Os indicadores derivados serão recalculados."
        confirmLabel={busy ? "Excluindo…" : "Excluir"}
        onCancel={() => setPendingDelete(null)}
        onConfirm={confirmDelete}
      />
    </AppShell>
  );
}
