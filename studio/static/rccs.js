// Nahlad pracoviska RCCS: rovnake pravidla blokovania ako v mode, iba na vyskusanie (neuklada polohy).
function rccsModel(text) {
  const devices = new Map();
  for (const line of text.split("\n")) {
    const [op, id, kind, guard] = line.trim().split(/\s+/);
    if (op !== "add" || !/^[A-Za-z0-9_-]{1,16}$/.test(id || "") || devices.has(id)) continue;
    if (kind === "breaker") devices.set(id, {id, guard: null, closed: false});
    else if (kind === "disconnector" && devices.has(guard) && !devices.get(guard).guard) devices.set(id, {id, guard, closed: false});
  }
  return devices;
}
function rccsToggle(devices, id) {
  const d = devices.get(id);
  if (d.guard && devices.get(d.guard).closed) return id + ": najprv vypnite " + d.guard;
  d.closed = !d.closed;
  return "";
}
if (typeof module !== "undefined") module.exports = {rccsModel, rccsToggle};
else {
  const box = document.getElementById("preview"), source = document.getElementById("devices");
  let model = new Map();
  const button = d => {
    const b = document.createElement("button");
    b.textContent = d.id + (d.closed ? " ZAP" : " VYP");
    b.style.cssText = "display:block;color:#fff;background:" + (d.closed ? "#c33" : "#2a7") + (d.guard ? "" : ";font-weight:bold");
    b.onclick = () => { document.getElementById("msg").textContent = rccsToggle(model, d.id); render(); };
    return b;
  };
  function render() {
    const all = [...model.values()];
    box.replaceChildren(...all.filter(d => !d.guard).map(q => {
      const column = document.createElement("div");
      column.append(button(q), ...all.filter(d => d.guard === q.id).map(button));
      return column;
    }));
  }
  window.rccsRefresh = () => { model = rccsModel(source.value); render(); };
  source.addEventListener("input", window.rccsRefresh);
}
