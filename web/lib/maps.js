// Projekty map v tej istej Redis databaze. Kazde ulozenie je nova verzia.
const crypto = require("crypto");
const {redis} = require("./store");
const M = require("../public/mapmodel");

const fail = (status, message) => { throw Object.assign(new Error(message), {status}); };
const ID = /^map-[0-9a-f]{12}$/;
const KEEP = 20;

const parse = raw => JSON.parse(raw || "null");
const load = async id => {
  const map = ID.test(id) && parse(await redis("GET", "map:" + id));
  if (!map) fail(404, "Projekt neexistuje.");
  return map;
};

async function list() {
  const ids = await redis("SMEMBERS", "maps");
  const maps = await Promise.all(ids.map(async id => parse(await redis("GET", "mapinfo:" + id))));
  return {maps: maps.filter(Boolean).sort((a, b) => b.at - a.at)};
}

async function save(body, me) {
  let project;
  try { project = M.clean(body.project); } catch (e) { fail(400, e.message); }
  if (JSON.stringify(project).length > 250000) fail(413, "Projekt je príliš veľký.");
  const id = body.id ? String(body.id) : "map-" + crypto.randomBytes(6).toString("hex");
  if (!ID.test(id)) fail(400, "Neplatné ID.");
  // zamok, aby dvaja naraz neprepisali tu istu verziu
  if (await redis("SET", "lock:" + id, "1", "NX", "EX", 10) === null) fail(409, "Projekt práve ukladá niekto iný.");
  try {
    const old = body.id ? await load(id) : null;
    if (old && body.version !== old.version) fail(409, `Medzitým vznikla verzia ${old.version} (${old.by}). Otvor projekt znova.`);
    const map = {id, version: old ? old.version + 1 : 1, at: Date.now(), by: me.nickname, ...project};
    await redis("SET", "map:" + id, JSON.stringify(map));
    await redis("SET", "mapinfo:" + id, JSON.stringify({id, name: map.name, world: map.world, version: map.version, at: map.at, by: map.by}));
    await redis("LPUSH", "mapver:" + id, JSON.stringify(map));
    await redis("LTRIM", "mapver:" + id, 0, KEEP - 1);
    await redis("SADD", "maps", id);
    return {map};
  } finally {
    await redis("DEL", "lock:" + id);
  }
}

const versions = async id => ({versions: (await load(id), await redis("LRANGE", "mapver:" + id, 0, KEEP - 1)).map(parse)});

module.exports = {list, load, save, versions};
