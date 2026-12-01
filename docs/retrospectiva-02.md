# Retrospectiva da Sprint 2 — TáNaLista

**Issue:** #52 — Concluir retrospectiva da Sprint 2 com evidências  
**Disciplina:** Processos de Software — DIM0510  
**Equipe:** Ivis, Thallys e Vinicius  
**Período analisado:** Sprint 2 — novembro de 2026  
**Situação:** minuta baseada em evidências do projeto, sujeita à validação coletiva.

## 1. Introdução

A Sprint 2 representou uma etapa importante para a evolução do TáNaLista. Após a construção das funcionalidades básicas nas etapas anteriores, a equipe concentrou seus esforços na melhoria da arquitetura, na integração com o backend, na persistência dos dados e na ampliação dos testes automatizados.

O trabalho foi realizado colaborativamente, com divisão de atividades entre os integrantes e revisões cruzadas das pull requests.

Além das entregas técnicas, a sprint proporcionou oportunidades para avaliar a organização do processo, identificar dificuldades e refletir sobre as práticas adotadas pela equipe.

Esta retrospectiva reúne os resultados observáveis no GitHub e propõe uma avaliação dos aspectos positivos, das dificuldades enfrentadas e das ações de melhoria.

## 2. Principais entregas da sprint

Durante a Sprint 2, foram realizadas contribuições importantes para a continuidade do desenvolvimento do aplicativo.

| Entrega | Evidência | Resultado |
|---|---|---|
| Migração das telas para ViewModels | PR #55 | Separação das responsabilidades da interface e organização dos estados |
| Testes de interface | PR #57 | Seis cenários de interface, incluindo formulários, navegação e Modo Mercado |
| Integração com a API e persistência local | PR #58 | Comunicação por Ktor e armazenamento por SQLDelight |
| Testes dos ViewModels com Turbine | PR #60 | Ampliação da verificação de estados e transições |
| Preparação do Docker Compose | PR #60 | Estrutura para reproduzir o ambiente do MVP |
| Integração das entregas na `main` | PRs #59 e #61 | Consolidação do código da Sprint 2 |

Essas atividades envolveram contribuições de diferentes integrantes e exigiram cuidado para garantir a compatibilidade entre as implementações.

O resultado foi uma versão do projeto com funcionalidades mais completas e uma estrutura de testes mais abrangente.

## 3. O que funcionou bem

### Colaboração entre os integrantes

Um dos pontos positivos da sprint foi a participação conjunta no desenvolvimento e na revisão das atividades.

Cada integrante ficou responsável por determinadas contribuições, mas as decisões de aprovação não ficaram concentradas em uma única pessoa.

As pull requests eram analisadas por outros integrantes, que podiam solicitar correções, esclarecer dúvidas e verificar se os critérios estabelecidos haviam sido atendidos.

Esse processo favoreceu a troca de conhecimentos e permitiu que diferentes pessoas compreendessem partes do projeto desenvolvidas pelos colegas.

### Revisão de código

As revisões foram importantes para identificar ajustes necessários antes da integração das alterações.

Na PR #56, Thallys solicitou melhorias no relatório de fluxo de valor, incluindo o diagrama e a apresentação da linha de base.

Na PR #57, também revisada por Thallys, foram solicitados ajustes para garantir que os testes exercitassem a navegação real e mantivessem compatibilidade com o ambiente de execução.

Já na PR #58, desenvolvida por Vinicius, Ivis verificou a integração com a API, a persistência local, as evidências de testes no Android e a compatibilidade com os testes já aprovados.

Em todos esses exemplos, a aprovação ocorreu após a análise das contribuições e, quando necessário, a realização dos ajustes.

As revisões demonstraram que o processo não se limitou à conferência automática do código, envolvendo também uma avaliação humana das funcionalidades e das evidências apresentadas.

### Ampliação dos testes

Outro avanço foi a ampliação da cobertura automatizada do projeto.

A equipe passou a contar com testes de interface Compose, testes dos ViewModels, testes de integração e verificações relacionadas à persistência local.

O pipeline também passou a executar os testes unitários Android separadamente dos testes desktop.

Essa organização ajudou a identificar incompatibilidades que poderiam não ser percebidas apenas durante o desenvolvimento de uma funcionalidade isolada.

### Integração das entregas

A consolidação das alterações na branch `main` demonstrou a capacidade da equipe de integrar contribuições produzidas em diferentes frentes.

As PRs #59 e #61 reuniram as entregas técnicas relacionadas à Sprint 2.

Isso representou um avanço em relação ao desenvolvimento de funcionalidades isoladas, pois foi necessário garantir que os diferentes componentes funcionassem em conjunto.

## 4. Dificuldades encontradas

### Compatibilidade entre alterações paralelas

Uma das dificuldades surgiu durante a integração dos testes de interface com as mudanças de arquitetura.

A PR #57 utilizava inicialmente a chamada `App()`, enquanto a implementação da PR #58 passou a exigir `App(armazenamento)`.

Como as duas contribuições foram desenvolvidas em momentos próximos, foi necessário adaptar os testes e preservar seu comportamento após a integração.

O problema foi resolvido na PR #58, mantendo os seis testes anteriormente aprovados.

Essa experiência mostrou a importância de comunicar alterações nas interfaces dos componentes compartilhados e observar as dependências entre as branches.

