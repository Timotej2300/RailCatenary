// Lokalne skusanie bez Vercelu a databazy: node dev.js  ->  http://127.0.0.1:3000
const http = require("http"), fs = require("fs"), path = require("path");
const data = new Map();
process.env.KV_REST_API_URL = "http://memory";
process.env.KV_REST_API_TOKEN = "dev";
process.env.OWNER_SETUP_KEY ||= "dev-setup-key";
const realFetch = global.fetch;
global.fetch = async (url, options) => {
  if (url !== "http://memory") return realFetch(url, options);
  const [op, key, value, ...rest] = JSON.parse(options.body);
  let result = null;
  const list = () => data.get(key) || [];
  if (op === "GET") result = data.has(key) ? data.get(key) : null;
  if (op === "GETDEL") { result = data.has(key) ? data.get(key) : null; data.delete(key); }
  if (op === "SET" && !(rest.includes("NX") && data.has(key))) { data.set(key, String(value)); result = "OK"; }
  if (op === "DEL") data.delete(key);
  if (op === "INCR") data.set(key, result = (+data.get(key) || 0) + 1);
  if (op === "RPUSH") data.set(key, list().concat(value));
  if (op === "LPUSH") data.set(key, [value].concat(list()));
  if (op === "LTRIM") data.set(key, list().slice(value, rest[0] + 1));
  if (op === "LRANGE") result = list().slice(value, rest[0] + 1);
  if (op === "LLEN") result = list().length;
  if (op === "LPOP") result = list().splice(0, value);
  if (op === "SADD") data.set(key, [...new Set(list().concat(value))]);
  if (op === "SMEMBERS") result = list();
  return {json: async () => ({result})};
};
const api = {"/api/sync": require("./api/sync"), "/api/app": require("./api/app")};
const types = {".html": "text/html; charset=utf-8", ".js": "text/javascript; charset=utf-8", ".css": "text/css"};
http.createServer((req, res) => {
  if (api[req.url]) return api[req.url](req, res);
  const name = req.url === "/" ? "index.html" : path.basename(req.url);
  const file = path.join(__dirname, "public", name);
  if (!types[path.extname(name)] || !fs.existsSync(file)) { res.statusCode = 404; return res.end(); }
  res.setHeader("Content-Type", types[path.extname(name)]);
  res.end(fs.readFileSync(file));
}).listen(process.env.PORT || 3000, "127.0.0.1", () => console.log("http://127.0.0.1:" + (process.env.PORT || 3000)));
