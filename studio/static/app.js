const $ = id => document.getElementById(id);
const empty = () => ({masts: [], wires: [], timetable: [], devices: "", lua: {}, sounds: {}, design: {}});
let P = empty(), first = null;
const say = t => $("msg").textContent = t;

async function api(path, body) {
  const r = await fetch("/api/" + path, {method: "POST", headers: {"X-RC": "1"}, body: JSON.stringify(body || {})});
  if (!r.ok) { const e = await r.json(); say(e.error); throw new Error(e.error); }
  return r;
}
async function refresh() {
  const names = await (await api("list")).json();
  $("list").replaceChildren(...names.map(n => new Option(n)));
  $("auth").hidden = true; $("app").hidden = false; show();
}
for (const action of ["login", "register"]) {
  $(action).onclick = async () => { await api(action, {name: $("user").value, password: $("pass").value}); say(""); refresh(); };
}
const collect = () => {
  P.devices = $("devices").value;
  if ($("lua").value) P.lua["main.lua"] = $("lua").value; else delete P.lua["main.lua"];
};
const save = async () => { collect(); await api("save", {name: $("name").value, data: P}); say("Uložené."); };
$("save").onclick = async () => { await save(); refresh(); };
$("load").onclick = async () => {
  const name = $("list").value; if (!name) return;
  P = await (await api("load", {name})).json(); $("name").value = name; show();
};
$("export").onclick = async () => {
  await save();
  const blob = await (await api("export", {name: $("name").value})).blob();
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob); a.download = $("name").value + ".rcproj"; a.click();
};

// mapa: 1 blok = 8 px, stred = bod importu
const map = $("map"), g = map.getContext("2d");
const DIRS = [[0, 1], [-1, 0], [0, -1], [1, 0]], COLORS = ["#a0622d", "#888", "#2a7", "#d33"];
const px = m => [384 + m[0] * 8, 192 + m[1] * 8];
const connector = m => { const [x, y] = px(m), d = DIRS[m[2]]; return [x + d[0] * 24, y + d[1] * 24]; };
function line(a, b, color) { g.strokeStyle = color; g.beginPath(); g.moveTo(...a); g.lineTo(...b); g.stroke(); }
function draw() {
  g.clearRect(0, 0, map.width, map.height);
  P.masts.forEach((m, i) => {
    g.fillStyle = i === first ? "#f80" : "#668";
    const [x, y] = px(m); g.fillRect(x - 4, y - 4, 8, 8);
    line([x, y], connector(m), "#668");
  });
  P.wires.forEach(w => line(connector(P.masts[w[0]]), connector(P.masts[w[1]]), COLORS[w[2]]));
}
map.onclick = e => {
  const r = map.getBoundingClientRect(), k = map.width / r.width;
  const x = Math.round(((e.clientX - r.left) * k - 384) / 8), z = Math.round(((e.clientY - r.top) * k - 192) / 8);
  const hit = P.masts.findIndex(m => Math.hypot(m[0] - x, m[1] - z) <= 1.5), tool = $("tool").value;
  if (tool === "mast" && hit < 0 && P.masts.length < 100) P.masts.push([x, z, +$("dir").value]);
  if (tool === "del" && hit >= 0) {
    P.masts.splice(hit, 1);
    P.wires = P.wires.filter(w => w[0] !== hit && w[1] !== hit).map(w => [w[0] - (w[0] > hit), w[1] - (w[1] > hit), w[2]]);
    first = null;
  }
  if (tool === "wire" && hit >= 0) {
    if (first === null) first = hit;
    else {
      const type = +$("type").value, a = connector(P.masts[first]), b = connector(P.masts[hit]);
      const length = Math.hypot(a[0] - b[0], a[1] - b[1]) / 8;
      if (length > 0 && length <= [64, 64, 16, 48][type]) P.wires.push([first, hit, type]);
      else say("Vodič je príliš dlhý alebo neplatný.");
      first = null;
    }
  }
  draw();
};

