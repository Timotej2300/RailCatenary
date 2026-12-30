// Redis cez REST (Upstash / Vercel KV), bez zavislosti.
const URL_ = () => process.env.KV_REST_API_URL || process.env.UPSTASH_REDIS_REST_URL;
const TOKEN = () => process.env.KV_REST_API_TOKEN || process.env.UPSTASH_REDIS_REST_TOKEN;

async function redis(...command) {
  if (!URL_() || !TOKEN()) throw new Error("Chýba databáza (KV_REST_API_URL a KV_REST_API_TOKEN).");
  const r = await fetch(URL_(), {method: "POST", headers: {Authorization: "Bearer " + TOKEN()},
    body: JSON.stringify(command)});
  const data = await r.json();
  if (data.error) throw new Error(data.error);
  return data.result;
}

const CODE = /^RC-[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$/;

// limit poziadaviek za minutu na IP
async function limited(req, name, max) {
  const ip = String(req.headers["x-forwarded-for"] || req.socket.remoteAddress).split(",")[0].trim();
  const key = `rate:${name}:${ip}:${Math.floor(Date.now() / 60000)}`;
  const count = await redis("INCR", key);
  if (count === 1) await redis("EXPIRE", key, 120);
  return count > max;
}

function reply(res, status, body, type = "application/json; charset=utf-8") {
  res.statusCode = status;
  res.setHeader("Content-Type", type);
  res.setHeader("Cache-Control", "no-store");
  res.end(typeof body === "string" ? body : JSON.stringify(body));
}

// spolocna kostra: iba POST s JSON telom
const handler = fn => async (req, res) => {
  if (req.method !== "POST") return reply(res, 405, {error: "Iba POST."});
  try {
    let body = req.body;
    if (body === undefined) {
      let raw = "";
      for await (const chunk of req) {
        raw += chunk;
        if (raw.length > 300000) return reply(res, 413, {error: "Príliš veľké dáta."});
      }
      body = JSON.parse(raw || "{}");
    }
    if (typeof body === "string") body = JSON.parse(body);
    // cudzia stranka nevie poslat application/json bez povolenia prehliadaca
    if (!String(req.headers["content-type"] || "").startsWith("application/json")) {
      return reply(res, 415, {error: "Očakávam JSON."});
    }
    if (!body || !CODE.test(body.code)) return reply(res, 400, {error: "Kód má tvar RC-XXXX-XXXX."});
    await fn(body, req, res);
  } catch (e) {
    console.error(e);
    reply(res, 500, {error: e instanceof SyntaxError ? "Chybné dáta." : "Chyba servera."});
  }
};

module.exports = {redis, limited, reply, handler};
