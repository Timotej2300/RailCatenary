const el = (tag, text, props) => Object.assign(document.createElement(tag), {textContent: text || ""}, props);
const add = (parent, ...children) => { parent.append(...children.filter(Boolean)); return parent; };
const root = document.getElementById("root");
const ROLE_NAMES = {OWNER: "Owner", ADMIN: "Admin", DISPECER: "Dispečer", VYPRAVCA: "Výpravca", RUSNOVODIC: "Rušňovodič",
  PRIRADOVAC: "Priraďovač", TECHNIK: "Technik", STAVBAR: "Stavbár"};
let me = null, perms = [], state = {records: [], results: [], linked: false}, page = "overview", timer = 0, body = null, painted = "";
const can = p => perms.includes(p);
const rows = type => state.records.filter(r => r[0] === type);

async function api(action, data) {
  const r = await fetch("/api/app", {method: "POST", headers: {"Content-Type": "application/json"}, body: JSON.stringify({action, ...data})});
  const json = await r.json().catch(() => ({error: "Server neodpovedá."}));
  if (!r.ok) {
    if (r.status === 401 && me) { me = null; location.reload(); }
    throw new Error(json.error);
  }
  return json;
}
function say(message) {
  document.querySelector(".msg")?.remove();
  if (!message) return;
  const box = el("div", message, {className: "msg", role: "status"});
  document.body.append(box);
  setTimeout(() => box.remove(), 6000);
}
const attempt = fn => async e => { e?.preventDefault?.(); try { await fn(e); } catch (error) { say(error.message); } };
const send = (...command) => attempt(async () => {
  await api("command", {command: command.map(String)});
  say("Odoslané do hry, čaká na vykonanie.");
})();

// vlastne ciarove ikony 24x24
const ICONS = {map: "M3 6l6-2 6 2 6-2v14l-6 2-6-2-6 2zM9 4v14M15 6v14", overview: "M3 3h8v8H3zM13 3h8v5h-8zM13 10h8v11h-8zM3 13h8v8H3z", dispatch: "M7 3h10v13H7zM7 9h10M9 20l-2 2M15 20l2 2M9 13h.1M15 13h.1",
  tracks: "M8 2L5 22M16 2l3 20M7 7h10M6 12h12M6 17h12", designs: "M3 5h18v12H3zM8 21h8M6 9h9M6 13h12",
  users: "M9 11a4 4 0 100-8 4 4 0 000 8zM2 21c0-9 14-9 14 0M17 4a4 4 0 010 7M18 15c3 1 4 3 4 6", connection: "M9 8V3M15 8V3M7 8h10v4a5 5 0 01-10 0zM12 17v5",
  audit: "M5 3h14v18H5zM8 8h8M8 12h8M8 16h5", profile: "M12 11a4 4 0 100-8 4 4 0 000 8zM4 21c0-10 16-10 16 0", out: "M14 4H4v16h10M10 12h11M18 8l4 4-4 4"};
function icon(name) {
  const ns = "http://www.w3.org/2000/svg", svg = document.createElementNS(ns, "svg"), path = document.createElementNS(ns, "path");
  svg.setAttribute("viewBox", "0 0 24 24"); svg.setAttribute("class", "i");
  path.setAttribute("d", ICONS[name]);
  svg.append(path);
  return svg;
}

// ===== prihlasenie
function authScreen(title, fields, label, submit) {
  const form = el("form");
  const inputs = fields.map(([name, type, hint]) => el("input", "", {name, type, placeholder: hint, required: true}));
  add(form, el("div", "RAILCATENARY CENTRAL", {className: "muted"}), el("h2", title), ...inputs, el("button", label, {className: "primary"}));
  form.onsubmit = attempt(async () => {
    await submit(Object.fromEntries(inputs.map(i => [i.name, i.value])));
    history.replaceState(null, "", "/");
    await start();
  });
  root.replaceChildren(add(el("div", "", {className: "auth"}), form), footer());
}
const footer = () => add(el("footer", "Made by "), el("a", "X4yl0n", {href: "https://x4yl0n.vercel.app", rel: "noopener"}));

