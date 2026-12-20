# Mobile — Flutter (Android / iOS)

Aplicativo que consome a **mesma API REST** do painel Web. Pasta independente de `frontend/web`.

## Estrutura

```
mobile/
├── lib/
│   ├── core/api/api_client.dart   # Dio + cookies seguros + CSRF + refresh
│   ├── core/auth/session.dart     # sessão (Riverpod)
│   ├── core/models/               # modelos de domínio
│   ├── core/theme/                # tokens visuais
│   ├── core/utils/                # dinheiro decimal e datas pt-BR
│   ├── data/                      # estado local legado
│   ├── features/                  # telas por domínio
│   ├── shared/widgets/            # Scaffold, estados, cartões
│   └── main.dart                  # GoRouter + autenticação
└── test/                          # flutter_test
```

## Configuração da API

Por padrão usa `http://10.0.2.2:8081/api/v1` (emulador Android). Para iOS simulator ou dispositivo,
sobrescreva via `--dart-define`:

```powershell
flutter run --dart-define=API_BASE=http://localhost:8081/api/v1
```

## Executar

```powershell
flutter pub get
flutter run
flutter test
```

## Funcionalidades

Login/cadastro, dashboard, movimentações (criar/excluir/anexos), salário virtual, limite diário,
cofre de impostos, Radar MEI, clientes, recebíveis (com link do WhatsApp), planos/assinatura,
equipe e perfil/privacidade com exportação e exclusão.

## Regras

- Tokens no armazenamento seguro do SO (`flutter_secure_storage`); nunca no código.
- Valores monetários como strings decimais; `BigInt` para centavos — nunca `double`.
- Nenhuma regra financeira/tributária no cliente; backend é a fonte da verdade.
- Anexos: PDF, DOC/DOCX, XLS/XLSX, PNG, JPG (10 MB por arquivo).
- Consentimentos opcionais desativados por padrão.

## Pendência de validação

O SDK do Flutter **não estava instalado no ambiente de desenvolvimento**, portanto o código foi
escrito e revisado estaticamente, mas **não foi compilado nem testado aqui**. Execute
`flutter pub get && flutter test && flutter run` em uma máquina com Flutter para validar.
