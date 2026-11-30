# Integração mobile/API e configuração de ambiente

Base do app: `feat/migrar-telas-viewmodel`, PR #55 (integrado em develop).
Base da API: **main `1b6ecdfa`**, PR #87. Não foi alterado o checkout do backend.

## Backend e Docker Compose

Em um clone limpo de `https://github.com/vbarbosadev/tanalista-api`, branch main:

```sh
docker compose up --build
```

O Compose completo padrão é uma demonstração privada com identidade fixa,
**não é o ambiente de login do mobile**. Para cadastro/login, siga
`docs/autenticacao-local.md` da main do backend: chaves persistentes fora do Git,
`AUTH_ENABLED=true`, `LOCAL_AUTH_ENABLED=true`, `DEV_IDENTITY_ENABLED=false`.
Não exponha identidade fixa na Internet nem copie segredos do servidor para o app.
O mobile permanece demonstrável sem servidor pelo modo somente neste aparelho.

## Codespaces privado (recomendado durante desenvolvimento)

A URL HTTPS da aba Ports é protegida pelo GitHub enquanto a porta é privada.
Login no navegador não autentica automaticamente Ktor. O app **não** recebe PAT,
cookie ou token de Codespaces.

Em um terminal na máquina do Android Studio, com GitHub CLI autenticado:

```sh
gh codespace list
gh codespace ports forward 8081:18081 --codespace NOME_DO_CODESPACE
```

Deixe o processo aberto. A autenticação GitHub fica no CLI da máquina, não no
aplicativo. Em **API e conta**, use:

| Execução | URL |
| --- | --- |
| Desktop na máquina do túnel | `http://localhost:18081` |
| Emulador Android padrão nessa máquina | `http://10.0.2.2:18081` |
| Android via USB após comando abaixo | `http://127.0.0.1:18081` |

Para o aparelho USB:

```sh
adb reverse tcp:18081 tcp:18081
```

HTTP é permitido apenas no APK de debug para testes locais. Em release use HTTPS.
O build vincula explicitamente `src/androidDebug/AndroidManifest.xml` ao source
set debug do Android; sem esse vínculo, o sistema bloqueia HTTP antes de chegar
ao túnel. Os manifestos mesclados de debug e release foram conferidos após a
correção identificada no teste manual do Samsung SM-G780G (Android 13/API 33).
Ao finalizar: `adb reverse --remove tcp:18081` e Ctrl+C no túnel.

## Endpoint HTTPS acessível

Quando houver URL acessível ao cliente, informe
`https://SEU-CODESPACE-8081.app.github.dev` (ou o domínio real). Nunca desative TLS.
Tornar uma porta pública muda a exposição do backend: exige autenticação real,
limitação de tentativas e decisão do responsável. Este trabalho não publica portas,
não faz deploy e não muda configurações do Codespaces.

A tela aceita a origem com `/api/v1` opcional. Não aceita credenciais na URL,
query, fragmento ou caminhos como `/q/swagger-ui`. Ao mudar de servidor, faça login;
isso seleciona um cache independente. Nenhuma URL de ambiente está no código.

## Sessão e funcionamento offline

Cadastre conta fictícia ou faça login. Não grave tela com senha/token. O cadastro
não verifica e-mail. Token dura 30 minutos; não há refresh no backend. O app salva
URL e identidade, mas não senha/token: após reiniciar, a leitura do último cache
funciona; entre novamente para atualizar ou salvar na API.

**Usar somente neste aparelho** seleciona uma base distinta com CRUD inteiramente
local, sem sincronizar com a API. Não significa sair apagando os dados remotos.
O cache da conta anterior não é apagado do disco; proteja o aparelho/conta do SO.

## Roteiro de aceitação (evidências ainda necessárias)

1. Registrar commit do app/API, aparelho/Android e tipo de acesso, sem credenciais.
2. Cadastrar/entrar, criar lista e item, editar ambos, consultar, remover e desfazer
   item; confirmar resultados na API. Conferir isolamento com outra conta.
3. No Mercado, marcar 2 unidades a R$ 6,29: total R$ 12,58, independente do estimado.
4. Encerrar o processo do app, habilitar modo avião e reabrir: nome, itens, preço
   encontrado, quantidade e total permanecem. Aviso indica cache/sessão.
