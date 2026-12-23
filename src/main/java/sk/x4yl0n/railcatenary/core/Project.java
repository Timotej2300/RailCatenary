package sk.x4yl0n.railcatenary.core;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Nacitanie .rcproj do pamati s kontrolou nazvov, velkosti, verzie a hashov. Nic nerozbaluje na disk. */
public final class Project {
    public static final int FORMAT = 1, MAX_ENTRIES = 100;
    public static final long MAX_TOTAL = 30L * 1024 * 1024, MAX_ENTRY = AnnouncementLibrary.MAX_BYTES;
    private static final Pattern ENTRY = Pattern.compile(
        "manifest\\.properties|(masts|wires|timetable|devices|design)\\.tsv|lua/[A-Za-z0-9_-]{1,16}\\.lua|sounds/[0-9]{1,6}\\.ogg");

    private final Map<String, byte[]> entries = new LinkedHashMap<String, byte[]>();

    public static Project load(File file) throws IOException {
        Project p = new Project();
        InputStream raw = new FileInputStream(file);
        try {
            ZipInputStream zip = new ZipInputStream(raw);
            long total = 0;
            for (ZipEntry e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) {
                String name = e.getName();
                if (!ENTRY.matcher(name).matches()) throw new IOException("Nepovolena polozka: " + name);
                if (p.entries.size() >= MAX_ENTRIES || p.entries.containsKey(name)) {
                    throw new IOException("Prilis vela alebo duplicitne polozky.");
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                for (int n = zip.read(buffer); n >= 0; n = zip.read(buffer)) {
                    total += n;
                    if (total > MAX_TOTAL || out.size() + n > MAX_ENTRY) throw new IOException("Projekt je prilis velky.");
                    out.write(buffer, 0, n);
                }
                p.entries.put(name, out.toByteArray());
            }
        } finally {
            raw.close();
        }
        p.verify();
        return p;
    }

    private void verify() throws IOException {
        byte[] m = entries.get("manifest.properties");
        if (m == null) throw new IOException("Chyba manifest.");
        Properties manifest = new Properties();
        manifest.load(new java.io.ByteArrayInputStream(m));
        if (!String.valueOf(FORMAT).equals(manifest.getProperty("formatVersion"))) {
            throw new IOException("Nepodporovana verzia projektu.");
        }
        for (Map.Entry<String, byte[]> e : entries.entrySet()) {
            if (e.getKey().equals("manifest.properties")) continue;
            if (!sha256(e.getValue()).equals(manifest.getProperty("sha256." + e.getKey()))) {
                throw new IOException("Poskodena polozka: " + e.getKey());
            }
        }
        for (String key : manifest.stringPropertyNames()) {
            if (key.startsWith("sha256.") && !entries.containsKey(key.substring(7))) {
                throw new IOException("Chyba polozka: " + key.substring(7));
            }
        }
    }

    private static String sha256(byte[] data) throws IOException {
        try {
            StringBuilder b = new StringBuilder();
            for (byte x : MessageDigest.getInstance("SHA-256").digest(data)) {
                b.append(String.format("%02x", x & 255));
            }
            return b.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e.getMessage());
        }
    }

    /** Riadky tabulkoveho suboru rozdelene tabulatorom. */
    public List<String[]> table(String name) throws IOException {
        List<String[]> out = new ArrayList<String[]>();
        byte[] data = entries.get(name + ".tsv");
        if (data == null) return out;
        for (String line : new String(data, "UTF-8").split("\n")) {
            if (line.length() > 0) out.add(line.split("\t", -1));
        }
        return out;
    }

    /** Polozky priecinka (lua/ alebo sounds/), kluc bez priecinka. */
    public Map<String, byte[]> folder(String prefix) {
        Map<String, byte[]> out = new LinkedHashMap<String, byte[]>();
        for (Map.Entry<String, byte[]> e : entries.entrySet()) {
            if (e.getKey().startsWith(prefix)) out.put(e.getKey().substring(prefix.length()), e.getValue());
        }
        return out;
    }
}