// ===== kostra
const PAGES = [["overview", "Prehľad", null], ["dispatch", "Dispečing", "view"], ["tracks", "Koľaje", "tracks"], ["map", "Mapa trate", "view"], ["designs", "Dizajny tabúľ", "designs"],
  ["users", "Používatelia", "users"], ["connection", "Minecraft server", "connections"], ["audit", "Záznam operácií", "audit"], ["profile", "Môj profil", null]];

function shell() {
  const nav = el("nav");
  for (const [id, name, perm] of PAGES) {
    if (perm && !can(perm)) continue;
    const b = add(el("button", "", {type: "button", onclick: () => show(id)}), icon(id), name);
    b.dataset.page = id;
    nav.append(b);
  }
  nav.append(add(el("button", "", {type: "button", onclick: attempt(async () => { await api("logout"); location.reload(); })}), icon("out"), "Odhlásiť"));
  const aside = add(el("aside"), add(el("div", "RAILCATENARY", {className: "brand"}), el("small", "CENTRAL")), nav,
    add(el("div", me.nickname + " · " + ROLE_NAMES[me.role], {className: "who"}), el("span", me.id)));
  const top = add(el("header", "", {className: "top"}), el("span", "", {id: "lampGame", className: "lamp"}),
    el("span", "", {id: "lampDb", className: "lamp"}), el("span", "", {id: "bell", className: "muted"}), el("span", "", {id: "clock", className: "spacer"}));
  body = el("main");
  root.replaceChildren(add(el("div", "", {className: "shell"}), aside, top, body, footer()));
}
const lamp = (id, ok, text) => { const n = document.getElementById(id); if (n) { n.className = "lamp " + (ok ? "ok" : "bad"); n.textContent = text; } };

async function refresh() {
  clearTimeout(timer);
  try {
    if (can("view")) state = await api("state");
    lamp("lampDb", true, "Databáza");
    const seen = state.lastSeen ? " · " + new Date(state.lastSeen).toLocaleString("sk") : "";
    lamp("lampGame", state.online, !state.linked ? "Server neprepojený" : state.online ? "Minecraft online" : "Minecraft offline" + seen);
    document.getElementById("bell").textContent = state.results.at(-1) || "";
    // prekreslit iba pri zmene, nech sa nezmaze rozpisany formular
    const next = JSON.stringify([state.records, state.linked]);
    if (next !== painted && ["overview", "dispatch", "tracks"].includes(page) && !body.querySelector(":focus")) { painted = next; draw(); }
  } catch (e) { lamp("lampDb", false, "Chyba spojenia"); say(e.message); }
  timer = setTimeout(refresh, 10000);
}
// neulozena mapa sa nezahodi bez opytania
const confirmLeave = () => {
  if (!window.mapEditor.dirty?.()) return true;
  if (!confirm("Mapa má neuložené zmeny. Zahodiť ich?")) return false;
  window.mapEditor.discard();
  return true;
};
function show(id) { if (id !== page && !confirmLeave()) return; page = id; draw(); }
function draw() {
  document.querySelectorAll("nav [data-page]").forEach(b => b.toggleAttribute("aria-current", b.dataset.page === page));
  const head = add(el("div", "", {className: "head"}), el("h2", PAGES.find(p => p[0] === page)[1]));
  const host = el("div");
  body.replaceChildren(head, host);
  attempt(() => VIEWS[page](host))();
}

