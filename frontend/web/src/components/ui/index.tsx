import type { ButtonHTMLAttributes, ReactNode } from "react";
import type { Indicator } from "@/types";
import { formatBRL } from "@/lib/money";
import { useDemoData } from "@/services/store";

/* ---------------- Botão ---------------- */
type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: "primary" | "secondary" | "ghost" | "danger";
};

export function Button({ variant = "primary", className = "", ...props }: ButtonProps) {
  return <button className={`btn btn-${variant} ${className}`} {...props} />;
}

/* ---------------- Alertas ---------------- */
export function Alert({
  tone = "info",
  title,
  children,
}: {
  tone?: "info" | "warning" | "danger";
  title?: string;
  children: ReactNode;
}) {
  return (
    <div className={`alert alert-${tone}`} role={tone === "danger" ? "alert" : "status"}>
      <div>
        {title && <strong>{title}</strong>}
        <div>{children}</div>
      </div>
    </div>
  );
}

/* ---------------- Cartão de indicador ---------------- */
export function MetricCard({
  title,
  indicator,
  hint,
  prefix,
  monetary = true,
}: {
  title: string;
  indicator: Indicator<string | number>;
  hint?: string;
  prefix?: string;
  /** Textos que não são valores monetários (ex.: status) devem usar false. */
  monetary?: boolean;
}) {
  const unavailable = !indicator.available || indicator.value === null;
  return (
    <div className="card">
      <p className="card-title">{title}</p>
      {unavailable ? (
        <>
          <div className="card-value muted" aria-label={`${title}: indisponível`}>
            —
          </div>
          <p className="card-note">
            {indicator.note ?? "Indisponível: requer dados/cálculo do backend."}
          </p>
        </>
      ) : (
        <>
          <div className="card-value">
            {prefix}
            {typeof indicator.value === "number"
              ? indicator.value
              : monetary
                ? formatBRL(indicator.value as string)
                : (indicator.value as string)}
          </div>
          {hint && <p className="card-note">{hint}</p>}
          {indicator.note && <p className="card-note">{indicator.note}</p>}
        </>
      )}
    </div>
  );
}

/* ---------------- Badge de status ---------------- */
export function StatusBadge({
  status,
}: {
  status:
    | "RECEIVED"
    | "PENDING"
    | "PAID"
    | "TO_RECEIVE"
    | "OVERDUE"
    | "CANCELLED"
    | "ACTIVE"
    | "NONE"
    | "PENDING_DELETION"
    | string;
}) {
  const map: Record<string, { label: string; tone: string }> = {
    RECEIVED: { label: "Recebido", tone: "success" },
    PAID: { label: "Pago", tone: "success" },
    PENDING: { label: "Pendente", tone: "warning" },
    TO_RECEIVE: { label: "A receber", tone: "info" },
    OVERDUE: { label: "Vencido", tone: "danger" },
    CANCELLED: { label: "Cancelado", tone: "neutral" },
    ACTIVE: { label: "Ativa", tone: "success" },
    NONE: { label: "Sem assinatura", tone: "neutral" },
    PENDING_DELETION: { label: "Exclusão pendente", tone: "warning" },
  };
  const item = map[status] ?? { label: status, tone: "neutral" };
  return <span className={`badge badge-${item.tone}`}>{item.label}</span>;
}

/* ---------------- Campo de formulário ---------------- */
export function Field({
  label,
  htmlFor,
  hint,
  error,
  children,
}: {
  label: string;
  htmlFor: string;
  hint?: string;
  error?: string;
  children: ReactNode;
}) {
  return (
    <div className="field">
      <label className="label" htmlFor={htmlFor}>
        {label}
      </label>
      {children}
      {error ? (
        <span className="error-text" id={`${htmlFor}-error`} role="alert">
          {error}
        </span>
      ) : hint ? (
        <span className="hint" id={`${htmlFor}-hint`}>
          {hint}
        </span>
      ) : null}
    </div>
  );
}

/* ---------------- Estado vazio ---------------- */
export function EmptyState({
  title,
  description,
  action,
}: {
  title: string;
  description: string;
  action?: ReactNode;
}) {
  return (
    <div className="empty">
      <h3>{title}</h3>
      <p>{description}</p>
      {action && <div className="row mt-4" style={{ justifyContent: "center" }}>{action}</div>}
    </div>
  );
}

/* ---------------- Modal de confirmação ---------------- */
export function ConfirmModal({
  open,
  title,
  description,
  confirmLabel = "Confirmar",
  onConfirm,
  onCancel,
}: {
  open: boolean;
  title: string;
  description: string;
  confirmLabel?: string;
  onConfirm: () => void;
  onCancel: () => void;
}) {
  if (!open) return null;
  return (
    <div className="modal-backdrop" role="presentation" onClick={onCancel}>
      <div
        className="modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="confirm-title"
        onClick={(event) => event.stopPropagation()}
      >
        <h2 id="confirm-title">{title}</h2>
        <p className="muted">{description}</p>
        <div className="modal-actions">
          <Button variant="secondary" onClick={onCancel}>
            Cancelar
          </Button>
          <Button variant="danger" onClick={onConfirm}>
            {confirmLabel}
          </Button>
        </div>
      </div>
    </div>
  );
}

/* ---------------- Toast global ---------------- */
export function Toast() {
  const { toast, clearToast } = useDemoData();
  if (!toast) return null;
  return (
    <div className="toast" role="status">
      <div className="row" style={{ justifyContent: "space-between", alignItems: "flex-start" }}>
        <span>{toast}</span>
        <button className="btn btn-ghost btn-sm" onClick={clearToast} aria-label="Fechar aviso">
          ×
        </button>
      </div>
    </div>
  );
}

/* ---------------- Skeleton ---------------- */
export function Skeleton({ width = "100%", height = "1rem" }: { width?: string; height?: string }) {
  return <span className="skeleton" style={{ display: "block", width, height }} aria-hidden="true" />;
}

/* ---------------- Banner de demonstração ---------------- */
export function DemoBanner() {
  const { isDemo } = useDemoData();
  if (!isDemo) return null;
  return (
    <div className="demo-banner" role="note">
      Autenticação, categorias e movimentações reais via API · demais módulos ainda em
      demonstração (dados fictícios). Estimativas não são saldo bancário.
    </div>
  );
}
