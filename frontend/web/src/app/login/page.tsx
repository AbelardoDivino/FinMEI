"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Alert, Button, Field } from "@/components/ui";
import { apiOrigin } from "@/lib/api";
import { useSession } from "@/services/session";

export default function LoginPage() {
  const router = useRouter();
  const { login, error, clearError } = useSession();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);
  const [googleError] = useState(
    () => typeof window !== "undefined"
      && new URLSearchParams(window.location.search).get("error") === "google"
  );

  function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (submitting) return;
    const next: Record<string, string> = {};
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) next.email = "Informe um e-mail válido.";
    if (password.length < 8) next.password = "A senha deve ter pelo menos 8 caracteres.";
    setErrors(next);
    clearError();
    if (Object.keys(next).length > 0) return;
    setSubmitting(true);
    login(email, password)
      .then(() => router.push("/dashboard"))
      .catch(() => undefined)
      .finally(() => setSubmitting(false));
  }

  return (
    <div className="auth-wrap">
      <div className="auth-card">
        <div className="brand">
          <div className="brand-mark" aria-hidden="true">F</div>
          <div>
            <div className="brand-name">FinMEI</div>
            <div className="brand-sub">nome provisório</div>
          </div>
        </div>

        <div className="card">
          <h1>Entrar</h1>
          <p className="muted">Acesse seus dados financeiros com segurança.</p>

          <Alert tone="info" title="Autenticação real">
            Sessão via API REST: tokens em cookies HttpOnly/Secure/SameSite e proteção CSRF.
            Nenhum token é gravado no navegador pelo JavaScript.
          </Alert>

          {error && (
            <Alert tone="danger" title="Não foi possível entrar">
              {error}
            </Alert>
          )}

          {googleError && (
            <Alert tone="danger" title="Login com Google não concluído">
              Tente novamente. Se o problema persistir, use e-mail e senha.
            </Alert>
          )}

          <form onSubmit={handleSubmit} noValidate>
            <Field label="E-mail" htmlFor="login-email" error={errors.email}>
              <input
                className="input"
                id="login-email"
                type="email"
                autoComplete="email"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                aria-invalid={Boolean(errors.email)}
                aria-describedby={errors.email ? "login-email-error" : undefined}
              />
            </Field>
            <Field label="Senha" htmlFor="login-password" error={errors.password}>
              <input
                className="input"
                id="login-password"
                type="password"
                autoComplete="current-password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                aria-invalid={Boolean(errors.password)}
                aria-describedby={errors.password ? "login-password-error" : undefined}
              />
            </Field>
            <Button type="submit" disabled={submitting} style={{ width: "100%" }}>
              {submitting ? "Entrando…" : "Entrar"}
            </Button>
          </form>

          <p className="muted mt-4" style={{ textAlign: "center" }}>ou</p>
          <a
            className="btn btn-secondary"
            style={{ width: "100%", textAlign: "center" }}
            href={`${apiOrigin()}/oauth2/authorization/google`}
          >
            Continuar com Google
          </a>

          <div className="row mt-4" style={{ justifyContent: "space-between" }}>
            <Link href="/register">Criar conta</Link>
            <Link href="/forgot-password">Esqueci a senha</Link>
          </div>
        </div>
        <p className="muted" style={{ textAlign: "center" }}>
          <Link href="/privacy">Privacidade</Link> · <Link href="/terms">Termos</Link>
        </p>
      </div>
    </div>
  );
}
