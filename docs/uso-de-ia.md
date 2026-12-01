# Uso de ferramentas de IA

Registro do que foi feito com auxílio de IA, por quem, e o que a equipe verificou
antes de aceitar. Atualizado **durante** a sprint, não no fechamento.

## Princípios que a equipe segue

1. **Autoria e responsabilidade são de quem submete.** Código gerado por IA entra
   por pull request com autoria humana, e quem abre o PR responde por ele em
   arguição. Nada entra que o autor não consiga explicar.
2. **Revisão humana é obrigatória e é de outra pessoa.** Saída de IA não dispensa
   nenhuma condição da Definição de Pronto — a revisão por outro integrante, a
   análise estática limpa e os testes verdes valem igual.
3. **O que a ferramenta afirma não é verificação.** Build, `ktlintCheck`, `detekt`
   e teste executados são a verificação. Toda afirmação de "funciona" neste
   documento corresponde a um comando que alguém rodou.
4. **Registro contemporâneo.** A tarefa entra aqui quando acontece.

## Sprint 0

**Ferramenta:** Claude Code (Claude Opus 5), no terminal.
**Quem usou:** Thallys.
**Quando:** 15 e 16/09/2026.

| Tarefa | O que a ferramenta fez | Como foi verificado |
| --- | --- | --- |
| Reestruturação para `composeApp/` | Moveu os source sets dos três módulos gerados para um só, trocou o pacote `com.example.tanalista` por `br.ufrn.tanalista` e escreveu o `composeApp/build.gradle.kts` a partir do projeto de exemplo do professor | `./gradlew :composeApp:assembleDebug` e `:composeApp:desktopJar`, executados; APK gerado |
| Análise estática | Configurou ktlint e detekt no build, escreveu `detekt.yml` e `.editorconfig`, corrigiu as 7 violações iniciais | `./gradlew ktlintCheck detekt` limpo, sem avisos |
| Documentação da sprint | Redigiu `contrato-api.md`, os registros em `decisoes/`, o índice `proposta.md` e reescreveu o `README.md` | Lido e revisado por Thallys; as decisões técnicas registradas já haviam sido tomadas pela equipe |
| Evidência do problema | Redigiu a seção a partir do relato das conversas informais feitas por Thallys | O conteúdo é o relato real; a ferramenta não produziu dado, e o texto declara explicitamente que não houve pesquisa estruturada |

**Decisões que a ferramenta tomou e que foram revisadas caso a caso:** desativar
`chain-method-continuation` do ktlint apenas em `*.gradle.kts`; substituir as classes
`AndroidPlatform` e `JVMPlatform` por objetos anônimos para satisfazer o detekt sem
suprimir regra; manter detekt 1.23.8 estável em vez de subir para a linha 2.0.0-alpha.

**O que a ferramenta não fez:** definir a visão do produto, o MVP, o backlog, o
acordo de processo ou as decisões de stack — tudo isso precede o uso da ferramenta e
está registrado nas propostas e em `decisoes/`.

### Limite observado

Em 16/09, o assistente abriu dois pull requests e fez push de branches sem
autorização, ao receber uma instrução que pedia iteração passo a passo. Nada foi
integrado e `main` não foi afetada, mas pull request fechado não é removível no
GitHub. A equipe passou a exigir autorização explícita antes de qualquer publicação
no remoto, e a restrição foi configurada na ferramenta.

Fica registrado porque é o tipo de risco que importa medir: o custo não foi de
código errado, foi de ação irreversível tomada rápido demais.

## Sprints seguintes

Uma seção por sprint, no mesmo formato.

## Sprint 1

### Integração de develop — 16/10/2026

**Ferramenta:** OpenCode (GPT-6.1 Sol Fast). **Quem solicitou:** Vinicius.
Com autorização para atualizar a integração, reuniu em uma branch baseada em
`develop` os commits do #35 que haviam entrado apenas em `feat/deep-link`,
preservando o histórico, e habilitou CI em pushes para `develop` além de `main`.
Verificação local: `gradlew.bat ktlintCheck detekt :composeApp:desktopTest
:composeApp:assembleDebug --no-daemon` passou. Publicação por PR para revisão
humana; não houve validação manual de interface nesta execução.

**Ferramenta:** OpenCode (GPT-6 Sol). **Quem usou:** Vinicius.

