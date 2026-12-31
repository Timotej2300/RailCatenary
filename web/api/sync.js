// Vola mod: ulozi stav a vyzdvihne prikazy z webu.
const crypto = require("crypto");
const {redis, limited, reply, post, CODE} = require("../lib/store");

module.exports = post(async (body, req, res) => {
  if (!CODE.test(body.code)) return reply(res, 400, {error: "Neplatný kód."});
  if (await limited(req, "sync", 240)) return reply(res, 429, {error: "Príliš veľa požiadaviek."});
  const {code, secret, records, results, unchanged} = body;
  if (typeof secret !== "string" || secret.length < 20) return reply(res, 400, {error: "Chýba kľúč."});
  // prvy, kto kod pouzije, ho vlastni; dalej treba rovnaky kluc
  const hash = crypto.createHash("sha256").update(secret).digest("hex");
  await redis("SET", "owner:" + code, hash, "NX", "EX", 2592000);
  if (await redis("GET", "owner:" + code) !== hash) return reply(res, 403, {error: "Kód patrí inému počítaču."});
  if (!unchanged && Array.isArray(records)) {
    await redis("SET", "state:" + code, JSON.stringify(records), "EX", 86400);
  }
  if (Array.isArray(results) && results.length) {
    await redis("SET", "results:" + code, JSON.stringify(results.slice(-10)), "EX", 3600);
  }
  await redis("SET", "seen:" + code, Date.now(), "EX", 2592000); // cas poslednej komunikacie
  const commands = await redis("LPOP", "queue:" + code, 20);
  reply(res, 200, (commands || []).join("\n"), "text/plain; charset=utf-8");
});
