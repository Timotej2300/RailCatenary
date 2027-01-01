// Jediny vstup pre prehliadac: {action, ...}.
const crypto = require("crypto");
const {redis, limited, reply, post} = require("../lib/store");
const A = require("../lib/auth");
const {sendLink} = require("../lib/mail");
const maps = require("../lib/maps");

const CODE = /^RC-[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$/;
const ONLINE_MS = 90000;
// prikaz pre hru -> potrebne opravnenie
const COMMANDS = {create: "create", ready: "operate", depart: "operate", cancel: "operate", delay: "operate",
  board: "operate", assign: "assign", station: "tracks", track: "tracks", deltrack: "tracks", design: "designs"};

const fail = (status, message) => { throw Object.assign(new Error(message), {status}); };
const text = (v, min, max, name) => {
  const s = typeof v === "string" ? v.trim() : "";
  if (s.length < min || s.length > max) fail(400, `${name}: ${min}–${max} znakov.`);
  return s;
};
const email = v => {
  const s = text(v, 5, 100, "E-mail").toLowerCase();
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(s)) fail(400, "Neplatný e-mail.");
  return s;
};
const password = v => {
  if (typeof v !== "string" || v.length < 10 || v.length > 128) fail(400, "Heslo: aspoň 10 znakov.");
  return v;
};
const wage = v => {
  const n = Number(v || 0);
  if (!Number.isInteger(n) || n < 0 || n > 1000000) fail(400, "Mzda: celé číslo 0 – 1 000 000.");
  return n;
};
const nickname = v => {
  const s = text(v, 3, 20, "Nickname");
  if (!/^[A-Za-z0-9_]+$/.test(s)) fail(400, "Nickname: písmená, čísla a _.");
  return s;
};

async function createUser(data) {
  const id = `RC-${data.nickname}-${crypto.randomBytes(4).toString("hex")}`;
  if (await redis("SET", "email:" + data.email, id, "NX") === null) fail(409, "Tento e-mail už má účet.");
  const user = {id, sv: 1, active: true, password: "", created: Date.now(), minutes: 0, shift: 0, ...data};
  await A.saveUser(user);
  await redis("SADD", "users", id);
  return user;
}

async function invite(user) {
  const t = A.token();
  await redis("SET", "invite:" + A.sha(t), JSON.stringify({id: user.id, sv: user.sv}), "EX", 86400);
  // adresa z premennej, nie z hlavicky Host, aby sa odkaz nedal podvrhnut
  const link = (process.env.APP_URL || "https://railcatenary.vercel.app") + "/#invite=" + t;
  const mailed = await sendLink(user.email, "RailCatenary Central – nastavenie hesla", link);
  return mailed ? {mailed: true} : {mailed: false, link};
}

const connection = async () => await redis("GET", "connection");

const PUBLIC = {
  async session(body, req) {
    const user = await A.currentUser(req);
    if (user) return {user: A.publicUser(user), perms: A.PERMS[user.role]};
    return {user: null, setup: !(await redis("GET", "setup-done"))};
  },
  async setup(body, req, res) {
    if (await limited(req, "setup", 5)) fail(429, "Počkajte minútu.");
    const key = process.env.OWNER_SETUP_KEY || "";
    if (!key) fail(403, "Na serveri chýba premenná OWNER_SETUP_KEY.");
    if (A.sha(String(body.key)) !== A.sha(key)) fail(403, "Nesprávny inštalačný kľúč.");
    const data = {nickname: nickname(body.nickname), email: email(body.email), role: "OWNER", wage: 0};
    const hash = await A.hashPassword(password(body.password));
    if (await redis("SET", "setup-done", "1", "NX") === null) fail(409, "Owner už existuje.");
    const user = await createUser(data);
    user.password = hash;
    await A.saveUser(user);
    await A.startSession(req, res, user);
    await A.audit(user, "setup", user.id);
    return {ok: true};
  },
  async login(body, req, res) {
    if (await limited(req, "login", 10)) fail(429, "Priveľa pokusov, počkajte minútu.");
    const id = await redis("GET", "email:" + String(body.email || "").trim().toLowerCase());
    const user = id && await A.getUser(id);
    const ok = await A.checkPassword(String(body.password || "").slice(0, 128), user && user.password);
    if (!ok || !user.active) {
      if (user) await A.log("logins:" + user.id, {ok: false}, 20);
      fail(401, "Nesprávny e-mail alebo heslo.");
    }
    await A.startSession(req, res, user);
    await A.log("logins:" + user.id, {ok: true}, 20);
    return {ok: true};
  },
  async accept(body, req, res) {
    if (await limited(req, "accept", 10)) fail(429, "Počkajte minútu.");
    const hash = await A.hashPassword(password(body.password));
    const data = JSON.parse(await redis("GETDEL", "invite:" + A.sha(String(body.token))) || "null");
    const user = data && await A.getUser(data.id);
    if (!user || !user.active || user.sv !== data.sv) fail(400, "Odkaz je neplatný alebo vypršal.");
    user.password = hash;
    user.sv++; // zrusi stare relacie aj ostatne odkazy
    await A.saveUser(user);
    await A.startSession(req, res, user);
    await A.audit(user, "password", "nastavené");
    return {ok: true};
  },
};