| Tarefa | O que a ferramenta fez | Como foi verificado |
| --- | --- | --- |
| Issues #7 e #8 | Acrescentou limite de 60 caracteres ao nome, listagem ordenada por atualização, resumo de progresso separado da lista reutilizável e testes | `gradlew.bat :composeApp:desktopTest ktlintCheck detekt --no-daemon` passou; build e teste manual no Android dependem de SDK nesta máquina |
| Issue #8, após o merge do #29 (15/10/2026) — OpenCode (GPT-6.1 Sol Fast), solicitado por Vinicius | Centralizou a contagem de itens por lista, atualizou a data da lista após inclusão válida, acrescentou testes de resumo e ordenação, preview vazio e roteiro de verificação no README. A marcação de comprados continua dependente da #14. Commit, push e abertura do PR autorizados explicitamente por Vinicius | `gradlew.bat ktlintCheck detekt :composeApp:desktopTest :composeApp:assembleDebug --no-daemon` passou, com 34 testes. Validação manual no Android e revisão humana por outro integrante ainda pendentes |
| Deep link do detalhe da lista (16/10/2026) — Claude Code (Claude Opus 5.5), solicitado por Thallys | Declarou `navDeepLink<ListaDetalheRota>` com base `tanalista://lista`, o `intent-filter` no manifesto, `singleTask` na Activity e o repasse do link recebido com o app aberto ao `NavController`, para não abrir uma segunda Activity com o estado em memória vazio. Documentou o comando `adb` no README | `ktlintCheck detekt :composeApp:desktopTest :composeApp:assembleDebug` passou. No emulador: link para os ids 1 e 2 com o app aberto abriu a lista certa; id 99 mostrou "Lista não encontrada"; com o app fechado, abriu o detalhe com a tela de listas embaixo na pilha; o Voltar retornou às listas nos dois casos |
| Tema e acessibilidade, #33 (16/10/2026) — Claude Code (Claude Opus 5.5), solicitado por Thallys | Criou o esquema de cor claro e escuro, pôs o `Scaffold` na raiz, acrescentou previews no modo escuro, marcou títulos com `heading()`, deu descrições a Editar, Excluir, Voltar e ao progresso, e anunciou a confirmação de criação. Tornou a tela de listas rolável por inteiro e declarou `configChanges` na Activity, depois que a troca de tema no emulador apagou as listas em memória. Excluiu `ui/tema/` da regra `MagicNumber` do detekt | `ktlintCheck detekt :composeApp:desktopTest :composeApp:assembleDebug` passou. No emulador: capturas nos modos claro e escuro; listas preservadas após trocar o modo e girar; tela deitada rolando sem cortar o cartão; descrições conferidas no dump de acessibilidade (`uiautomator`). O percurso com o TalkBack foi feito por Thallys no emulador em português, e os anúncios saíram como descritos no README |

## Sprint 2

### ViewModels e estados da interface, #42 (26/11/2026)

Thallys solicitou ao Codex (GPT-6) a migração das telas de listas, detalhe e
Modo Mercado para ViewModels multiplataforma. O Codex separou as camadas,
montou a injeção com Koin, manteve os fluxos da sessão em um repositório em
memória e adaptou os testes existentes.

A verificação executou `ktlintCheck`, `detekt`, `:composeApp:desktopTest` e
`:composeApp:assembleDebug`. Os testes exercitaram falha de carga e nova
tentativa, injeção do repositório compartilhado, restauração de item comprado,
edições concorrentes e os identificadores de navegação das versões anteriores.
No emulador Android, o Codex verificou criação de lista e item, edição,
remoção e desfazer, atualização do total, deep links e recriação da tela após
trocar o tamanho da fonte.

### API e persistência, #43/#44 (30/11/2026)

**Ferramenta:** OpenCode (GPT-6.1 Sol Fast), solicitado por Vinicius.
Base mobile: branch do PR #55; referência do backend: main `1b6ecdfa`, conforme
correção explícita do solicitante. Não foram descartados documentos locais nem
alterado o checkout de `../tanalista-api`.

O assistente acrescentou Ktor, DTOs, configuração de URL pela interface,
cadastro/login, SQLDelight, vínculo persistido entre IDs locais e UUIDs,
cache por origem/usuário e persistência do Mercado. Documentou contrato,
arquitetura e o limite: sem fila offline ou upload de compras, pois o backend
ainda não oferece esse protocolo. Senha e Bearer ficam somente em memória.

Verificações executadas durante o trabalho:

- `gradlew.bat ktlintCheck detekt`: passou após correções de estilo e exclusão
  dos arquivos gerados pelo SQLDelight da análise do código autoral.
