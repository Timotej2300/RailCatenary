package sk.x4yl0n.railcatenary.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** Virtualny disk pocitaca v pamati; priecinky su sucastou nazvu. */
public final class ComputerFiles {
    public static final int MAX_FILES = 32, MAX_CHARS = 5000;
    private static final Pattern PATH = Pattern.compile("([A-Za-z0-9_-]{1,16}/){0,3}[A-Za-z0-9_-]{1,16}(\\.lua)?");

    private final TreeMap<String, String> files = new TreeMap<String, String>();

    public String save(String path, String content) {
        if (path == null || !PATH.matcher(path).matches()) return "Neplatny nazov suboru.";
        if (content.length() > MAX_CHARS) return "Subor je prilis velky.";
        if (files.size() >= MAX_FILES && !files.containsKey(path)) return "Disk je plny.";
        files.put(path, content);
        return null;
    }

    public String read(String path) { return files.get(path); }

    public void delete(String path) { files.remove(path); }

    public List<String> list() { return new ArrayList<String>(files.keySet()); }

    public Map<String, String> all() { return files; }
}
