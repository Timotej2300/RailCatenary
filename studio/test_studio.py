import base64, json, os, sys, tempfile, threading, urllib.error, urllib.request
os.environ["RC_DB"] = os.path.join(tempfile.mkdtemp(), "t.db")
import server

server.Handler.log_message = lambda *a: None
httpd = server.ThreadingHTTPServer(("127.0.0.1", 0), server.Handler)
threading.Thread(target=httpd.serve_forever, daemon=True).start()


def post(path, body, cookie="", header="1"):
    r = urllib.request.Request("http://127.0.0.1:%d/api/%s" % (httpd.server_port, path),
                               json.dumps(body).encode(), {"X-RC": header, "Cookie": cookie})
    try:
        with urllib.request.urlopen(r) as x:
            return x.status, x.read(), x.headers.get("Set-Cookie", "").split(";")[0]
    except urllib.error.HTTPError as e:
        return e.code, e.read(), ""


def login(name):
    return post("register", {"name": name, "password": "heslo12345"})[2]


a, b = login("alica"), login("bobor")
data = {"masts": [[0, 0, 0], [20, 0, 0]], "wires": [[0, 1, 0]], "devices": "add Q1 breaker",
        "timetable": [["kosice", "605", "Bratislava", "14:10", "2", "", ""]],
        "lua": {"main.lua": "print(1)"}, "design": {"kosice": ["#000000", "#ffffff", "Košice"]},
        "sounds": {"605": base64.b64encode(b"OggSxxxx").decode()}}
assert post("save", {"name": "kosice", "data": data}, a)[0] == 200
assert post("load", {"name": "kosice"}, b)[0] == 404, "cudzi projekt"
assert post("list", {})[0] == 401
assert post("list", {}, a, header="0")[0] == 403
assert post("login", {"name": "alica", "password": "zleheslo1"})[0] == 401
assert post("save", {"name": "x", "data": {"sounds": {"1": base64.b64encode(b"MP3!").decode()}}}, a)[0] == 400
status, blob, _ = post("export", {"name": "kosice"}, a)
assert status == 200
if len(sys.argv) > 1:
    open(sys.argv[1], "wb").write(blob)
httpd.shutdown()
print("Studio OK")
