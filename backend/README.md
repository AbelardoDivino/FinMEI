# Backend — SaaS financeiro (esqueleto da Fase 1)

Monólito modular em **Java 21 + Spring Boot 4.2.1**, API REST sob `/api/v1`.

## Estrutura

```
src/main/java/com/app/financeiro/
├── shared/          # config, envelope de resposta, tratamento de exceções, health
├── auth/            # (Fase 1) cadastro, login, refresh, logout, recuperação
├── users/           # (Fase 1) perfil e preferências
├── transactions/    # (Fase 2) entradas e saídas
├── categories/      # (Fase 2)
├── expenses/        # (Fase 2)
├── virtualsalary/   # (Fase 3)
├── dailybudget/     # (Fase 3)
├── taxes/           # (Fase 4)
├── mei/             # (Fase 4)
├── receivables/     # (Fase 5)
├── clients/         # (Fase 5)
├── subscriptions/   # (Fase 6)
├── payments/        # (Fase 6)
├── notifications/   # (Fase 7)
├── reports/         # (evolução)
└── integrations/    # (evolução)
```

## Executar

```powershell
# O wrapper baixa o Maven 3.9.11 automaticamente (requer rede na 1ª vez).
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
```

Sem Maven local: o wrapper usa `~/.m2/wrapper/dists`.

## Ambientes

- `dev`, `staging`, `prod` em `src/main/resources/application-*.yml`.
- Nenhuma credencial é versionada. Em produção, `MONGODB_URI` vem de cofre de segredos.
- `application-prod.yml` **não** possui fallback para URI local.

## Contrato de resposta

```json
{ "success": true, "data": {}, "message": "Operação realizada com sucesso" }
{ "success": false, "error": { "code": "VALIDATION_ERROR", "message": "Valor inválido em amount" } }
```

Valores monetários serão serializados como **strings decimais**; nunca `float`/`double`.

## LGPD operacional

- `GET /users/me/export`: portabilidade com somente dados do workspace do titular, sem senhas/tokens.
- `GET/PUT /users/me/consents`: consentimentos opcionais com versão do texto, finalidade e data/hora.
- `GET/POST /users/me/privacy-requests`: solicitações ACCESS/EXPORT/CORRECTION/DELETION com status.
- `DELETE /users/me`: exclusão solicitada (status `PENDING_DELETION`), revoga refresh tokens e cria
  solicitação. Conta `PENDING_DELETION` ainda pode entrar para acompanhar; `DELETED` não pode.
  A purga efetiva segue a política de retenção (decisão do controlador).

## Fase 6 — assinaturas e pagamentos

- `subscriptions`: checkout no backend com **preço vindo do catálogo** (nunca do frontend),
  status `PENDING` até confirmação do provedor, cancelamento e consulta de direitos.
- Provedores: abstração `PaymentProvider` com `MercadoPagoProvider` (`POST /preapproval`,
  `GET /preapproval/{id}`) e `SandboxProvider` (dev). Apple/Google webhooks respondem
  `NOT_IMPLEMENTED` até validar regras das lojas.
- Webhooks: validação `x-signature` HMAC-SHA256 (manifesto `id/request-id/ts`), **idempotência**
  por evento em `webhook_events`, consulta do recurso na API do provedor e sem confiar só no corpo.
  Tópicos `payment` e `subscription_authorized_payment` são registrados, mas não alteram acesso.
- Sandbox **nunca aprova sozinho**: o status só muda via webhook assinado
  (`POST /payments/sandbox/simulate-webhook`, apenas com `app.dev-entitlements=true`).
- Credenciais reais **não são inventadas**: preencha `MERCADO_PAGO_ACCESS_TOKEN` e
  `MERCADO_PAGO_WEBHOOK_SECRET` no `.env` e use `PAYMENT_PROVIDER=MERCADO_PAGO`.

Endpoints: `GET /subscriptions/me`, `POST /subscriptions/checkout`, `POST /subscriptions/cancel`,
`POST /payments/webhooks/mercadopago`, `POST /payments/webhooks/apple`, `POST /payments/webhooks/google`.

## Fase 5 — clientes e contas a receber

- `clients`: CRUD por workspace com campos opcionais (documento, e-mail, telefone) e minimização.
- `receivables`: cobranças com status pendente/vencido/recebido/cancelado; vencido é calculado na
  leitura (sem mutar o documento). Link do WhatsApp gerado no backend (`https://wa.me/?text=`),
  com aviso explícito de que a mensagem não é enviada automaticamente.
- `mark-received`: **idempotente** — cria no máximo uma movimentação de entrada vinculada
  (`linkedTransactionId`), sem duplicar receita. Registra `updatedBy` e `updatedAt` do ator.
- Auditoria em todas as alterações de status.

Endpoints: `GET/POST /clients`, `PUT/DELETE /clients/{id}`, `GET/POST /receivables`,
`POST /receivables/{id}/mark-received`, `POST /receivables/{id}/cancel`, `DELETE /receivables/{id}`.

## Fase 4 — impostos, MEI e anexos

- `taxes`: regras versionadas em `tax_rules` (seed ilustrativo com taxa 0 e origem não validada),
  cofre virtual em `tax_reservations` por competência, registro de reservas e pagamentos, histórico
  e vigência da regra. Nenhuma guia é emitida e nenhum dinheiro é movimentado.