const FIELDS = ["stanica", "vlak", "cieľ", "HH:MM", "nást.", "mešk.", "oznam"];
function preview() {
  paint();
  const station = $("st").value, d = styled();
  $("board").textContent = (d && d[2] ? d[2] + "\n" : "") + [...P.timetable].filter(r => !station || r[0] === station).sort((a, b) => a[3].localeCompare(b[3]))
    .map(r => `${r[3]}  ${r[1]}  ${r[2]}  ${r[4]}${r[5] ? "  +" + r[5] : ""}  ${r[6]}`).join("\n") || "Žiadne odchody";
}
const styled = () => (P.design || {})[$("st").value];
function paint() {
  const d = styled() || ["#08224a", "#ffd23f", ""];
  $("board").style.background = d[0]; $("board").style.color = d[1];
}
for (const id of ["bg", "fg", "title"]) $(id).oninput = () => {
  if (!/^[A-Za-z0-9_-]{1,24}$/.test($("st").value)) return say("Najprv zadajte ID stanice.");
  (P.design = P.design || {})[$("st").value] = [$("bg").value, $("fg").value, $("title").value]; preview();
};
$("st").oninput = () => {
  const d = styled();
  if (d) [$("bg").value, $("fg").value, $("title").value] = d;
  preview();
};
function table() {
  $("rows").replaceChildren(...P.timetable.map((row, i) => {
    const tr = document.createElement("tr");
    FIELDS.forEach((label, j) => {
      const input = document.createElement("input");
      input.value = row[j]; input.placeholder = label;
      input.oninput = () => { row[j] = input.value; preview(); };
      tr.insertCell().append(input);
    });
    const del = document.createElement("button");
    del.textContent = "×"; del.onclick = () => { P.timetable.splice(i, 1); table(); };
    tr.insertCell().append(del);
    return tr;
  }));
  preview();
}
$("add").onclick = () => { P.timetable.push(["", "", "", "", "", "", ""]); table(); };

function sounds() {
  $("sounds").replaceChildren(...Object.entries(P.sounds).map(([train, data]) => {
    const div = document.createElement("div"), audio = document.createElement("audio"), del = document.createElement("button");
    audio.controls = true; audio.src = "data:audio/ogg;base64," + data;
    del.textContent = "×"; del.onclick = () => { delete P.sounds[train]; sounds(); };
    div.append(train + " ", audio, del);
    return div;
  }));
}
$("file").onchange = () => {
  const f = $("file").files[0], train = $("train").value;
  if (!f || !/^\d{1,6}$/.test(train) || f.size > 5 * 1024 * 1024) return say("Zadajte číslo vlaku a OGG do 5 MB.");
  const reader = new FileReader();
  reader.onload = () => { P.sounds[train] = reader.result.split(",")[1]; sounds(); };
  reader.readAsDataURL(f);
};
// zvyraznenie: komentare, retazce, klucove slova, cisla
const TOKEN = /(--[^\n]*)|("(?:\\.|[^"\\\n])*"?|'(?:\\.|[^'\\\n])*'?)|\b(and|break|do|else|elseif|end|false|for|function|goto|if|in|local|nil|not|or|repeat|return|then|true|until|while)\b|\b(\d+(?:\.\d+)?)\b/g;
function highlight() {
  const code = $("lua").value, nodes = [];
  let last = 0;
  for (const m of code.matchAll(TOKEN)) {
    const span = document.createElement("span");
    span.className = m[1] ? "c" : m[2] ? "s" : m[3] ? "k" : "n";
    span.textContent = m[0];
    nodes.push(code.slice(last, m.index), span);
    last = m.index + m[0].length;
  }
  $("hl").replaceChildren(...nodes, code.slice(last) + "\n");
  try { luaparse.parse(code); $("syntax").textContent = "Syntax v poriadku."; }
  catch (e) { $("syntax").textContent = "Chyba: " + e.message; }
}
$("lua").oninput = highlight;
$("lua").onscroll = () => { $("hl").scrollTop = $("lua").scrollTop; $("hl").scrollLeft = $("lua").scrollLeft; };

function show() {
  first = null;
  $("devices").value = P.devices; $("lua").value = P.lua["main.lua"] || "";
  draw(); table(); sounds(); highlight(); rccsRefresh();
}
api("list").then(refresh).catch(() => say(""));
