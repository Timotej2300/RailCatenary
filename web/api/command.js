// Vola web: zaradi prikaz pre pocitac.
const {redis, limited, reply, handler} = require("../lib/store");
const OPS = ["create", "ready", "depart", "cancel", "delay", "board", "assign", "station", "track", "deltrack", "design"];

module.exports = handler(async (body, req, res) => {
  if (await limited(req, "command", 60)) return reply(res, 429, {error: "Počkajte chvíľu."});
  const c = body.command;
  if (!Array.isArray(c) || c.length > 10 || !OPS.includes(c[0]) ||
      c.some(v => typeof v !== "string" || v.length > 60)) return reply(res, 400, {error: "Neplatný príkaz."});
  if (!(await redis("GET", "seen:" + body.code))) return reply(res, 409, {error: "Počítač v hre nie je pripojený."});
  if (await redis("LLEN", "queue:" + body.code) >= 50) return reply(res, 429, {error: "Fronta je plná."});
  await redis("RPUSH", "queue:" + body.code, c.map(v => v.replace(/[\x00-\x1f]/g, " ")).join("\t"));
  await redis("EXPIRE", "queue:" + body.code, 600);
  reply(res, 200, {ok: true});
});
