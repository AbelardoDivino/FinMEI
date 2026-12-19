# Mobile — Flutter (Android / iOS)

Espaço reservado para o aplicativo Flutter que consumirá a **mesma API REST** do painel Web.

## Status

Ainda não implementado nesta entrega. O SDK do Flutter **não está instalado** neste ambiente,
portanto o código não poderá ser compilado/testado localmente até que o Flutter seja instalado
(ou até que a etapa seja executada em ambiente com Flutter).

## Estrutura planejada

```
frontend/mobile/
├── lib/
│   ├── core/
│   │   ├── api/        # cliente HTTP, contratos, erro, serialização decimal
│   │   ├── auth/       # sessão, refresh, logout, armazenamento seguro
│   │   ├── theme/      # tokens visuais compartilhados com o Web
│   │   ├── routing/    # go_router
│   │   └── utils/      # formatação BRL e datas pt-BR
│   ├── features/
│   │   ├── onboarding/
│   │   ├── authentication/
│   │   ├── dashboard/
│   │   ├── transactions/
│   │   ├── virtual_salary/
│   │   ├── daily_budget/
│   │   ├── taxes/
│   │   ├── mei/
│   │   ├── receivables/
│   │   ├── subscription/
│   │   └── profile/
│   ├── shared/
│   └── main.dart
├── test/
└── pubspec.yaml
```

## Regras

- Nenhuma regra financeira/tributária no cliente; o backend é a fonte da verdade.
- Nenhum segredo ou token em código/bundle; usar armazenamento seguro do SO.
- Valores monetários como strings decimais, nunca `double`.
- Telas e contratos espelham `frontend/web` (mesma API, mesma conta).
