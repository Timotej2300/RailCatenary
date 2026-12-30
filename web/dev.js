// Lokalne skusanie bez Vercelu a databazy: node dev.js  ->  http://127.0.0.1:3000
const http = require("http"), fs = require("fs"), path = require("path");
const data = new Map();
process.env.KV_REST_API_URL = "http://memory";
process.env.KV_REST_API_TOKEN = "dev";
global.fetch = async (url, options) => {
  const [op, key, value, ...rest] = JSON.parse(options.body);
  let result = null;
  if (op === "GET") result = data.has(key) ? data.get(key) : null;
  if (op === "SET" && !(rest.includes("NX") && data.has(key))) { data.set(key, String(value)); result = "OK"; }
  if (op === "INCR") data.set(key, result = (+data.get(key) || 0) + 1);
  if (op === "RPUSH") data.set(key, (data.get(key) || []).concat(value));
  if (op === "LLEN") result = (data.get(key) || []).length;
  if (op === "LPOP") { const list = data.get(key) || []; result = list.splice(0, value); }
  return {json: async () => ({result})};
};
const api = {"/api/sync": require("./api/sync"), "/api/state": require("./api/state"), "/api/command": require("./api/command")};
const types = {".html": "text/html; charset=utf-8", ".js": "text/javascript; charset=utf-8", ".css": "text/css"};
http.createServer((req, res) => {
  if (api[req.url]) return api[req.url](req, res);
  const name = req.url === "/" ? "index.html" : path.basename(req.url);
  const file = path.join(__dirname, "public", name);
  if (!types[path.extname(name)] || !fs.existsSync(file)) { res.statusCode = 404; return res.end(); }
  res.setHeader("Content-Type", types[path.extname(name)]);
  res.end(fs.readFileSync(file));
}).listen(process.env.PORT || 3000, "127.0.0.1", () => console.log("http://127.0.0.1:" + (process.env.PORT || 3000)));
