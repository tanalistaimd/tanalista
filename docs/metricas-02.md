# Métricas DORA — Sprint 2

**Issue:** #50 — Medir e interpretar pelo menos três métricas DORA  
**Projeto:** TáNaLista  
**Disciplina:** Processos de Software — DIM0510  
**Equipe:** Ivis, Thallys e Vinicius  
**Período analisado:** 20 a 30 de novembro de 2026  
**Fonte:** Histórico de commits, pull requests e execuções do GitHub Actions.

## 1. Objetivo

Este relatório apresenta uma análise das entregas realizadas durante a Sprint 2 do TáNaLista, utilizando dados registrados no GitHub para acompanhar o desempenho do processo de desenvolvimento.

O objetivo é compreender a frequência das entregas, o tempo necessário para que as alterações cheguem à versão principal do projeto e a ocorrência de integrações corretivas identificáveis.

Como o TáNaLista é um projeto acadêmico, é necessário distinguir a integração de código na branch `main` da implantação de uma aplicação em ambiente de produção.

Neste levantamento, o merge na `main` será considerado uma **entrega de código verificável**, utilizada como aproximação para análise das métricas. Isso não significa que cada integração correspondeu a uma implantação disponibilizada aos usuários.

## 2. Metodologia

A coleta foi realizada a partir dos registros disponíveis no repositório `tanalistaimd/tanalista`.

Foram considerados os horários dos commits, a abertura e a integração das PRs, os resultados da integração contínua e o histórico de publicações do projeto.

As informações podem ser reproduzidas utilizando a interface do GitHub ou os seguintes comandos:

```bash
gh api repos/tanalistaimd/tanalista/pulls/59
gh api repos/tanalistaimd/tanalista/pulls/61

gh api 'repos/tanalistaimd/tanalista/pulls/55/commits?per_page=100'
gh api 'repos/tanalistaimd/tanalista/pulls/57/commits?per_page=100'
gh api 'repos/tanalistaimd/tanalista/pulls/58/commits?per_page=100'
gh api 'repos/tanalistaimd/tanalista/pulls/60/commits?per_page=100'

gh api 'repos/tanalistaimd/tanalista/actions/runs?branch=main&per_page=100'
gh api 'repos/tanalistaimd/tanalista/releases?per_page=100'
```

Os cálculos consideram os horários completos em UTC, convertidos para o horário de Brasília apenas quando necessário à apresentação.

## 3. Frequência de integração

A frequência de implantação (*Deployment Frequency*) é uma métrica DORA utilizada para acompanhar a frequência com que alterações são disponibilizadas em produção.

Neste relatório, foi utilizada a frequência de integração na branch `main` como indicador aproximado.

Durante o período observado, foram identificadas duas entregas relacionadas à Sprint 2:

| Pull request | Data da integração | Entrega |
|---|---|---|
| #59 | 30/11/2026, às 21h30 | Integração da API, persistência e testes |
| #61 | 30/11/2026, às 21h41 | Complemento dos testes com Turbine e preparação do Docker Compose |

**Resultado:** duas integrações na `main` em um período de 11 dias corridos.

As duas entregas ocorreram no encerramento da sprint, com intervalo aproximado de 10 minutos.

Esse resultado indica que a equipe concentrou a integração final dos incrementos em um mesmo momento. Embora essa organização facilite a consolidação da versão acadêmica, a amostra não é suficiente para estabelecer uma frequência estável de entregas.

Também não é possível considerar essas integrações como implantações em produção, pois não foi identificada uma GitHub Release publicada durante o levantamento.

## 4. Tempo entre o primeiro commit e a entrega

O *Change Lead Time* mede o tempo necessário para que uma alteração saia do desenvolvimento e chegue à produção.

Para analisar o fluxo do TáNaLista, utilizamos uma aproximação: o intervalo entre o primeiro commit de cada contribuição e sua chegada à `main`.