// ===== formulare a tabulky
function form(title, fields, label, submit) {
  const f = add(el("form", "", {className: "panel row"}), el("h3", title));
  const inputs = fields.map(([name, type, hint, options]) => {
    if (type === "select") return add(el("select", "", {name}), ...options.map(([v, t]) => el("option", t, {value: v})));
    return el("input", "", {name, type, placeholder: hint, ariaLabel: hint});
  });
  add(f, ...inputs, el("button", label, {className: "primary"}));
  f.onsubmit = attempt(async () => { await submit(inputs.map(i => i.value.trim()), Object.fromEntries(inputs.map(i => [i.name, i.value.trim()]))); });
  return f;
}
function table(columns, data) {
  const head = add(el("tr"), ...columns.map(c => el("th", c)));
  const bodyRows = data.map(cells => add(el("tr"), ...cells.map(c => c instanceof Node ? add(el("td"), c) : el("td", String(c)))));
  if (!bodyRows.length) bodyRows.push(add(el("tr"), el("td", "Zatiaľ nič.", {colSpan: columns.length, className: "muted"})));
  return add(el("div", "", {className: "panel scroll"}), add(el("table"), add(el("thead"), head), add(el("tbody"), ...bodyRows)));
}
const button = (label, onclick, className) => el("button", label, {type: "button", onclick, className: className || ""});
const group = (...buttons) => add(el("span"), ...buttons);

