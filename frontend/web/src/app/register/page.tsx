"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Alert, Button, Field } from "@/components/ui";
import { useSession } from "@/services/session";

export default function RegisterPage() {
  const router = useRouter();
  const { register, error, clearError } = useSession();
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [accepted, setAccepted] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);

  function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const next: Record<string, string> = {};
    if (name.trim().length < 2) next.name = "Informe seu nome.";
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) next.email = "Informe um e-mail válido.";
    if (password.length < 8) next.password = "Use pelo menos 8 caracteres.";
    if (!accepted) next.accepted = "Você precisa concordar com os termos e a privacidade.";
    setErrors(next);
    clearError();
    if (Object.keys(next).length > 0) return;
    setSubmitting(true);
    register(name.trim(), email.trim(), password)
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
          <h1>Criar conta</h1>
          <p className="muted">Comece a organizar sua renda variável.</p>

          <Alert tone="info" title="Cadastro via API">
            Sua senha é enviada ao backend e armazenada somente como hash BCrypt. Nenhum dado é
            gravado em texto puro no navegador ou no banco.
          </Alert>

          {error && (
            <Alert tone="danger" title="Não foi possível criar a conta">
              {error}
            </Alert>
          )}

          <form onSubmit={handleSubmit} noValidate>
            <Field label="Nome" htmlFor="reg-name" error={errors.name}>
              <input
                className="input"
                id="reg-name"
                autoComplete="name"
                value={name}
                onChange={(event) => setName(event.target.value)}
                aria-invalid={Boolean(errors.name)}
              />
            </Field>
            <Field label="E-mail" htmlFor="reg-email" error={errors.email}>
              <input
                className="input"
                id="reg-email"
                type="email"
                autoComplete="email"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                aria-invalid={Boolean(errors.email)}
              />
            </Field>
            <Field
              label="Senha"
              htmlFor="reg-password"
              error={errors.password}
              hint="Pelo menos 8 caracteres."
            >
              <input
                className="input"
                id="reg-password"
                type="password"
                autoComplete="new-password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                aria-invalid={Boolean(errors.password)}
              />
            </Field>

            <div className="field">
              <label className="checkbox-row">
                <input
                  type="checkbox"
                  checked={accepted}
                  onChange={(event) => setAccepted(event.target.checked)}
                  aria-invalid={Boolean(errors.accepted)}
                />
                <span>
                  Li e concordo com os <Link href="/terms">Termos de uso</Link> e a{" "}
                  <Link href="/privacy">Política de privacidade</Link>.
                </span>
              </label>
              {errors.accepted && <span className="error-text" role="alert">{errors.accepted}</span>}
            </div>

            <Button type="submit" disabled={submitting} style={{ width: "100%" }}>
              {submitting ? "Criando conta…" : "Criar conta"}
            </Button>
          </form>

          <p className="mt-4">Já tem conta? <Link href="/login">Entrar</Link></p>
        </div>
      </div>
    </div>
  );
}
