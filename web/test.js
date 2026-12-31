// Test API: prihlasenie, role, opravnenia, pozvanky, prepojenie so hrou.
const assert = require("assert"), {spawn} = require("child_process");
const PORT = 3111, U = "http://127.0.0.1:" + PORT;
const server = spawn(process.execPath, [__dirname + "/dev.js"], {env: {...process.env, PORT}, stdio: "ignore"});

async function call(body, cookie = "", path = "/api/app", origin) {
  const r = await fetch(U + path, {method: "POST", headers: {"Content-Type": "application/json", cookie, ...(origin && {origin})}, body: JSON.stringify(body)});
  const raw = await r.text();
  return {status: r.status, data: raw.startsWith("{") ? JSON.parse(raw) : raw, cookie: (r.headers.get("set-cookie") || "").split(";")[0]};
}
const sync = (code, extra) => call({code, secret: "s".repeat(32), results: [], ...extra}, "", "/api/sync");

(async () => {
  await new Promise(r => setTimeout(r, 800));
  const owner = {email: "o@x.sk", password: "dlheheslo123", nickname: "owner"};
  assert.equal((await call({action: "session"})).data.setup, true);
  assert.equal((await call({action: "setup", key: "zly", ...owner})).status, 403);
  const o = (await call({action: "setup", key: "dev-setup-key", ...owner})).cookie;
  assert.equal((await call({action: "setup", key: "dev-setup-key", ...owner, email: "p@x.sk"})).status, 409);
  assert.equal((await call({action: "users"})).status, 401);
  assert.equal((await call({action: "session"}, o, "/api/app", "https://zla.sk")).status, 403);

  const make = async (actor, nickname, role) => call({action: "userCreate", nickname, email: nickname + "@x.sk", role, wage: 100}, actor);
  const activate = async created => (await call({action: "accept", token: created.data.link.split("=")[1], password: "dlheheslo123"})).cookie;
  const adminInvite = await make(o, "adam", "ADMIN");
  assert.match(adminInvite.data.user.id, /^RC-adam-[0-9a-f]{8}$/);
  assert(!("password" in adminInvite.data.user));
  const admin = await activate(adminInvite);
  assert.equal((await call({action: "accept", token: adminInvite.data.link.split("=")[1], password: "inedlheheslo"})).status, 400, "jednorazovy odkaz");
  assert.equal((await make(admin, "eva", "ADMIN")).status, 403, "admin nevytvori admina");
  assert.equal((await make(admin, "eva", "OWNER")).status, 400);
  const dispatcher = await make(admin, "dano", "DISPECER");
  const d = await activate(dispatcher);
  assert.equal((await call({action: "users"}, d)).status, 403);
  assert.equal((await call({action: "audit"}, d)).status, 403);
  assert.equal((await call({action: "link", code: ""}, d)).status, 403);

  const code = "RC-ABCD-2345";
  assert.equal((await call({action: "command", command: ["ready", "1"]}, d)).status, 409, "bez prepojenia");
  assert.equal((await call({action: "link", code}, o)).status, 404);
  await sync(code, {records: [["S", "1", "Praha"]]});
  assert.equal((await call({action: "link", code}, o)).status, 200);
  const state = (await call({action: "state"}, d)).data;
  assert(state.online && state.records.length === 1);
  assert.equal((await call({action: "command", command: ["create", "1"]}, d)).status, 403, "dispecer nevytvara");
  assert.equal((await call({action: "command", command: ["ready", "1"]}, d)).status, 200);
  assert.equal((await call({action: "command", command: ["constructor"]}, d)).status, 400);
  assert.equal((await sync(code, {unchanged: true})).data, "ready\t1");

  assert.equal((await call({action: "shift", start: true}, d)).status, 200);
  assert.equal((await call({action: "shift", start: false}, d)).status, 200);
  assert.equal((await call({action: "userUpdate", id: dispatcher.data.user.id, active: false}, admin)).status, 200);
  assert.equal((await call({action: "state"}, d)).status, 401, "vypnuty ucet");
  assert.equal((await call({action: "login", email: "dano@x.sk", password: "dlheheslo123"})).status, 401);
  assert((await call({action: "audit"}, o)).data.entries.length > 5);
  await call({action: "logout"}, o);
  assert.equal((await call({action: "users"}, o)).status, 401);
  console.log("Web API OK");
})().catch(e => { console.error(e); process.exitCode = 1; }).finally(() => server.kill());
