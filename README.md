# FinMEI

SaaS de gestão financeira para **MEIs e autônomos**. Nome e identidade **provisórios** (decisão registrada em `docs/DECISIONS.md`).

> Status: em desenvolvimento ativo. Backend e Web funcionais; app mobile em validação.

## O que o produto faz

Organize entradas e saídas, acompanhe cobranças, planeje o salário e mantenha a documentação
em um só lugar. Nenhuma informação financeira é exibida para visitantes: a landing page mostra
apenas uma prévia ilustrativa, sem valores reais.

## Funcionalidades

### 1. Autenticação e segurança
- Cadastro e login com **e-mail/senha** (BCrypt).
- Login com **Google**:
  - **Web:** fluxo de redirecionamento pelo backend, com `state` anti-CSRF e ticket de uso único.
  - **Android/iOS:** `google_sign_in`, com `id_token` validado no backend.
- JWT com access token curto e refresh token com rotação.
- Web: cookies HttpOnly/Secure/SameSite + proteção CSRF (double-submit).
- Apps: Bearer token em armazenamento seguro do dispositivo.
- Bloqueio por tentativas (brute force) e recuperação de senha por token de uso único.

### 2. Landing page
- Página inicial antes do login com apresentação do produto, prévia visual do painel,
  lista de recursos e planos. Sem saldos ou dados fictícios.

### 3. Painel Web (Next.js)
- **Visão geral:** entradas, saídas, quantidade de movimentações, salário virtual, limite diário
  e reserva de impostos.
- **Movimentações:** receitas/despesas com valor decimal exato, categoria, data, status
  (`recebido`, `a receber`, `pendente`, `pago`) e anexos (PDF, DOC, DOCX, XLS, XLSX, PNG, JPG).
- **Cobranças:** clientes, recebíveis com status e vencimentos.
- **Planejamento:** salário virtual e limite diário calculados no backend, com histórico versionado.
- **Impostos e MEI:** reserva de impostos e radar MEI. Regras tributárias **não são inventadas** —
  exigem validação de contador e fontes oficiais.
- **Planos e assinatura:** contratação via Mercado Pago.
- **Equipe:** Premium Plus com até 10 contas no mesmo workspace.
- **Perfil e privacidade:** consentimentos não pré-marcados, exportação de dados e exclusão de conta.

### 4. App mobile (Flutter — Android/iOS)
- Mesmo fluxo de autenticação da API (e-mail/senha e Google).
- Telas equivalentes: dashboard, movimentações, formulário com anexos, cobranças, clientes,
  planejamento, impostos, MEI, planos, equipe e perfil/privacidade.
- Navegação com GoRouter e estado com Riverpod.

### 5. Backend (Spring Boot)
- API REST versionada em `/api/v1`.
- MongoDB com índices explícitos, isolamento por usuário/workspace.
- Idempotência de webhooks, auditoria de ações e entitlement centralizado.
- Planos e limites centralizados no backend (coleção `plans`), nunca no frontend.

## Planos

| Plano | Preço | Limite |
|---|---|---|
| Premium | R$ 29,90/mês | 1 conta |
| Premium Plus | R$ 40,99/mês | até 10 contas em equipe |

**Não há plano gratuito.**

## Integrações

- **MongoDB Atlas** — banco em nuvem (replica set).
- **Google Identity** — login com Google no Web e no app.
- **Mercado Pago** — assinaturas recorrentes (API `/preapproval`) e webhooks assinados.
  - Sandbox e produção separados por credenciais.
  - O acesso Premium só é liberado após webhook validado; o retorno do checkout não basta.

## Regras de produto

- Valores monetários usam **decimal/BigInt**, nunca `float`/`double`.
- LGPD por design: consentimentos não pré-marcados, exportação e exclusão de conta.
- Nenhuma regra fiscal, saldo, chave ou credencial é inventada.
- Identidade "FinMEI" é provisória.

## Estrutura

```
backend/          API Spring Boot (auth, finanças, pagamentos, LGPD)
frontend/web/     Painel Next.js + landing page
mobile/           App Flutter (Android/iOS)
docs/             Decisões de produto
```

## Execução local

- Backend: porta `8081` (`.env` local, nunca versionado).
- Web: porta `3000`.
- Flutter Web: porta `3001`.
- Variáveis sensíveis ficam apenas em `.env` (gitignoreado).

## Testes

- Backend: 62 testes.
- Web: 19 testes.
- Mobile: 4 testes.

## Pendências

- Deploy (plataforma e credenciais a definir).
- Webhook do Mercado Pago: configurar secret no painel e URL pública de `notification_url`.
- Validação final do app em dispositivo Android real.

## Licença

Uso interno / decisão pendente.
