# 006 — Compose com autenticação local para reproduzir o MVP

Registro de 30/11/2026 para a issue #49.

## Contexto

O cliente usa cadastro e login para acessar o planejamento na API. O Compose
padrão do backend usa uma identidade fixa, com cadastro indisponível. A
reprodução deve funcionar a partir de um clone do app, sem preparar chaves no host.

## Decisão

O `compose.yaml` constrói a API e o serviço de código de barras a partir dos
Dockerfiles do backend no commit `8341cd6c3d9aec81fd9bdd5c0b67c4761583831d`.
Um container inicializa o par RSA em um volume, que a API monta somente para
leitura. A API usa autenticação local com cadastro e escuta apenas no loopback
do host. O cliente desktop permite informar a origem local em **API e conta**.

## Alternativas descartadas

O Compose padrão do backend devolve HTTP 503 ao cadastrar. Configurar o login
à mão exigiria gerar e montar as chaves antes da primeira execução.

## Consequências

Um clone do app basta para subir os serviços. O primeiro build acessa o GitHub,
os registros de imagens e as dependências da API. Ao atualizar o commit de
origem, é preciso repetir o teste de cadastro, login e CRUD. Os volumes mantêm
o banco e as chaves entre execuções. O roteiro usa o banco local de demonstração.
