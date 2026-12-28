package sk.x4yl0n.railcatenary.core;

/** Ktore body mozno spojit a akym vodicom. */
public final class Links {
    public enum End { ARM, INSULATOR, TENSIONER, CABINET }

    /** @return pouzity typ vodica, alebo null ak spojenie nie je dovolene. */
    public static WireType resolve(End a, End b, WireType selected) {
        // skrina sa pripaja iba na konzolu, napajacim kablom
        if (a == End.CABINET || b == End.CABINET) {
            return a == End.ARM || b == End.ARM ? WireType.FEEDER : null;
        }
        boolean ta = a == End.TENSIONER, tb = b == End.TENSIONER;
        if (ta && tb) return null;
        // k napinadlu vedie vzdy napinacie lano
        if (ta || tb) return WireType.TENSION;
        return selected == WireType.TENSION ? null : selected;
    }
}
