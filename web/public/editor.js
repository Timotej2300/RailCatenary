// Editor zeleznicnej mapy (SVG). Vyuziva pomocne funkcie z app.js.
(function () {
  const M = window.MapModel, GRID = 20, NS = "http://www.w3.org/2000/svg";
  const NAMES = {select: "Výber / posun", track: "Koľaj", curve: "Zákruta", switchL: "Výhybka ľavá", switchR: "Výhybka pravá",
    switch3: "Výhybka trojcestná", crossing: "Koľajová križovatka", platform: "Nástupište", station: "Stanica", sensor: "Senzor",
    cabinet: "Senzorová skriňa", catenary: "Trakčné vedenie", power: "Napájací úsek", device: "Technické zariadenie"};
  // tvary bodovych prvkov okolo stredu
  const SHAPES = {switchL: "M-20 0H20M-8 0L14-16", switchR: "M-20 0H20M-8 0L14 16", switch3: "M-20 0H20M-8 0L14-16M-8 0L14 16",
    crossing: "M-20-12L20 12M-20 12L20-12", station: "M-14 8V-4L0-14L14-4V8z", sensor: "M-6 0a6 6 0 1012 0a6 6 0 10-12 0M0-14V-8M0 8V14",
    cabinet: "M-9-11H9V11H-9zM-4-5H4M-4 0H4", device: "M0-11L11 9H-11z"};
  const FIELDS = {name: "Názov", code: "ID / kód", station: "Kód stanice (KE)", track: "Koľaj (1V)", tracks: "Koľaje stanice (1,1V,1Z,2)",
    cabinet: "Pripojená skriňa (ID)", section: "Napájací úsek", direction: "Orientácia", rotation: "Otočenie °", bend: "Prehnutie"};
  const PROPS = {track: ["name", "station", "track"], curve: ["name", "station", "track", "bend"], platform: ["name", "station"],
    catenary: ["name", "section"], power: ["name", "section"], switchL: ["name", "code", "station", "rotation"],
    switchR: ["name", "code", "station", "rotation"], switch3: ["name", "code", "station", "rotation"], crossing: ["name", "code", "rotation"],
    station: ["name", "code", "tracks"], sensor: ["code", "station", "track", "direction", "cabinet"], cabinet: ["code", "station", "name"],
    device: ["name", "code", "section"]};

  const svg = (tag, attrs, parent) => {
    const n = document.createElementNS(NS, tag);
    for (const [k, v] of Object.entries(attrs)) n.setAttribute(k, v);
    parent?.append(n);
    return n;
  };
  let dirty = false, keys = null;
  window.addEventListener("beforeunload", e => { if (dirty) e.preventDefault(); });
  document.addEventListener("keydown", e => keys?.(e));

  window.mapEditor = async function (host, {api, canEdit, say, confirmLeave}) {
    let project = M.empty(), id = null, version = 0, history = M.history(project);
    let tool = "select", selected = null, clip = null, view = {x: -20, y: -20, w: 820}, drag = null;
    const snap = v => Math.round(v / GRID) * GRID;
    const element = () => project.elements.find(e => e.id === selected);

    // ---- horny panel
    const projects = el("select"), nameInput = el("input", "", {placeholder: "Názov projektu"}), world = el("input", "", {placeholder: "Minecraft svet / server"});
    const info = el("span", "", {className: "muted"});
    const act = (label, fn, editOnly) => el("button", label, {type: "button", onclick: attempt(fn), disabled: editOnly && !canEdit});
    const commit = () => { history.push(project); dirty = true; draw(); };
    const open = map => {
      project = {name: map.name, world: map.world, elements: map.elements};
      id = map.id || null; version = map.version || 0; history = M.history(project);
      selected = null; dirty = false; nameInput.value = project.name; world.value = project.world; draw(); properties();
    };
    async function reloadList() {
      const {maps} = await api("mapList");
      projects.replaceChildren(el("option", "Otvoriť projekt…", {value: ""}), ...maps.map(m => el("option", `${m.name} (v${m.version})`, {value: m.id})));
    }
    projects.onchange = attempt(async () => {
      if (!projects.value || !confirmLeave()) return;
      open((await api("mapLoad", {id: projects.value})).map);
    });
    nameInput.onchange = () => { project.name = nameInput.value; commit(); };
    world.onchange = () => { project.world = world.value; commit(); };
    const save = async () => {
      const {map} = await api("mapSave", {id, version, project});
      id = map.id; version = map.version; dirty = false; await reloadList(); draw(); say("Uložené, verzia " + version);
    };
    const undo = () => { project = history.undo(); dirty = true; draw(); properties(); };
    const redo = () => { project = history.redo(); dirty = true; draw(); properties(); };
    const copy = () => { const e = element(); if (e) clip = {...e}; };
    const paste = () => {
      if (!clip || !canEdit) return;
      const e = {...clip, id: M.nextId(project.elements), x: clip.x + 2 * GRID, y: clip.y + 2 * GRID};
      if (e.x2 !== undefined) { e.x2 += 2 * GRID; e.y2 += 2 * GRID; }
      if (e.code && (e.type === "sensor" || e.type === "cabinet")) e.code = M.nextCode(project.elements, e.type === "sensor" ? "SEN" : "SKR", e.station);
      project.elements.push(e); selected = e.id; clip = e; commit(); properties();
    };
    const remove = () => {
      if (!element() || !canEdit) return;
      project.elements = project.elements.filter(e => e.id !== selected); selected = null; commit(); properties();
    };
    const zoom = factor => { const w = Math.min(8000, Math.max(300, view.w * factor)); view.x += (view.w - w) / 2; view.y += (view.w - w) / 4; view.w = w; draw(); };
    const file = el("input", "", {type: "file", accept: ".json", hidden: true});
    file.onchange = attempt(async () => {
      const f = file.files[0];
      file.value = "";
      if (!f || f.size > 250000 || !confirmLeave()) return;
      open(M.clean(JSON.parse(await f.text())));
      dirty = true;
    });
    const versions = async () => {
      if (!id) return say("Najprv projekt ulož.");
      const list = (await api("mapVersions", {id})).versions;
      const wanted = prompt("Dostupné verzie: " + list.map(v => v.version).join(", ") + "\nKtorú otvoriť?");
      const found = list.find(v => v.version === Number(wanted));
      if (found) { const current = version; open(found); version = current; dirty = true; say("Staršia verzia otvorená. Uložením sa stane novou."); }
    };
    const bar = add(el("div", "", {className: "panel row"}), projects,
      act("Nový", () => confirmLeave() && open(M.empty())), nameInput, world, act("Uložiť", save, true), act("Späť", undo, true), act("Vpred", redo, true),
      act("Kopírovať", copy, true), act("Vložiť", paste, true), act("Zmazať", remove, true), act("+", () => zoom(0.8)), act("−", () => zoom(1.25)),
      act("Verzie", versions), act("Export", () => {
        const a = el("a", "", {href: URL.createObjectURL(new Blob([JSON.stringify(project, null, 1)], {type: "application/json"})), download: (project.name || "mapa") + ".rcmap.json"});
        a.click(); URL.revokeObjectURL(a.href);
      }), act("Import", () => file.click(), true), file, info);

    // ---- paleta, platno, vlastnosti
    const palette = add(el("div", "", {className: "panel palette"}), ...Object.entries(NAMES).map(([key, label]) => {
      const b = el("button", label, {type: "button", disabled: !canEdit && key !== "select", onclick: () => { tool = key; mark(); }});
      b.dataset.tool = key;
      return b;
    }));
    const canvas = svg("svg", {class: "canvas", tabindex: "0"});
    const props = el("div", "", {className: "panel props"});
    const mark = () => palette.querySelectorAll("button").forEach(b => b.classList.toggle("on", b.dataset.tool === tool));

    function shape(e, parent) {
      const g = svg("g", {class: `el ${e.type}${e.id === selected ? " sel" : ""}${e.broken ? " broken" : ""}`, "data-id": e.id}, parent);
      let label = [e.code, e.name, e.track && "k. " + e.track, e.section].filter(Boolean).join(" · "), lx, ly;
      if (M.LINES.includes(e.type)) {
        const mx = (e.x + e.x2) / 2, my = (e.y + e.y2) / 2, len = Math.hypot(e.x2 - e.x, e.y2 - e.y) || 1;
        const cx = mx - (e.y2 - e.y) / len * (e.bend || 0), cy = my + (e.x2 - e.x) / len * (e.bend || 0);
        const d = e.type === "curve" ? `M${e.x} ${e.y}Q${cx} ${cy} ${e.x2} ${e.y2}` : `M${e.x} ${e.y}L${e.x2} ${e.y2}`;
        svg("path", {d, class: "hit"}, g);
        svg("path", {d, class: "shape"}, g);
        lx = e.type === "curve" ? (mx + cx) / 2 : mx; ly = (e.type === "curve" ? (my + cy) / 2 : my) - 9;
      } else {
        const t = svg("g", {transform: `translate(${e.x} ${e.y}) rotate(${e.rotation || 0})`}, g);
        svg("circle", {r: 16, class: "hit"}, t);
        svg("path", {d: SHAPES[e.type], class: "shape"}, t);
        lx = e.x; ly = e.y + 30;
        if (e.type === "sensor" && e.direction) label += " " + e.direction;
        if (e.type === "station" && e.tracks) label += " [" + e.tracks + "]";
        const box = e.type === "sensor" && project.elements.find(c => c.type === "cabinet" && c.code === e.cabinet);
        if (box) svg("line", {x1: e.x, y1: e.y, x2: box.x, y2: box.y, class: "link"}, g);
      }
      if (label) svg("text", {x: lx, y: ly, "text-anchor": "middle"}, g).textContent = label;
    }
    function draw() {
      canvas.replaceChildren();
      canvas.setAttribute("viewBox", `${view.x} ${view.y} ${view.w} ${view.w * (canvas.clientHeight / canvas.clientWidth || 0.6)}`);
      const pattern = svg("pattern", {id: "grid", width: GRID, height: GRID, patternUnits: "userSpaceOnUse"}, svg("defs", {}, canvas));
      svg("path", {d: `M${GRID} 0H0V${GRID}`, class: "gridline"}, pattern);
      svg("rect", {x: view.x - view.w, y: view.y - view.w, width: view.w * 3, height: view.w * 3, fill: "url(#grid)"}, canvas);
      // ciary pod bodovymi prvkami
      [...project.elements].sort((a, b) => M.LINES.includes(b.type) - M.LINES.includes(a.type)).forEach(e => shape(e, canvas));
      info.textContent = `${project.elements.length} prvkov · ${id ? "verzia " + version : "neuložené"}${dirty ? " · zmeny" : ""}`;
    }
    function properties() {
      const e = element();
      if (!e) return props.replaceChildren(el("h3", "Vlastnosti"), el("p", "Nič nie je vybrané.", {className: "muted"}));
      const set = (key, value) => { if (value === "" || value === false) delete e[key]; else e[key] = value; commit(); };
      const fields = PROPS[e.type].map(key => {
        let input;
        if (key === "direction" || key === "rotation") {
          const options = key === "direction" ? ["", ...M.DIRS] : [0, 45, 90, 135, 180, 225, 270, 315];
          input = add(el("select"), ...options.map(o => el("option", String(o), {value: o})));
          input.value = e[key] ?? (key === "rotation" ? 0 : "");
        } else input = el("input", "", {value: e[key] ?? "", type: key === "bend" ? "number" : "text", step: GRID});
        input.disabled = !canEdit;
        input.onchange = () => set(key, key === "rotation" || key === "bend" ? Math.round(Number(input.value) || 0) : input.value.trim());
        return add(el("label", FIELDS[key]), input);
      });
      const broken = el("input", "", {type: "checkbox", checked: !!e.broken, disabled: !canEdit, onchange: x => set("broken", x.target.checked)});
      props.replaceChildren(el("h3", NAMES[e.type]), ...fields,
        ...(e.type === "sensor" || e.type === "cabinet" || e.type === "device" ? [add(el("label", "Nefunkčné "), broken)] : []));
    }

    const point = event => {
      const p = canvas.createSVGPoint();
      p.x = event.clientX; p.y = event.clientY;
      return p.matrixTransform(canvas.getScreenCTM().inverse());
    };
    canvas.onpointerdown = event => {
      canvas.focus();
      canvas.setPointerCapture(event.pointerId);
      const p = point(event), x = snap(p.x), y = snap(p.y);
      if (tool !== "select" && canEdit) {
        const e = {id: M.nextId(project.elements), type: tool, x, y};
        if (tool === "sensor" || tool === "cabinet") e.code = M.nextCode(project.elements, tool === "sensor" ? "SEN" : "SKR");
        if (M.LINES.includes(tool)) { e.x2 = x; e.y2 = y; if (tool === "curve") e.bend = 40; drag = {create: e}; }
        else if (M.POINTS.includes(tool)) e.rotation = 0;
        project.elements.push(e);
        selected = e.id;
        if (!drag) commit();
        properties(); draw();
        return;
      }
      const hit = document.elementFromPoint(event.clientX, event.clientY)?.closest("[data-id]");
      selected = hit ? Number(hit.dataset.id) : null;
      const e = element();
      drag = e && canEdit ? {move: e, from: p, start: {...e}} : {pan: {x: event.clientX, y: event.clientY}, start: {...view}};
      properties(); draw();
    };
    canvas.onpointermove = event => {
      if (!drag) return;
      if (drag.pan) {
        const scale = view.w / canvas.clientWidth;
        view.x = drag.start.x - (event.clientX - drag.pan.x) * scale;
        view.y = drag.start.y - (event.clientY - drag.pan.y) * scale;
      } else {
        const p = point(event);
        if (drag.create) { drag.create.x2 = snap(p.x); drag.create.y2 = snap(p.y); }
        else {
          const dx = snap(p.x - drag.from.x), dy = snap(p.y - drag.from.y), e = drag.move, s = drag.start;
          e.x = s.x + dx; e.y = s.y + dy;
          if (s.x2 !== undefined) { e.x2 = s.x2 + dx; e.y2 = s.y2 + dy; }
        }
      }
      draw();
    };
    canvas.onpointerup = () => {
      if (drag?.create) {
        const e = drag.create;
        if (e.x === e.x2 && e.y === e.y2) e.x2 += 8 * GRID; // klik bez tahania
        commit();
      } else if (drag?.move) { history.push(project); if (drag.move.x !== drag.start.x || drag.move.y !== drag.start.y) dirty = true; draw(); }
      drag = null;
    };
    canvas.addEventListener("wheel", event => { event.preventDefault(); zoom(event.deltaY > 0 ? 1.15 : 0.87); }, {passive: false});

    keys = event => {
      if (!canvas.isConnected || /INPUT|SELECT/.test(document.activeElement?.tagName)) return;
      const key = event.key.toLowerCase(), ctrl = event.ctrlKey || event.metaKey;
      const run = ctrl ? {z: undo, y: redo, c: copy, v: paste, s: attempt(save)}[key] : key === "delete" ? remove : key === "escape" ? () => { tool = "select"; mark(); } : null;
      if (run && (canEdit || key === "escape")) { event.preventDefault(); run(); }
    };

    host.replaceChildren(bar, add(el("div", "", {className: "editor"}), palette, canvas, props),
      el("p", "Návestidlá sa sem nekreslia, na tie slúži ORMS Layout Generator a SignalCraft. Mapa zatiaľ neukazuje živý stav zo hry.", {className: "muted"}));
    mark(); properties();
    await reloadList();
    draw();
    window.mapEditor.dirty = () => dirty;
    window.mapEditor.discard = () => { dirty = false; };
  };
})();
