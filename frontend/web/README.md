# Painel Web — Next.js 16 + TypeScript

Aplicação de navegador do SaaS financeiro. Consome (no futuro) a API REST do backend.

## Executar

```powershell
npm install
npm run dev        # http://localhost:3000
npm run typecheck
npm test
npm run build
```

## Convenções

- App Router, componentes cliente marcados com `"use client"`.
- `@/` aponta para `src/`.
- Dinheiro: strings decimais convertidas para centavos com `BigInt` (`src/lib/money.ts`).
  **Nunca** usar `float`/`double` para cálculo financeiro.
- Datas: `pt-BR` em UTC para competências (`src/lib/date.ts`).
- Design tokens em `src/app/globals.css`; componentes reutilizáveis em `src/components/ui`.
- Dados de demonstração em `src/services/store.tsx`, **explicitamente sinalizados** na interface.

## Integração com a API

Autenticação real: `src/lib/api.ts` (cookies HttpOnly + CSRF) e `src/services/session.tsx`.
Por padrão a API é `http://127.0.0.1:8081/api/v1` (`NEXT_PUBLIC_API_URL`). Rode o dev server em
`127.0.0.1:3000` — cookies são escopados por host, não por porta.

Módulos integrados à API (`src/services/api-finance.ts`): categorias, movimentações, dashboard,
salário virtual, limite diário e planos.
Os demais ainda usam `src/services/store.tsx` (dados fictícios, sinalizados na interface) até o
backend implementar cada domínio.

## LGPD aplicada

- Consentimentos opcionais desativados por padrão.
- Logout limpa dados privados da memória/interface.
- Rotas privadas não renderizam conteúdo antes da autenticação.
- Nenhum token, segredo ou payload financeiro em logs/URLs/analytics.
- Política de privacidade e termos acessíveis sem login.

## Testes

Vitest + Testing Library + jsdom. Casos: precisão decimal, formatação pt-BR, indicadores
indisponíveis, associação de erros, anti-duplicidade de recebível, consentimentos e logout.
