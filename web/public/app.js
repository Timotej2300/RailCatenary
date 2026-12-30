const $ = id => document.getElementById(id);
const el = (tag, text, props) => Object.assign(document.createElement(tag), {textContent: text || ""}, props);
const say = t => { $("msg").textContent = t; };
const CODE = /^RC-[A-Z2-9]{4}-[A-Z2-9]{4}$/;
let code = sessionStorage.getItem("rc-code") || "", state = null, timer = 0;

async function api(path, body) {
  const r = await fetch("/api/" + path, {method: "POST", headers: {"Content-Type": "application/json"}, body: JSON.stringify({code, ...body})});
  const data = await r.json().catch(() => ({error: "Server neodpovedá."}));
  if (!r.ok) throw new Error(data.error);
  return data;
}
async function send(...command) {
  try { await api("command", {command: command.map(String)}); say("Odoslané do hry, čaká na vykonanie…"); }
  catch (e) { say(e.message); }
}
async function refresh() {
  clearTimeout(timer);
  if (!code) return;
  try {
    const data = await api("state");
    state = data;
    $("connect").hidden = true; $("app").hidden = false;
    $("status").textContent = data.online ? "Počítač je pripojený." : "Počítač sa neozýva (vypnutý alebo hra nebeží).";
    if (data.results.length) say(data.results[data.results.length - 1]);
    render();
  } catch (e) { say(e.message); }
  timer = setTimeout(refresh, 10000);
}
const rows = type => state.records.filter(r => r[0] === type);

function render() {
  $("trains").replaceChildren(...rows("T").map(r => {
    const [, number, , type, , dest, , time, , platform, track, delay, ready, board, , cancelAt] = r;
    const tr = el("tr");
    const place = +platform ? `${platform} / ${track}` : "–";
    tr.append(...[`${type} ${number}`, dest, time, place, +delay ? delay : ""].map(t => el("td", t)));
    const actions = el("td");
    const button = (label, fn) => actions.append(el("button", label, {type: "button", onclick: fn}));
    button(ready === "true" ? "✓ Pripravený" : "Pripravený", () => send("ready", number));
    button("Odchod", () => send("depart", number));
    button(+cancelAt ? "Zrušený" : "Zrušiť", () => confirm("Zrušiť vlak " + number + "?") && send("cancel", number));
    button(board === "true" ? "✓ Na odchodovej" : "Na odchodovú", () => send("board", number));
    button("Priradiť", () => {
      const v = prompt("Nástupište a koľaj (napr. 2 3V):");
      if (v) { const [p, k] = v.trim().split(/\s+/); send("assign", number, p || "", k || ""); }
    });
    button("Meškanie", () => { const v = prompt("Meškanie v minútach (0 = žiadne):"); if (v !== null) send("delay", number, v.trim()); });
    tr.append(actions);
    return tr;
  }));
  $("stations").textContent = rows("S").map(r => `${r[1]} = ${r[2]}`).join(", ");
  $("tracks").replaceChildren(...rows("L").filter(r => r[1][0] === "K").map(r => r[1].slice(1))
    .sort((a, b) => parseInt(a) - parseInt(b) || a.localeCompare(b))
    .map(t => el("button", `Koľaj ${t} ×`, {onclick: () => confirm("Zmazať koľaj " + t + "?") && send("deltrack", t)})));
  if (!$("designs").childElementCount) designEditors();
}

for (const form of document.querySelectorAll("form[data-op]")) {
  form.onsubmit = e => {
    e.preventDefault();
    send(form.dataset.op, ...[...form.querySelectorAll("input,select")].map(i => i.value.trim()));
  };
}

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
function designEditors() {
  $("designs").replaceChildren(...Object.entries(KINDS).map(([kind, name]) => {
    const saved = rows("D").find(r => r[1] === kind);
    let d = saved ? saved.slice(2) : [...PRESETS["Modrá ČD"], ""];
    const card = el("div", "", {className: "card grid"}), box = el("div"), preset = el("select");
    box.style.width = "100%";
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
    card.append(el("h3", name), preset, ...colors, title, el("button", "Uložiť do hry", {onclick: () => send("design", kind, ...d)}), box);
    preview(box, kind, d);
    return card;
  }));
}

// ===== pripojenie
$("connectForm").onsubmit = e => {
  e.preventDefault();
  const value = $("code").value.trim().toUpperCase();
  if (!CODE.test(value)) return say("Kód má tvar RC-XXXX-XXXX.");
  code = value; sessionStorage.setItem("rc-code", code); say(""); refresh();
};
$("disconnect").onclick = () => { sessionStorage.removeItem("rc-code"); location.reload(); };
for (const tab of document.querySelectorAll("nav [data-tab]")) {
  tab.onclick = () => document.querySelectorAll("[data-page]").forEach(p => { p.hidden = p.dataset.page !== tab.dataset.tab; });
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
$("settingsBtn").onclick = () => { $("settings").hidden = !$("settings").hidden; };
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
if (code) refresh();
