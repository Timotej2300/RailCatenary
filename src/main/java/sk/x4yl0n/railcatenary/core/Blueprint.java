package sk.x4yl0n.railcatenary.core;

import java.util.ArrayList;
import java.util.List;

/** Geometria zostav. Bloky su relativne k prvemu volnemu bloku pod stoziarom. */
public final class Blueprint {
    public enum Type { CANTILEVER, PORTAL, TENSION, ADJUSTABLE }

    public enum Part { MAST, BEAM, CONNECTOR, TENSIONER, ARM }

    public static final class Piece {
        public final int x, y, z, meta;
        public final Part part;

        Piece(int x, int y, int z, Part part, int meta) {
            this.x = x; this.y = y; this.z = z; this.part = part; this.meta = meta;
        }
    }

    private static final int[][] DIRECTIONS = { { 0, 1 }, { -1, 0 }, { 0, -1 }, { 1, 0 } };

    /** dir: 0 juh, 1 zapad, 2 sever, 3 vychod. */
    public static List<Piece> layout(Type type, int dir) {
        int[] d = DIRECTIONS[dir & 3];
        int beamMeta = d[0] != 0 ? 0 : 1;
        List<Piece> out = new ArrayList<Piece>();
        for (int y = 0; y < 6; y++) out.add(new Piece(0, y, 0, Part.MAST, 0));
        if (type == Type.CANTILEVER) {
            for (int i = 1; i <= 3; i++) out.add(at(d, i, 5, Part.BEAM, beamMeta));
            out.add(at(d, 3, 4, Part.CONNECTOR, 0));
        } else if (type == Type.PORTAL) {
            for (int y = 0; y < 6; y++) out.add(at(d, 9, y, Part.MAST, 0));
            for (int i = 1; i <= 8; i++) out.add(at(d, i, 5, Part.BEAM, beamMeta));
            out.add(at(d, 3, 4, Part.CONNECTOR, 0));
            out.add(at(d, 6, 4, Part.CONNECTOR, 0));
        } else if (type == Type.ADJUSTABLE) {
            out.add(at(d, 1, 3, Part.ARM, dir & 3));
        } else {
            out.add(at(d, 1, 5, Part.TENSIONER, 0));
        }
        return out;
    }

    private static Piece at(int[] d, int i, int y, Part part, int meta) {
        return new Piece(d[0] * i, y, d[1] * i, part, meta);
    }
}
