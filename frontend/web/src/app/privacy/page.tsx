import Link from "next/link";

/**
 * Minuta de política de privacidade.
 * AVISO: texto sujeito a revisão jurídica/DPO. Decisões sobre bases legais,
 * retenção e operadores estão em aberto — não são afirmadas como definidas.
 */
export default function PrivacyPage() {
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

        <h1>Política de privacidade</h1>
        <p className="muted">
          Minuta para validação jurídica/DPO. Última atualização: 18/12/2026 (provisória).
        </p>

        <div className="alert alert-warning" role="status">
          <div>
            <strong>Documento em elaboração</strong>
            <div>
              Bases legais, prazos de retenção, operadores e transferências internacionais ainda
              serão definidos pelo controlador. Não há afirmação de conformidade nesta versão.
            </div>
          </div>
        </div>

        <h2>Quais dados são tratados</h2>
        <p>
          Para executar o serviço, tratamos dados de cadastro (nome e e-mail), movimentações
          financeiras informadas por você, clientes e cobranças, e registros de acesso. Dados como
          documento, telefone e e-mail de clientes são opcionais e só devem ser informados quando
          necessários para identificação ou contato.
        </p>
        <p>
          Não coletamos CPF, CNPJ, endereço ou dados bancários por conveniência. Dados financeiros
          são tratados com proteção reforçada, ainda que não se enquadrem automaticamente como
          dados pessoais sensíveis nos termos da LGPD.
        </p>

        <h2>Finalidades</h2>
        <p>
          Os dados são usados para registrar movimentações, calcular indicadores de planejamento,
          acompanhar cobranças e manter a conta. Estimativas não são saldo bancário nem orientação
          fiscal, e este produto não se apresenta como banco, instituição de pagamento ou
          custodiante de dinheiro.
        </p>

        <h2>Compartilhamento</h2>
        <p>
          Em produção, poderão atuar como operadores provedores de infraestrutura, banco de dados,
          e-mail, notificações e meios de pagamento. A lista definitiva, papéis contratuais e
          eventuais transferências internacionais serão documentados antes da publicação.
        </p>

        <h2>Retenção e exclusão</h2>
        <p>
          Os prazos de retenção e os critérios de descarte serão definidos com o controlador e apoio
          jurídico. A exclusão da conta pode ser solicitada nas configurações; quando houver
          obrigação legal de conservar registros, a limitação será informada a você.
        </p>

        <h2>Seus direitos</h2>
        <p>
          Você pode solicitar confirmação do tratamento, acesso, correção, portabilidade,
          anonimização, bloqueio ou eliminação de dados, informações sobre compartilhamentos,
          revogação de consentimento e revisão de decisões automatizadas, nos termos da lei.
          Solicitações podem ser iniciadas na tela de perfil e privacidade.
        </p>

        <h2>Cookies e tecnologias semelhantes</h2>
        <p>
          Esta demonstração não instala cookies de analytics, pixels ou ferramentas de sessão.
          Preferências opcionais ficam desativadas por padrão e podem ser alteradas no perfil.
        </p>

        <div className="row mt-6">
          <Link className="btn btn-secondary" href="/dashboard">Voltar</Link>
          <Link className="btn btn-ghost" href="/terms">Termos de uso</Link>
        </div>
      </article>
    </div>
  );
}
