# Fluxo de valor e melhoria da revisão — Sprint 2

> Issue [#51](https://github.com/tanalistaimd/tanalista/issues/51) · Processos T6–T7 · levantamento em 30/11/2026 · responsável pelo acompanhamento do prazo de revisão: Ivis (`ivixs`).
>
> **Situação:** diagnóstico histórico realizado; implantação e avaliação da melhoria por **uma semana** ainda **não comprovadas**. Este relatório não declara a Issue #51 concluída.

## 1. Objetivo e fontes

Medir o fluxo de pelo menos três itens concluídos, localizar gargalos e testar um compromisso de revisão de PR em até 48 horas. Os registros são públicos no GitHub e podem ser conferidos nas PRs [#29](https://github.com/tanalistaimd/tanalista/pull/29), [#30](https://github.com/tanalistaimd/tanalista/pull/30), [#39](https://github.com/tanalistaimd/tanalista/pull/39) e [#40](https://github.com/tanalistaimd/tanalista/pull/40).

Para reproduzir os dados, consultar as APIs públicas `GET /repos/tanalistaimd/tanalista/pulls/{n}`, `GET /repos/tanalistaimd/tanalista/pulls/{n}/commits` e `GET /repos/tanalistaimd/tanalista/pulls/{n}/reviews`, ou as respectivas páginas no GitHub. Usar timestamps UTC; durações são corridas, incluindo fins de semana, e não horas úteis. Os commits abaixo usam a data de **autoria do primeiro commit** (não a data de push).

## 2. Definições operacionais

O GitHub não registra diretamente o tempo de trabalho ativo de desenvolvimento. Por isso, as seguintes **aproximações observáveis** são utilizadas, sem equivalerem à duração efetivamente trabalhada:

- **Processamento pré-PR (proxy P1):** primeiro commit de autoria da PR até a abertura da PR. O código pode ter sido desenvolvido antes do primeiro commit ou sem atividade contínua.
- **Espera por aprovação (proxy E):** abertura da PR até a primeira aprovação registrada. Esse intervalo **pode incluir alterações de código, revisões intermediárias ou outras atividades**; portanto, não corresponde necessariamente a espera passiva nem ao tempo até a primeira resposta do revisor.
- **Processamento pós-aprovação (proxy P2):** aprovação até merge. Esse trecho pode incluir espera por CI e não significa trabalho ativo contínuo.
- **Tempo total observável (T):** primeiro commit até merge, igual a P1 + E + P2.
- **Eficiência operacional proxy:** `(P1 + P2) / T × 100`. **Não é eficiência real de fluxo**: sem registros de início/fim do trabalho ativo, a eficiência real permanece indeterminada. A razão é apresentada apenas para explicitar como a métrica será calculada quando os apontamentos existirem.

### Diagrama do fluxo de valor

O percurso abaixo representa a passagem da ideia à entrega do incremento. **P1, E e P2 são intervalos observáveis (proxies), não horas de trabalho ativo.** Os valores exibidos representam a soma das quatro PRs analisadas.

```mermaid
flowchart TD
    A["Ideia / necessidade<br/>Tempo não medido"] --> B["Desenvolvimento<br/>Trabalho ativo não medido"]
    B --> C["Primeiro commit → abertura da PR<br/>P1 = 5,10 h"]
    C --> D["Abertura da PR → primeira aprovação<br/>E = 201,33 h"]
    D --> F["Aprovação → merge<br/>P2 = 0,80 h"]
    F --> G["Incremento integrado à branch de destino"]
    G --> H["Entrega / implantação para usuários<br/>Tempo não medido"]

    style D stroke-width:3px
```

A **primeira revisão humana registrada** nas quatro PRs foi a própria aprovação. O trecho E, portanto, serve também para a linha de base histórica de primeira revisão, mas pode conter trabalho e outras atividades entre abertura e aprovação. O merge na branch de destino não comprova implantação para usuários.

## 3. Itens concluídos e medições

Todas as horas abaixo são UTC, com datas no formato DD/MM/AAAA. Durações arredondadas a duas casas decimais.

| Item | Primeiro commit (autoria) | PR aberta | Aprovada | Merge | P1 (h) | E (h) | P2 (h) | T (h) | Eficiência proxy |
| --- | --- | --- | --- | --- | ---: | ---: | ---: | ---: | ---: |
| [#29](https://github.com/tanalistaimd/tanalista/pull/29) Navegação | 13/10 20:16 | 14/10 01:05 | 15/10 13:52 | 15/10 13:54 | 4,82 | 36,77 | 0,03 | 41,63 | 11,66% |
| [#30](https://github.com/tanalistaimd/tanalista/pull/30) Progresso | 15/10 14:49 | 15/10 14:49 | 16/10 19:14 | 16/10 19:16 | 0,01 | 28,42 | 0,02 | 28,45 | 0,10% |
| [#39](https://github.com/tanalistaimd/tanalista/pull/39) Editar/remover item | 20/11 14:58 | 20/11 15:13 | 23/11 12:06 | 23/11 12:27 | 0,24 | 68,89 | 0,34 | 69,47 | 0,83% |
| [#40](https://github.com/tanalistaimd/tanalista/pull/40) Modo mercado | 20/11 16:50 | 20/11 16:52 | 23/11 12:06 | 23/11 12:31 | 0,03 | 67,25 | 0,41 | 67,69 | 0,65% |

**Totais da amostra (4 PRs, horários exatos usados no cálculo):** P1 = **5,10 h**; E = **201,33 h**; P2 = **0,80 h**; T = **207,23 h**. Eficiência operacional **proxy agregada = (5,10 + 0,80) / 207,23 × 100 = 2,85%**. Esse percentual não deve ser tratado como eficiência real de trabalho.

**Indicadores históricos:** a média entre abertura da PR e aprovação foi **50,33 h**. A verificação dos registros de revisão das quatro PRs mostrou que a **primeira revisão humana registrada foi a aprovação** em cada caso. Assim, **2 das 4 PRs (50%)** tiveram a primeira revisão registrada em até **48 h corridas após a abertura** (#29 e #30); nas demais (#39 e #40), o intervalo foi superior a 48 h. Trata-se de uma **linha de base retrospectiva**, não de uma avaliação de cumprimento de regra previamente acordada. A futura meta operacional medirá a primeira revisão a partir do momento em que a PR estiver pronta, que pode não coincidir com a abertura.

## 4. Gargalo e hipótese de melhoria

O maior intervalo observável está entre **abertura e aprovação**: 201,33 h, frente a 5,90 h combinadas dos segmentos P1 e P2 medidos como proxies. Em especial, as PRs #39 e #40 passaram aproximadamente 68–69 h nesse estado, atravessando o fim de semana. É um **gargalo candidato de revisão/coordenação**, não prova de inatividade do time. É necessário examinar comentários, commits intermediários, horários úteis e pedidos de revisão para descobrir a causa.

**Contextualização do período histórico:** as PRs #39 e #40 foram abertas na sexta-feira, **20/11/2026**, e aprovadas na segunda-feira, **23/11/2026**. A medição considera horas corridas e, portanto, inclui o fim de semana. Além disso, **não há confirmação de que a meta de 48 horas já estivesse formalizada e comunicada à equipe** no momento dessas PRs. Os intervalos são utilizados para diagnosticar oportunidades de melhoria no processo, **não para caracterizar descumprimento ou responsabilizar integrantes**. O fim de semana compôs a contagem, mas não é possível atribuir exclusivamente a ele a duração observada.

**Hipótese:** atribuir explicitamente um revisor e garantir a **primeira resposta de revisão em até 48 horas corridas** após a PR estar pronta pode reduzir o tempo até a aprovação e evitar PRs paradas sem acompanhamento.

## 5. Experimento de uma semana — procedimento e meta

**Responsável pelo acompanhamento:** Ivis (`ivixs`). A execução depende de alinhamento com os revisores da equipe.

- Ao abrir uma PR pronta para revisão, indicar ao menos um revisor e anotar a data e a hora (UTC).
- Registrar a **primeira ação substantiva** de revisão (comentário técnico ou review formal), sua data/hora e o tempo decorrido desde que a PR ficou pronta. Não confundir comentário automatizado com revisão humana.
- Se a PR não tiver primeira revisão dentro de 24 h, lembrar o responsável; escalar à equipe antes de atingir 48 h.
- Registrar aprovação, merges, eventuais retrabalhos e impedimentos em cada PR.
- Acompanhar **sete dias consecutivos** de aplicação, com datas de início e fim comprovadas. Se não ocorrer nenhuma PR no período, registrar a ausência de amostra em vez de alegar sucesso.
- **Meta:** 100% das PRs elegíveis com primeira revisão humana em até **48 h corridas**, ao longo de uma semana; medir também o intervalo de abertura até aprovação para comparar com a linha de base de **50,33 h**.

### Registro da semana experimental

**Início efetivo:** a confirmar com evidência de comunicação/adoção pela equipe.  
**Fim (7 dias depois):** ainda não comprovado.  
**Situação em 30/11/2026:** sem evidência suficiente de sete dias de aplicação contínua. **Não afirmar que a melhoria foi testada por uma semana.**

| PR | Ficou pronta em (UTC) | Primeira revisão humana em (UTC) | Tempo até 1ª revisão | Até 48 h? | Aprovação/merge | Observações |
| --- | --- | --- | ---: | :---: | --- | --- |
| A preencher | — | — | — | — | — | Registros a extrair após adoção da prática |

### Antes, meta e depois

| Medida | Antes (amostra histórica) | Meta | Depois (semana experimental) |
| --- | --- | --- | --- |
| Abertura até aprovação | Média **50,33 h** (4 PRs) | Monitorar tendência de redução | **Não medido** |
| Primeira revisão em até 48 h | **50% (2 de 4 PRs)**, contadas da **abertura**; primeira revisão humana registrada = aprovação | **100%** das PRs elegíveis, contadas desde que estejam prontas para revisão | **Não medido** |
| Eficiência real do fluxo | **Não calculável** apenas com eventos GitHub | Registrar tempo ativo e espera separadamente | **Não medido** |

## 6. Limitações e próximos passos

1. Timestamps de commit não informam horas efetivamente trabalhadas; o processamento de desenvolvimento pode preceder o primeiro commit.
2. O intervalo abertura–aprovação não é espera pura; ele pode conter correções, revisões e períodos não úteis. A métrica de eficiência apresentada é **proxy**, não evidência de eficiência real.
3. A PR #40 possui atualização de commit após a abertura; a métrica P1 não captura esse trabalho. As PRs #39 e #40 podem ter dependências entre si.
4. Confirmar a adoção do acordo de 48 h, registrar sua vigência por sete dias, colher os timestamps de primeira revisão e completar a tabela **Depois**.
5. Na retrospectiva `docs/retrospectiva-02.md`, registrar expressamente **Ivis** como responsável pelo prazo de revisão e relatar resultados e limitações, sem criar dados ausentes.

**Conclusão provisória:** o diagnóstico de quatro PRs concluídas foi produzido e um gargalo provável foi identificado. A validação da melhora por uma semana continua pendente; por isso, a Issue #51 deve permanecer aberta até existirem evidências correspondentes.