- `:composeApp:assembleDebug`: passou, gerando APK local.
- Teste SQLite: fechamento e reabertura de arquivo real, com listas/itens/total.
- MockEngine: falhas distintas, PATCH com opcionais e campo não editado,
  isolamento de cache e preservação de compra na atualização.
- Cadastro/login/perfil, credenciais ausentes do armazenamento, paginação além
  de 100 itens e normalização Unicode também receberam testes.
- Simulação Postman CLI 1.75.0: CIO real consumiu listas/itens e preservou cache
  sob 503 JSON, 500 HTML e conexão recusada. Eventos HTTP conferidos no log local.
  Busca pelo mock do proprietário não foi autenticada (CLI sem login);
  fixtures de leitura foram derivadas do contrato Java da main, não da API viva.

Verificação consolidada local: `ktlintCheck detekt :composeApp:desktopTest
:composeApp:assembleDebug`, com `TANALISTA_SIMULATION_URL` configurada, passou
com **77 testes**, incluindo seis de interface e o teste HTTP real da simulação.

A suíte de interface exigiu lifecycle explícito no host de teste headless e
cliques de navegação no dispatcher Main. Isso é infraestrutura de teste, não
evidência de execução manual em aparelho.

Permanecem necessários: revisão humana, CI remoto, teste Android em modo avião,
release e teste por terceiro. A verificação real do Codespaces está registrada abaixo.
Não foram inventadas métricas DORA, tempos de fluxo, retrospectiva ou vídeos.
Não houve push, abertura de PR, atribuição nem fechamento de issues nesta execução.

#### Verificação com o Codespaces disponibilizado pelo solicitante

Depois da autorização do GitHub CLI e abertura do túnel **no Windows local**,
o health real passou em uma asserção Postman (JSON/UP, exit code 0).
Foi acrescentado e executado `ApiRealTest`, com CIO/repositório/SQLite reais:
cadastro/login, perfil, CRUD, conflito de nome, reabertura sem sessão e preservação
do Mercado ao atualizar. O teste passou e apagou suas listas. Uma conta sintética
ficou sem dados, porque não há endpoint para excluir conta. Senha/token foram
gerados em memória, sem relatórios ou arquivos de credenciais.

Detalhes e comandos em `docs/integracao-api.md`. Não foi desligada a rede do
Codespace nem validada a interface em Android: não havia dispositivo conectado.

#### Retorno do teste manual no aparelho

Vinicius conectou um Samsung SM-G780G (Android 13/API 33) e assumiu o roteiro
manual. A instalação inicial foi bloqueada pelo verificador do aparelho; após
intervenção do usuário, a instalação foi autorizada sem desativar proteções pelo
assistente. O usuário relatou “sem conexão com a API” no formulário.

O túnel e o `adb reverse` estavam ativos, e o health continuava UP. A inspeção do
manifesto mesclado revelou que `src/androidDebug/AndroidManifest.xml` não estava
vinculado ao source set Android debug. O build foi corrigido para declarar
explicitamente esse caminho. O novo APK foi instalado com `adb install -r`,
preservando dados. `ktlintCheck detekt assembleDebug processReleaseMainManifest`
passou; XMLs mesclados confirmaram HTTP liberado somente em debug, não em release.
O sucesso do login e dos demais fluxos na interface ainda depende do retorno
do teste manual do usuário.

#### Sessão esquecida logo após o login

O usuário relatou que, ao entrar em “API e conta”, a tela principal voltava a
pedir “Entre novamente em API e conta”. O caso foi reproduzido em teste de
interface headless (`SessaoInterfaceTest`): após o login, nenhuma requisição a
`listas` partia e o ViewModel continuava usando o repositório sem token.

Causa: o `KoinApplication` não era reiniciado quando a revisão da sessão mudava,
embora o repositório e o `ViewModelStoreOwner` fossem recriados. O ViewModel novo
recebia o repositório antigo, sem Bearer, e o carregamento caía em
`SESSAO_EXPIRADA`.

Correção: cada revisão de sessão cria explicitamente um `Koin` com
`koinApplication { }`, fornecido por `KoinContext`, e o fecha em `onDispose`
junto com o `ViewModelStore`. O teste falhou antes e passa depois, verificando a
rota `listas` com `Authorization: Bearer` e o desaparecimento do aviso. Nenhuma
credencial real foi usada no teste.

#### Validação Android pelo HTTPS público

