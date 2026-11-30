# Verificação HTTP do cliente mobile

Mock local de leitura baseado nos recursos Java `ListaResource`, `ItemResource`,
`Lista`, `Item` e `Pagina` da **main da API, `1b6ecdfa`**.
Não houve busca autenticada por mocks do proprietário: o CLI está sem login.
Não é uma réplica completa, não implementa login nem CRUD; rotas não modeladas
respondem 501. Os testes `MockEngine` cobrem os verbos de escrita separadamente.

Requer Postman CLI >= 1.70 (usado: 1.75.0), sem login para execução local.

Terminal 1:

```sh
postman simulation run postman/simulations/mobile.sim.yaml --port 4900 --output ndjson --no-history
```

Terminal 2, Linux/macOS:

```sh
TANALISTA_SIMULATION_URL=http://127.0.0.1:4900 ./gradlew :composeApp:desktopTest --tests '*SimulacaoHttpTest' --rerun-tasks
```

PowerShell:

```powershell
$env:TANALISTA_SIMULATION_URL = 'http://127.0.0.1:4900'
.\gradlew.bat :composeApp:desktopTest --tests '*SimulacaoHttpTest' --rerun-tasks
Remove-Item Env:TANALISTA_SIMULATION_URL
```

O teste usa **CIO real**, carrega listas/itens, guarda uma compra e reabre o cache
com 503 JSON, 500 HTML e uma porta inacessível. Sem a variável, esse teste opt-in
não executa chamadas HTTP; a suíte unitária e o SQLite continuam independentes.
Verifique eventos `request` de `api` e `proxy` no log. Falhas injetadas de
`indisponivel` podem não gerar evento de requisição no mock.

Ctrl+C encerra a simulação. Não publique logs com dados reais, senhas ou tokens.
Esses testes não comprovam autenticação, banco ou CRUD da API real no Codespaces.