// [opravnenie alebo null = kazdy prihlaseny, funkcia]
const PRIVATE = {
  logout: [null, async (body, req, res) => { await A.endSession(req, res); return {ok: true}; }],
  profile: [null, async (body, req, res, me) => ({user: A.publicUser(me),
    logins: (await redis("LRANGE", "logins:" + me.id, 0, 19)).map(JSON.parse),
    work: (await redis("LRANGE", "work:" + me.id, 0, 49)).map(JSON.parse)})],
  shift: [null, async (body, req, res, me) => {
    if (body.start) {
      if (me.shift) fail(409, "Služba už beží.");
      me.shift = Date.now();
    } else {
      if (!me.shift) fail(409, "Služba nebeží.");
      const minutes = Math.min(1440, Math.floor((Date.now() - me.shift) / 60000));
      me.minutes += minutes;
      await A.log("work:" + me.id, {from: me.shift, minutes}, 50);
      me.shift = 0;
    }
    await A.saveUser(me);
    return {user: A.publicUser(me)};
  }],
  state: ["view", async (body, req, res, me) => {
    const code = await connection();
    if (!code) return {linked: false, records: [], results: []};
    const lastSeen = Number(await redis("GET", "seen:" + code) || 0);
    return {linked: true, lastSeen, online: Date.now() - lastSeen < ONLINE_MS,
      records: JSON.parse(await redis("GET", "state:" + code) || "[]"),
      results: JSON.parse(await redis("GET", "results:" + code) || "[]")};
  }],
  command: ["view", async (body, req, res, me) => {
    const c = body.command;
    if (!Array.isArray(c) || c.length > 10 || !Object.hasOwn(COMMANDS, c[0]) ||
        c.some(v => typeof v !== "string" || v.length > 60)) fail(400, "Neplatný príkaz.");
    if (!A.PERMS[me.role].includes(COMMANDS[c[0]])) fail(403, "Na túto operáciu nemáte oprávnenie.");
    const code = await connection();
    if (!code) fail(409, "Nie je prepojený žiadny Minecraft server.");
    if (Date.now() - Number(await redis("GET", "seen:" + code) || 0) >= ONLINE_MS) fail(409, "Minecraft server je offline.");
    if (await redis("LLEN", "queue:" + code) >= 50) fail(429, "Fronta je plná.");
    const clean = c.map(v => v.replace(/[\x00-\x1f]/g, " "));
    await redis("RPUSH", "queue:" + code, clean.join("\t"));
    await redis("EXPIRE", "queue:" + code, 600);
    await A.audit(me, clean[0], clean.slice(1).join(" "));
    return {ok: true};
  }],
  link: ["connections", async (body, req, res, me) => {
    const code = String(body.code || "").trim().toUpperCase();
    if (code && !CODE.test(code)) fail(400, "Kód má tvar RC-XXXX-XXXX.");
    if (code && !(await redis("GET", "seen:" + code))) fail(404, "Počítač s týmto kódom sa zatiaľ neozval.");
    await redis(code ? "SET" : "DEL", "connection", ...(code ? [code] : []));
    await A.audit(me, code ? "prepojenie" : "odpojenie", "");
    return {ok: true};
  }],
  users: ["users", async () => {
    const ids = await redis("SMEMBERS", "users");
    return {users: (await Promise.all(ids.map(A.getUser))).filter(Boolean).map(A.publicUser)};
  }],
  userCreate: ["users", async (body, req, res, me) => {
    if (!A.ROLES.includes(body.role) || body.role === "OWNER") fail(400, "Neplatná profesia.");
    if (!A.canManage(me, body.role)) fail(403, "Túto rolu môže prideliť iba Owner.");
    const user = await createUser({nickname: nickname(body.nickname), email: email(body.email),
      role: body.role, wage: wage(body.wage)});
    await A.audit(me, "nový účet", `${user.id} ${user.role}`);
    return {user: A.publicUser(user), ...await invite(user)};
  }],
  userUpdate: ["users", async (body, req, res, me) => {
    const user = await A.getUser(String(body.id));
    if (!user) fail(404, "Účet neexistuje.");
    if (user.id === me.id) fail(400, "Vlastný účet tu meniť nemožno.");
    if (!A.canManage(me, user.role)) fail(403, "Tento účet môže spravovať iba Owner.");
    if (body.role !== undefined) {
      if (!A.ROLES.includes(body.role) || body.role === "OWNER") fail(400, "Neplatná profesia.");
      if (!A.canManage(me, body.role)) fail(403, "Túto rolu môže prideliť iba Owner.");
      user.role = body.role;
    }
    if (body.wage !== undefined) user.wage = wage(body.wage);
    if (body.active !== undefined) {
      user.active = body.active === true;
      if (!user.active) user.sv++;
    }
    await A.saveUser(user);
    await A.audit(me, "zmena účtu", `${user.id} ${user.role} ${user.active ? "aktívny" : "vypnutý"} ${user.wage}`);
    return {user: A.publicUser(user)};
  }],
  userInvite: ["users", async (body, req, res, me) => {
    const user = await A.getUser(String(body.id));
    if (!user || !user.active) fail(404, "Aktívny účet neexistuje.");
    if (!A.canManage(me, user.role)) fail(403, "Tento účet môže spravovať iba Owner.");
    await A.audit(me, "obnova hesla", user.id);
    return invite(user);
  }],
  mapList: ["view", async () => maps.list()],
  mapLoad: ["view", async body => ({map: await maps.load(String(body.id))})],
  mapVersions: ["view", async body => maps.versions(String(body.id))],
  mapSave: ["maps", async (body, req, res, me) => {
    const saved = await maps.save(body, me);
    await A.audit(me, "mapa", `${saved.map.name} v${saved.map.version}`);
    return saved;
  }],
  audit: ["audit", async () => ({entries: (await redis("LRANGE", "audit", 0, 199)).map(JSON.parse)})],
};

module.exports = post(async (body, req, res) => {
  // prehliadac posiela Origin; cudzia stranka neprejde
  const origin = req.headers.origin;
  if (origin && new URL(origin).host !== req.headers.host) return reply(res, 403, {error: "Cudzí pôvod."});
  try {
    const action = String(body.action);
    if (Object.hasOwn(PUBLIC, action)) return reply(res, 200, await PUBLIC[action](body, req, res));
    if (!Object.hasOwn(PRIVATE, action)) fail(400, "Neznáma akcia.");
    const me = await A.currentUser(req);
    if (!me) fail(401, "Prihláste sa.");
    const [perm, run] = PRIVATE[action];
    if (perm && !A.PERMS[me.role].includes(perm)) fail(403, "Nemáte oprávnenie.");
    reply(res, 200, await run(body, req, res, me));
  } catch (e) {
    if (!e.status) throw e;
    reply(res, e.status, {error: e.message});
  }
});
