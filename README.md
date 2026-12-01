# TáNaLista

[![CI](https://github.com/tanalistaimd/tanalista/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/tanalistaimd/tanalista/actions/workflows/ci.yml)
[![Licença: MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-blue.svg)](LICENSE)

Aplicativo multiplataforma de listas de compras com **Modo Mercado**: planejar a
compra em casa e, dentro do mercado, marcar o item comprado com o preço encontrado e
acompanhar o total do carrinho em tempo real. O modo local funciona offline;
a integração remota preserva o último conteúdo e o Modo Mercado sem rede.

> Listas de compras comuns registram nomes de produtos e pouco mais. Durante a compra
> real falta outra coisa: quantidade, preço encontrado na gôndola, o que já foi pego e
> quanto o carrinho já custa. Hoje isso acaba em papel, bloco de notas e cálculo
> mental no caixa. O TáNaLista separa planejar de comprar, e faz a conta sozinho
> durante o segundo.

**UFRN/DIMAp · 2026.2 · Coorte B — online**

## Vídeos das sprints

| Sprint | Disciplina | Link |
| --- | --- | --- |
| Sprint 0 | Processos | [Vídeo](https://drive.google.com/file/d/1NEeRK6f56SY1XePAM1vV2U4zZLVNjdLq/view?usp=drive_link) |
| Sprint 0 | Dispositivos Móveis | [Vídeo](https://drive.google.com/file/d/1aCfptLRS1EZXZ02XfxeIgZlD6x8DVuiZ/view?usp=drive_link) |
| Sprint 2 | Processos | [Vídeo](https://youtu.be/OosxSmUTiNc) |
| Sprint 2 | Dispositivos Móveis | [Vídeo](https://youtu.be/2vE230LqKqg) |

## Equipe

| Nome | Matrícula | GitHub | Papel na Sprint 0 |
| --- | --- | --- | --- |
| Thallys | 20240011552 | [@thallystorres](https://github.com/thallystorres) | Product Owner |
| Ivis | 20220028454 | [@ivixs](https://github.com/ivixs) | Scrum Master |
| Vinicius | 20230051760 | [@vbarbosadev](https://github.com/vbarbosadev) | Mantenedor do pipeline · guardião do contrato da API |

Product Owner, Scrum Master e mantenedor do pipeline giram a cada sprint, de modo que
cada integrante exerça os três ao longo do semestre. O guardião do contrato da API é
fixo, porque quem implementa o backend é quem sabe o que ele pode prometer.

## Integração entre disciplinas

Um produto, três disciplinas, entregáveis distintos.

| Disciplina | Objeto avaliado | Quem | Onde |
| --- | --- | --- | --- |
| **DIM0524** — Sistemas para Dispositivos Móveis | O aplicativo | equipe | este repositório · [proposta](docs/dim0524/proposta.md) |
| **DIM0510** — Processos de Software | O processo | equipe | este repositório · [proposta](docs/dim0510/proposta.md) |
| **DIM0547** — Desenvolvimento de Sistemas Web II | O backend | Vinicius | [tanalista-api](https://github.com/vbarbosadev/tanalista-api) |

**Repositório do backend:** <https://github.com/vbarbosadev/tanalista-api>

O aplicativo consome a API do próprio grupo, desenvolvida por Vinicius em DIM0547.
Os dois repositórios formam um produto só e estão vinculados nos READMEs de ambos.
O contrato entre eles está em [`docs/contrato-api.md`](docs/contrato-api.md) e muda
apenas por pull request revisado por quem não é o guardião.

Thallys e Ivis contribuem eventualmente no monorepo de Web II, com homologação do
docente: autoria explícita com `Co-authored-by:` em trabalho de par, pull requests
sempre autorados por Vinicius — a quem DIM0547 avalia — e escopo restrito a contrato,
DTOs e testes.

## O que o produto faz

**Planejamento.** Várias listas nomeadas, itens com quantidade, unidade, categoria e
preço estimado. Nome de lista e de item não se repetem de forma equivalente,
ignorando caixa e acentuação — mas `Leite 200g` e `Leite 400g` continuam sendo
produtos distintos.

**Modo Mercado.** Leitura rápida e alvo de toque grande, marcação de item comprado,
preço encontrado, quantidade levada, subtotal por item e total do carrinho calculado
sozinho. **Só entra no total o que foi marcado como comprado, pelo preço encontrado** —
nunca o preço estimado no planejamento. Alteração estrutural da lista pede confirmação
enquanto o modo está ativo.

**Offline.** No modo local, todo o planejamento e o Modo Mercado funcionam sem
rede. No modo API, o app guarda o último conteúdo e permite registrar a compra
offline. Fila de alterações de planejamento e sincronização posterior são
planejadas, não implementadas nesta entrega.

**Lista compartilhada (planejada).** Compartilhamento entre contas depende de
endpoints ainda não implementados pelo backend.

## Como rodar

Para reproduzir a API e o app desktop juntos, siga o roteiro do
[MVP com Docker Compose](#mvp-com-docker-compose).

**Estado atual do incremento:** é possível criar, renomear, excluir e abrir listas
para adicionar itens durante a execução do aplicativo. Nomes de listas são
obrigatórios, limitados a 60 caracteres e únicos após normalização. As listas
aparecem da mais recentemente atualizada para a mais antiga: criar, renomear ou
adicionar um item atualiza essa ordem. Cada cartão mostra `comprados/total`, com o
total real de itens daquela lista (`0/0` quando vazia, `0/3` com três itens).
Abra **Modo Mercado** no cartão da lista para informar o preço unitário encontrado
e a quantidade levada de cada item comprado. O subtotal aparece no item, e o total
fica no topo. É possível corrigir os valores ou desmarcar a compra. Ao voltar para
as listas, o contador mostra as marcações da sessão. Listas, itens e registros de
compra são persistidos com SQLDelight e sobrevivem ao encerramento do aplicativo.

**Verificação manual da #8 no Android:** crie duas listas, abra a mais antiga e
adicione dois itens. Ao voltar, ela deve aparecer primeiro com `0/2`, e a outra
deve continuar com `0/0`. Tente adicionar um item duplicado ou com quantidade
inválida: o formulário deve impedir a inclusão, sem mudar o contador. Renomeie a
outra lista e confira que ela passa para o início. Exclua uma lista com itens,
crie outra e confira que os itens excluídos não reaparecem.

**Requisitos:** um JDK recente e o Android SDK. Não é preciso instalar o JDK 17 nem o
Gradle — o `jvmToolchain(17)` e o `foojay-resolver-convention` baixam o toolchain, e o
wrapper baixa o Gradle na versão que o CI usa.

```bash
git clone https://github.com/tanalistaimd/tanalista.git
cd tanalista

./gradlew :composeApp:assembleDebug   # APK em composeApp/build/outputs/apk/debug/
./gradlew :composeApp:run             # janela do desktop
./gradlew ktlintCheck detekt          # análise estática, a mesma que roda no CI
./gradlew :composeApp:desktopTest      # testes automatizados do alvo desktop
```

O caminho do Android SDK vai em `local.properties`, que é de cada máquina e não é
versionado. O Android Studio cria o arquivo no primeiro sync; para criar à mão,
`sdk.dir=/caminho/para/o/Android/Sdk`.

Para preparar o APK release com uma chave externa e verificar a assinatura,
consulte [Assinatura Android e entrega por terceiro](docs/release-android.md).
O APK debug exigido pela issue #47 continua disponível como artefato do CI.

### MVP com Docker Compose

Para subir a API, tenha Git, Docker com Compose v2 ou mais recente e Buildx,
além de acesso à internet no primeiro build. Para abrir o cliente desktop,
use também o JDK e o SDK descritos acima.

```bash
git clone https://github.com/tanalistaimd/tanalista.git
cd tanalista
docker compose up --build --wait
docker compose ps
```

A API, o PostgreSQL e o serviço de código de barras devem aparecer como
`healthy`. A API escuta em `http://127.0.0.1:8081` e o endpoint
`/q/health/ready` retorna `UP`. O Compose gera e guarda as chaves do login
em um volume local. Se a porta `8081` estiver ocupada, defina
`TANALISTA_API_PORT` antes do `up` e use a mesma porta no cliente.

```bash
./gradlew :composeApp:run
```

1. No app desktop, abra **API e conta**, informe `http://127.0.0.1:8081`
   e escolha **Criar conta e entrar** com um e-mail fictício e uma senha de
   12 a 128 caracteres.
2. Crie uma lista e adicione um item. Volte a **Minhas listas**, clique em
   **Atualizar** e reabra a lista para conferir o item.
3. Abra **Modo Mercado** e registre 2 unidades a R$ 6,29. Confira o total
   de **R$ 12,58**.
4. Execute `docker compose stop api`. Feche e reabra o app e confira o item
   e o mesmo total no **Modo Mercado**, com os dados do cache.

O APK Android de demonstração tem uma origem HTTPS fixa. A verificação
com a API deste Compose usa o cliente desktop, onde a origem é editável.
Para encerrar, execute `docker compose down`. O banco e as chaves são
preservados nos volumes. O roteiro da daily e o registro do teste externo
de menos de 10 minutos ficam na [aceitação da Sprint 2](docs/aceitacao-sprint-2.md).

### Instalar o APK sem compilar

Para testar em um Android **7.0/API 24 ou superior**, não é necessário instalar
JDK, Gradle nem Android SDK:

1. Consulte [Releases](https://github.com/tanalistaimd/tanalista/releases).
   A release da Sprint 2 ainda depende da integração e publicação pela equipe.
   Enquanto isso, um integrante pode fornecer o APK debug validado; a alternativa
   é baixar `tanalista-debug` na execução de CI aprovada e extrair o ZIP.
2. Confira o SHA-256 informado junto do APK e instale a partir da origem
   confiável, seguindo os avisos do Android.
3. Se já houver uma instalação com assinatura diferente, **pare e peça orientação**.
   Não desinstale por conta própria: isso apaga os dados locais.
4. Abra o app. Em **API e conta**, escolha **Usar somente neste aparelho** para
   o MVP offline, ou configure a API HTTPS conforme a seção seguinte.
5. Crie uma lista, adicione um item, abra **Modo Mercado** e marque 2 unidades
   a R$ 6,29. O total deve ser **R$ 12,58**. Feche e reabra em modo avião:
   lista, item e total devem continuar disponíveis.

O roteiro e o formulário de evidência do teste externo estão em
[Aceitação da Sprint 2](docs/aceitacao-sprint-2.md). A meta da issue #47 é uma
pessoa **de fora do grupo** conseguir usar o app em menos de 15 minutos,
contados desde o acesso ao README/download. Há feedback externo de uso com
dificuldades iniciais; tempo e demais dados de comprovação ainda não foram informados.

### API e conta

O APK Android de demonstração já usa a origem fixa
`https://opulent-space-lamp-jj599jg5qwpgf5q6q-8081.app.github.dev`.
Na primeira instalação abre o cadastro/login, com a URL visível e não editável.
Não há conta, senha ou token embutido. O Codespace precisa estar rodando, com a
porta pública e autenticação da aplicação habilitada. Alterar o endpoint desse
APK exige recompilar; não é um endereço de produção estável.

1. No Android, entre ou crie sua conta na tela inicial; depois, **API e conta**
   continua disponível no topo.
2. No desktop, informe a origem da API, por exemplo `https://SEU-CODESPACE-8081.app.github.dev`.
   O app acrescenta `/api/v1`; aceita também a origem terminada nesse prefixo.
3. Informe e-mail e senha e escolha **Entrar** ou **Criar conta e entrar**.
   No cadastro, a API exige senha de 12 a 128 caracteres.
4. A URL e a última identidade ficam salvas; senha e token **não** são gravados.
   Ao reiniciar, o app abre o cache. Entre novamente para atualizar ou salvar na API.
5. Para a demonstração independente do backend, escolha **Usar somente neste
   aparelho**: é uma base local separada, sem upload automático.

**Codespaces privado não é liberado pelo token da aplicação.** Use um túnel
autenticado do GitHub CLI ou um endpoint HTTPS acessível com autenticação real.
Não exponha publicamente o modo `DEV_IDENTITY_ENABLED`.
Veja [configuração e roteiro Android](docs/integracao-api.md), incluindo túnel,
emulador, aparelho físico, execução com Compose e verificação offline.

**Atualizar** na tela de listas refaz a carga completa. Sem rede, com erro do
servidor ou sessão expirada, o último conteúdo continua disponível com aviso.
Sem cache, aparece erro e **Tentar de novo**. Escritas remotas não são enfileiradas
nem repetidas automaticamente. Compras são locais, pois a API ainda não as recebe.

Arquitetura: [docs/arquitetura.md](docs/arquitetura.md).
Simulação HTTP real sem backend: [postman/README.md](postman/README.md).
No Linux sem ambiente gráfico, execute testes de interface com
`xvfb-run -a ./gradlew :composeApp:desktopTest` após instalar
`libgl1 libegl1 libfontconfig1 xvfb`, como no CI.

### Deep link

O destino de detalhe da lista abre direto pelo endereço `tanalista://lista/{id}`.
Com o app aberto no emulador ou no aparelho e uma lista criada:

```bash
adb shell am start -a android.intent.action.VIEW -d "tanalista://lista/1"
```

O app mostra a lista de id 1, e o Voltar retorna à tela de listas. Um id inexistente
mostra "Lista não encontrada". Os IDs são locais ao aparelho/conta, persistidos
com seu vínculo UUID remoto; esse deep link não é um link de compartilhamento.

### Tema e acessibilidade

O app segue o tema claro ou escuro do sistema, com um esquema de cor Material 3 próprio
(`presentation/tema/Tema.kt`). As telas usam só as cores pelos papéis do tema, e um `Scaffold` na
raiz afasta o conteúdo das barras do sistema. A Activity trata sozinha a troca de tema e a
rotação, então as listas em memória não se perdem ao girar o aparelho ou mudar o modo.

Ajustes de acessibilidade:

- Os títulos "Nova lista", "Minhas listas", o nome da lista, "Itens", "Unidade" e
  "Categoria" são anunciados como títulos, o que permite navegar por eles.
- "Editar" e "Excluir" de cada cartão anunciam a lista a que se referem ("Editar Casa"),
  em vez de repetir o mesmo rótulo em todos os cartões.
- O progresso é lido como "2 de 5 itens comprados", e não como "2 barra 5".
- Tocar duas vezes num cartão anuncia a ação "abrir itens".
- "Voltar" é anunciado como "Voltar para as listas".
- A confirmação "Lista criada com sucesso." é anunciada sem tirar o foco do campo.
- Botões, chips e cartões são componentes Material 3, com alvo de toque mínimo de 48 dp.

Para conferir com o TalkBack: em Configurações → Acessibilidade → TalkBack, ative o
serviço e percorra a tela de listas e a de detalhe deslizando para a direita.

Percurso feito em 16/10, no emulador Android em português: as duas telas foram
percorridas com o TalkBack, e todos os anúncios acima saíram como descritos.

### Estado das telas

Listas, detalhes e Modo Mercado têm ViewModels multiplataforma. O Koin injeta o mesmo
`RepositorioListas` nos três. A implementação combina SQLDelight com Ktor quando
há uma conta remota selecionada. O domínio mantém as validações de nome e as
regras do carrinho, sem importar infraestrutura.

Ao abrir o app, a tela de listas começa vazia. Crie uma lista e adicione itens para ver
o estado de sucesso. Um deep link para um ID inexistente mostra o erro e a opção
**Tentar de novo**. Os testes com Turbine verificam as transições de estado,
erros e recuperação, o evento de remoção e o total do carrinho. A suíte desktop
e os testes unitários Android executam esses cenários no CI.

```bash
./gradlew :composeApp:desktopTest --tests '*ViewModelsTurbineTest'
```

Para conferir as falhas distintas e a recuperação pela interface:

```bash
./gradlew :composeApp:desktopTest --tests '*FalhasInterfaceTest' --tests '*FalhasDeRedeViewModelTest'
./gradlew :composeApp:testDebugUnitTest
```

## Estrutura

```text
composeApp/src/
  commonMain/kotlin/br/ufrn/tanalista/
    domain/         entidades, interfaces de repositório, casos de uso
    data/           fontes de dados, DTOs, implementações de repositório
    presentation/   telas em Compose e ViewModels
  commonTest/kotlin/br/ufrn/tanalista/
  androidMain/      AndroidManifest, MainActivity, recursos
  desktopMain/      ponto de entrada da janela

docs/
  proposta.md       Índice das propostas
  dim0510/          Proposta e acordo de processo
  dim0524/          Proposta, plataforma-alvo e backend
  contrato-api.md   Contrato com o backend, e o estado de cada endpoint
  decisoes/         Um registro por decisão técnica
  uso-de-ia.md      Ferramentas de IA, tarefas e verificação
```

A camada de domínio não importa Compose nem infraestrutura.

## Processo

Quadro Kanban: <https://github.com/orgs/tanalistaimd/projects/2>

| Coluna | O que autoriza entrar | WIP |
| --- | --- | --- |
| Backlog | Priorizado pelo PO | — |
| Sprint Backlog | Comprometido no planejamento | — |
| Em progresso | Alguém assumiu o item | **3** |
| Em revisão | PR aberto e CI verde | **2** |
| Pronto | Definição de Pronto cumprida | — |

A etiqueta `aguardando-contrato` marca item que depende de endpoint inexistente: não
ocupa vaga de WIP, e o tempo etiquetado é medido — é a matéria-prima do VSM da
Sprint 3. A etiqueta `apoio-backend` marca trabalho no monorepo de Web II: ocupa WIP,
mas não conta como valor entregue.

**Definição de Pronto** — todas as condições, sem exceção por prazo:

1. Integrado em `main` por pull request vinculado à issue
2. Aprovado por outro integrante, com ao menos um comentário substantivo
3. `ktlintCheck` e `detekt` limpos no CI
4. Testes do item escritos e verdes no CI
5. Critérios de aceitação verificados no dispositivo Android
6. Documentação afetada atualizada no mesmo PR
7. Se consome a API: endpoint no contrato e teste contra a implementação falsa
8. Se altera a execução do backend, validar `docker compose up --build --wait` em clone limpo

O acordo de processo completo — cadência, cerimônias, rodízio de papéis e riscos —
está em [`docs/dim0510/proposta.md`](docs/dim0510/proposta.md).

## Licença

[MIT](LICENSE).
