import Link from "next/link";

const dores = [
  {
    icon: "◔",
    titulo: "O dinheiro entra e some",
    texto: "Você recebe, paga, recebe de novo… e no fim do mês não sabe para onde foi. Sem registro, não existe decisão.",
  },
  {
    icon: "↦",
    titulo: "Cobrança esquecida é prejuízo",
    texto: "Cliente devendo, boleto vencido, pix pendente. Se não está anotado, você não cobra — e ninguém avisa você.",
  },
  {
    icon: "∑",
    titulo: "Imposto aparece tarde",
    texto: "Quando a guia chega, o dinheiro já foi usado. Reservar antes é a diferença entre tranquilidade e aperto.",
  },
];

const passos = [
  {
    n: "01",
    titulo: "Registre em minutos",
    texto: "Entre com Google ou e-mail e lance suas entradas e despesas com categoria, data e status. Anexe o comprovante se quiser.",
  },
  {
    n: "02",
    titulo: "Acompanhe de verdade",
    texto: "Veja o que entrou, o que saiu, o que está a receber e o que já venceu. Tudo separado — pendente nunca aparece como dinheiro recebido.",
  },
  {
    n: "03",
    titulo: "Planeje o próximo mês",
    texto: "Salário virtual, limite diário e reserva de impostos calculados no backend, com histórico para você comparar e decidir.",
  },
];

const recursos = [
  { icon: "⇄", titulo: "Movimentações", texto: "Receitas e despesas com valores decimais exatos, categorias, status e anexos." },
  { icon: "↦", titulo: "Cobranças", texto: "Clientes, recebíveis, vencimentos e o que está pendente ou vencido." },
  { icon: "◷", titulo: "Planejamento", texto: "Salário virtual, limite diário e histórico versionado no backend." },
  { icon: "▤", titulo: "Impostos e MEI", texto: "Reserva virtual e radar MEI. Regras fiscais exigem validação de contador." },
  { icon: "☰", titulo: "Equipe", texto: "Premium Plus com até 10 contas no mesmo workspace e permissões centralizadas." },
  { icon: "⚿", titulo: "Privacidade", texto: "Consentimentos não pré-marcados, exportação e exclusão de conta." },
];

const faq = [
  {
    q: "Por que não existe plano gratuito?",
    a: "Para manter a API, o banco, os anexos e o suporte funcionando de forma confiável. Um serviço pago e sustentável evita anúncios, venda de dados e limites que mudam sem aviso.",
  },
  {
    q: "O que acontece depois que eu assino?",
    a: "O Premium é liberado somente depois que o Mercado Pago confirma o pagamento por webhook assinado. O simples retorno da página de checkout não libera o acesso.",
  },
  {
    q: "Posso cancelar?",
    a: "Sim. O cancelamento da assinatura é registrado no backend e você consulta a situação em Planos e assinatura.",
  },
  {
    q: "Meus dados ficam protegidos?",
    a: "Cada usuário acessa somente os dados do próprio workspace. Tokens ficam em cookies HttpOnly no Web e no armazenamento seguro do app. Nenhum valor é exibido para visitantes.",
  },
];