| PR | Funcionalidade | Tempo até a `main` |
|---|---|---:|
| #55 | Migração das telas para ViewModels | 101,28 horas |
| #57 | Testes de interface | 10,60 horas |
| #58 | Integração com API e persistência | 7,50 horas |
| #60 | Testes Turbine e Docker Compose | 0,82 hora |

**Média:** 30,05 horas.

**Mediana:** 9,05 horas.

Os resultados apresentam diferenças consideráveis. A PR #55 permaneceu mais tempo no processo de desenvolvimento e integração, enquanto outras contribuições foram incorporadas à versão principal em intervalos menores.

A média foi influenciada principalmente pelo tempo da PR #55. A mediana, por sua vez, representa melhor o comportamento central dessa pequena amostra.

É importante destacar que o primeiro commit não corresponde necessariamente ao início efetivo do trabalho, assim como a integração na `main` não representa uma implantação em produção.

Portanto, os valores são úteis para compreender o fluxo de entrega do projeto, mas não devem ser apresentados como *Change Lead Time* de produção.

## 5. Integrações corretivas identificadas

A métrica *Deployment Rework Rate* considera implantações não planejadas destinadas a corrigir problemas causados por entregas anteriores.

Para uma análise inicial, verificamos se as integrações realizadas na `main` durante o período tinham como objetivo declarado corrigir emergencialmente uma entrega anterior.

Foram encontradas:

| Indicador | Resultado |
|---|---:|
| Integrações de entrega analisadas | 2 |
| Integrações classificadas explicitamente como correção emergencial | 0 |
| Proporção identificada | 0% |

Esse percentual representa apenas o que foi possível identificar nos registros das duas PRs de entrega.

**Não significa que o aplicativo apresentou zero erros ou que a equipe não precisou realizar correções durante o desenvolvimento.**

Pelo contrário, as revisões e testes da Sprint 2 levaram a ajustes antes da integração. Isso demonstra a importância das práticas preventivas adotadas pela equipe.

Como não existe um registro completo de incidentes após implantações em produção, a taxa DORA real de retrabalho não pode ser determinada.

## 6. Métricas não mensuráveis com os registros disponíveis

A taxa de falha de alterações (*Change Fail Rate*) exige identificar quais implantações causaram falhas em produção. Já o tempo de recuperação de uma implantação com falha (*Failed Deployment Recovery Time*) depende de registros de incidentes e dos respectivos horários de recuperação.

Esses dados não estavam disponíveis no repositório durante a coleta.

Consequentemente, não é adequado atribuir valor zero a essas métricas.

## 7. Discussão dos resultados

Os registros mostram que a equipe conseguiu integrar os incrementos planejados para a Sprint 2, incluindo mudanças significativas na arquitetura do aplicativo e na estratégia de testes.

O desenvolvimento foi distribuído entre os integrantes, com contribuições individuais e integração coletiva das alterações. A revisão cruzada das PRs, os testes automatizados e a execução do CI contribuíram para a verificação das entregas antes da incorporação à versão principal.

Os indicadores também mostram que a análise do desempenho do processo ainda pode ser aprimorada. O GitHub fornece informações confiáveis sobre commits, revisões e integrações, mas não registra automaticamente todo o esforço de desenvolvimento nem o comportamento de versões instaladas pelos usuários.

Para as próximas entregas, recomenda-se registrar a versão disponibilizada, o horário da publicação, o ambiente utilizado, os problemas identificados e, quando houver, as ações necessárias à recuperação.

## 8. Conclusão

A análise permitiu obter três indicadores aproximados com dados reais do GitHub: frequência de integração, tempo até a entrega e proporção de integrações corretivas explicitamente identificadas.

Esses resultados ajudam a compreender a organização do desenvolvimento e fornecem uma referência inicial para futuras comparações.

Entretanto, como os registros disponíveis não comprovam implantações em produção, os resultados devem ser interpretados como **indicadores acadêmicos do fluxo de entrega**, e não como métricas DORA completas de produção.

O principal aprendizado foi a necessidade de manter registros consistentes e separar as evidências de desenvolvimento, revisão, integração e disponibilização do aplicativo.
