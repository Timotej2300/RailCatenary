import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import sk.x4yl0n.railcatenary.core.*;

/** Spusta sa cez test-core.sh, bez Minecraftu a JUnit. */
public class CoreTests {
    static int count;

    static void check(boolean ok, String what) {
        count++;
        if (!ok) throw new AssertionError(what);
    }

    static String webCall(String url, String body, String cookie) throws Exception {
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url + "/api/app").openConnection();
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("Cookie", cookie);
        c.getOutputStream().write(body.getBytes("UTF-8"));
        check(c.getResponseCode() == 200, "web " + body);
        String set = c.getHeaderField("Set-Cookie");
        return set == null ? "" : set.split(";")[0];
    }

    static void write(File f, String s) throws Exception {
        FileOutputStream o = new FileOutputStream(f);
        o.write(s.getBytes("UTF-8"));
        o.close();
    }

    public static void main(String[] args) throws Exception {
        WireNetwork n = new WireNetwork();
        Wire w = new Wire(0, 5, 0, 30, 5, 0, WireType.SINGLE);
        check(n.add(w) == WireNetwork.Result.OK, "add");
        check(n.add(new Wire(30, 5, 0, 0, 5, 0, WireType.FEEDER)) == WireNetwork.Result.DUPLICATE, "dup");
        check(n.add(new Wire(0, 0, 0, 0, 0, 0, WireType.SINGLE)) == WireNetwork.Result.SAME_POINT, "same");
        check(n.add(new Wire(0, 0, 0, 17, 0, 0, WireType.JUMPER)) == WireNetwork.Result.TOO_LONG, "long");
        check(Math.abs(w.point(0.5)[1] + 0.4) < 1e-9 && w.point(1)[0] == 30, "sag");
        check(n.removeAt(30, 5, 0) == 1 && n.all().isEmpty(), "remove");

        check(new Wire(0, 0, 0, 10, 0, 0, WireType.SINGLE, 2, 0xFF0000, 99).point(0.5)[1] == -2, "custom sag");
        for (Blueprint.Type bt : Blueprint.Type.values()) {
            for (int dir = 0; dir < 4; dir++) {
                java.util.Set<String> used = new java.util.HashSet<String>();
                for (Blueprint.Piece pc : Blueprint.layout(bt, dir)) {
                    check(used.add(pc.x + "," + pc.y + "," + pc.z), "blueprint overlap");
                }
            }
        }

        final int[] shape = { 4, 2 };
        for (int right = 0; right < 4; right++) {
            for (int down = 0; down < 2; down++) {
                final int r0 = right, d0 = down;
                int[] s = Screen.size(new Screen.Cells() {
                    public boolean has(int dr, int dd) {
                        return r0 + dr >= 0 && r0 + dr < shape[0] && d0 + dd >= 0 && d0 + dd < shape[1];
                    }
                });
                check(right == 0 && down == 0 ? s != null && s[0] == 4 && s[1] == 2 : s == null, "screen");
            }
        }
        check(Arm.top(3, 30, 4)[0] == 2.5 && Arm.top(3, 30, 4)[1] == 2 && Arm.contact(0, 20, 5)[2] == 1.5, "arm");

        check(Links.resolve(Links.End.TENSIONER, Links.End.ARM, WireType.SINGLE) == WireType.TENSION, "tension");
        check(Links.resolve(Links.End.TENSIONER, Links.End.TENSIONER, WireType.SINGLE) == null, "two tensioners");
        check(Links.resolve(Links.End.ARM, Links.End.INSULATOR, WireType.TENSION) == null, "tension needs device");
        check(Links.resolve(Links.End.ARM, Links.End.ARM, WireType.DOUBLE_CONTACT) == WireType.DOUBLE_CONTACT, "main");
        int[] cfg = ArmSettings.clean(new int[] { 99, 0, 3, 1 });
        check(cfg[0] == 50 && cfg[1] == 1 && cfg.length == ArmSettings.COUNT && cfg[ArmSettings.CABLE] == 3, "arm cfg");
        check(ArmSettings.signedStagger(cfg) == -3, "mirror");

        StationSystem st = new StationSystem();
        check(StationSystem.label("Nast1").equals("N1") && StationSystem.label("kol 60").equals("K60"), "label");
        check(StationSystem.label("Nast31") == null && StationSystem.label("Kol61") == null, "label limits");
        check(st.execute(0, "station", "1", "Praha hl.n.").startsWith("Stanica"), "station");
        st.execute(0, "station", "2", "Vrsovice");
        String[] mk = { "create", "221", "CD", "EC", "3", "Zilina", "1,2", "15:02", "Loko,1.1,2.2,Rest.3" };
        check(st.execute(0, mk.clone()).startsWith("Vlak"), "create");
        check(st.execute(0, mk.clone()).contains("uz existuje"), "duplicate");
        check(st.execute(0, "create", "5", "CD", "R", "0", "Brno", "9", "10:00", "").startsWith("Chyba"), "via id");
        st.execute(0, "create", "100", "CD", "Os", "1", "Kolin", "", "06:00", "");
        check(st.rows("").isEmpty(), "board empty until added");
        st.execute(0, "board", "221");
        st.execute(0, "board", "100");
        check(st.rows("").get(0)[2].equals("100") && st.rows("").get(1)[5].equals("Praha hl.n.,Vrsovice"), "sort");
        check(st.execute(0, "assign", "221", "1", "2").startsWith("Chyba"), "needs board");
        st.addLabel("N1");
        check(!st.execute(0, "assign", "221", "1", "2").startsWith("Chyba") && st.rows("N1").size() == 1
            && st.rows("K2").size() == 1, "assign");
        st.execute(0, "delay", "221", "10");
        check(st.rows("N1").get(0)[9].equals("10"), "delay");
        st.execute(0, "delay", "221", "0");
        check(st.rows("N1").get(0)[9].equals(""), "delay cleared");
        st.execute(0, "cancel", "100");
        check(st.rows("").get(1)[2].equals("100") && st.rows("").get(1)[10].equals("Z"), "cancel last");
        st.execute(0, "depart", "221");
        check(!st.tick(59000) && st.tick(60000) && st.rows("N1").isEmpty(), "depart after minute");
        check(st.tick(300000) && st.rows("").isEmpty(), "cancel expires");
        StationSystem back = new StationSystem();
        for (String[] rec : st.save()) back.load(rec);
        check(back.summary().equals(st.summary()), "persist");
        check(StationSystem.cars("Loko,1.1.,2.2,Rest.3").get(3)[1].equals("R"), "cars");

        final WireNetwork line = new WireNetwork();
        Wire w1 = new Wire(0, 0, 0, 20, 0, 0, WireType.DOUBLE_CONTACT), w2 = new Wire(20, 0, 0, 40, 0, 0,
            WireType.DOUBLE_CONTACT), w3 = new Wire(40, 0, 0, 60, 0, 0, WireType.DOUBLE_CONTACT);
        line.add(w1);
        line.add(w2);
        line.add(w3);
        line.add(new Wire(0, 5, 0, 0, 0, 0, WireType.FEEDER)); // skrina A na zaciatku
        line.add(new Wire(40, 0, 0, 40, 5, 0, WireType.FEEDER)); // skrina B na x=40
        Faults.Cabinets boxes = new Faults.Cabinets() {
            public boolean at(int x, int y, int z) {
                return y == 5;
            }
        };
        check(Faults.cabinetsFor(line.all(), w2, boxes).size() == 2, "section between cabinets");
        java.util.Set<String> only = Faults.cabinetsFor(line.all(), w3, boxes);
        check(only.size() == 1 && only.contains("40,5,0"), "next section");
        w2.broken = Faults.BROKEN;
        check(Faults.repair(line, 20, 0, 0) == 1 && line.all().size() == 5, "half removed");
        check(Faults.repair(line, 20, 0, 0) == 0 && Faults.repair(line, 40, 0, 0) == 1 && line.all().size() == 4,
            "wire gone");
        check(Links.resolve(Links.End.CABINET, Links.End.ARM, WireType.DOUBLE_CONTACT) == WireType.FEEDER, "cab");
        check(Links.resolve(Links.End.CABINET, Links.End.INSULATOR, WireType.FEEDER) == null, "cab needs arm");
        check(Arm.sag(1.5, 10) == 0.2 && Arm.sag(1.5, 64) == 0.75, "sag");

        StationSystem zero = new StationSystem();
        check(StationSystem.label("Kol0").equals("K0") && StationSystem.label("Nast0") == null, "track zero label");
        zero.addLabel("K0");
        zero.execute(0, "create", "7", "CD", "Os", "0", "Kolin", "", "08:00", "");
        check(zero.rows("K0").isEmpty(), "unassigned not on track 0");
        check(!zero.execute(0, "assign", "7", "1", "0").startsWith("Chyba") && zero.rows("K0").size() == 1
            && zero.rows("K0").get(0)[8].equals("0"), "track zero");

        check(ArmSettings.upgrade(new int[] { 3, 3 })[0] == 30 && ArmSettings.upgrade(new int[] { 12 })[0] == 50,
            "old arm length");

        TramSystem tr = new TramSystem();
        java.util.Set<String> none = new java.util.HashSet<String>();
        tr.execute(0, "terminal", "Hlavni nadrazi", "1");
        tr.execute(0, "terminal", "Petrzalka", "2");
        tr.execute(0, "type", "7", "ANO", "ANO", "NIE", "ANO");
        check(tr.execute(0, "line", "5", "10", "3", "1", "2", "7").contains("N5"), "night prefix");
        check(tr.execute(0, "line", "1", "10", "2", "1", "9", "").startsWith("Chyba"), "bad terminal");
        tr.execute(0, "line", "1", "10", "2", "1", "2", "");
        String[] nm = TramSystem.parseName("Hlavni-Nadrazi.1.a");
        check(nm[0].equals("Hlavni Nadrazi") && nm[1].equals("1") && nm[2].equals("A"), "name");
        String first = tr.register(nm[0], "1", "A", none), second = tr.register("Most", "1", "A", none);
        check(first.length() == 3 && !first.equals(second) && tr.register(nm[0], "1", "A", none).equals(first),
            "codes");
        check(tr.execute(0, "stop", second, first, "00:20", "").startsWith("Zastavka"), "chain");
        tr.execute(0, "crmt", "1", "02:00");
        tr.exit(1000, first);
        java.util.List<String[]> atStart = tr.board(nm[0], "A", 1000);
        check(atStart.size() == 2 && atStart.get(0)[2].equals("120") && atStart.get(1)[2].equals("240"), "headway");
        check(atStart.get(0)[1].equals("Petrzalka") && tr.board("Most", "A", 1000).get(0)[2].equals("20"), "travel");
        tr.register(nm[0], "N5", "A", none);
        check(tr.board(nm[0], "A", 1000).size() == 5, "max five");
        tr.execute(1000, "incident", "1", "ANO", "2");
        check(tr.board(nm[0], "A", 1000) == null && tr.tick(121000) && tr.board(nm[0], "A", 121000) != null,
            "stop service");
        TramSystem copy2 = new TramSystem();
        for (String[] rec : tr.save()) copy2.load(rec);
        check(copy2.summary().equals(tr.summary()), "tram persist");
        check(tr.execute(0, "delterminal", "1").startsWith("Chyba"), "terminal in use");

        StationSystem web = new StationSystem();
        check(StationSystem.label("Kol3v").equals("K3V") && StationSystem.label("Nast3V") == null, "letters");
        check(web.execute(0, "track", "3V").startsWith("Kolaj"), "web track");
        web.execute(0, "create", "8", "CD", "Os", "0", "Kolin", "", "08:00", "");
        check(!web.execute(0, "assign", "8", "1", "3v").startsWith("Chyba") && web.rows("K3V").size() == 1
            && web.rows("K3V").get(0)[8].equals("3V"), "assign letters");
        check(web.execute(0, "design", "track", "led", "000000", "FFB000", "FFFFFF", "Leopoldov")
            .startsWith("Dizajn"), "design");
        check(web.execute(0, "design", "x", "led", "000000", "FFB000", "FFFFFF", "").startsWith("Chyba"), "kind");
        StationSystem web2 = new StationSystem();
        for (String[] rec : web.save()) web2.load(rec);
        check(web2.design("track")[4].equals("Leopoldov") && web2.rows("K3V").size() == 1, "web persist");
        check(WebSync.newCode().matches("RC-[A-Z2-9]{4}-[A-Z2-9]{4}"), "code format");
        String url = System.getenv("RC_WEB_URL");
        if (url != null) { // proti beziacemu web/dev.js
            String code = WebSync.newCode(), secret = WebSync.newSecret();
            java.util.List<String> none2 = new java.util.ArrayList<String>();
            check(WebSync.post(url, code, secret, web.save(), none2).isEmpty(), "first sync");
            // Owner sa prihlasi, prepoji kod a posle prikaz (iba proti cistemu web/dev.js)
            String cookie = webCall(url, "{\"action\":\"setup\",\"key\":\"dev-setup-key\",\"nickname\":\"test\","
                + "\"email\":\"t@x.sk\",\"password\":\"dlheheslo123\"}", "");
            webCall(url, "{\"action\":\"link\",\"code\":\"" + code + "\"}", cookie);
            webCall(url, "{\"action\":\"command\",\"command\":[\"delay\",\"8\",\"5\"]}", cookie);
            java.util.List<String> got = WebSync.post(url, code, secret, null, none2);
            check(got.size() == 1 && web.execute(0, got.get(0).split("\t", -1)).startsWith("Meskanie"), "roundtrip");
            boolean refused = false;
            try {
                WebSync.post(url, code, WebSync.newSecret(), null, none2);
            } catch (java.io.IOException e) {
                refused = true;
            }
            check(refused, "wrong secret");
        }

        PowerDevice q = new PowerDevice("Q1", PowerDevice.Kind.BREAKER, null);
        PowerDevice d = new PowerDevice("QS1", PowerDevice.Kind.DISCONNECTOR, q);
        check(d.close() == null && q.close() == null, "sequence");
        check(d.open() != null && d.isClosed(), "no switching under load");
        check(!q.addOutage("V1"), "outage needs open");
        q.setFault("skrat");
        check(!q.isClosed() && q.close() != null, "fault lock");
        q.clearFault();
        check(q.addOutage("V1") && q.addOutage("V2"), "outage");
        q.endOutage("V1");
        check(q.close() != null, "second outage still active");
        q.endOutage("V2");
        check(q.close() == null, "restored");

        DeviceRegistry r = new DeviceRegistry();
        check(r.execute("add", "Q1", "breaker") == null, "reg add");
        check(r.execute("add", "QS1", "disconnector", "Q1") == null, "reg add 2");
        check(r.execute("on", "QS1") == null && r.execute("on", "Q1") == null, "reg on");
        check(r.execute("off", "QS1") != null, "reg interlock");
        r.execute("fault", "QS1", "izolator");
        DeviceRegistry copy = new DeviceRegistry();
        for (String[] c : r.snapshot()) check(copy.execute(c) == null, "replay " + c[0]);
        check(copy.describe().equals(r.describe()), "same state");

        Timetable t = new Timetable();
        check(t.set("kosice", "605", "Bratislava", "14:10", "2", "", "") == null, "tt add");
        check(t.set("kosice", "8801", "Kysak", "09:05", "1", "5", "") == null, "tt add 2");
        check(t.rows("kosice").get(0)[0].equals("8801"), "tt sorted");
        check(t.set("kosice", "1", "x", "25:00", "", "", "") != null, "tt time");

        ComputerFiles f = new ComputerFiles();
        check(f.save("a/b.lua", "x=1") == null && f.save("../x", "") != null, "files");

        final StringBuilder calls = new StringBuilder();
        LuaRunner.Host host = new LuaRunner.Host() {
            public String call(String fn, String[] a) {
                calls.append(fn).append(a.length);
                return "OK";
            }
        };
        check(LuaRunner.run("print(rc.announce(12345))", host).startsWith("OK"), "lua api");
        check(calls.toString().equals("announce1"), "lua host");
        check(LuaRunner.run("while true do end", host).contains("limit"), "lua loop");
        check(LuaRunner.run("pcall(function() while true do end end) print(1)", host).contains("limit"), "lua pcall");
        check(LuaRunner.run("print(io, os, luajava, require, load, debug, coroutine, package)", host)
            .trim().equals("nil nil nil nil nil nil nil nil"), "lua sandbox");
        check(LuaRunner.run("print(('a'):rep(10))", host).contains("CHYBA"), "lua rep");
        check(LuaRunner.run("print(getmetatable)", host).trim().equals("nil"), "lua shared metatable");
        check(LuaRunner.run("print(('a'):upper())", host).trim().equals("A"), "lua string method");
        check(LuaRunner.run("x = = 1", host).contains("CHYBA"), "lua syntax");
        check(LuaRunner.run("local function f() return 1 + f() end f()", host).contains("CHYBA"), "lua recursion");

        File base = Files.createTempDirectory("rc").toFile();
        File root = new File(base, "Hlasenia");
        root.mkdir();
        AnnouncementLibrary lib = new AnnouncementLibrary(root);
        check("Pre vlak 12345 sa nenašlo zvukové hlásenie.".equals(lib.find("12345").error), "missing");
        write(new File(root, "12345.ogg"), "OggSdata");
        check(lib.find("12345").file != null, "found without restart");
        write(new File(root, "7.ogg"), "ID3 mp3");
        check(lib.find("7").file == null, "bad header");
        check(lib.find("../1").file == null, "bad number");
        write(new File(base, "secret.ogg"), "OggSdata");
        write(new File(root, "manifest.properties"), "8=../secret.ogg\n9=Osobný_9.ogg\n");
        check(lib.find("8").file == null, "traversal");
        write(new File(root, "Osobný_9.ogg"), "OggSdata");
        check(lib.find("9").file != null, "manifest utf8");
        Files.createSymbolicLink(new File(root, "10.ogg").toPath(), new File(base, "secret.ogg").toPath());
        check(lib.find("10").file == null, "symlink");
        if (args.length > 0) {
            Project pr = Project.load(new File(args[0]));
            check(pr.table("masts").size() == 2 && pr.table("timetable").get(0).length == 7, "studio export");
            check(pr.table("design").get(0)[1].equals("000000"), "studio design");
            check(pr.folder("sounds/").containsKey("605.ogg") && pr.folder("lua/").size() == 1, "studio files");
        }
        File bad = new File(base, "bad.rcproj");
        java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(new FileOutputStream(bad));
        z.putNextEntry(new java.util.zip.ZipEntry("../evil.lua"));
        z.close();
        boolean rejected = false;
        try {
            Project.load(bad);
        } catch (java.io.IOException e) {
            rejected = true;
        }
        check(rejected, "zip traversal");
        write(new File(root, "kosice_12345.ogg"), "OggSdata");
        check(lib.find("kosice", "12345").file.getName().equals("kosice_12345.ogg"), "station sound");
        check(lib.find("presov", "12345").file.getName().equals("12345.ogg"), "station fallback");
        DeviceRegistry dr = new DeviceRegistry();
        dr.execute("add", "Q9", "breaker");
        check(dr.execute("loc", "Q9", "10 64 5 usek A") == null, "loc");
        dr.execute("fault", "Q9", "skrat\tx");
        check(dr.table().split("\n")[0].split("\t", -1).length == 8, "table columns");

        check(t.design("kosice", "000000", "FFFFFF", "Test") == null && t.design("kosice", "x", "y", "") != null,
            "design");

        System.out.println("OK: " + count + " kontrol");
    }
}