export default function Home() {
  return (
    <main className="lp">
      <header className="lp-header">
        <div className="lp-wrap lp-header-inner">
          <Link href="/" className="lp-brand" aria-label="FinMEI — início">
            <span className="lp-brand-mark" aria-hidden="true">F</span>
            <span>
              <strong>FinMEI</strong>
              <small>nome provisório</small>
            </span>
          </Link>
          <nav aria-label="Navegação inicial">
            <Link className="btn btn-ghost btn-sm" href="/login">Entrar</Link>
            <Link className="btn btn-primary btn-sm" href="/register">Criar conta</Link>
          </nav>
        </div>
      </header>

      <section className="lp-hero">
        <div className="lp-wrap lp-hero-grid">
          <div className="lp-hero-copy">
            <p className="lp-eyebrow">PARA QUEM TRABALHA POR CONTA PRÓPRIA</p>
            <h1>Você trabalha o mês inteiro.<br /><em>Saiba para onde foi o dinheiro.</em></h1>
            <p className="lp-lead">
              FinMEI organiza entradas, saídas, cobranças e planejamento em um só lugar.
              Sem planilha espalhada, sem “achar que sobrou”, sem surpresa quando a guia chega.
            </p>
            <div className="lp-cta-row">
              <Link className="btn btn-primary btn-lg" href="/register">Começar por R$ 29,90/mês</Link>
              <Link className="btn lp-link" href="#como-funciona">Ver como funciona ↓</Link>
            </div>
            <p className="lp-trust">
              <span>✓</span> Seus dados isolados por usuário <span>·</span> LGPD por design <span>·</span> Cancele quando quiser
            </p>
          </div>

          <div className="lp-mockup" aria-label="Prévia ilustrativa do painel">
            <div className="lp-mock-bar">
              <span className="lp-dot" /><span className="lp-dot" /><span className="lp-dot" />
              <span className="lp-mock-url">finmei · painel</span>
            </div>
            <div className="lp-mock-body">
              <aside className="lp-mock-side">
                <span className="lp-mock-logo">F</span>
                {["Visão geral", "Lançamentos", "Cobranças", "Planejamento", "Impostos", "Perfil"].map((i) => (
                  <span key={i} className="lp-mock-nav">{i}</span>
                ))}
              </aside>
              <div className="lp-mock-main">
                <div className="lp-mock-head">
                  <strong>Visão geral</strong>
                  <span className="lp-mock-chip">dezembro/2026</span>
                </div>
                <div className="lp-mock-cards">
                  {["Entradas", "Saídas", "A receber", "Reserva"].map((l) => (
                    <div key={l} className="lp-mock-card">
                      <span>{l}</span>
                      <i aria-hidden="true" />
                    </div>
                  ))}
                </div>
                <div className="lp-mock-rows">
                  {[0, 1, 2].map((i) => (
                    <div key={i} className="lp-mock-row">
                      <span className="lp-mock-round" />
                      <span className="lp-mock-line" />
                      <span className="lp-mock-line lp-mock-line-sm" />
                    </div>
                  ))}
                </div>
                <p className="lp-mock-note">Prévia ilustrativa. Nenhum valor real é exibido a visitantes.</p>
              </div>
            </div>
          </div>
        </div>
      </section>

      <section className="lp-section lp-pain">
        <div className="lp-wrap">
          <p className="lp-kicker">O CUSTO DE NÃO SABER</p>
          <h2>O problema não é trabalhar muito.<br />É trabalhar sem informação.</h2>
          <div className="lp-grid-3">
            {dores.map((d) => (
              <article key={d.titulo} className="lp-pain-card">
                <span className="lp-pain-icon" aria-hidden="true">{d.icon}</span>
                <h3>{d.titulo}</h3>
                <p>{d.texto}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="lp-section" id="como-funciona">
        <div className="lp-wrap">
          <p className="lp-kicker">COMO FUNCIONA</p>
          <h2>Do lançamento à decisão, em três passos.</h2>
          <div className="lp-grid-3">
            {passos.map((p) => (
              <article key={p.n} className="lp-step">
                <span className="lp-step-n">{p.n}</span>
                <h3>{p.titulo}</h3>
                <p>{p.texto}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="lp-section lp-alt">
        <div className="lp-wrap">
          <p className="lp-kicker">O QUE ESTÁ INCLUÍDO</p>
          <h2>Uma ferramenta completa, não só uma planilha bonita.</h2>
          <div className="lp-grid-3">
            {recursos.map((r) => (
              <article key={r.titulo} className="lp-feature">
                <span className="lp-feature-icon" aria-hidden="true">{r.icon}</span>
                <h3>{r.titulo}</h3>
                <p>{r.texto}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="lp-section" id="planos">
        <div className="lp-wrap">
          <p className="lp-kicker">PLANOS</p>
          <h2>Escolha o tamanho do seu negócio.</h2>
          <p className="lp-section-lead">Sem plano gratuito. O valor vai direto para a manutenção do serviço, da infraestrutura e do suporte.</p>
          <div className="lp-pricing">
            <article className="lp-price-card">
              <p className="lp-price-name">Premium</p>
              <p className="lp-price-value">R$ 29,90<small>/mês</small></p>
              <p className="lp-price-desc">Para quem trabalha sozinho e quer ter o próprio dinheiro sob controle.</p>
              <ul>
                <li>✓ Gestão financeira completa</li>
                <li>✓ Clientes e cobranças</li>
                <li>✓ Planejamento e reserva de impostos</li>
                <li>✓ Anexos nas movimentações</li>
                <li>✓ 1 conta</li>
              </ul>
              <Link className="btn btn-primary btn-lg" href="/register">Assinar Premium</Link>
            </article>

            <article className="lp-price-card lp-price-featured">
              <span className="lp-price-tag">MAIS ESCOLHIDO</span>
              <p className="lp-price-name">Premium Plus</p>
              <p className="lp-price-value">R$ 40,99<small>/mês</small></p>
              <p className="lp-price-desc">Para quem já tem equipe e precisa de visão consolidada e permissões.</p>
              <ul>
                <li>✓ Tudo do Premium</li>
                <li>✓ Até 10 contas no mesmo workspace</li>
                <li>✓ Gestão de equipe e permissões</li>
                <li>✓ Visão financeira consolidada</li>
                <li>✓ Limites controlados no backend</li>
              </ul>
              <Link className="btn btn-primary btn-lg" href="/register">Assinar Premium Plus</Link>
            </article>
          </div>
          <p className="lp-price-note">O acesso é liberado após a confirmação válida do pagamento pelo Mercado Pago.</p>
        </div>
      </section>

      <section className="lp-section lp-alt">
        <div className="lp-wrap lp-faq-wrap">
          <div>
            <p className="lp-kicker">PERGUNTAS FREQUENTES</p>
            <h2>Ainda com dúvida?</h2>
            <p className="lp-section-lead">As respostas mais diretas antes de você decidir.</p>
          </div>
          <div className="lp-faq">
            {faq.map((f) => (
              <details key={f.q}>
                <summary>{f.q}</summary>
                <p>{f.a}</p>
              </details>
            ))}
          </div>
        </div>
      </section>

      <section className="lp-final">
        <div className="lp-wrap lp-final-inner">
          <div>
            <h2>Comece hoje a saber exatamente quanto o seu negócio ganhou.</h2>
            <p>R$ 29,90/mês. Sem planilha, sem achismo, sem plano gratuito.</p>
          </div>
          <Link className="btn btn-primary btn-lg" href="/register">Criar minha conta</Link>
        </div>
      </section>

      <footer className="lp-footer">
        <div className="lp-wrap lp-footer-inner">
          <p>FinMEI · nome e identidade provisórios. Nenhuma informação financeira é exibida para visitantes.</p>
          <div>
            <Link href="/privacy">Privacidade</Link> · <Link href="/terms">Termos</Link>
          </div>
        </div>
      </footer>
    </main>
  );
}
