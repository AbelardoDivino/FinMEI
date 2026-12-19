"use client";

import { useState } from "react";
import Link from "next/link";
import { Alert, Button, Field } from "@/components/ui";
import { useSession } from "@/services/session";

export default function ForgotPasswordPage() {
  const { forgotPassword } = useSession();
  const [email, setEmail] = useState("");
  const [error, setError] = useState("");
  const [submitted, setSubmitted] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      setError("Informe um e-mail válido.");
      return;
    }
    setError("");
    setSubmitting(true);
    forgotPassword(email)
      .then(() => setSubmitted(true))
      .catch(() => setSubmitted(true)) // não revela se o e-mail existe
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
          <h1>Recuperar senha</h1>
          <p className="muted">Solicite um link temporário para o seu e-mail.</p>

          <Alert tone="info" title="Privacidade">
            Por segurança, não informamos se o endereço está cadastrado. O token é temporário,
            de uso único e armazenado com hash no backend — nunca em logs ou URL.
          </Alert>

          {submitted ? (
            <div role="status">
              <p>
                Se o e-mail estiver cadastrado, um link de recuperação será enviado. Verifique sua
                caixa de entrada.
              </p>
              <Link className="btn btn-primary" href="/login">Voltar para entrar</Link>
            </div>
          ) : (
            <form onSubmit={handleSubmit} noValidate>
              <Field label="E-mail" htmlFor="forgot-email" error={error}>
                <input
                  className="input"
                  id="forgot-email"
                  type="email"
                  autoComplete="email"
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                  aria-invalid={Boolean(error)}
                />
              </Field>
              <Button type="submit" disabled={submitting} style={{ width: "100%" }}>
                {submitting ? "Enviando…" : "Solicitar link"}
              </Button>
            </form>
          )}

          <p className="mt-4"><Link href="/login">Voltar</Link></p>
        </div>
      </div>
    </div>
  );
}
