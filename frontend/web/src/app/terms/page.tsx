import Link from "next/link";

/** Minuta de termos de uso — sujeita a revisão jurídica. */
export default function TermsPage() {
  return (
    <div className="auth-wrap">
      <article className="card" style={{ maxWidth: 760, margin: "0 auto" }}>
        <div className="brand">
          <div className="brand-mark" aria-hidden="true">F</div>
          <div>
            <div className="brand-name">FinMEI</div>
            <div className="brand-sub">nome provisório</div>
          </div>
        </div>

        <h1>Termos de uso</h1>
        <p className="muted">Minuta para validação jurídica. Versão provisória: 18/12/2026.</p>

        <div className="alert alert-warning" role="status">
          <div>
            <strong>Documento em elaboração</strong>
            <div>
              Condições de assinatura, retenção, responsabilidades e legislação aplicável serão
              revisadas antes da publicação.
            </div>
          </div>
        </div>

        <h2>Natureza do serviço</h2>
        <p>
          O FinMEI é uma ferramenta de organização financeira para MEIs e autônomos. Ele não é
          banco, instituição de pagamento, administrador de consórcio ou custodiante de dinheiro,
          e não possui autorização para tais atividades.
        </p>

        <h2>Estimativas</h2>
        <p>
          Salário virtual, limite diário, reserva de impostos e projeção do MEI são estimativas de
          planejamento baseadas nos dados informados. Elas não representam saldo bancário real,
          não substituem contabilidade, não constituem orientação fiscal e não garantem valores.
          Regras tributárias devem ser validadas por profissional habilitado.
        </p>

        <h2>Uso da conta</h2>
        <p>
          Você é responsável pela veracidade das informações lançadas e pela segurança de sua
          conta. Compartilhamento de credenciais e uso indevido não são permitidos. A exclusão da
          conta pode ser solicitada a qualquer momento, observadas obrigações legais de retenção.
        </p>

        <h2>Assinatura e cancelamento</h2>
        <p>
          Planos e preços são apresentados antes da contratação. O cancelamento pode ser
          solicitado a qualquer momento, sem etapas ocultas. Pagamentos são processados por
          provedores externos; o acesso Premium depende da confirmação validada pelo backend, não
          apenas do retorno da página de checkout.
        </p>

        <h2>Privacidade</h2>
        <p>
          O tratamento de dados pessoais é descrito na política de privacidade, que integra estes
          termos.
        </p>

        <div className="row mt-6">
          <Link className="btn btn-secondary" href="/dashboard">Voltar</Link>
          <Link className="btn btn-ghost" href="/privacy">Política de privacidade</Link>
        </div>
      </article>
    </div>
  );
}
