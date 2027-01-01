// Ucty, relacie a opravnenia. Vsetko sa overuje na serveri.
const crypto = require("crypto");
const {promisify} = require("util");
const {redis} = require("./store");
const scrypt = promisify(crypto.scrypt);

const ROLES = ["OWNER", "ADMIN", "DISPECER", "VYPRAVCA", "RUSNOVODIC", "PRIRADOVAC", "TECHNIK", "STAVBAR"];
const ALL = ["users", "connections", "audit", "view", "create", "operate", "assign", "tracks", "designs", "maps"];
const PERMS = {
  OWNER: ALL,
  ADMIN: ALL, // nemoze spravovat OWNER a ADMIN ucty, pozri canManage
  DISPECER: ["view", "operate"],
  VYPRAVCA: ["view", "operate", "assign", "tracks"],
  RUSNOVODIC: ["view"],
  PRIRADOVAC: ["view", "create", "assign"],
  TECHNIK: ["view", "maps"],
  STAVBAR: ["view"],
};
const canManage = (actor, role) => actor.role === "OWNER" || (actor.role === "ADMIN" && role !== "OWNER" && role !== "ADMIN");

const sha = v => crypto.createHash("sha256").update(v).digest("hex");
const token = () => crypto.randomBytes(32).toString("base64url");

async function hashPassword(password, salt = crypto.randomBytes(16).toString("hex")) {
  return salt + ":" + (await scrypt(password, salt, 64)).toString("hex");
}
async function checkPassword(password, stored) {
  if (!stored) { await hashPassword(password); return false; } // rovnaky cas aj bez uctu
  const expected = Buffer.from(stored);
  const actual = Buffer.from(await hashPassword(password, stored.split(":")[0]));
  return expected.length === actual.length && crypto.timingSafeEqual(expected, actual);
}

const getUser = async id => JSON.parse(await redis("GET", "user:" + id) || "null");
const saveUser = user => redis("SET", "user:" + user.id, JSON.stringify(user));
const publicUser = ({password, sv, ...rest}) => ({...rest, activated: !!password});

function cookie(req, value, maxAge) {
  const secure = req.headers["x-forwarded-proto"] === "https" ? "; Secure" : "";
  return `rc=${value}; HttpOnly; SameSite=Strict; Path=/; Max-Age=${maxAge}${secure}`;
}
const sessionToken = req => (/(?:^|;\s*)rc=([A-Za-z0-9_-]+)/.exec(req.headers.cookie || "") || [])[1];

async function startSession(req, res, user) {
  const t = token();
  await redis("SET", "session:" + sha(t), JSON.stringify({id: user.id, sv: user.sv}), "EX", 43200);
  res.setHeader("Set-Cookie", cookie(req, t, 43200));
}
async function currentUser(req) {
  const t = sessionToken(req);
  if (!t) return null;
  const s = JSON.parse(await redis("GET", "session:" + sha(t)) || "null");
  const user = s && await getUser(s.id);
  return user && user.active && user.sv === s.sv ? user : null;
}
async function endSession(req, res) {
  const t = sessionToken(req);
  if (t) await redis("DEL", "session:" + sha(t));
  res.setHeader("Set-Cookie", cookie(req, "", 0));
}

async function log(list, entry, keep) {
  await redis("LPUSH", list, JSON.stringify({at: Date.now(), ...entry}));
  await redis("LTRIM", list, 0, keep - 1);
}
const audit = (actor, action, detail) => log("audit", {who: actor.nickname, action, detail}, 500);

module.exports = {ROLES, PERMS, canManage, sha, token, hashPassword, checkPassword, getUser, saveUser,
  publicUser, startSession, currentUser, endSession, sessionToken, log, audit};
