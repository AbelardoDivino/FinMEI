# Decisões de produto registradas

| Decisão | Valor definido | Origem | Status |
|---|---|---|---|
| Nome/identidade/domínio | "FinMEI" usado apenas como nome provisório no código |default| **Em aberto** — não inventar marca definitiva |
| Planos | **Não há plano gratuito** | Usuário (19/12/2026) | Definido |
| Premium | R$ 29,90/mês | Usuário | Definido |
| Premium Plus | R$ 40,99/mês | Usuário | Definido |
| Premium Plus — equipe | Até **10 contas no total** (dono + 9 convidados) operando no mesmo workspace | Usuário | Definido e implementado |
| Helper de plano em dev | `POST /users/dev-plan` altera o plano apenas com `app.dev-entitlements=true` (perfil dev) | decisão técnica | Desabilitado em produção |
| Plano anual | Removido do catálogo (não mencionado na nova decisão) | Usuário | Definido |
| Preços e limites | Centralizados na coleção `plans` do backend | Especificação §9.2 | Implementado |
| Fórmula do salário virtual | Decisão em aberto — implementar configurável e versionada | Especificação §20 | **Em aberto** |
| Regras tributárias | Pendentes de validação por contador/fontes oficiais | Especificação §20 | **Em aberto** |
| Provedor de e-mail, retenção LGPD, AWS/região | Em aberto | Especificação §20 | **Em aberto** |

## Observações

- `GET /api/v1/plans` devolve somente os planos ativos do catálogo. O frontend nunca define preço,
  recurso ou limite.
- O limite de 10 contas do Premium Plus está disponível em `PlanResponse.teamAccountLimit` e no
  serviço `PlanService.teamAccountLimit(code)`. A criação/gestão das contas de equipe será
  implementada junto das assinaturas (Fase 6), com autorização no backend.
