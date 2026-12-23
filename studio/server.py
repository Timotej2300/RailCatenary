#!/usr/bin/env python3
"""RailCatenary Studio: ucty, projekty a export .rcproj. Iba standardna kniznica Pythonu 3.8+."""
import base64, hashlib, hmac, io, json, os, re, secrets, sqlite3, time, zipfile
from http.cookies import SimpleCookie
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

HERE = os.path.dirname(os.path.abspath(__file__))
DB = os.environ.get("RC_DB", os.path.join(HERE, "studio.db"))
MAX_BODY, MAX_PROJECTS, SESSION = 14 * 1024 * 1024, 20, 7 * 86400
SECURE = os.environ.get("RC_HTTPS") == "1"
ATTEMPTS = {}


def db():
    c = sqlite3.connect(DB, timeout=10)
    c.executescript("""create table if not exists users(name text primary key, salt blob, hash blob);
        create table if not exists sessions(token text primary key, name text, expires real);
        create table if not exists projects(owner text, name text, data text, primary key(owner,name));""")
    return c


def pw_hash(password, salt):
    return hashlib.scrypt(password.encode(), salt=salt, n=2 ** 14, r=8, p=1)


def clean(v):
    return re.sub(r"[\x00-\x1f]", " ", str(v))


def export(p):
    """Zo stavu editora vytvori ZIP; chybne udaje vyvolaju ValueError."""
    files = {}

    def table(name, rows):
        files[name + ".tsv"] = "".join("\t".join(clean(v) for v in r) + "\n" for r in rows).encode()

    masts = p.get("masts", [])
    if len(masts) > 100:
        raise ValueError("Najviac 100 stožiarov.")
    table("masts", [[int(m[0]), int(m[1]), int(m[2]) & 3] for m in masts])
    wires = [[int(v) for v in w] for w in p.get("wires", [])]
    if any(not (0 <= w[0] < len(masts) and 0 <= w[1] < len(masts) and 0 <= w[2] < 4) for w in wires):
        raise ValueError("Neplatný vodič.")
    table("wires", wires)
    table("timetable", [r[:7] for r in p.get("timetable", [])])
    table("design", [[s, d[0].lstrip("#"), d[1].lstrip("#"), d[2]] for s, d in p.get("design", {}).items()])
    table("devices", [str(line).split() for line in p.get("devices", "").splitlines() if line.strip()])
    for name, source in p.get("lua", {}).items():
        if not re.fullmatch(r"[A-Za-z0-9_-]{1,16}\.lua", name) or len(source) > 5000:
            raise ValueError("Neplatný Lua súbor: " + name)
        files["lua/" + name] = source.encode()
    for train, b64 in p.get("sounds", {}).items():
        data = base64.b64decode(b64, validate=True)
        if not re.fullmatch(r"[0-9]{1,6}", train) or data[:4] != b"OggS" or len(data) > 5 * 1024 * 1024:
            raise ValueError("Zvuk musí byť OGG do 5 MB s číslom vlaku.")
        files["sounds/%s.ogg" % train] = data
    manifest = "formatVersion=1\n" + "".join(
        "sha256.%s=%s\n" % (n, hashlib.sha256(d).hexdigest()) for n, d in files.items())
    out = io.BytesIO()
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("manifest.properties", manifest)
        for n, d in files.items():
            z.writestr(n, d)
    return out.getvalue()


