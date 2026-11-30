# Testes de interface — Sprint 2

Issue [#46](https://github.com/tanalistaimd/tanalista/issues/46) · aplicativo TáNaLista

## Por que estes testes foram escolhidos

O aplicativo já tinha testes para regras de negócio e estados dos ViewModels. Faltava conferir o que acontece quando alguém interage com as telas: se a mensagem de lista vazia aparece, se um formulário impede uma ação inválida e se o total do carrinho muda depois de registrar uma compra.

Os seis cenários abaixo foram escolhidos porque cobrem situações comuns de uso e erros que seriam perceptíveis para quem está fazendo a compra. Eles ficam em `commonTest` e usam a API de testes do Compose Multiplatform.

| Teste | O que confere | Motivo |
| --- | --- | --- |
| Tela sem listas | A mensagem de estado vazio é exibida | A pessoa precisa entender por que a tela ainda não mostra nenhuma lista |
| Nome inválido | Mensagem de erro visível e botão de criação desabilitado | Evita enviar um formulário que já sabemos estar incorreto |
| Criação com nome válido | Digitação, clique e exibição da lista na tela | Verifica se os eventos e o estado visual do componente estão conectados |
| Abertura de lista | O clique no cartão informa o identificador correto | Uma lista não deve abrir os itens de outra |
| Falha de carregamento | Mensagem apresentada e opção de tentar novamente acionável | A pessoa precisa ter uma saída quando a consulta falha |
| Modo Mercado | Duas unidades a R$ 7,50 somam R$ 15,00; desmarcar volta a R$ 0,00 | O total do carrinho é uma das informações centrais do aplicativo |

## Como os testes funcionam

Os cenários de formulário e abertura de lista usam dados e callbacks controlados. Isso permite verificar a interface isoladamente, sem depender do banco de dados ou de uma navegação completa. Eles **não** comprovam, sozinhos, que toda a jornada do aplicativo funciona.

Já o cenário do Modo Mercado usa `MercadoViewModel` com `RepositorioListasEmMemoria`. O teste simula o registro de uma compra, aguarda a atualização do estado e verifica o valor mostrado na tela. O mesmo teste desmarca o item e confere se o total é recalculado.

## Como executar

Com JDK e SDK configurados, no diretório raiz do projeto:

```bash
./gradlew :composeApp:desktopTest --no-daemon
./gradlew ktlintCheck detekt :composeApp:assembleDebug --no-daemon
```

Os testes de interface desktop precisam de um ambiente gráfico. No GitHub Actions, o workflow prepara as bibliotecas necessárias e utiliza `xvfb-run` para fornecer uma tela virtual no Linux.

## Evidência e limites

O arquivo `composeApp/src/commonTest/kotlin/br/ufrn/tanalista/presentation/TelasUiTest.kt` contém os seis testes. Os testes de ViewModel já existentes continuam no mesmo conjunto de testes do projeto.

**Validação pendente:** após abrir uma PR, conferir a execução de `desktopTest`, `ktlintCheck`, `detekt` e `assembleDebug` no GitHub Actions. Ainda não há resultado de CI dos novos testes; portanto, não se deve marcar a Issue #46 como concluída só pela presença do código.

Se algum teste falhar, registrar o erro real e corrigir a causa antes da integração. O objetivo é ter evidências de que a interface responde como esperado, não apenas aumentar a contagem de testes.