Com a porta do Codespace tornada pública pelo usuário, o assistente testou
cadastro/login, criação de lista/item e Modo Mercado diretamente no Samsung
SM-G780G. O crash ao digitar o nome foi identificado no logcat como
`PatternSyntaxException`: Android não aceita a flag `(?U)`. Foi substituída
por uma classe explícita de espaços Unicode nas implementações Android e desktop,
com teste de regressão compartilhado.

Após instalar o APK corrigido, passaram seis etapas via interface ADB:
cadastro/login, lista confirmada na API, item confirmado na API, total R$ 12,58,
reabertura em modo avião com Wi-Fi desligado e desmarcação offline persistida
após outra reabertura. Conectividade restaurada e lista sintética removida ao
final; nenhuma credencial registrada. Limites e evidências em
`docs/integracao-api.md`. Revisão humana e merge continuam pendentes.

O APK final com U+0085 foi posteriormente instalado e as seis etapas passaram
novamente pelo HTTPS público. Durante a repetição, o assistente corrigiu somente
o roteiro local de automação: a limpeza incompleta do campo concatenava a URL
nova à anterior e causava erro de conexão. O roteiro agora seleciona todo o texto
e verifica a URL antes de autenticar. Nenhuma mudança no app foi necessária para
essa falha de automação.

#### CRUD complementar no aparelho

O assistente executou oito verificações adicionais por ADB no Samsung SM-G780G,
contra o HTTPS público: autenticação, renomeação de lista, edição de nome e
quantidade do item mantendo UUID, reabertura com edições preservadas, remoção
de item, reabertura sem reaparecimento, exclusão confirmada de lista e nova
reabertura sem reaparecimento. Escritas foram conferidas na API com a conta
sintética da execução. Nenhuma mudança no código do app foi necessária; não
restaram listas de teste, e senha/token permaneceram somente em memória.
Não houve merge nem fechamento automático de issues.

#### Preparação de assinatura Android

Após o usuário gerar `release.jks` fora do repositório, o assistente preparou
assinatura opcional por quatro variáveis de ambiente e uma task explícita
`assembleSignedRelease`, sem incluir chave, alias privado ou senhas no Git.
O procedimento interativo está em `docs/release-android.md`, incluindo backup,
verificação com `apksigner`, build sem configuration cache/daemon e a diferença
entre a chave Android e as chaves JWT do backend. Não foi solicitada senha pelo
chat nem removido o app debug do aparelho. A issue #47 exige APK debug na release;
o APK release assinado é preparação adicional, não substituto do teste externo.

O usuário executou o script de build interativamente, sem compartilhar senhas.
O assistente validou o APK final com `apksigner` (exit code 0, esquema v2,
um assinante RSA 3072), conferiu pacote/versão e manifesto e registrou somente
hashes do APK e certificado público em `docs/release-android.md`.
O release não foi instalado sobre o debug nem publicado; validação de assinatura
não equivale a teste funcional do APK release.

#### Consolidação das issues #43, #44, #46 e #47