const VIEWS = {
  async overview(host) {
    const trains = rows("T");
    const stat = (value, label) => add(el("div", label, {className: "muted"}), el("b", String(value), {style: "color:var(--text)"}));
    if (can("view")) add(host, add(el("div", "", {className: "stats"}), stat(trains.length, "Vlaky"), stat(trains.filter(r => +r[9]).length, "Priradené na koľaj"),
      stat(trains.filter(r => +r[11]).length, "Meškajúce"), stat(rows("L").filter(r => r[1][0] === "K").length, "Koľaje")));
    const running = me.shift > 0;
    add(host, add(el("div", "", {className: "panel row"}), el("h3", "Služba"),
      el("span", running ? "Beží od " + new Date(me.shift).toLocaleString("sk") : "Mimo služby"),
      el("span", `Odpracované: ${(me.minutes / 60).toFixed(1)} h · herná mzda: ${me.wage}`, {className: "muted"}),
      button(running ? "Ukončiť službu" : "Začať službu", attempt(async () => { me = (await api("shift", {start: !running})).user; draw(); }), "primary")));
    if (can("connections") && !state.linked) add(host, el("p", "Minecraft server ešte nie je prepojený. Otvor „Minecraft server“.", {className: "warn"}));
    if (["TECHNIK", "STAVBAR", "RUSNOVODIC"].includes(me.role)) add(host, el("p", "Pracovný modul pre tvoju profesiu ešte nie je hotový. Zatiaľ máš prehľad dopravy a evidenciu služby.", {className: "muted"}));
  },
  async dispatch(host) {
    const data = rows("T").map(r => {
      const [, number, , type, , dest, , time, , platform, track, delay, ready, board, , cancelAt] = r;
      const actions = [];
      if (can("operate")) actions.push(
        button("Pripravený", () => send("ready", number), ready === "true" ? "on" : ""), button("Odchod", () => send("depart", number)),
        button("Zrušiť", () => confirm("Zrušiť vlak " + number + "?") && send("cancel", number), "danger"),
        button("Na odchodovú", () => send("board", number), board === "true" ? "on" : ""),
        button("Meškanie", () => { const v = prompt("Meškanie v minútach (0 = žiadne):"); if (v !== null) send("delay", number, v.trim()); }));
      if (can("assign")) actions.push(button("Priradiť", () => {
        const v = prompt("Nástupište a koľaj (napr. 2 3V):");
        if (v) { const [p, k] = v.trim().split(/\s+/); send("assign", number, p || "", k || ""); }
      }));
      return [`${type} ${number}`, dest, time, +platform ? `${platform} / ${track}` : "–", +cancelAt ? "ZRUŠENÝ" : +delay ? `+${delay} min` : "", group(...actions)];
    });
    add(host, table(["Vlak", "Smer", "Čas", "Nást. / koľaj", "Stav", "Operácie"], data));
    if (can("create")) add(host, form("Vytvoriť vlak", [["n", "text", "Číslo vlaku"], ["d", "text", "Dopravca"], ["t", "text", "Typ (EC, R, Os)"],
      ["c", "select", "", [["2", "modrá"], ["0", "žltá"], ["1", "zelená"], ["3", "červená"]]], ["s", "text", "Smer"], ["v", "text", "Cez (ID staníc: 1,2)"],
      ["h", "time", "Odchod"], ["r", "text", "Radenie: Loko,1.1,2.2"]], "Vytvoriť", async values => send("create", ...values)));
    if (can("tracks")) add(host, form("Stanice", [["id", "number", "ID"], ["name", "text", "Meno stanice"]], "Pridať", async values => send("station", ...values)),
      el("p", rows("S").map(r => `${r[1]} = ${r[2]}`).join(" · "), {className: "muted"}));
  },
  async tracks(host) {
    const tracks = rows("L").filter(r => r[1][0] === "K").map(r => r[1].slice(1)).sort((a, b) => parseInt(a) - parseInt(b) || a.localeCompare(b));
    add(host, form("Nová koľaj", [["t", "text", "napr. 1, 3V, 3S, 4A"]], "Vytvoriť", async ([t]) => send("track", t)),
      table(["Koľaj", ""], tracks.map(t => [t, button("Zmazať", () => confirm("Zmazať koľaj " + t + "?") && send("deltrack", t), "danger")])));
  },
  async designs(host) { designEditors(host); },
  async map(host) { await mapEditor(host, {api, say, confirmLeave, canEdit: can("maps")}); },
  async users(host) {
    const {users} = await api("users");
    const roles = Object.entries(ROLE_NAMES).filter(([r]) => r !== "OWNER" && (me.role === "OWNER" || r !== "ADMIN"));
    const result = el("div");
    const invited = r => {
      if (r.mailed) return say("Pozvánka odoslaná e-mailom.");
      const link = el("input", "", {value: r.link, readOnly: true, size: 60, onfocus: e => e.target.select()});
      result.replaceChildren(add(el("div", "", {className: "panel row"}), el("h3", "E-mail nie je nastavený, pošli odkaz sám (platí 24 h, raz)"), link));
    };
    const update = (u, change) => attempt(async () => { await api("userUpdate", {id: u.id, ...change}); draw(); })();
    const list = el("div");
    add(host, form("Nový účet", [["nickname", "text", "Nickname"], ["email", "email", "E-mail"], ["role", "select", "", roles], ["wage", "number", "Herná mzda"]],
      "Vytvoriť a pozvať", async (_, v) => { const r = await api("userCreate", v); invited(r); const fresh = await api("users"); render(fresh.users); }), result, list);
    function render(all) {
      list.replaceChildren(table(["Nickname", "ID", "Profesia", "Mzda", "Stav", "Hodiny", "Operácie"], all.map(u => {
        const manage = u.id !== me.id && (me.role === "OWNER" || !["OWNER", "ADMIN"].includes(u.role));
        return [u.nickname, u.id, ROLE_NAMES[u.role], u.wage, !u.active ? "Vypnutý" : u.activated ? "Aktívny" : "Čaká na heslo", (u.minutes / 60).toFixed(1),
          group(...manage ? [
            button("Profesia", () => { const v = prompt("Profesia: " + roles.map(r => r[0]).join(", "), u.role); if (v) update(u, {role: v.trim().toUpperCase()}); }),
            button("Mzda", () => { const v = prompt("Herná mzda:", u.wage); if (v !== null) update(u, {wage: Number(v)}); }),
            button(u.active ? "Deaktivovať" : "Aktivovať", () => update(u, {active: !u.active}), u.active ? "danger" : ""),
            u.active && button("Obnoviť heslo", attempt(async () => invited(await api("userInvite", {id: u.id}))))] : [])];
      })));
    }
    render(users);
  },
  async connection(host) {
    add(host, el("p", "V hre klikni na Dispečerský počítač → Prepojiť s webom a opíš kód. Všetci používatelia potom pracujú s týmto počítačom podľa svojich oprávnení.", {className: "muted"}),
      form("Prepojiť server", [["code", "text", "RC-XXXX-XXXX"]], "Prepojiť", async ([code]) => { await api("link", {code}); say("Prepojené."); painted = ""; await refresh(); }),
      state.linked && button("Odpojiť server", attempt(async () => { await api("link", {code: ""}); painted = ""; await refresh(); }), "danger"));
  },
  async audit(host) {
    const {entries} = await api("audit");
    add(host, table(["Čas", "Kto", "Operácia", "Detail"], entries.map(e => [new Date(e.at).toLocaleString("sk"), e.who, e.action, e.detail])));
  },
  async profile(host) {
    const data = await api("profile");
    const chosen = localStorage.getItem("rc-cursor") || "normal";
    const select = add(el("select"), el("option", "Normálna myš", {value: "normal"}), el("option", "Rušeň radu 151 „Gorila“", {value: "loco"}));
    select.value = chosen;
    select.onchange = () => setCursor(select.value);
    add(host, add(el("div", "", {className: "panel row"}), el("h3", "Nastavenia"), select),
      el("h3", "Posledné prihlásenia"), table(["Čas", "Výsledok"], data.logins.map(l => [new Date(l.at).toLocaleString("sk"), l.ok ? "OK" : "Zlé heslo"])),
      el("h3", "Služby"), table(["Začiatok", "Minúty"], data.work.map(w => [new Date(w.from).toLocaleString("sk"), w.minutes])));
  },
};

