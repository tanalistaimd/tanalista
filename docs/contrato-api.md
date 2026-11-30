# Contrato da API

Contrato entre o aplicativo (DIM0524, este repositório) e a API do grupo
(DIM0547, [monorepo de Web II](https://github.com/vbarbosadev/tanalista-api)).

Este documento espelha o OpenAPI do monorepo. Quando os dois divergirem, o OpenAPI
é a fonte da verdade e este arquivo está desatualizado — corrigir aqui, no mesmo PR.

## Como este contrato muda

Só por **pull request neste arquivo**, revisado por quem **não** é o guardião do
contrato, com a issue das histórias afetadas vinculada. Mudança combinada em conversa
não vale: o aplicativo não pode ser construído contra uma API que existe apenas na
memória de uma pessoa.

**Guardião do contrato:** Vinicius (`vbarbosadev`) — fixo no semestre, porque quem
implementa o backend é quem sabe o que ele pode prometer.

O contrato **precede a implementação dos dois lados**. Um endpoint entra aqui como
`planejado` antes de existir código, de qualquer um dos lados.

## Estado dos endpoints

| Estado | Significa |
| --- | --- |
| `planejado` | Acordado no contrato, sem implementação em nenhum lado |
| `em implementação` | Em desenvolvimento no monorepo |
| `disponível` | Publicado e consumível pelo aplicativo |

Enquanto um endpoint não está `disponível`, a história que depende dele recebe a
etiqueta `aguardando-contrato` no quadro. O item não ocupa vaga de WIP, e o tempo
etiquetado é medido — é a matéria-prima do VSM da Sprint 3.

## Como o aplicativo sobrevive sem a API

A camada de dados é uma interface declarada no domínio, com duas implementações:
a de rede (Ktor Client) e uma local que serve de implementação falsa. O aplicativo
compila, roda e é demonstrável com a segunda enquanto o endpoint correspondente não
existe. A condição 7 da Definição de Pronto exige teste contra essa implementação
falsa para todo item que consome a API.

## Regras que valem nos dois lados

**Nome normalizado.** Caixa baixa, acentos removidos, espaços colapsados. É a chave
de unicidade de lista e de item. `Compras do mês` e `compras do mês` são o mesmo
nome; `Leite 200g` e `Leite 400g` não são. O mesmo algoritmo roda no cliente e no
servidor, e a restrição de unicidade é do banco — validar só no cliente não resolve
dois aparelhos editando offline.

**Regra do total.** O total de uma compra soma apenas itens marcados como comprados,
pelo preço encontrado e pela quantidade levada. Nunca o preço estimado do
planejamento.

**Idempotência do registro de compra.** Marcar um item como comprado precisa ser
reenviável sem duplicar o registro — a fila de escrita offline vai reenviar.

## Endpoints

Referência da integração #43/#44: **main do backend, `1b6ecdfa` (PR #87)**.
Os recursos abaixo estão implementados nessa versão. Em 30/11 foi validado o CRUD
autenticado no Codespaces por túnel local, com o cliente real do aplicativo;
[evidência e limites](integracao-api.md). O commit implantado não foi exposto pelo
servidor e a interface Android ainda precisa de validação. Não consumir como disponíveis os endpoints futuros
de compras, compartilhamento, refresh token ou sincronização.

Todos os caminhos abaixo usam prefixo `/api/v1`, JSON e UUIDs string.
Datas são ISO 8601 UTC. Escritas usam o dono obtido do Bearer, nunca enviado
pelo aplicativo. Recurso de outro dono responde 404.

| Método | Caminho | Requisição | Sucesso |
| --- | --- | --- | --- |
| POST | `/auth/cadastro` | `email`, `senha` | 201: `id`, `email` |
| POST | `/auth/login` | `email`, `senha` | 200: `access_token`, `token_type`, `expires_in` |
| GET | `/auth/me` | Bearer | 200: `id`, `email` |
| POST | `/listas` | `nome` | 201: lista + Location |
| GET | `/listas` | `page`, `size` | 200: página de listas |
| GET | `/listas/{listaId}` | — | 200: lista |
| PATCH | `/listas/{listaId}` | `nome` | 200: lista |
| DELETE | `/listas/{listaId}` | — | 204, sem corpo |
| POST | `/listas/{listaId}/itens` | dados do item | 201: item + Location |
| GET | `/listas/{listaId}/itens` | `page`, `size` | 200: página de itens |
| GET | `/listas/{listaId}/itens/{itemId}` | — | 200: item |
| PATCH | `/listas/{listaId}/itens/{itemId}` | campos alterados | 200: item |
| DELETE | `/listas/{listaId}/itens/{itemId}` | — | 204, sem corpo |

### Representações

- Lista: `id`, `donoId`, `nome`, `criadaEm`, `atualizadaEm`.
- Item: `id`, `listaId`, `nome`, `quantidade`, `unidade`, `categoria`, `precoEstimado`.
  Os quatro últimos são opcionais/nulos. Quantidade positiva, até 9 inteiros e
  3 decimais; preço estimado não negativo, até 9 inteiros e 2 decimais.
  Unidade até 30 caracteres; categoria até 60. Strings opcionais vazias são inválidas.
- Nome: backend aceita de 1 a 120 caracteres não vazios; o formulário mobile
  conserva seu limite mais restrito de 60. Normalização NFD, remoção de marcas,
  espaços Unicode colapsados e caixa baixa neutra de locale.
- Página: `items`, `page`, `size`, `total`. Página inicial 0, tamanho padrão 20,
  máximo 100. O cliente percorre todas as páginas antes de substituir seu conteúdo.
- PATCH: ausência mantém valor; `null` limpa opcional. O app envia nulos
  explicitamente para os campos editáveis e **omite precoEstimado**, que ainda
  não possui editor. Valores de unidade/categoria desconhecidos são preservados
  quando não alterados no formulário.
- Autenticação local precisa de `AUTH_ENABLED=true`, `LOCAL_AUTH_ENABLED=true`,
  `DEV_IDENTITY_ENABLED=false`, chaves e banco conforme a documentação do backend.
  Cadastro/login são abertos; demais rotas exigem Bearer. Token dura 1800 segundos,
  sem refresh. E-mail não é verificado. Não gravar senha/token no Git, logs ou cache.

### Falhas

Erros HTTP usam RFC 9457 (`application/problem+json`):
`type`, `title`, `status`, `detail`, `instance`. A implementação usa `about:blank`.

| Status/situação | Tratamento no aplicativo |
| --- | --- |
| conexão recusada, timeout, falha de transporte | sem conexão |
| JSON/UUID/data malformados, página inconsistente, redirect do proxy | resposta inválida |
| 400/422 | entrada inválida; mantém formulário |
| 401/403 | pede novo login; cache e Mercado continuam locais |
| 404 | recurso inexistente/não visível |
| 409 | duplicidade; mantém formulário |
| 429/5xx, inclusive proxy HTML | servidor indisponível; mantém conteúdo anterior |

Não existe controle de versão nem idempotência implementado para essas escritas.
O app não faz retry automático de POST. A verificação de edição concorrente local
não equivale a controle de concorrência entre aparelhos.

### Compras nesta entrega

Compra, preço encontrado, quantidade levada e total são **locais**, persistidos
pelo aplicativo (#44). Nenhum preço encontrado é enviado como `precoEstimado`.
O progresso é calculado a partir dos registros locais. Ao atualizar o planejamento,
os registros dos itens ainda presentes são preservados. Remover lista/item elimina
sua participação no carrinho corrente, não cria histórico remoto.

## Histórico de mudanças

| Data | Mudança | PR |
| --- | --- | --- |
| 16/09/2026 | Documento criado com as regras comuns, sem endpoints | — |
| 30/11/2026 | Espelho do CRUD e autenticação da main `1b6ecdfa`; limites offline explícitos (#43/#44) | revisão pendente |
