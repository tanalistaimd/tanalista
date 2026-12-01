// Recorte somente leitura do contrato Java da API main 1b6ecdfa.
// Dados sintéticos. Não simula autenticação, autorização nem persistência do backend.
const http = require("node:http");
const listaId = "00000000-0000-4000-8000-000000000001";
const lista = {
  id: listaId,
  donoId: "00000000-0000-4000-8000-000000000003",
  nome: "Casa",
  criadaEm: "2026-11-30T12:00:00Z",
  atualizadaEm: "2026-11-30T12:00:00Z",
};
const item = {
  id: "00000000-0000-4000-8000-000000000002",
  listaId,
  nome: "Leite",
  quantidade: 2,
  unidade: "UNIDADE",
  categoria: "ALIMENTOS",
  precoEstimado: 6.5,
};
http.createServer((req, res) => {
  const url = new URL(req.url, "http://localhost");
  const rota = url.pathname;
  const items = rota === "/api/v1/listas" ? [lista]
    : rota === `/api/v1/listas/${listaId}/itens` ? [item] : null;
  if (req.method !== "GET" || !items) {
    res.writeHead(501, { "Content-Type": "application/problem+json" });
    return res.end(JSON.stringify({ type: "about:blank", title: "Fora do recorte do mock", status: 501 }));
  }
  const page = Number(url.searchParams.get("page") || 0);
  const size = Number(url.searchParams.get("size") || 20);
  res.writeHead(200, { "Content-Type": "application/json" });
  res.end(JSON.stringify({ items: items.slice(page * size, (page + 1) * size), page, size, total: items.length }));
}).listen(process.env.PORT);
