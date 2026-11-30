# ADR 005 — Integração Ktor com cache isolado e Mercado local

Data: 30/11/2026. Estado: proposta implementada, sujeita à revisão do PR #43/#44.

## Contexto

A API main `1b6ecdfa` possui autenticação própria e CRUD de planejamento. Não possui
compra/registro, fila, versionamento ou idempotência. O app usa IDs inteiros em
rotas já existentes, enquanto a API usa UUIDs. A URL do Codespaces ainda varia.

## Decisão

- URL configurada pela interface, persistida sem recompilar; sem credenciais nela.
- Login/cadastro no contrato existente, Bearer só em memória.
- Ktor com OkHttp/CIO, timeout, sem redirect e sem retry cego de POST.
- Manter IDs locais e persistir o vínculo com UUID completo no adaptador de dados.
- SQLDelight (ADR 004) armazena snapshot atômico versionado por origem/usuário.
- Mercado sempre local; API serve somente planejamento nesta etapa.
- Modo local independente continua completo sem backend.

## Consequências

Reabrir sem rede preserva o último conteúdo. Não há promessa de sincronização
offline de planejamento nem de histórico remoto de compra. Reiniciar exige login
para voltar a acessar a API, mas não para abrir o cache. A regravação do snapshot
e a carga integral paginada favorecem simplicidade/consistência no MVP, ao custo de
escalabilidade. Evoluir para tabelas normalizadas/fila exige migração explícita e
garantias do servidor; não implementar protocolo fictício apenas no cliente.

Manter porta privada com túnel local evita exigir autenticação GitHub no mobile.
Publicar uma porta só será decisão de deploy com autenticação real no servidor.