### Diferenças entre desktop e Android

Durante a validação da integração, foi identificada uma incompatibilidade relacionada ao tratamento de expressões regulares no Android.

O problema exigiu uma correção específica e novos testes para confirmar o funcionamento da aplicação no dispositivo.

A situação reforçou que resultados positivos nos testes desktop não substituem a necessidade de validação em ambiente Android.

### Organização das evidências

A sprint também evidenciou a importância de diferenciar o desenvolvimento concluído das etapas de validação e entrega.

Uma funcionalidade pode estar implementada e aprovada, mas ainda depender de teste externo, publicação de uma release ou registro de uma demonstração.

Por esse motivo, a equipe precisa manter a documentação atualizada e evitar considerar atividades concluídas apenas porque o código foi integrado.

### Tempo de revisão

O diagnóstico inicial do fluxo de valor identificou que o intervalo entre abertura e aprovação das PRs poderia representar um gargalo.

A análise histórica indicou média de 50,33 horas até a aprovação, considerando quatro PRs.

Na amostra recente, os tempos foram menores, mas ainda é necessário acompanhar a prática durante um período mais longo para verificar se a melhoria pode ser mantida.

## 5. Comparação com as etapas anteriores

Nas etapas anteriores, o foco principal estava na estruturação do projeto e no desenvolvimento das funcionalidades básicas do aplicativo.

Já na Sprint 2, o trabalho exigiu maior atenção à integração entre componentes, aos dados persistidos e à validação do comportamento da aplicação.

| Aspecto | Etapas anteriores | Sprint 2 |
|---|---|---|
| Desenvolvimento | Funcionalidades iniciais e estruturação do aplicativo | Integração entre interface, backend e persistência |
| Testes | Testes de domínio e verificações iniciais | Testes de interface, ViewModels e integração |
| Revisão | Fluxo de PRs com revisão humana | Revisões cruzadas com ajustes específicos e acompanhamento dos prazos |
| Documentação | Propostas, decisões e instruções iniciais | Arquitetura, integração, aceitação e evidências dos testes |
| Entrega | Incrementos integrados conforme o planejamento | Consolidação das alterações da Sprint 2 na `main` |

É importante observar que a linha de base de revisão utilizada na issue #51 reúne PRs de diferentes momentos do projeto, não exclusivamente da Sprint 1.

Os dados indicam evolução no processo, mas a equipe ainda precisa manter medições consistentes durante as próximas entregas.

## 6. Uso de inteligência artificial

As ferramentas de IA foram utilizadas como apoio ao desenvolvimento, à estruturação dos testes, à documentação e à análise das contribuições.

Os registros do projeto apresentam atividades realizadas com ferramentas como Codex, OpenCode e ChatGPT, utilizadas por diferentes integrantes.

O principal benefício observado foi o auxílio na organização de tarefas técnicas e na identificação de pontos que precisavam de verificação.

Entretanto, o uso dessas ferramentas não substituiu as responsabilidades da equipe.

As implementações continuaram associadas aos integrantes que as desenvolveram, enquanto a avaliação e as aprovações foram realizadas por pessoas do grupo, por meio das revisões de pull requests.

A experiência também evidenciou a importância de testar o código proposto, conferir informações apresentadas pelas ferramentas e evitar a publicação de alterações sem autorização.

## 7. Ações de melhoria

Com base nas dificuldades e nos resultados observados, são propostas as seguintes ações:

| Ação | Responsabilidade | Critério de acompanhamento |
|---|---|---|
| Manter a primeira revisão humana em até 48 horas | Equipe, com acompanhamento de Ivis | Registro das revisões durante sete dias consecutivos |
| Comunicar alterações que afetem componentes compartilhados | Todos os integrantes | Verificação de compatibilidade antes da integração |
| Preservar testes aprovados ao integrar branches | Autor da integração e revisor | Execução completa do CI |
| Registrar evidências de testes em ambiente real | Responsável pela funcionalidade, com verificação da equipe | Documentação dos cenários e resultados |
| Diferenciar integração de código e entrega externa | Equipe | Registro de release, versão e validação independente |
| Documentar e avaliar o uso de IA | Cada integrante que utilizar a ferramenta | Registro da atividade, evidências e limitações |

Essas ações deverão ser discutidas pela equipe, de modo que as responsabilidades e os prazos reflitam um acordo coletivo.

## 8. Considerações finais

A Sprint 2 demonstrou evolução tanto no produto quanto nas práticas de desenvolvimento adotadas pela equipe.

A integração com a API, a persistência local e a ampliação dos testes trouxeram maior complexidade ao projeto, exigindo colaboração e atenção à qualidade das entregas.

As revisões cruzadas se destacaram como uma prática importante, pois permitiram que os integrantes contribuíssem não apenas com suas próprias implementações, mas também com a avaliação e o aprimoramento das atividades dos colegas.

A observação preliminar dos prazos de revisão apresentou resultados positivos, embora ainda seja necessário comprovar a aplicação contínua da melhoria durante sete dias.

Como principal aprendizado, a sprint reforçou que a qualidade do desenvolvimento depende da combinação entre implementação, testes, documentação, comunicação e revisão coletiva.

**Esta versão deve ser validada pelos integrantes antes de representar o consenso formal da retrospectiva da equipe.**
