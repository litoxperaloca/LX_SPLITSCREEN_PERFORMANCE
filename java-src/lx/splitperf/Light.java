package lx.splitperf;

import zombie.iso.IsoCamera;
import zombie.iso.IsoChunk;
import zombie.iso.fboRenderChunk.FBORenderChunk;
import zombie.iso.fboRenderChunk.FBORenderLevels;

/**
 * El juego guarda dibujado cada pedazo de mapa (8x8 casillas, dos pisos), uno por jugador, y lo rehace entero cuando algo
 * cambia ahi. Caminar, girar o llevar una linterna cambia la luz de casi todos los que se ven, varias veces por segundo, y
 * de a dos eso pasa en las dos vistas a la vez.
 *
 * Aca un pedazo al que solo le cambio la luz espera su turno: cada cuadro se rehacen unos pocos por vista y los demas
 * muestran el dibujo anterior, unas centesimas de segundo mas viejo. Lo que cambia de verdad (un objeto, una puerta, una
 * pared que se corta, un pedazo nuevo) y el pedazo donde esta parado el jugador se rehacen siempre en el momento.
 */
public final class Light {
    private Light() {}

    private static final long LIGHT = FBORenderChunk.DIRTY_LIGHTING;
    private static final int LONGEST = 6; // cuadros que puede esperar como mucho un pedazo

    public static int most = 4; // pedazos por cuadro y por vista

    static long redrawn, asked, kept; // para el medidor

    private static final int OUTSIDE = 0, LOOKING = 1, DRAWING = 2;
    private static int stage = OUTSIDE;
    private static final int[] waiting = new int[4]; // cuantos pidieron luz en el cuadro anterior, por jugador
    private static int player = 0, groups = 1, now = 0;

    static boolean sawView, sawLevels; // corrieron los parches de cada clase

    public static void look() { stage = LOOKING; sawView = true; }
    public static void leave() { stage = OUTSIDE; }

    public static void draw(int playerIndex) {
        if (stage == OUTSIDE) return;
        stage = DRAWING;
        player = playerIndex & 3;
        groups = Math.max(1, Math.min(LONGEST, (waiting[player] + most - 1) / most));
        now = 0;
    }

    public static void drawn() {
        if (stage != DRAWING) return;
        waiting[player] = now;
        stage = LOOKING;
    }

    /** El juego pregunta si hay que rehacer ese pedazo. */
    public static boolean dirty(Object self, int level, float zoom, boolean was) {
        sawLevels = true;
        if (!was || stage == OUTSIDE) return was;
        FBORenderLevels levels = (FBORenderLevels) self;
        boolean first = level == levels.getMinLevel(level); // de los dos pisos de un pedazo, el primero
        if (stage == DRAWING && first) redrawn++;
        if (!Frames.on) return true;
        if (levels.isDirty(level, ~LIGHT, zoom)) return true;
        // Antes de dibujar lo pregunta para rehacer la cuenta de que tapa a que: la luz no cambia eso.
        if (stage == LOOKING) return false;
        if (first) { now++; asked++; }
        if (groups == 1) return true;
        IsoChunk chunk = levels.getChunk();
        if (chunk.wx == Math.floorDiv((int) Math.floor(IsoCamera.frameState.camCharacterX), 8) && chunk.wy == Math.floorDiv((int) Math.floor(IsoCamera.frameState.camCharacterY), 8)) return true;
        boolean turn = Math.floorMod(chunk.wx * 5 + chunk.wy * 3 + Math.floorDiv(level, 2) + Frames.count, groups) == 0;
        if (first && !turn) { kept++; redrawn--; }
        return turn;
    }

    /**
     * Al avisar que un pedazo cambio, el juego olvida sus vidrios, cuerpos y adornos, que se dibujan aparte, porque va a
     * rehacer la lista al redibujarlo. Si espera su turno, la lista tiene que seguir: la luz no la cambia.
     */
    public static boolean changing(long flags) {
        if (!Frames.on || flags != LIGHT || !FBORenderLevels.clearCachedSquares) return false;
        FBORenderLevels.clearCachedSquares = false;
        return true;
    }

    public static void changed() { FBORenderLevels.clearCachedSquares = true; }
}
