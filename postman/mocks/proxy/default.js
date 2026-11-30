const http = require("node:http");
http.createServer((req, res) => {
  res.writeHead(500, { "Content-Type": "text/html" });
  res.end("<html><body>Proxy indisponível</body></html>");
}).listen(process.env.PORT);
