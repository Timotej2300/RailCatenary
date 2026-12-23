package sk.x4yl0n.railcatenary.core;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LoadState;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.compiler.LuaC;
import org.luaj.vm2.lib.DebugLib;
import org.luaj.vm2.lib.PackageLib;
import org.luaj.vm2.lib.StringLib;
import org.luaj.vm2.lib.TableLib;
import org.luaj.vm2.lib.VarArgFunction;
import org.luaj.vm2.lib.ZeroArgFunction;
import org.luaj.vm2.lib.jse.JseBaseLib;
import org.luaj.vm2.lib.jse.JseMathLib;

/**
 * Spusti program v izolovanom prostredi: bez io, os, package, luajava a korutin, s limitom instrukcii.
 * Pamat nie je tvrdo obmedzena (retazce), preto smie programovat iba dispecer.
 */
public final class LuaRunner {
    public static final int MAX_INSTRUCTIONS = 100000, MAX_OUTPUT = 2000, MAX_CALLS = 50;

    /** Funkcie hry dostupne programom. Vracaju text vysledku. */
    public interface Host {
        String call(String function, String[] args);
    }

    private static final String[] FUNCTIONS = { "announce", "device", "devices", "setTrain", "removeTrain", "import", "train", "untrain" };

    private static final class Timeout extends Error {
        private static final long serialVersionUID = 1L;
    }

    public static String run(String source, final Host host) {
        final StringBuilder out = new StringBuilder();
        try {
            Globals g = new Globals();
            g.load(new JseBaseLib());
            // LuaJ 3.0.1: ostatne kniznice sa zapisuju do package.loaded; global sa hned nizsie odstrani
            g.load(new PackageLib());
            g.load(new TableLib());
            g.load(new StringLib());
            g.load(new JseMathLib());
            g.load(new DebugLib());
            LuaValue sethook = g.get("debug").get("sethook");
            LoadState.install(g);
            LuaC.install(g);
            for (String name : new String[] { "dofile", "loadfile", "load", "loadstring", "require",
                "collectgarbage", "package", "getmetatable", "debug" }) {
                g.set(name, LuaValue.NIL);
            }
            g.get("string").set("dump", LuaValue.NIL);
            g.get("string").set("rep", LuaValue.NIL);
            g.set("print", new VarArgFunction() {
                @Override
                public Varargs invoke(Varargs args) {
                    for (int i = 1; i <= args.narg() && out.length() < MAX_OUTPUT; i++) {
                        String s = args.arg(i).tojstring();
                        out.append(s, 0, Math.min(s.length(), MAX_OUTPUT - out.length())).append(' ');
                    }
                    out.append('\n');
                    return LuaValue.NONE;
                }
            });
            LuaTable rc = new LuaTable();
            final int[] calls = { 0 };
            for (final String fn : FUNCTIONS) {
                rc.set(fn, new VarArgFunction() {
                    @Override
                    public Varargs invoke(Varargs args) {
                        if (++calls[0] > MAX_CALLS) throw new LuaError("prilis vela volani rc");
                        String[] a = new String[args.narg()];
                        for (int i = 0; i < a.length; i++) a[i] = args.arg(i + 1).tojstring();
                        return LuaValue.valueOf(String.valueOf(host.call(fn, a)));
                    }
                });
            }
            g.set("rc", rc);
            LuaValue chunk = g.load(source, "program");

            LuaValue stop = new ZeroArgFunction() {
                @Override
                public LuaValue call() {
                    throw new Timeout();
                }
            };
            sethook.invoke(LuaValue.varargsOf(new LuaValue[] { stop, LuaValue.EMPTYSTRING,
                LuaValue.valueOf(MAX_INSTRUCTIONS) }));
            chunk.call();
        } catch (Timeout e) {
            out.append("CHYBA: prekroceny limit instrukcii");
        } catch (LuaError e) {
            out.append("CHYBA: ").append(e.getMessage());
        } catch (StackOverflowError e) {
            out.append("CHYBA: pretecenie zasobnika");
        } catch (OutOfMemoryError e) {
            out.append("CHYBA: nedostatok pamate");
        }
        return out.length() > MAX_OUTPUT ? out.substring(0, MAX_OUTPUT) : out.toString();
    }
}