// ===== dizajny
const KINDS = {dep: "Odchodová tabuľa", plat: "Nástupisková tabuľa", track: "Koľajová tabuľa"};
const PRESETS = {
  "Modrá ČD": ["blue", "0A3FB4", "FFFFFF", "FFDD33"],
  "LED červená": ["led", "101010", "FF3B30", "FF9500"],
  "LED oranžová": ["led", "0A0A0A", "FFB000", "35E04A"],
};
function preview(box, kind, [style, bg, text, accent, title]) {
  box.className = "board " + style;
  box.style.background = "#" + bg; box.style.color = "#" + text;
  const color = (node, c) => { node.style.color = "#" + c; return node; };
  if (kind === "dep") {
    const line = (values) => { const d = el("div", "", {className: "line"}); values.forEach((v, i) => d.append(color(el("span", v), i === 4 ? accent : text))); return d; };
    box.replaceChildren(el("h4", title || "ODJEZDY"), line(["EC 143", "7:17", "Žilina", "Ostrava hl.n.", "4/-", "140"]),
      line(["R 874", "8:59", "Praha hl.n.", "Přelouč", "-/-", "70"]));
    return;
  }
  const wrap = el("div", "", {className: "single"}), side = el("div", kind === "track" ? "KOĽAJ" : "NÁSTUPIŠTE", {className: "box"}), info = el("div", "", {className: "info"});
  side.append(el("b", kind === "track" ? "4" : "3"));
  info.append(el("div", title || "LEOPOLDOV", {className: "name"}), color(el("div", "14:12  Os  Bratislava-Petržalka"), accent), el("div", "Trnava"));
  wrap.append(...(kind === "track" ? [side, info] : [info, side]));
  box.replaceChildren(wrap);
}
function designEditors(host) {
  host.replaceChildren(...Object.entries(KINDS).map(([kind, name]) => {
    const saved = rows("D").find(r => r[1] === kind);
    let d = saved ? saved.slice(2) : [...PRESETS["Modrá ČD"], ""];
    const card = el("div", "", {className: "panel row"}), box = el("div"), preset = el("select");
    preset.append(el("option", "Predloha…", {value: ""}), ...Object.keys(PRESETS).map(p => el("option", p)));
    const colors = ["Pozadie", "Text", "Zvýraznenie"].map((label, i) => {
      const wrap = el("label", label + " "), input = el("input", "", {type: "color", value: "#" + d[i + 1]});
      input.oninput = () => { d[i + 1] = input.value.slice(1).toUpperCase(); preview(box, kind, d); };
      wrap.append(input);
      return wrap;
    });
    const title = el("input", "", {placeholder: kind === "dep" ? "Nadpis" : "Meno stanice", maxLength: 30, value: d[4]});
    title.oninput = () => { d[4] = title.value; preview(box, kind, d); };
    preset.onchange = () => {
      if (!preset.value) return;
      d = [...PRESETS[preset.value], d[4]];
      colors.forEach((c, i) => { c.querySelector("input").value = "#" + d[i + 1]; });
      preview(box, kind, d);
    };
    card.append(el("h3", name), preset, ...colors, title, el("button", "Uložiť do hry", {className: "primary", disabled: !can("designs"), onclick: () => send("design", kind, ...d)}), box);
    preview(box, kind, d);
    return card;
  }));
}