5. Desmarcar offline, encerrar e reabrir: total R$ 0,00. Testar modo local CRUD.
6. Reativar rede, entrar na mesma conta, atualizar: registros dos itens ainda
   presentes continuam; dados não migram para outra conta/URL.
7. Backend parado: erro sem conexão com cache preservado. Resposta inválida/500:
   mensagem distinta. Sem cache: erro com **Tentar de novo**.
8. Instalar APK de `composeApp/build/outputs/apk/debug/composeApp-debug.apk`
   (ou artefato de CI). Pedir a terceiro que siga este documento e cronometrar.

Não fechar issues por esses passos estarem escritos: anexar resultados reais.

## Evidência automatizada contra a API real — 30/11/2026

O túnel local para o Codespace `opulent-space-lamp-jj599jg5qwpgf5q6q`
foi validado com Postman CLI: `GET /q/health/ready`, HTTP 200,
`application/json`, `status: UP`; uma asserção passou, exit code 0.
O acesso direto pela URL HTTPS havia devolvido HTML de encaminhamento do GitHub,
não a API; a porta não foi tornada pública por este trabalho.

`ApiRealTest` executou **o cliente CIO e o repositório reais do aplicativo**
contra `http://127.0.0.1:18081`:

- GET sem Bearer rejeitado como sessão não autenticada.
- Cadastro sintético, login e `/auth/me` coerentes.
- Criação/consulta/renomeação de lista e conflito por nome normalizado.
- Criação/consulta/edição de item com quantidade, unidade e categoria.
- Registro local de 2 unidades a R$ 6,29, total R$ 12,58.
- Fechamento do arquivo SQLite; reabertura sem token com lista, item e total.
- Alteração local do registro sem sessão e preservação ao atualizar pela API.
- Remoção e desfazer: novo UUID remoto, ID local mantido.
- Exclusão da lista; consulta remota confirma ausência das listas do teste.

Comando executado com sucesso (uma execução do teste live, sem mocks):

```powershell
$env:TANALISTA_LIVE_API_URL = 'http://127.0.0.1:18081'
$env:TANALISTA_LIVE_API_ALLOW_WRITES = 'true'
.\gradlew.bat :composeApp:desktopTest --tests '*ApiRealTest' --console=plain
Remove-Item Env:TANALISTA_LIVE_API_URL
Remove-Item Env:TANALISTA_LIVE_API_ALLOW_WRITES
```

**Atenção:** cada execução live cria uma conta sintética nova; a API ainda não
tem exclusão de conta. As listas são limpas ao final. Não usa conta existente,
não guarda senha/token e recusa destinos fora do loopback. Sem a variável,
o teste é marcado como ignorado; com URL, exige também autorização de escrita.
Não configure essas variáveis no CI normal.

O commit implantado não foi exposto por endpoint de versão e não foi confirmado
remotamente; `1b6ecdfa` continua sendo a referência de contrato consultada.
Isso prova a integração de dados no desktop, **não** valida a interface Android,
o modo avião do aparelho nem autorização entre duas contas autenticadas.
O teste sem token não equivale a desligar a rede: falhas de transporte foram
verificadas separadamente pela simulação HTTP e pelos testes com MockEngine.

## Outras issues sem responsável

| Issue | Contribuição deste incremento | O que ainda falta |
| --- | --- | --- |
| #46 | testes de interface e comando no CI | CI remoto verde e revisão |
| #47 | arquitetura, README, APK local/artefato CI | release com APK, teste externo <15 min e Android |
| #49 | execução do backend e configuração mobile documentadas | Compose limpo + terceiro <10 min e alinhamento da equipe |
| #50 | não incluída | medir DORA com histórico e definição de implantação reais |
| #51 | não incluída | tempos de três itens e melhoria medida por uma semana |
| #52 | uso de IA atualizado | retrospectiva em equipe com evidências |
| #53 | roteiro funcional acima pode apoiar vídeo | gravação/publicação com todos falando |

Não foram atribuídas/fechadas issues automaticamente. #42 e #45 já têm outro
responsável; este incremento preserva sua base e não declara esses cartões prontos.
