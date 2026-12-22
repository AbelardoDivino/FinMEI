# Deploy — FinMEI Web

Topologia escolhida:

- **Backend (Spring Boot / API):** Render (Docker, `render.yaml` + `backend/Dockerfile`)
- **Web (Next.js):** Vercel
- **Banco:** MongoDB Atlas (já conectado)
- **Pagamentos:** Mercado Pago (produção)
- **Login:** e-mail/senha + Google

> Nenhuma credencial real é versionada. Os arquivos `.env` estão no `.gitignore`.

## Ordem recomendada

1. **Backend na Render** → obtenha a URL pública (ex.: `https://finmei-api.onrender.com`).
2. **Web na Vercel** → configure `NEXT_PUBLIC_API_URL` apontando para a URL da Render.
3. **Volte à Render** e ajuste `CORS_ORIGINS`, `WEB_BASE_URL`, `API_PUBLIC_URL` com a URL da Vercel.
4. **Google Cloud e Mercado Pago** → configure as URLs públicas (itens abaixo).
5. **Valide** os fluxos em produção.

## 1. Backend na Render

- **New + → Blueprint** → aponte para `render.yaml` na raiz do repositório.
- Ou **Web Service → Docker**, com:
  - Dockerfile Path: `backend/Dockerfile`
  - Docker Context: `./backend`
  - Health Check Path: `/actuator/health`
- O Dockerfile já respeita a variável `PORT` injetada pela Render.

### Variáveis de ambiente (preencher no painel da Render)

| Variável | Valor |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `MONGODB_URI` | URI do Atlas (com usuário/senha e banco) |
| `JWT_SECRET` | string forte e aleatória (≥ 64 caracteres, **nunca** a de dev) |
| `CORS_ORIGINS` | `https://<seu-app>.vercel.app` |
| `WEB_BASE_URL` | `https://<seu-app>.vercel.app` |
| `API_PUBLIC_URL` | `https://<seu-api>.onrender.com` |
| `COOKIES_SECURE` | `true` |
| `COOKIES_SAME_SITE` | `None` (obrigatório: Vercel e Render são domínios distintos) |
| `APP_DEV_ENTITLEMENTS` | `false` |
| `PAYMENT_PROVIDER` | `MERCADO_PAGO` |
| `PAYMENT_SANDBOX` | `false` |
| `MERCADO_PAGO_ACCESS_TOKEN` | Access Token **de produção** |
| `MERCADO_PAGO_PUBLIC_KEY` | Public Key **de produção** |
| `MERCADO_PAGO_WEBHOOK_SECRET` | secret configurado no painel do Mercado Pago |
| `MERCADO_PAGO_BACK_URL` | `https://<seu-app>.vercel.app/plans` |
| `GOOGLE_CLIENT_ID` | Client ID Web de produção |
| `GOOGLE_CLIENT_SECRET` | Client Secret Web de produção |
| `GOOGLE_CLIENT_IDS` | lista de Client IDs aceitos no `aud` (separados por vírgula) |

O perfil `prod` define `security.cookies.same-site: None` e `secure: true`, exigidos para cookies HttpOnly entre domínios diferentes.

## 2. Web na Vercel

- **Add New → Project** → importar o repositório.
- **Root Directory:** `frontend/web`
- **Framework Preset:** Next.js (detectado automaticamente via `vercel.json`)
- **Build Command:** `npm run build`
- **Environment Variables:**
  - `NEXT_PUBLIC_API_URL` = `https://<seu-api>.onrender.com/api/v1`

O frontend usa `NEXT_PUBLIC_API_URL` com fallback para `:8081` em desenvolvimento local.

## 3. Google Cloud Console

No OAuth Client do tipo **Aplicativo da Web**:

- **Origens JavaScript autorizadas:** `https://<seu-app>.vercel.app`
- **URIs de redirecionamento autorizadas:** `https://<seu-api>.onrender.com/login/oauth2/code/google`

Use as credenciais de produção no Render (`GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GOOGLE_CLIENT_IDS`).

## 4. Mercado Pago

No painel de **produção** da aplicação:

1. **Webhooks → Configurar notificações:**
   - URL de produção: `https://<seu-api>.onrender.com/api/v1/payments/webhooks/mercadopago`
   - Evento: `subscription_preapproval`
   - Copie o **secret** gerado para `MERCADO_PAGO_WEBHOOK_SECRET` na Render.
2. Confirme `MERCADO_PAGO_BACK_URL` = `https://<seu-app>.vercel.app/plans`.

**Regra:** o Premium só é ativado após webhook assinado e consulta ao provedor. O retorno do checkout não libera acesso.

## 5. Checklist de validação em produção

- [ ] `GET https://<seu-api>.onrender.com/actuator/health` → `UP`
- [ ] Landing em `https://<seu-app>.vercel.app/`
- [ ] Cadastro e login e-mail/senha (cookies `Secure; SameSite=None` funcionando entre domínios)
- [ ] Login com Google
- [ ] Registrar movimentação e conferir dashboard
- [ ] Contratar plano → checkout real → webhook assinado → status `ACTIVE`
- [ ] Exportação e exclusão de conta (LGPD)

## Pós-deploy

- Monitoramento de erros e backups do Atlas.
- O plano Starter da Render pode hibernar após inatividade; para produção comercial, avaliar plano superior.
