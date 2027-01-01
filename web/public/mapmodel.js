// Model mapy: spolocny pre prehliadac aj server. Navestidla sem zamerne nepatria (ORMS / SignalCraft).
(function (root) {
  const LINES = ["track", "curve", "platform", "catenary", "power"];
  const POINTS = ["switchL", "switchR", "switch3", "crossing", "station", "sensor", "cabinet", "device"];
  const LIMIT = 1500, MAX_COORD = 5000;
  const DIRS = ["Z-V", "V-Z", "S-J", "J-S"];
  const TEXT = {name: 40, code: 20, station: 8, track: 6, cabinet: 20, section: 20, tracks: 300, direction: 3};

  const empty = name => ({name: name || "Nový projekt", world: "", elements: []});

  /** Vrati ocisteny projekt alebo vyhodi Error so slovenskym dovodom. */
  function clean(project) {
    if (!project || !Array.isArray(project.elements)) throw new Error("Chybný projekt.");
    if (project.elements.length > LIMIT) throw new Error(`Najviac ${LIMIT} prvkov.`);
    const ids = new Set(), codes = new Set();
    const coord = v => {
      if (!Number.isInteger(v) || Math.abs(v) > MAX_COORD) throw new Error("Neplatné súradnice.");
      return v;
    };
    const elements = project.elements.map(e => {
      const line = LINES.includes(e.type);
      if (!line && !POINTS.includes(e.type)) throw new Error("Nepodporovaný prvok: " + e.type);
      if (!Number.isInteger(e.id) || e.id < 1 || ids.has(e.id)) throw new Error("Duplicitné ID prvku.");
      ids.add(e.id);
      const out = {id: e.id, type: e.type, x: coord(e.x), y: coord(e.y)};
      if (line) { out.x2 = coord(e.x2); out.y2 = coord(e.y2); }
      if (e.type === "curve") out.bend = coord(e.bend || 0);
      if (!line) out.rotation = [0, 45, 90, 135, 180, 225, 270, 315].includes(e.rotation) ? e.rotation : 0;
      for (const [key, max] of Object.entries(TEXT)) {
        if (typeof e[key] === "string" && e[key]) out[key] = e[key].replace(/[\x00-\x1f]/g, " ").slice(0, max);
      }
      if (e.broken) out.broken = true;
      if (out.direction && !DIRS.includes(out.direction)) delete out.direction;
      if ((e.type === "sensor" || e.type === "cabinet") && out.code) {
        if (codes.has(out.code)) throw new Error("Duplicitné ID: " + out.code);
        codes.add(out.code);
      }
      return out;
    });
    return {name: String(project.name || "").slice(0, 40) || "Projekt", world: String(project.world || "").slice(0, 40), elements};
  }

  const nextId = elements => elements.reduce((max, e) => Math.max(max, e.id), 0) + 1;

  /** SEN-KE-001: prvy volny kod s danym prefixom. */
  function nextCode(elements, prefix, area) {
    const used = new Set(elements.map(e => e.code));
    for (let n = 1; ; n++) {
      const code = `${prefix}-${area || "XX"}-${String(n).padStart(3, "0")}`;
      if (!used.has(code)) return code;
    }
  }

  /** Undo / redo nad zoznamom snimok. */
  function history(initial) {
    let past = [], future = [], current = JSON.stringify(initial);
    return {
      push(state) {
        const next = JSON.stringify(state);
        if (next === current) return;
        past.push(current); if (past.length > 100) past.shift();
        current = next; future = [];
      },
      undo() { if (past.length) { future.push(current); current = past.pop(); } return JSON.parse(current); },
      redo() { if (future.length) { past.push(current); current = future.pop(); } return JSON.parse(current); },
    };
  }

  const api = {LINES, POINTS, DIRS, empty, clean, nextId, nextCode, history};
  if (typeof module !== "undefined") module.exports = api; else root.MapModel = api;
})(this);