class Handler(BaseHTTPRequestHandler):
    timeout = 30

    def send(self, code, body, ctype="application/json", extra=()):
        if not isinstance(body, bytes):
            body = json.dumps(body).encode()
        self.send_response(code)
        for k, v in (("Content-Type", ctype), ("Content-Length", str(len(body))),
                     ("X-Content-Type-Options", "nosniff"), ("X-Frame-Options", "DENY"),
                     ("Content-Security-Policy", "default-src 'self'; media-src data:; style-src 'self' 'unsafe-inline'")
                     ) + tuple(extra):
            self.send_header(k, v)
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        static = {"/": ("index.html", "text/html; charset=utf-8"), "/app.js": ("app.js", "text/javascript"),
                  "/luaparse.js": ("luaparse.js", "text/javascript"),
                  "/rccs.js": ("rccs.js", "text/javascript")}
        if self.path in static:
            name, ctype = static[self.path]
            with open(os.path.join(HERE, "static", name), "rb") as f:
                return self.send(200, f.read(), ctype)
        self.send(404, {"error": "Nenájdené"})

    def user(self, c):
        token = SimpleCookie(self.headers.get("Cookie", "")).get("rc")
        row = token and c.execute("select name from sessions where token=? and expires>?",
                                  (token.value, time.time())).fetchone()
        return row[0] if row else None

    def do_POST(self):
        # vlastna hlavicka brani CSRF z cudzich stranok
        if self.headers.get("X-RC") != "1":
            return self.send(403, {"error": "Zakázané"})
        c = db()
        try:
            length = int(self.headers.get("Content-Length", 0))
            if not 0 <= length <= MAX_BODY:
                return self.send(413, {"error": "Príliš veľké dáta"})
            self.route(c, json.loads(self.rfile.read(length) or b"{}"))
            c.commit()
        except (ValueError, KeyError, TypeError, IndexError, AttributeError) as e:
            self.send(400, {"error": str(e) or "Chybné dáta"})
        finally:
            c.close()

    def route(self, c, q):
        if self.path in ("/api/register", "/api/login"):
            ip, now = self.client_address[0], time.time()
            recent = [t for t in ATTEMPTS.get(ip, []) if now - t < 60]
            ATTEMPTS[ip] = recent + [now]
            if len(recent) >= 20:
                return self.send(429, {"error": "Skúste o minútu."})
            name, password = str(q["name"]), str(q["password"])
            if not re.fullmatch(r"[A-Za-z0-9_-]{3,24}", name) or not 8 <= len(password) <= 128:
                return self.send(400, {"error": "Meno 3–24 znakov, heslo aspoň 8."})
            row = c.execute("select salt,hash from users where name=?", (name,)).fetchone()
            if self.path == "/api/register":
                if row:
                    return self.send(409, {"error": "Meno je obsadené."})
                salt = secrets.token_bytes(16)
                c.execute("insert into users values(?,?,?)", (name, salt, pw_hash(password, salt)))
            elif not row or not hmac.compare_digest(row[1], pw_hash(password, row[0])):
                return self.send(401, {"error": "Nesprávne meno alebo heslo."})
            token = secrets.token_urlsafe(32)
            c.execute("insert into sessions values(?,?,?)", (token, name, time.time() + SESSION))
            c.commit()
            cookie = "rc=%s; HttpOnly; SameSite=Strict; Path=/; Max-Age=%d%s" % (
                token, SESSION, "; Secure" if SECURE else "")
            return self.send(200, {"ok": True}, extra=(("Set-Cookie", cookie),))
        user = self.user(c)
        if not user:
            return self.send(401, {"error": "Prihláste sa."})
        if self.path == "/api/list":
            return self.send(200, [r[0] for r in c.execute("select name from projects where owner=?", (user,))])
        name = str(q["name"])
        if not re.fullmatch(r"[A-Za-z0-9_-]{1,32}", name):
            return self.send(400, {"error": "Názov: písmená, čísla, _ a -."})
        row = c.execute("select data from projects where owner=? and name=?", (user, name)).fetchone()
        if self.path == "/api/save":
            data = q["data"]
            export(data)  # ulozit mozno iba exportovatelny projekt
            count = c.execute("select count(*) from projects where owner=?", (user,)).fetchone()[0]
            if not row and count >= MAX_PROJECTS:
                return self.send(400, {"error": "Limit projektov."})
            c.execute("insert or replace into projects values(?,?,?)", (user, name, json.dumps(data)))
            return self.send(200, {"ok": True})
        if not row:
            return self.send(404, {"error": "Projekt neexistuje."})
        if self.path == "/api/load":
            return self.send(200, json.loads(row[0]))
        if self.path == "/api/export":
            return self.send(200, export(json.loads(row[0])), "application/zip",
                             (("Content-Disposition", 'attachment; filename="%s.rcproj"' % name),))
        self.send(404, {"error": "Nenájdené"})


if __name__ == "__main__":
    host, port = os.environ.get("RC_HOST", "127.0.0.1"), int(os.environ.get("RC_PORT", "8080"))
    print("RailCatenary Studio: http://%s:%d" % (host, port))
    ThreadingHTTPServer((host, port), Handler).serve_forever()
