# Integração mobile/API e configuração de ambiente

**APK Android de demonstração atualizado:** o endpoint
`https://opulent-space-lamp-jj599jg5qwpgf5q6q-8081.app.github.dev`
agora é fixo, visível e somente leitura. A primeira instalação abre cadastro/login;
não precisa digitar a URL. Nenhuma credencial é embutida. O modo local continua
disponível, e o desktop mantém a URL editável. As instruções de túneis abaixo
descrevem o teste anterior e o desktop; trocar a URL no APK fixo exige recompilar.
O teste externo deve usar o novo APK, não o artefato anterior sem endpoint fixo.

Base do app: `feat/migrar-telas-viewmodel`, PR #55 (integrado em develop).
Base da API: **main `1b6ecdfa`**, PR #87. Não foi alterado o checkout do backend.

## Backend e Docker Compose

O Compose deste repositório inclui cadastro e login locais sem preparação
manual de chaves. Use o cliente desktop e siga o
[roteiro de reprodução do MVP](../README.md#mvp-com-docker-compose).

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

## API local com cadastro e login — 30/11/2026

Repetição da verificação com a API rodando na própria máquina, sem túnel.

**Configuração.** A instância em `:8081` respondia `200` em `/q/health`, mas
devolvia `503 Autenticação indisponível neste modo` em `/api/v1/auth/cadastro`:
subiu sem `LOCAL_AUTH_ENABLED=true`. Para não interromper aquela instância,
uma segunda foi iniciada em `:8082` com `AUTH_ENABLED=true`,
`LOCAL_AUTH_ENABLED=true`, `DEV_IDENTITY_ENABLED=false`, `QUARKUS_HTTP_PORT=8082`
e `QUARKUS_GRPC_SERVER_PORT=9002` (a `:9000` já estava ocupada pela primeira).
O par RSA de 3072 bits exigido pelo modo local foi gerado fora do repositório,
em `~/.config/tanalista/{private,public}.pem`; nenhum conteúdo de chave é
versionado ou registrado aqui.

`AUTH_ENABLED=true` com `DEV_IDENTITY_ENABLED=true` impede a subida
(`AUTH_ENABLED exige DEV_IDENTITY_ENABLED=false`), e o `.env` de exemplo do
backend liga a identidade fixa. Quem for testar login precisa conferir esse par
antes de abrir a API.

**Contrato conferido por HTTP direto** (conta sintética, sem reaproveitar conta
existente): cadastro `201`; e-mail repetido `409`; senha curta `422`; listas sem
Bearer `401`; login `200`; `/auth/me` `200` com o mesmo `id` do cadastro; lista
`201`; nome normalizado repetido `409`; item `201`; item normalizado repetido
`409`; renomeação `200`; paginação `total: 1`, `size: 10`; segundo usuário
recebe `404` na lista do primeiro e `0` listas; remoção de item e de lista
`204`; consulta após remoção `404`.

**Cliente do aplicativo contra a mesma API.** `ApiRealTest` rodou com
`TANALISTA_LIVE_API_URL=http://127.0.0.1:8082`, sem mocks: 1 teste, 0 falhas,
1,5 s, cobrindo autenticação, CRUD, conflito normalizado, cache SQLite e
reabertura. A suíte desktop completa seguiu com 79 testes e 0 falhas.

Isso valida o contrato e o cliente no desktop. Naquele momento continuava pendente o mesmo
roteiro no aparelho Android — cadastro pela interface, Modo Mercado, modo avião
e reabertura — porque o aparelho estava desconectado no momento da verificação.

## Android contra o HTTPS público — 30/11/2026

Após o responsável tornar a porta pública, `/q/health` em
`https://opulent-space-lamp-jj599jg5qwpgf5q6q-8081.app.github.dev`
respondeu HTTP 200, JSON com aplicação e banco `UP`, sem autenticação do GitHub.
O app foi configurado com essa origem HTTPS, sem túnel nem `adb reverse`.

O primeiro teste revelou um crash Android ao digitar o nome da lista:
`PatternSyntaxException` em `Normalizacao.android.kt`, pois o motor de regex
do Android rejeita `(?U)`. A correção usa a classe explícita de espaços Unicode
nas duas plataformas e acrescenta um teste de regressão em `commonTest`.

APK corrigido instalado com `adb install -r` no Samsung SM-G780G,
Android 13/API 33. Roteiro automatizado pela interface via ADB:

- Cadastro e login com conta sintética, sem reaparecer o pedido de sessão.
- Criação de `CompraAndroid` e `LeiteAndroid`, quantidade 2; consultas HTTP
  autenticadas confirmaram ambos os registros no backend.
- Modo Mercado: preço encontrado R$ 6,29, quantidade 2, total R$ 12,58.
- Modo avião ativado, Wi-Fi desativado e processo encerrado; após reabrir,
  lista, item e total R$ 12,58 preservados.
- Desmarcação offline; segunda reabertura preservou o total R$ 0,00.

Ao terminar, foram restauradas as configurações de conectividade anteriores e
removida a lista sintética da API. Contas sintéticas permanecem, pois não há
endpoint para excluí-las. Nenhuma senha ou token foi gravado no relatório.
Captura do carrinho fica localmente em
`%LOCALAPPDATA%/Temp/opencode/ta-https-mercado.png`; as seis etapas passaram
na saída do roteiro.
Edição e exclusão pela interface Android não fizeram parte deste roteiro;
o CRUD completo continua coberto pelo teste de cliente descrito acima.
Não equivale à revisão por terceiro, release assinado ou fechamento das issues.

Após incluir também U+0085 na classe de espaços Unicode, análise, testes desktop
e build passaram novamente. A tentativa de reinstalar esse APK final foi
recusada pelo aparelho (`INSTALL_FAILED_VERIFICATION_FAILURE: Install not allowed`).
Na mesma repetição, o HTTPS voltou a responder 302 para autenticação do GitHub,
e o login não terminou. Essa tentativa não validou o artefato final.

**Repetição final concluída:** com a porta pública novamente (health 200/UP),
o APK final, incluindo U+0085, foi instalado com sucesso no mesmo aparelho.
Uma falha intermediária de preenchimento da automação deixou a URL duplicada;
o roteiro passou a selecionar todo o campo antes de substituí-lo e a conferir
a URL resultante. Não foi necessário alterar o app para esse problema.
As seis etapas acima passaram novamente no APK final: HTTPS direto,
cadastro/login, lista/item confirmados no backend, total R$ 12,58, reabertura
em modo avião e desmarcação offline persistida na segunda reabertura.
Conectividade restaurada e lista sintética removida ao terminar.

### Edição e exclusão pela interface Android

Roteiro complementar executado no mesmo Samsung SM-G780G contra o HTTPS
público, com nova conta sintética. Oito verificações passaram:

1. Cadastro e login pela interface.
2. Renomeação de `ListaEdicao` para `ListaRenomeada`, confirmada na API.
3. Edição de `ItemOriginal` para `ItemEditado` e quantidade de 2 para 3;
   consulta à API confirmou os novos valores e o mesmo UUID.
4. Lista e item editados preservados após encerrar e reabrir sem token.
5. Novo login e remoção do item pela interface; API confirmou zero itens.
6. Item removido não reapareceu após outra reabertura.
7. Novo login e exclusão da lista pelo diálogo de confirmação; API confirmou
   zero listas.
8. Lista excluída não reapareceu após outra reabertura.

O roteiro manteve senha/token somente em memória e encerrou sem listas de teste
remanescentes na conta. Resultado local em
`%LOCALAPPDATA%/Temp/opencode/ta-crud-etapas.json`.
Essa execução complementa o roteiro anterior com o CRUD pela interface; não
substitui aprovação humana, release assinado ou teste de instalação por terceiro.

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