// ===== mys ako rusen 151 (vlastna kresba); hrot kurzora je predok strechy vlavo hore
const loco = document.createElement("div");
loco.id = "loco";
loco.innerHTML = `<svg width="54" height="34" viewBox="0 0 54 34">
<g class="horn" stroke="#f5a400" stroke-width="2"><path d="M8 5 L0 1 M8 8 L0 8 M8 11 L1 15"/></g>
<path d="M13 7h34l5 7v13H8V14z" fill="#c8202c" stroke="#222"/><path d="M9 19h43v4H9z" fill="#f3ead2"/>
<path d="M14 10h7v6h-9zM39 10h7l3 6H39z" fill="#9ed0ff"/><path d="M24 10h12v6H24z" fill="#8c1620"/>
<path d="M22 7l6-5h8M28 2l5 5" stroke="#555" fill="none"/><path d="M8 4h5v3H8z" fill="#999"/>
${[14, 22, 38, 46].map(x => `<g class="wheel"><circle cx="${x}" cy="29" r="4" fill="#222"/><path d="M${x - 3} 29h6M${x} 26v6" stroke="#ddd"/></g>`).join("")}
</svg>`;
document.body.append(loco);
function setCursor(kind) {
  document.body.classList.toggle("loco", kind === "loco" && matchMedia("(pointer:fine)").matches);
  localStorage.setItem("rc-cursor", kind);
}
const chosen = localStorage.getItem("rc-cursor") || "normal";
for (const radio of document.querySelectorAll("[name=cursor]")) {
  radio.checked = radio.value === chosen;
  radio.onchange = () => setCursor(radio.value);
}
setCursor(chosen);
const CLICKABLE = "button,a,select,input,label";
document.addEventListener("mousemove", e => {
  loco.style.transform = `translate(${e.clientX - 8}px,${e.clientY - 6}px)`;
  // kolesa sa tocia, ked je nieco oznacene alebo je mys na ovladacom prvku
  loco.classList.toggle("roll", !!e.target.closest(CLICKABLE) || String(getSelection()).length > 0);
});
document.addEventListener("mousedown", () => {
  loco.classList.remove("honk");
  void loco.offsetWidth;
  loco.classList.add("honk");
});
setCursor(localStorage.getItem("rc-cursor") || "normal");
setInterval(() => { const c = document.getElementById("clock"); if (c) c.textContent = new Date().toLocaleTimeString("sk"); }, 1000);

async function start() {
  const invite = /^#invite=([A-Za-z0-9_-]+)$/.exec(location.hash)?.[1];
  if (invite) {
    return authScreen("Nastav si heslo", [["password", "password", "Nové heslo (aspoň 10 znakov)"]], "Uložiť heslo", v => api("accept", {token: invite, ...v}));
  }
  const session = await api("session");
  if (!session.user) {
    return session.setup
      ? authScreen("Prvé spustenie: účet Owner", [["key", "password", "Inštalačný kľúč (OWNER_SETUP_KEY)"], ["nickname", "text", "Nickname"], ["email", "email", "E-mail"],
        ["password", "password", "Heslo (aspoň 10 znakov)"]], "Vytvoriť Ownera", v => api("setup", v))
      : authScreen("Prihlásenie", [["email", "email", "E-mail"], ["password", "password", "Heslo"]], "Prihlásiť", v => api("login", v));
  }
  me = session.user;
  perms = session.perms;
  shell();
  show("overview");
  await refresh();
}
start().catch(e => root.replaceChildren(el("p", e.message, {className: "auth"})));
