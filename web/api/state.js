// Vola web: stav pocitaca podla kodu.
const {redis, limited, reply, handler} = require("../lib/store");

module.exports = handler(async (body, req, res) => {
  if (await limited(req, "state", 60)) return reply(res, 429, {error: "Počkajte chvíľu."});
  const records = await redis("GET", "state:" + body.code);
  if (!records) return reply(res, 404, {error: "Počítač s týmto kódom sa zatiaľ neozval."});
  reply(res, 200, {records: JSON.parse(records), online: !!(await redis("GET", "seen:" + body.code)),
    results: JSON.parse(await redis("GET", "results:" + body.code) || "[]")});
});
