import Link from "next/link";

const recursos = [
  {
    icon: "↔",
    titulo: "Movimentações",
    texto: "Entradas e saídas com categorias, comprovantes anexados e filtro por período.",
  },
  {
    icon: "◷",
    titulo: "Cobranças",
    texto: "Clientes e recebíveis com status, vencimentos e acompanhamento do que está pendente.",
  },
  {
    icon: "⌁",
    titulo: "Planejamento",
    texto: "Salário virtual e limite diário calculados no backend, com histórico versionado.",
  },
  {
    icon: "▤",
    titulo: "Impostos e MEI",
    texto: "Reserva de impostos e radar MEI. Regras tributárias exigem validação de contador.",
  },
  {
    icon: "⚿",
    titulo: "Privacidade",
    texto: "Consentimentos não pré-marcados, exportação dos seus dados e exclusão de conta.",
  },
];

export default function Home() {
  return (
    <main className="landing">
      <header className="landing-header">
        <div className="landing-brand">
          <span className="brand-mark" aria-hidden="true">F</span>
          <span>
            <strong>FinMEI</strong>
            <small>nome provisório</small>
          </span>
        </div>
        <nav aria-label="Navegação inicial">
          <Link className="btn btn-ghost btn-sm" href="/login">Entrar</Link>
          <Link className="btn btn-primary btn-sm" href="/register">Criar conta</Link>
        </nav>
      </header>

      <section className="landing-hero">
        <div className="landing-hero-copy">
          <p className="landing-eyebrow">FINANÇAS PARA MEI E AUTÔNOMOS</p>
          <h1>Seu dinheiro organizado, sem planilha perdida.</h1>
          <p className="landing-lead">
            Registre entradas e saídas, acompanhe cobranças, planeje seu salário e mantenha
            seus dados com privacidade por design. Tudo em um só lugar.
          </p>
          <div className="landing-actions">
            <Link className="btn btn-primary" href="/register">Começar agora</Link>
            <Link className="btn btn-secondary" href="/login">Já tenho conta</Link>
          </div>
          <p className="landing-fine">
            Sem plano gratuito. Premium R$ 29,90/mês · Premium Plus R$ 40,99/mês (até 10 contas em equipe).
          </p>
        </div>

        <div className="landing-preview" aria-label="Prévia ilustrativa do painel">
          <div className="preview-bar">
            <span className="preview-dot" /> <span className="preview-dot" /> <span className="preview-dot" />
            <span className="preview-url">finmei · painel</span>
          </div>
          <div className="preview-body">
            <aside className="preview-side">
              <span className="preview-side-logo">F</span>
              {["Início", "Lançamentos", "Cobranças", "Planejamento", "Impostos", "Perfil"].map((item) => (
                <span key={item} className="preview-side-item">{item}</span>
              ))}
            </aside>
            <div className="preview-main">
              <div className="preview-title">Visão geral</div>
              <div className="preview-cards">
                {["Entradas", "Saídas", "Movimentações", "Salário virtual"].map((label) => (
                  <div key={label} className="preview-card">
                    <span>{label}</span>
                    <strong className="preview-placeholder" aria-label={`${label}: valor ilustrativo`} />
                  </div>
                ))}
              </div>
              <div className="preview-list">
                {[0, 1, 2].map((i) => (
                  <div key={i} className="preview-row">
                    <span className="preview-row-icon" />
                    <span className="preview-line" />
                    <span className="preview-line preview-line-short" />
                  </div>
                ))}
              </div>
              <p className="preview-caption">Tela ilustrativa — nenhum valor real é exibido a visitantes.</p>
            </div>
          </div>
        </div>
      </section>

      <section className="landing-features">
        <h2>Tudo o que você precisa para cuidar do seu negócio</h2>
        <div className="landing-grid">
          {recursos.map((r) => (
            <article key={r.titulo} className="card landing-feature">
              <span className="landing-feature-icon" aria-hidden="true">{r.icon}</span>
              <h3>{r.titulo}</h3>
              <p>{r.texto}</p>
            </article>
          ))}
        </div>
      </section>

      <footer className="landing-footer">
        <p>
          FinMEI · nome e identidade provisórios. Nenhuma informação financeira é exibida para visitantes.
        </p>
        <div>
          <Link href="/privacy">Privacidade</Link> · <Link href="/terms">Termos</Link>
        </div>
      </footer>
    </main>
  );
}