- `mei`: limite anual **configurável por ambiente** (`MEI_ANNUAL_LIMIT`, nunca fixado em código),
  snapshot por exercício em `mei_profiles`, faturamento mensal, percentual, alertas configuráveis
  (`MEI_ALERT_THRESHOLDS`) e projeção com aviso de que não é declaração fiscal.
- `attachments`: importação/exportação de **PDF, DOC/DOCX, XLS/XLSX, PNG e JPG** vinculados a
  entradas/saídas. Validação de tipo e tamanho (10 MB), metadados no Mongo e abstração `FileStorage`
  (implementação local em dev; substituível por S3 em produção). Anexos respeitam o workspace.

Endpoints: `GET /taxes`, `POST /taxes/reservations`, `POST /taxes/payments`, `GET /taxes/rules`,
`GET /mei/dashboard`, `GET /mei/revenue`, `GET /mei/projection`,
`GET/POST /transactions/{id}/attachments`, `GET /attachments/{id}/download`, `DELETE /attachments/{id}`.

## Equipe (Premium Plus)

- `teams`: workspace compartilhado com até **10 contas no total** (dono + 9 convidados), limite lido
  do catálogo (`PlanService.teamAccountLimit`).
- Membros passam a operar no `workspaceId` da equipe; dono e membros veem as mesmas categorias,
  movimentações e indicadores. Usuários de fora não veem os dados (isolamento por workspace).
- Somente usuários com `planCode=PREMIUM_PLUS_MONTHLY` podem criar equipes e adicionar contas.
- `POST /users/dev-plan` é helper **exclusivo de dev** (`app.dev-entitlements=true`), desabilitado
  em produção, para testar direitos sem pagamento real.

Endpoints: `GET /teams/me`, `POST /teams`, `POST /teams/members`, `DELETE /teams/members/{id}`.

## Fase 3 — implementada (planejamento)

- `virtual-salary`: cálculo **versionado e reproduzível**; snapshot com fórmula, entradas e
  componentes salvos em `virtual_salaries` (auditoria). Média considera meses sem receita,
  despesas pagas, reserva de segurança e estimativa tributária configurável (default 0, não
  validada). Resultado **nunca ultrapassa o caixa disponível**.
- `daily-budget`: `(saldo pessoal - compromissos pessoais previstos) / dias restantes`, com
  período configurável por `PUT /daily-budget/config`. Reservas e caixa do negócio não entram.
- `dashboard`: passa a exibir salário virtual e limite diário reais quando já calculados.
- Configuração em `application.yml` (`finance.salary.*`, `finance.daily-budget.*`) — decisão em
  aberto marcada como `1.0-illustrative`; nenhuma regra fiscal foi inventada.

Endpoints: `GET/POST /virtual-salary`, `GET /virtual-salary/history`,
`GET /daily-budget`, `PUT /daily-budget/config`.

## Fase 2 — implementada (núcleo financeiro)

- `categories`: categorias padrão por usuário (criadas sob demanda), criação com nome único,
  cor validada (`#RRGGBB`) e `kind` por tipo.
- `transactions`: CRUD completo com paginação e filtros (tipo, status, categoria, período),
  sempre filtrado por `userId` autenticado. Categoria e `categoryName` resolvidas no backend.
- `dashboard`: soma somente movimentações `RECEIVED`/`PAID`; pendentes e a receber não entram.
  Indicadores sem regra definida retornam `available=false` (nunca um número inventado).
- `amount` usa `BigDecimal` → `Decimal128` no MongoDB; API serializa como string decimal.
- Índices: `userId + transactionDate`, `userId + status`, `userId + nome da categoria`.
- Auditoria em criação/edição/exclusão de movimentações e criação de categorias.

Endpoints: `GET/POST /categories`, `GET/POST /transactions`,
`GET/PUT/DELETE /transactions/{id}`, `GET /dashboard`.

## Fase 1 — implementada

- Cadastro, login, refresh com rotação, logout, recuperação e redefinição de senha.
- Senha com BCrypt; refresh/reset armazenados como hash SHA-256.
- Access token JWT de 15 min em cookie **HttpOnly/Secure/SameSite**; refresh de 7 dias.
- CSRF double-submit (`csrf_token` legível + header `X-CSRF-Token`) em toda operação de escrita.
- Proteção contra força bruta em memória (5 tentativas/15 min) — substituir por Redis em produção.
- Trilha de auditoria minimizada em `audit_logs`.
- Índices únicos criados explicitamente (`MongoIndexConfig`).
- Isolamento: `/users/me` usa somente o id do contexto autenticado; nenhum `userId` do cliente.

Endpoints públicos: `/auth/register`, `/auth/login`, `/auth/csrf`, `/auth/session`,
`/auth/refresh`, `/auth/forgot-password`, `/auth/reset-password`, `/api/v1/health`.
Demais rotas exigem sessão válida (401 padronizado).

### Executar localmente

```powershell
# MongoDB local (ou MONGODB_URI). A porta 8080 pode estar ocupada; use 8081 se necessário.
$env:SERVER_PORT="8081"
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
.\mvnw.cmd -B clean test   # 21 testes
```

O painel Web usa `NEXT_PUBLIC_API_URL` (padrão `http://127.0.0.1:8081/api/v1`) e deve rodar no
**mesmo host** (`127.0.0.1:3000`) para compartilhar cookies.
