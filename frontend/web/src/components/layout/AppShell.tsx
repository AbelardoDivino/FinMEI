"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import type { ReactNode } from "react";
import { useDemoData } from "@/services/store";
import { useSession } from "@/services/session";
import { Button, DemoBanner, Skeleton, Toast } from "@/components/ui";

const NAV = [
  { group: "Finanças", items: [
    { href: "/dashboard", label: "Visão geral", icon: "▦" },
    { href: "/transactions", label: "Movimentações", icon: "⇄" },
    { href: "/virtual-salary", label: "Salário virtual", icon: "◷" },
    { href: "/daily-budget", label: "Limite diário", icon: "◔" },
  ] },
  { group: "Negócio", items: [
    { href: "/taxes", label: "Cofre de impostos", icon: "▣" },
    { href: "/mei", label: "Radar MEI", icon: "◈" },
    { href: "/clients", label: "Clientes", icon: "☺" },
    { href: "/receivables", label: "Contas a receber", icon: "↦" },
  ] },
  { group: "Conta", items: [
    { href: "/plans", label: "Plano e assinatura", icon: "★" },
    { href: "/team", label: "Equipe", icon: "☰" },
    { href: "/profile", label: "Perfil e privacidade", icon: "⚙" },
  ] },
];

const BOTTOM_NAV = [
  { href: "/dashboard", label: "Início", icon: "▦" },
  { href: "/transactions", label: "Lançamentos", icon: "⇄" },
  { href: "/receivables", label: "Cobranças", icon: "↦" },
  { href: "/profile", label: "Perfil", icon: "⚙" },
];

function isActive(pathname: string, href: string): boolean {
  return pathname === href || pathname.startsWith(`${href}/`);
}

export function AppShell({ title, children }: { title: string; children: ReactNode }) {
  const pathname = usePathname();
  const demo = useDemoData();
  const { user, loading, logout } = useSession();

  async function handleSignOut() {
    await logout();
    demo.signOut(); // limpa também os dados locais de demonstração
  }

  if (loading) {
    return (
      <>
        <DemoBanner />
        <div className="content">
          <Skeleton width="40%" height="2rem" />
          <div className="mt-6"><Skeleton height="8rem" /></div>
        </div>
      </>
    );
  }

  // Nenhum conteúdo privado é renderizado antes da autenticação.
  if (!user) {
    return (
      <>
        <DemoBanner />
        <div className="auth-wrap">
          <div className="card auth-card">
            <h1>Sessão necessária</h1>
            <p className="muted">
              Entre na conta para visualizar seus dados. Nenhuma informação financeira é exibida
              para visitantes.
            </p>
            <Link className="btn btn-primary" href="/login">Ir para entrar</Link>
          </div>
        </div>
        <Toast />
      </>
    );
  }

  return (
    <>
      <DemoBanner />
      <div className="shell">
        <aside className="sidebar">
          <div className="brand">
            <div className="brand-mark" aria-hidden="true">F</div>
            <div>
              <div className="brand-name">FinMEI</div>
              <div className="brand-sub">nome provisório</div>
            </div>
          </div>
          <nav aria-label="Navegação principal">
            {NAV.map((section) => (
              <div key={section.group}>
                <p className="nav-group">{section.group}</p>
                <div className="nav">
                  {section.items.map((item) => (
                    <Link
                      key={item.href}
                      href={item.href}
                      className="nav-link"
                      aria-current={isActive(pathname, item.href) ? "page" : undefined}
                    >
                      <span className="nav-icon" aria-hidden="true">{item.icon}</span>
                      {item.label}
                    </Link>
                  ))}
                </div>
              </div>
            ))}
          </nav>
        </aside>

        <div className="main">
          <header className="topbar">
            <h1 className="topbar-title">{title}</h1>
            <div className="row">
              <div className="user-chip">
                <span className="user-avatar" aria-hidden="true">
                  {(user?.name ?? "V").trim().charAt(0).toUpperCase()}
                </span>
                <span className="user-meta">
                  <small>Olá,</small>
                  <span>{user?.name ?? "Visitante"}</span>
                </span>
              </div>
              {user ? (
                <Button variant="secondary" className="btn-sm" onClick={handleSignOut}>
                  Sair
                </Button>
              ) : (
                <Link className="btn btn-primary btn-sm" href="/login">
                  Entrar
                </Link>
              )}
            </div>
          </header>
          <main className="content" id="conteudo">{children}</main>
        </div>
      </div>

      <nav className="bottom-nav" aria-label="Navegação inferior">
        {BOTTOM_NAV.map((item) => (
          <Link
            key={item.href}
            href={item.href}
            aria-current={isActive(pathname, item.href) ? "page" : undefined}
          >
            <span className="nav-icon" aria-hidden="true">{item.icon}</span>
            <span>{item.label}</span>
          </Link>
        ))}
      </nav>
      <Toast />
    </>
  );
}
