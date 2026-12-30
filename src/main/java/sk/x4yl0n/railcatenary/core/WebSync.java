package sk.x4yl0n.railcatenary.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

/** Komunikacia s webom: posle stav pocitaca, spat dostane prikazy (jeden na riadok, polia oddelene tabulatorom). */
public final class WebSync {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int MAX_REPLY = 64 * 1024;
    private static final SecureRandom RANDOM = new SecureRandom();

    private static String random(int length) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < length; i++) b.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        return b.toString();
    }

    public static String newCode() { return "RC-" + random(4) + "-" + random(4); }

    public static String newSecret() { return random(32); }

    /** Povolene je iba https; http len na vlastnom pocitaci pri vyvoji. */
    public static List<String> post(String base, String code, String secret, List<String[]> records,
        List<String> results) throws IOException {
        if (!base.startsWith("https://") && !base.startsWith("http://127.0.0.1")
            && !base.startsWith("http://localhost")) throw new IOException("Adresa webu musi zacinat https://");
        StringBuilder json = new StringBuilder("{\"code\":");
        quote(json, code);
        json.append(",\"secret\":");
        quote(json, secret);
        json.append(",\"records\":[");
        for (int i = 0; records != null && i < records.size(); i++) {
            json.append(i > 0 ? ",[" : "[");
            String[] r = records.get(i);
            for (int j = 0; j < r.length; j++) {
                if (j > 0) json.append(',');
                quote(json, r[j]);
            }
            json.append(']');
        }
        json.append(']');
        if (records == null) json.append(",\"unchanged\":true");
        json.append(",\"results\":[");
        for (int i = 0; i < results.size(); i++) {
            if (i > 0) json.append(',');
            quote(json, results.get(i));
        }
        json.append("]}");

        HttpURLConnection c = (HttpURLConnection) new URL(base.replaceAll("/+$", "") + "/api/sync").openConnection();
        c.setConnectTimeout(5000);
        c.setReadTimeout(5000);
        c.setInstanceFollowRedirects(false);
        c.setRequestMethod("POST");
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        c.setDoOutput(true);
        OutputStream out = c.getOutputStream();
        out.write(json.toString().getBytes("UTF-8"));
        out.close();
        if (c.getResponseCode() != 200) throw new IOException("Web odpovedal " + c.getResponseCode());
        InputStream in = c.getInputStream();
        try {
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            for (int n = in.read(buffer); n >= 0; n = in.read(buffer)) {
                if (body.size() + n > MAX_REPLY) throw new IOException("Odpoved je prilis velka.");
                body.write(buffer, 0, n);
            }
            List<String> commands = new ArrayList<String>();
            for (String line : body.toString("UTF-8").split("\n")) if (line.length() > 0) commands.add(line);
            return commands;
        } finally {
            in.close();
        }
    }

    private static void quote(StringBuilder b, String s) {
        b.append('"');
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '"' || ch == '\\') b.append('\\').append(ch);
            else if (ch < 0x20) b.append(String.format("\\u%04x", (int) ch));
            else b.append(ch);
        }
        b.append('"');
    }
}
