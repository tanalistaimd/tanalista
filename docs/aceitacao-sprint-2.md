# Aceitação — issues #43, #44, #46 e #47

Este documento separa implementação, evidência automatizada e aceite externo.
Não declara aprovação humana nem integração em `main`.

## Matriz de cobertura

| Issue | Implementação / evidência | Aceite ainda necessário |
| --- | --- | --- |
| #43 | Ktor, DTOs e tradução em `ClienteApi`; CRUD em `ContratoRemotoTest` e `ApiRealTest`; erro/nova tentativa em `FalhasDeRedeViewModelTest` e `FalhasInterfaceTest`; CRUD completo no Samsung registrado em `integracao-api.md` | Revisão do contrato por não guardião, aprovação e integração |
| #44 | `RepositorioPersistenteTest`: reabertura, isolamento, erro de disco, snapshot intacto em HTML/500; `PersistenciaSqliteTest`: arquivo real; modo avião no Samsung registrado em `integracao-api.md` | Aprovação e integração |
| #46 | Seis cenários de `TelasUiTest` preservados do PR #57, seis de `FluxosInterfaceTest`, um de `SessaoInterfaceTest`, três de `FalhasInterfaceTest` e um de `ApiFixaInterfaceTest`; execução desktop com Xvfb no CI | CI do incremento combinado verde e entrega na branch principal |
| #47 | `arquitetura.md`, README, roteiro online/offline, APK debug no CI; assinatura opcional e verificação em `release-android.md` | Release com APK debug e pessoa externa rodando em menos de 15 minutos |

Os testes de ViewModel deste incremento verificam lacunas da integração; não
declaram a #45 concluída nem substituem sua exigência de Turbine.

## Verificação local após consolidação

Comandos executados pelo wrapper:

```powershell
.\gradlew.bat ktlintCheck detekt :composeApp:desktopTest :composeApp:testDebugUnitTest :composeApp:assembleDebug
```

Após fixar o endpoint Android: build bem-sucedido; desktop com **95 casos,
0 falhas e 2 ignorados** (os opt-in live/simulação), Android unitário com
**75 casos e 0 falhas**.
Os 17 testes Compose estão incluídos nos casos desktop; não somar as duas
suítes como se não compartilhassem testes de `commonTest`.
Esse resultado local não equivale ao check remoto ou à entrega em `main`.

## Limites importantes

- Compose desktop não é teste instrumentado Android. O roteiro ADB no Samsung
  é evidência complementar e está descrito em `integracao-api.md`.
- `ApiRealTest` e `SimulacaoHttpTest` são opt-in: ignorados no CI normal.
- Sem cache, há erro e nova tentativa. Com cache, a leitura continua com aviso.
- No modo API, CRUD do planejamento exige sessão/rede; não há fila de upload.
  Os registros do Mercado persistem localmente. Não há sincronização de compras.
- O token não persiste: reabrir permite ler o cache, mas exige login para
  atualizar ou escrever na API.
- APK release assinado é adicional. A exigência da #47 é **APK debug**.
- Artefato de Actions não equivale a APK anexado a uma release.

## Preparação para o teste externo da #47

1. Associar o APK debug à execução de CI aprovada e ao commit que o gerou.
2. Conferir SHA-256 no arquivo entregue, não reutilizar o hash de outro build.
3. Escolher Android API 24 ou superior sem instalação conflitante.
4. Entregar somente o README e o APK/link; não executar os passos pela pessoa.
5. Para a trilha online, fornecer uma origem HTTPS acessível com autenticação
   da aplicação habilitada. Não publicar identidade fixa de desenvolvimento.
6. Usar dados fictícios. Não gravar senha, token, chave ou tela de autenticação.

## Roteiro cronometrado

O tempo começa ao abrir o README/link de download e termina quando a pessoa
consegue criar lista/item e usar o Mercado. Registrar também a verificação
offline, sem omitir erros, intervenções ou tempo de instalação.

1. Baixar, conferir e instalar o APK a partir do README.
2. Abrir e escolher **Usar somente neste aparelho**; ou configurar HTTPS e
   criar conta sintética, se a trilha online tiver sido combinada.
3. Criar uma lista e um item com quantidade 2.
4. Abrir o Mercado e marcar 2 unidades a R$ 6,29; conferir R$ 12,58.
5. Ativar modo avião, desligar Wi-Fi, encerrar e reabrir.
6. Conferir lista, item e total; desmarcar e reabrir para conferir R$ 0,00.
7. Restaurar a conectividade anterior.

A trilha offline valida instalação/uso e persistência, não a integração com a
API. A trilha escolhida deve constar do registro. Na trilha online, novas escritas
após reabrir exigem novo login.

## Registro do teste externo — relato recebido, dados complementares pendentes

**Fonte:** feedback da testadora externa repassado pelo mantenedor. Não houve
observação direta pelo assistente.

> **Resultado do teste externo:** a pessoa conseguiu utilizar a aplicação, mas
> teve dificuldade inicial para entender como adicionar itens/produtos e editar
> listas. Com o tempo, compreendeu essas ações e conseguiu prosseguir. O relato
> indica necessidade de tornar essas funções mais claras e fáceis de encontrar.

O relato não informa duração, aparelho, versão do Android, ajuda recebida ou
resultado de cada passo. Portanto, ainda não comprova a meta de menos de
15 minutos nem a execução completa do roteiro, inclusive modo avião.

| Campo | Registro |
| --- | --- |
| Pessoa (de fora da equipe, identificação consentida) | Pendente |
| Data, início e fim com fuso | Pendente |
| Aparelho / versão Android | Pendente |
| Origem do APK / release / CI / commit | Pendente |
| Nome do arquivo / SHA-256 | Pendente |
| Trilha local ou API HTTPS | Pendente |
| Tempo até usar o MVP | Pendente |
| Resultado de cada passo / modo avião | Pendente |
| Ajuda recebida / erros / dificuldades | Dificuldade inicial para adicionar itens/produtos e editar listas; conseguiu prosseguir com o tempo. Ajuda recebida não informada. |
| Resultado: menos de 15 minutos? | Pendente |
| Correções e repetição, se necessárias | Pendente |

Não preencher a tabela com a duração dos testes do assistente: não é teste por
terceiro. A reprodução do backend com Compose em menos de 10 minutos pertence
à #49, fora do escopo desta aceitação.

### Melhorias sugeridas a partir do relato

- Usar o termo consistente **item da lista**, evitando confusão com cadastro
  separado de produtos.
- Explicar na tela inicial: **Crie uma lista e toque nela para adicionar itens.**
- Tornar as ações explícitas, como **Adicionar item** e **Editar nome da lista**.

São propostas, ainda não implementadas ou validadas pela testadora. Não
representam uma causa comprovada nem substituem os dados complementares.

## Publicação após integração

1. Aprovação por outro integrante, contrato revisado e CI verde no commit final.
2. Integrar pelo fluxo do time, incluindo `main` para entrega acadêmica.
3. Baixar o APK debug do CI desse commit, conferir nome/hash e anexar à release
   acordada pela equipe. Não criar tag apontando para um commit anterior.
4. Informar commit, tipo de APK, versão, SHA-256, requisitos e limites nas notas.
5. Vincular o registro externo e atualizar os critérios das quatro issues.

Não publicar JKS, arquivos `.env`, senhas ou tokens. Não fechar as issues apenas
pela existência desta documentação ou pelo sucesso dos testes locais.
