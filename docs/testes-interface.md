# Testes de interface — Sprint 2

Issue [#46](https://github.com/tanalistaimd/tanalista/issues/46) · aplicativo TáNaLista

## Por que estes testes foram escolhidos

O projeto já possuía testes de regras de negócio e de estados dos ViewModels. Os seis cenários de interface complementam essa cobertura ao conferir mensagens, validação de formulário, navegação e atualização do carrinho durante interações com as telas.

Os testes utilizam a API de testes do Compose Multiplatform e estão em `composeApp/src/desktopTest/kotlin/br/ufrn/tanalista/presentation/TelasUiTest.kt`. Esse conjunto precisa de um ambiente gráfico; por isso, é executado por `desktopTest`, e não como teste unitário Android.

| Teste | O que confere | Motivo |
| --- | --- | --- |
| Tela sem listas | Exibe a mensagem de estado vazio ao iniciar o aplicativo | A pessoa precisa entender por que ainda não há listas |
| Nome inválido | A tentativa de criar uma lista sem nome apresenta o erro e desabilita a criação | Evita que um formulário inválido seja enviado |
| Criação com nome válido | Digitar um nome e criar uma lista pelo fluxo real resulta na lista visível e em mensagem de sucesso | Verifica a integração entre formulário, ViewModel e repositório |
| Abertura de lista | Após criar duas listas, tocar no cartão abre a tela de detalhes da lista correta; o teste também verifica o retorno à tela inicial | Evita que a navegação abra os itens de outra lista |
| Falha de carregamento | Exibe a mensagem de erro e permite acionar a opção de tentar novamente | A pessoa precisa ter uma ação disponível diante de uma falha |
| Modo Mercado | Duas unidades a R$ 7,50 totalizam R$ 15,00; desmarcar a compra faz o total voltar a R$ 0,00 | Confere a atualização do valor do carrinho |

## Como os testes funcionam

Os testes de estado vazio, validação, criação e navegação montam o próprio `App()`. Assim, as interações com o formulário passam pelo `ListasViewModel` e pelo `RepositorioListasEmMemoria`; a abertura dos detalhes é conferida após a navegação pelo `NavHost` real. O teste verifica o conteúdo da tela aberta, não apenas o identificador entregue a um callback.

O cenário de falha de carregamento exercita o componente `ConteudoPorEstado` com o estado de erro e verifica a ação de tentar novamente. Já o Modo Mercado usa `MercadoViewModel` com repositório em memória para registrar uma compra, conferir o total e validar o recálculo ao desmarcar o item.

O repositório em memória torna os cenários independentes de um serviço remoto. Esses testes não comprovam comunicação com um backend real nem a execução da interface em um dispositivo Android.

## Como executar

Com JDK e Android SDK configurados, a partir da raiz do projeto:

```bash
./gradlew :composeApp:desktopTest --no-daemon
./gradlew :composeApp:testDebugUnitTest --no-daemon
./gradlew ktlintCheck detekt :composeApp:assembleDebug --no-daemon
```

Os testes de interface desktop precisam de ambiente gráfico. No GitHub Actions, o workflow instala as dependências gráficas e usa `xvfb-run` para executar `desktopTest` em uma tela virtual no Linux.

A tarefa `testDebugUnitTest` executa os testes unitários Android, sem tentar executar os seis cenários de interface Compose. A tarefa `assembleDebug` verifica a construção do APK, mas não substitui testes instrumentados em um dispositivo ou emulador Android.

## Evidências da integração contínua

**Execução validada em 30/11/2026:** [GitHub Actions — execução 46466769971](https://github.com/tanalistaimd/tanalista/actions/runs/46466769971).

**Commit verificado:** [`3d38d3b0187850870a5f68070be8b6e71ada8124`](https://github.com/tanalistaimd/tanalista/commit/3d38d3b0187850870a5f68070be8b6e71ada8124).

| Etapa do workflow | Resultado |
| --- | --- |
| `ktlintCheck` e `detekt` | Aprovada |
| `:composeApp:desktopTest` | Aprovada, incluindo os seis cenários de interface |
| `:composeApp:testDebugUnitTest` | Aprovada, com a suíte unitária Android isolada dos testes gráficos |
| `:composeApp:assembleDebug` | Aprovada |

O workflow **Análise estática e build** terminou com o resultado **success**. A verificação da suíte Android foi incorporada ao CI e os testes de interface foram movidos de `commonTest` para `desktopTest` para evitar sua execução no runner de testes unitários Android.

Essa evidência confirma a execução automatizada no commit indicado. A Issue #46 e a PR #57 ainda dependem da revisão e dos procedimentos de integração do repositório; o CI aprovado, por si só, não representa merge ou encerramento da issue.