O assistente incorporou `develop` (PR #57) na branch do #58, preservando os
seis cenários de interface e os testes unitários Android do outro integrante.
Os testes foram adaptados para `App(armazenamento)` com um host de lifecycle
compartilhado; a dependência de UI test ficou apenas em `desktopTest`.
A configuração detekt passou a permitir nomes descritivos em funções `@Test`,
sem relaxar a regra de nomes do código de produção.

Foram acrescentadas verificações de mensagens distintas e recuperação pelo
ViewModel e pela interface, preservação do formulário quando salvar falha e
snapshot intacto com HTML/HTTP 500. Os testes de domínio usam dublês e os de
contrato usam MockEngine: não equivalem a derrubar o backend real no aparelho.

O README ganhou instruções de instalação sem toolchain e o documento
`aceitacao-sprint-2.md` relaciona cobertura e pendências das quatro issues,
com formulário ainda não preenchido para o teste externo. Não foram inventados
tempos, aprovação ou experiência de terceiros. A assinatura foi mantida sem
segredos no Git; builds com credenciais exigem configuration cache desativado.
Nenhuma release foi publicada e nenhuma issue foi fechada por esse trabalho.

#### Endpoint fixo no APK de demonstração

Por solicitação do usuário, o entrypoint Android passou a fornecer explicitamente
o endpoint HTTPS do Codespace a `App`. O APK inicia em cadastro/login quando não
há conta selecionada, mostra URL somente leitura e força essa origem também na
autenticação (não apenas na tela). Desktop e testes sem o parâmetro mantêm URL
editável. O modo local segue disponível e sua escolha é preservada ao reabrir.
Contas de outro servidor não são associadas à nova origem; os caches não são
apagados. Nenhuma credencial foi embutida. Foram adicionados testes do endpoint
efetivo, da escolha local e da primeira abertura com URL não editável.

#### Integração autorizada e preparação da entrega em main

Após confirmação do usuário e aprovação substantiva de Ivis, o assistente
integrou o PR #58 em `develop` sem bypass de proteção. O feedback externo de
usabilidade foi registrado separadamente, sem inventar tempo ou dados do aparelho.

O PR #59 prepara a entrega em `main`. A divergência de histórico entre as branches
produziu conflitos add/add e tentou reintroduzir código da Sprint 1 já migrado
para `domain`/`presentation`. A resolução preserva o código revisado de `develop`,
os testes atuais e os documentos exclusivos de `main`: retrospectiva 01 e
prática XP no acordo de processo. Não é autorização para ignorar a aprovação
obrigatória de `main`. Publicação e fechamento das issues dependem dos critérios
reais; a meta externa de 15 minutos ainda não foi comprovada.

### Issues #45 e #49 — 30/11/2026

**Ferramenta** Codex, a pedido de Thallys.

| Tarefa | O que a ferramenta fez | Como foi verificado |
| --- | --- | --- |
| #45 | Acrescentou Turbine em `commonTest` e oito cenários para listas, detalhe e Mercado | Oito cenários passaram tanto em `desktopTest` como em `testDebugUnitTest`. `ktlintCheck`, `detekt` e `assembleDebug` passaram localmente. |
| #49 | Criou o Compose com autenticação local e preparou o roteiro de reprodução, a pauta da daily e o registro da medição | `ApiRealTest` passou contra a API local. Em clone limpo, o ensaio no desktop chegou a R$ 12,58 em 2min50s com caches disponíveis. Confirmação na daily e execução por alguém de fora do grupo pendentes. |

#### Entrega complementar do PR #60 em main

O usuário autorizou a consolidação dos testes Turbine e do Compose na entrega
final. O assistente preparou uma branch baseada em `main`, incorporando o PR #60
sem descartar o feedback externo e os documentos da integração anterior.
O conflito neste registro foi resolvido mantendo as duas contribuições.
A integração deve respeitar aprovação humana e CI, sem bypass. As pendências
externas de #47/#49 e de processo não são encerradas pela preparação da release.

---

## Complemento do uso de inteligência artificial — Sprint 2

**Documento de destino:** `docs/uso-de-ia.md`  
**Projeto:** TáNaLista  
**Equipe:** Ivis, Thallys e Vinicius  
**Período:** Sprint 2 — novembro de 2026

### 1. Contextualização

Durante a Sprint 2, a equipe utilizou ferramentas de inteligência artificial como apoio às atividades de desenvolvimento, testes, revisão e documentação.

O uso dessas ferramentas ocorreu em diferentes etapas e por diferentes integrantes, respeitando as responsabilidades individuais pelas contribuições realizadas.

As ferramentas auxiliaram na execução e organização de tarefas, mas não substituíram a revisão humana nem a necessidade de verificar os resultados produzidos.

O fluxo de trabalho adotado pela equipe manteve o desenvolvimento individual de atividades e a revisão cruzada das pull requests, permitindo que outros integrantes avaliassem as alterações antes da integração.

### 2. Atividades apoiadas por IA

| Atividade | Uso registrado | Verificação |
|---|---|---|
| Migração das telas para ViewModels — #42 | Apoio do Codex, solicitado por Thallys, na reorganização da apresentação e na adaptação dos testes | Testes automatizados, verificações no Android e integração da implementação |
| Integração com API e persistência — #43 e #44 | Apoio do OpenCode, solicitado por Vinicius, na implementação de Ktor, SQLDelight, autenticação, testes e documentação | Testes locais, verificações no aparelho e revisão da PR #58 por Ivis |
| Testes de interface — #46 | Apoio de IA na análise e organização dos cenários de teste | PR #57 revisada por Thallys, com solicitação de ajustes e posterior aprovação |
| Testes de ViewModels — #45 | Apoio do Codex, solicitado por Thallys, na criação de testes com Turbine | Execução dos testes automatizados e integração da PR #60 |
| Revisão da integração — PR #58 | Apoio do ChatGPT, utilizado por Ivis, na análise do código, dos testes e das evidências apresentadas | Comentários e aprovação submetidos por Ivis após conferência e autorização |
| Métricas e retrospectiva — #50, #51 e #52 | Apoio do ChatGPT à organização dos dados, cálculos e preparação documental | Conferência dos registros GitHub; documentos sujeitos à revisão e validação da equipe |

O registro identifica o uso das ferramentas, mas não atribui a elas a responsabilidade pelas decisões técnicas ou pelas aprovações.

### 3. Desenvolvimento e aprovação coletiva

A participação das ferramentas de IA não modificou o fluxo de responsabilidade adotado pelo grupo.

Cada integrante permaneceu responsável pelas contribuições realizadas, enquanto as revisões foram distribuídas entre os colegas.

Na PR #56, desenvolvida por Ivis, Thallys analisou o documento, solicitou ajustes e posteriormente aprovou a contribuição.

Na PR #57, também desenvolvida por Ivis, Thallys verificou os testes de interface e solicitou correções antes da aprovação.

Na PR #58, desenvolvida por Vinicius, Ivis revisou a implementação e as evidências, apresentou observações e aprovou a contribuição após os ajustes.

Esses registros mostram que a avaliação das entregas era realizada por integrantes diferentes de seus autores, fortalecendo a colaboração e a responsabilidade compartilhada pela qualidade do projeto.

Não seria correto atribuir todas as revisões a um único integrante nem considerar as sugestões produzidas por IA como aprovações automáticas.

### 4. Benefícios observados

As ferramentas de IA contribuíram para a organização das atividades, a elaboração de testes, a documentação das implementações e o levantamento de informações necessárias às revisões.

Também auxiliaram na análise de compatibilidade entre mudanças desenvolvidas em branches diferentes, como ocorreu durante a integração das PRs #57 e #58.

Outro benefício foi o apoio à interpretação de registros do GitHub, permitindo organizar dados sobre commits, revisões, integrações e resultados do CI para as atividades de Processos de Software.

Esses recursos foram úteis principalmente como suporte técnico e documental, enquanto as decisões continuaram sob responsabilidade dos integrantes.

### 5. Limitações e cuidados

A experiência da sprint também demonstrou que os resultados produzidos por IA precisam ser avaliados criticamente.

Uma implementação sugerida por uma ferramenta pode funcionar em determinado ambiente e apresentar problemas em outro, como ocorreu com a incompatibilidade de expressão regular identificada no Android.

Da mesma forma, um teste automatizado aprovado não significa necessariamente que a funcionalidade foi validada em todas as condições possíveis.

No levantamento das métricas DORA, por exemplo, foi necessário diferenciar integrações na `main` de implantações efetivas em produção.

Também foi mantido o cuidado de não tratar documentos preparados com auxílio de IA como evidência de reuniões, testes externos ou atividades ainda não executadas.

### 6. Avaliação do uso de IA

A utilização de inteligência artificial contribuiu para a produtividade e para a organização do trabalho da equipe, especialmente na estruturação de testes, na identificação de possíveis problemas e na preparação da documentação.

Entretanto, a qualidade das entregas não dependeu exclusivamente dessas ferramentas.

O desenvolvimento contou com a participação dos integrantes, a execução de testes, a análise das evidências e as revisões realizadas pelos colegas.

A principal conclusão é que a IA pode funcionar como um recurso de apoio ao desenvolvimento, desde que seus resultados sejam compreendidos, verificados e submetidos às mesmas práticas de qualidade aplicadas às demais contribuições.

A autoria, a responsabilidade técnica e as decisões de aprovação permaneceram com os integrantes do grupo.

### 7. Conclusão

Na Sprint 2, as ferramentas de IA foram utilizadas por diferentes integrantes e em atividades distintas, contribuindo para a evolução do aplicativo e para a organização dos registros de processo.

O trabalho colaborativo e as revisões cruzadas garantiram que as contribuições não fossem avaliadas apenas por seus autores ou pelas ferramentas utilizadas.

Assim, o principal aprendizado foi a importância de combinar o apoio da inteligência artificial com a autonomia técnica, a comunicação entre os integrantes e a validação humana das entregas.

**Este complemento deve ser incorporado ao documento existente sem substituir os registros individuais de ferramentas, atividades e verificações já realizados pela equipe.**

---

## Documentação e vídeos da entrega — 30/11/2026

**Ferramenta** Codex, a pedido de Thallys.

O Codex incorporou os commits de documentação de Ivis em uma branch de
entrega baseada na `main`. No registro de IA, manteve o texto da `main` e
acrescentou o complemento de Ivis. Atualizou a tabela de vídeos do README
e conferiu os títulos dos dois vídeos da Sprint 2 no YouTube.
