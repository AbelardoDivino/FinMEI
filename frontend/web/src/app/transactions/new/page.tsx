"use client";

import { Suspense, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import Link from "next/link";
import { AppShell } from "@/components/layout/AppShell";
import { Alert, Button, Field, Skeleton } from "@/components/ui";
import { createTransaction, uploadAttachment, useCategories } from "@/services/api-finance";
import { fromCents, toCents } from "@/lib/money";
import { todayISO } from "@/lib/date";
import type { TransactionStatus, TransactionType } from "@/types";

function TransactionForm() {
  const router = useRouter();
  const params = useSearchParams();
  const categoriesResult = useCategories();
  const initialType: TransactionType = params.get("type") === "EXPENSE" ? "EXPENSE" : "INCOME";

  const [type, setType] = useState<TransactionType>(initialType);
  const [amount, setAmount] = useState("");
  const [description, setDescription] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [date, setDate] = useState(todayISO());
  const [status, setStatus] = useState<TransactionStatus>(initialType === "INCOME" ? "RECEIVED" : "PAID");
  const [notes, setNotes] = useState("");
  const [files, setFiles] = useState<File[]>([]);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);
  const [apiError, setApiError] = useState<string | null>(null);

  const categories = (categoriesResult.data ?? []).filter(
    (cat) => cat.kind === type || cat.kind === "BOTH",
  );

  function handleTypeChange(next: TransactionType) {
    setType(next);
    setCategoryId("");
    setStatus(next === "INCOME" ? "RECEIVED" : "PAID");
  }

  function validate(): boolean {
    const next: Record<string, string> = {};
    let cents = 0n;
    try {
      cents = toCents(amount);
    } catch {
      next.amount = "Informe um valor válido com até duas casas decimais.";
    }
    if (!next.amount && cents <= 0n) next.amount = "O valor deve ser maior que zero.";
    if (!description.trim()) next.description = "Informe uma descrição.";
    if (!categoryId) next.category = "Selecione uma categoria.";
    if (!date) next.date = "Informe a data.";
    setErrors(next);
    return Object.keys(next).length === 0;
  }

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (submitting || !validate()) return;
    setSubmitting(true);
    setApiError(null);
    try {
      const created = await createTransaction({
        type,
        description: description.trim(),
        // Backend espera decimal canônico (ponto), não o separador da interface.
        amount: fromCents(toCents(amount)),
        categoryId,
        status,
        transactionDate: date,
        notes: notes.trim() || undefined,
      });
      // Importa os documentos selecionados junto com a entrada/saída.
      for (const file of files) {
        await uploadAttachment(created.id, file);
      }
      router.push("/transactions");
    } catch (error) {
      setApiError((error as Error).message);
      setSubmitting(false);
    }
  }

  return (
    <AppShell title={type === "INCOME" ? "Nova entrada" : "Nova despesa"}>
      <div className="page-head">
        <div>
          <h2>{type === "INCOME" ? "Registrar entrada" : "Registrar despesa"}</h2>
          <p>Preencha apenas o necessário. Os dados são persistidos no backend.</p>
        </div>
        <Link className="btn btn-secondary" href="/transactions">Cancelar</Link>
      </div>

      <div style={{ maxWidth: 640 }}>
        <Alert tone="warning" title="Atenção ao status">
          <code>a receber</code> e <code>pendente</code> não entram como dinheiro recebido nos
          indicadores. Use <code>recebido</code> ou <code>pago</code> somente quando o valor já
          estiver efetivamente liquidado.
        </Alert>

        {categoriesResult.error && (
          <Alert tone="danger" title="Não foi possível carregar as categorias">
            {categoriesResult.error}
          </Alert>
        )}
        {apiError && <Alert tone="danger" title="Não foi possível salvar">{apiError}</Alert>}

        <form className="card" onSubmit={handleSubmit} noValidate>
          <div className="field">
            <span className="label" id="type-label">Tipo</span>
            <div className="row" role="group" aria-labelledby="type-label">
              <label className="checkbox-row">
                <input type="radio" name="type" value="INCOME" checked={type === "INCOME"}
                  onChange={() => handleTypeChange("INCOME")} /> Entrada
              </label>
              <label className="checkbox-row">
                <input type="radio" name="type" value="EXPENSE" checked={type === "EXPENSE"}
                  onChange={() => handleTypeChange("EXPENSE")} /> Saída
              </label>
            </div>
          </div>

          <Field label="Valor (R$)" htmlFor="amount" error={errors.amount} hint="Até duas casas decimais.">
            <input className="input" id="amount" inputMode="decimal" autoComplete="off"
              value={amount} onChange={(event) => setAmount(event.target.value)}
              aria-invalid={Boolean(errors.amount)} placeholder="0,00" />
          </Field>

          <Field label="Descrição" htmlFor="description" error={errors.description}>
            <input className="input" id="description" value={description}
              onChange={(event) => setDescription(event.target.value)}
              aria-invalid={Boolean(errors.description)} placeholder="Ex.: projeto de desenvolvimento" />
          </Field>

          <Field label="Categoria" htmlFor="category" error={errors.category}>
            {categoriesResult.loading ? (
              <Skeleton height="2.5rem" />
            ) : (
              <select className="select" id="category" value={categoryId}
                onChange={(event) => setCategoryId(event.target.value)}
                aria-invalid={Boolean(errors.category)}>
                <option value="">Selecione…</option>
                {categories.map((cat) => <option key={cat.id} value={cat.id}>{cat.name}</option>)}
              </select>
            )}
          </Field>

          <div className="grid grid-2">
            <Field label="Data" htmlFor="date" error={errors.date}>
              <input className="input" id="date" type="date" value={date}
                onChange={(event) => setDate(event.target.value)} aria-invalid={Boolean(errors.date)} />
            </Field>
            <Field label="Status" htmlFor="status">
              <select className="select" id="status" value={status}
                onChange={(event) => setStatus(event.target.value as TransactionStatus)}>
                {(type === "INCOME"
                  ? ["RECEIVED", "TO_RECEIVE", "PENDING"]
                  : ["PAID", "PENDING"]).map((key) => (
                  <option key={key} value={key}>
                    {key === "RECEIVED" ? "Recebido" : key === "TO_RECEIVE" ? "A receber" : key === "PAID" ? "Pago" : "Pendente"}
                  </option>
                ))}
              </select>
            </Field>
          </div>

          <Field
            label="Documentos / comprovantes (opcional)"
            htmlFor="tx-files"
            hint="PDF, DOC, DOCX, XLS, XLSX, PNG ou JPG — até 10 MB por arquivo. Importados junto com a movimentação."
          >
            <input
              className="input"
              id="tx-files"
              type="file"
              multiple
              accept=".pdf,.doc,.docx,.xls,.xlsx,.png,.jpg,.jpeg"
              onChange={(event) => setFiles(Array.from(event.target.files ?? []))}
            />
          </Field>
          {files.length > 0 && (
            <p className="hint">{files.length} arquivo(s) será(ão) importado(s) ao salvar.</p>
          )}

          <Field label="Observações (opcional)" htmlFor="notes">
            <textarea className="textarea" id="notes" value={notes}
              onChange={(event) => setNotes(event.target.value)} />
          </Field>

          <div className="row" style={{ justifyContent: "flex-end" }}>
            <Button type="submit" disabled={submitting || categoriesResult.loading}>
              {submitting ? "Salvando…" : "Salvar movimentação"}
            </Button>
          </div>
        </form>
      </div>
    </AppShell>
  );
}

export default function NewTransactionPage() {
  return (
    <Suspense fallback={<div className="content"><Skeleton width="60%" height="2rem" /></div>}>
      <TransactionForm />
    </Suspense>
  );
}
