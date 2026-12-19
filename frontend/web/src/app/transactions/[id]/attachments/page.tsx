"use client";

import { useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { AppShell } from "@/components/layout/AppShell";
import { Alert, Button, ConfirmModal, EmptyState, Field, Skeleton } from "@/components/ui";
import { deleteAttachment, uploadAttachment, useAttachments } from "@/services/api-finance";
import { apiUrl } from "@/lib/api";

const ACCEPT = ".pdf,.doc,.docx,.xls,.xlsx,.png,.jpg,.jpeg";

export default function AttachmentsPage() {
  const params = useParams<{ id: string }>();
  const transactionId = params.id;
  const attachments = useAttachments(transactionId);
  const [file, setFile] = useState<File | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [pendingDelete, setPendingDelete] = useState<string | null>(null);

  async function handleUpload(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!file || busy) return;
    setBusy(true);
    setError(null);
    try {
      await uploadAttachment(transactionId, file);
      setFile(null);
      attachments.reload();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function confirmDelete() {
    if (!pendingDelete || busy) return;
    setBusy(true);
    setError(null);
    try {
      await deleteAttachment(pendingDelete);
      setPendingDelete(null);
      attachments.reload();
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setBusy(false);
    }
  }

  function sizeLabel(bytes: number): string {
    return bytes >= 1024 * 1024
      ? `${(bytes / (1024 * 1024)).toFixed(1)} MB`
      : `${Math.max(1, Math.round(bytes / 1024))} KB`;
  }

  return (
    <AppShell title="Anexos da movimentação">
      <div className="page-head">
        <div>
          <h2>Importar e exportar documentos</h2>
          <p>
            Anexe comprovantes, notas e imagens a esta entrada ou saída. Você pode baixar
            (exportar) qualquer arquivo depois.
          </p>
        </div>
        <Link className="btn btn-secondary" href="/transactions">Voltar</Link>
      </div>

      <Alert tone="info" title="Tipos aceitos">
        PDF, DOC/DOCX (Word), XLS/XLSX (Excel), PNG e JPG. Tamanho máximo por arquivo: 10 MB.
        Os arquivos ficam no servidor; nenhum é enviado para serviços externos nesta fase.
      </Alert>

      {error && <Alert tone="danger" title="Não foi possível concluir">{error}</Alert>}
      {attachments.error && (
        <Alert tone="danger" title="Não foi possível carregar os anexos">{attachments.error}</Alert>
      )}

      <section className="card">
        <h2>Importar arquivo</h2>
        <form onSubmit={handleUpload}>
          <Field label="Arquivo" htmlFor="attachment-file">
            <input
              className="input"
              id="attachment-file"
              type="file"
              accept={ACCEPT}
              onChange={(event) => setFile(event.target.files?.[0] ?? null)}
            />
          </Field>
          <Button type="submit" disabled={busy || !file}>
            {busy ? "Enviando…" : "Importar anexo"}
          </Button>
        </form>
      </section>

      <section className="card mt-6">
        <h2>Arquivos anexados</h2>
        {attachments.loading && !attachments.data ? (
          <Skeleton height="8rem" />
        ) : attachments.data?.length ? (
          <div className="list">
            {attachments.data.map((item) => (
              <div className="list-item" key={item.id}>
                <div className="list-item-main">
                  <div className="list-item-title">{item.originalName}</div>
                  <div className="list-item-sub">
                    {sizeLabel(item.size)} · {item.createdAt.slice(0, 10)}
                  </div>
                </div>
                <div className="row">
                  <a className="btn btn-secondary btn-sm" href={apiUrl(item.downloadUrl)}>
                    Exportar / baixar
                  </a>
                  <Button variant="danger" className="btn-sm" onClick={() => setPendingDelete(item.id)}>
                    Excluir
                  </Button>
                </div>
              </div>
            ))}
          </div>
        ) : (
          <EmptyState
            title="Nenhum anexo"
            description="Importe um comprovante ou documento para esta movimentação."
          />
        )}
      </section>

      <ConfirmModal
        open={pendingDelete !== null}
        title="Excluir anexo?"
        description="O arquivo será removido do armazenamento e não poderá ser recuperado."
        confirmLabel="Excluir"
        onCancel={() => setPendingDelete(null)}
        onConfirm={confirmDelete}
      />
    </AppShell>
  );
}
