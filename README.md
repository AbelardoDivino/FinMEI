# FinMEI — SaaS financeiro para MEIs e autônomos

Monorepositório organizado em **backend** (Spring Boot) e **frontend** (Next.js + Flutter).

```text
.
├── backend/            # Java 21 + Spring Boot 4.2.1 (monólito modular)
│   ├── src/main/java/com/app/financeiro/
│   ├── src/main/resources/application-{dev,staging,prod}.yml
│   ├── Dockerfile
│   ├── pom.xml
│   └── mvnw / mvnw.cmd
├── frontend/
│   └── web/            # Next.js 16 + TypeScript — painel de navegador
├── mobile/             # Flutter — Android/iOS (pasta separada do Web)
├── docs/               # decisões de produto e documentação
└── README.md
```

> Nome e identidade visual são **provisórios** ("FinMEI") — decisão em aberto.

## Como executar

### Painel Web (navegador)

```powershell
cd frontend/web
npm install
npm run dev        # http://localhost:3000
npm run typecheck
npm test
npm run build
```

### Backend

```powershell
cd backend
$env:SERVER_PORT="8081"
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
.\mvnw.cmd -B clean test
```

O Maven Wrapper baixa o Maven automaticamente. MongoDB local ou `MONGODB_URI` é necessário para
executar a aplicação (o build/teste não exigem banco).

## Estado atual

- **Web:** autenticação, categorias, movimentações, dashboard (com cobranças reais), salário virtual,
  limite diário, impostos, MEI, clientes, recebíveis, planos, equipe, perfil/privacidade com
  exportação/exclusão reais e anexos — tudo integrado à API. Design responsivo, acessível e LGPD.
- **Backend (Fases 1–6):** auth JWT/cookies HttpOnly/CSRF; categorias/movimentações com CRUD e
  precisão decimal; dashboard; salário virtual e limite diário; planos; equipe com 10 contas;
  impostos, MEI, clientes/recebíveis sem duplicidade; assinaturas com checkout, webhooks assinados
  e idempotentes e entitlement no backend. **59 testes aprovados**.
- Credenciais reais do Mercado Pago não são versionadas — preencher `.env` (ver `.env.example`).
- **Anexos:** importação/exportação de PDF, DOC/DOCX, XLS/XLSX, PNG e JPG dentro do formulário de
  entrada/saída e da lista de movimentações, com download direto.
- **Mobile:** estrutura Flutter reservada; compilação depende da instalação do SDK.

## Aviso importante

Dados fictícios são explicitamente sinalizados na interface. Estimativas não são saldo bancário.
Esta ferramenta não é banco, não custodia dinheiro e não substitui contador.

## Branches

- `main` — código estável.
- `teste` — branch para testar o aplicativo antes de promover para `main`.
