# Arquitetura do incremento de integração

```mermaid
flowchart TD
    Tela[Compose Android / desktop] --> VM[ViewModels + StateFlow selado]
    VM --> Interface[domain: RepositorioListas]
    Interface --> Repo[data: RepositorioListasPersistente]
    Repo --> Memoria[Estado em memória + validações de domínio]
    Repo --> SQL[SQLDelight: snapshot local atômico]
    Repo --> Ktor[Ktor + kotlinx.serialization: DTOs]
    Ktor --> API[API main 1b6ecdfa: listas / itens / autenticação]
```

## Estado e dependências

O domínio não conhece Compose, Ktor, SQLDelight, DTOs ou Koin. Mantém entidades,
interface, normalização e cálculo monetário em centavos/milésimos. A normalização
usa a biblioteca padrão JVM de cada alvo, reproduzindo NFD/Locale.ROOT do servidor.
Koin injeta uma instância de repositório nos ViewModels de listas, detalhe e Mercado.
`ConexaoAplicacao` coordena configuração/login na borda da aplicação; a seleção de
outra conta reconstrói o escopo de navegação/repositório. Cada revisão de sessão
cria um `Koin` e um `ViewModelStore` próprios, ambos descartados ao trocar de conta:
o `KoinApplication` declarativo não reinicia sozinho e deixava o ViewModel novo
ligado ao repositório anterior, sem Bearer.

As telas observam StateFlow com lifecycle. Carregando, vazio, sucesso e erro são
estados selados existentes da #42. Escritas com erro preservam os formulários;
conteúdo de cache inclui aviso quando a atualização não é possível.

## Caminho dos dados

1. O repositório hidrata o snapshot do aparelho.
2. Havendo sessão, Ktor busca páginas de listas e de seus itens, sem alterar o
   conteúdo parcial na tela. Android usa OkHttp; desktop, CIO.
3. DTOs são validados e convertidos para o domínio. Os IDs inteiros existentes da
   navegação são vinculados aos UUIDs completos e persistidos, sem hash/truncamento.
4. Registros locais de itens ainda presentes são preservados; o conjunto é
   publicado e gravado no SQLite.
5. Sem rede, sem sessão ou com falha do servidor, o snapshot disponível é servido
   com aviso. Sem snapshot, a falha chega ao ViewModel com nova tentativa.

O CRUD de item não retorna a nova data da lista. Após confirmação, o adaptador
atualiza provisoriamente a ordenação pelo relógio local; a carga completa seguinte
reconcilia com `atualizadaEm` do servidor.

## Persistência

SQLDelight já era a escolha do projeto (ADR 004). O incremento usa uma tabela
chave/conteúdo e um snapshot JSON versionado por origem/usuário. Uma substituição
SQLite atômica evita persistir metade de uma compra ou atualização de planejamento.
DTOs de cache são separados do domínio. Não há dados anteriores a migrar: a versão
anterior só guardava memória.

Android recebe o driver com `applicationContext`, banco privado `tanalista.db`.
Desktop recebe o driver em `~/.tanalista/tanalista.db`. Operações de repositório
são serializadas por Mutex e executadas fora da thread da interface. Cada operação
local persiste antes de confirmar ao usuário; falha reverte o estado em memória.
Se uma escrita já foi confirmada pelo servidor e o disco falhar, o aviso distingue
“salvo no servidor, mas não no aparelho” para não induzir repetição de POST.

Não armazenamos senha/token. A configuração contém URL, UUID e e-mail da última
conta. Cache não é criptografado: depende da proteção do armazenamento do sistema.
Trocar de conta/origem não copia dados nem transfere listas locais ao servidor.

## Limites deliberados

- No modo local independente, CRUD e Mercado são offline.
- No modo API, planejamento exige rede/sessão; cache e registros do Mercado são
  offline. Não existe fila, resolução de conflitos ou upload de compras.
- O token fica em memória; reiniciar exige novo login para operar a API, não para
  ler o cache. Expiração retorna aviso, sem fallback para identidade fixa.
- A API ainda não tem compras/histórico/compartilhamento nem idempotência.
- A carga completa faz uma consulta paginada de itens por lista; adequada ao MVP,
  não otimizada para bases grandes. O snapshot inteiro é regravado por operação.
- Categorias/unidades externas não reconhecidas aparecem como Outros, mas seus
  valores originais são mantidos no PATCH se não forem editados.
- Desfazer exclusão remota recria o item: novo UUID no servidor, mesmo ID local.
  Não é uma operação transacional de restauração/histórico do backend.

## Verificação

- `commonTest`: interface falsa, MockEngine, tradução de erros, cache, isolamento,
  preservação da compra e das representações remotas.
- `desktopTest/PersistenciaSqliteTest`: arquivo SQLite real fechado e reaberto.
- `desktopTest/FluxosInterfaceTest`: seis testes de Compose (formulários,
  configuração, vazio, erro/nova tentativa e Mercado).
- `desktopTest/TelasUiTest`: seis cenários preservados do PR #57, adaptados
  para `App(armazenamento)` com host de lifecycle compartilhado.
- `desktopTest/FalhasInterfaceTest`: três mensagens de falha distintas e
  recuperação por nova tentativa; `SessaoInterfaceTest` verifica o login.
- `desktopTest/SimulacaoHttpTest`: CIO real, simulação local Postman opcional,
  servidor 503, proxy HTML 500 e conexão recusada; ver `postman/README.md`.
- `desktopTest/ApiRealTest`: opt-in pelo túnel loopback, com cadastro sintético,
  CRUD real, fechamento/reabertura SQLite e limpeza das listas criadas.
- CI executa análise, testes desktop com Xvfb, testes unitários Android e build Android, publicando APK
  como artefato. Artefato de CI não substitui uma release nem teste por terceiro.

CRUD autenticado no Codespaces foi verificado pelo teste live e pelo roteiro
ADB no Samsung SM-G780G. Reabertura em modo avião, total e desmarcação persistidos
também foram verificados no aparelho; isso não substitui revisão e integração.
Evidências, limites e roteiro: [integração](integracao-api.md).
Aceite externo e pendências de entrega: [aceitação da sprint](aceitacao-sprint-2.md).
