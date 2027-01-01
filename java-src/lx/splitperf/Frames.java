package lx.splitperf;

import java.util.Locale;

import se.krka.kahlua.integration.annotations.LuaMethod;
import zombie.characters.IsoPlayer;
import zombie.core.opengl.RenderThread;

/**
 * Que esta encendido en cada cuadro, lo que se hace una sola vez aunque haya varias vistas, y el medidor.
 * Todo corre en el hilo del juego: el que arma el cuadro.
 */
public final class Frames {
    private Frames() {}

    private static volatile boolean wanted = true; // opcion de Lua
    private static volatile boolean alone = false; // tambien con un solo jugador
    private static volatile int compare = 0;       // segundos que faltan de comparar, de a tandas

    /** En este cuadro se ahorra trabajo. No cambia mientras se dibuja. */
    public static boolean on = false;
    public static int count = 0;

    private static int culledZombies = -1, culledAnimals = -1;

    /** Lo que no quedo enganchado, o nada si esta todo. Recien se sabe despues de unos cuadros de partida. */
    @LuaMethod(name = "lxsp_missing", global = true)
    public static String missing() {
        if (count < 30) return null;
        return Light.sawView && Light.sawLevels ? null : "falta" + (Light.sawView ? "" : " FBORenderCell") + (Light.sawLevels ? "" : " FBORenderLevels");
    }

    @LuaMethod(name = "lxsp_set", global = true)
    public static void set(boolean enabled, boolean withOnePlayer, int redraws) {
        wanted = enabled;
        alone = withOnePlayer;
        Light.most = Math.max(1, redraws);
    }

    /** Durante estos segundos de juego se alterna con y sin el mod, para saber cuanto ahorra en esta PC. */
    @LuaMethod(name = "lxsp_compare", global = true)
    public static void compare(int seconds) { compare = seconds; turnAt = 0; }

    public static void begin() {
        count++;
        long now = System.nanoTime();
        boolean could = wanted && (alone || IsoPlayer.numPlayers > 1);
        boolean turn = true;
        if (could && compare > 0) {
            if (turnAt == 0) turnAt = now;
            long seconds = (now - turnAt) / 1_000_000_000L;
            if (seconds >= compare) { compare = 0; } else turn = seconds / TURN % 2 == 0;
        }
        measure(now, could, turn);
        on = could && turn;
        started = now;
    }

    public static void end() { drawing += System.nanoTime() - started; }

    /** Que zombis se ven: el juego mira las vistas de todos cada vez, asi que con la primera alcanza. */
    public static boolean zombiesDone() { if (on && culledZombies == count) return true; culledZombies = count; return false; }
    public static boolean animalsDone() { if (on && culledAnimals == count) return true; culledAnimals = count; return false; }

    // ------------------------------------------------------------------ el medidor
    private static final int TURN = 20; // segundos de cada tanda
    private static final int WITH = 0, WITHOUT = 1;

    private static final class Sum { int frames, slow; long time, drawing, card, redrawn, light, kept; }
    private static final Sum[] SUMS = { new Sum(), new Sum() };
    private static long turnAt = 0, last = 0, started = 0, drawing = 0;

    private static void measure(long now, boolean could, boolean turn) {
        long took = now - last;
        last = now;
        if (could && took < 1_000_000_000L) { // una pausa o una carga no cuentan
            Sum s = SUMS[on ? WITH : WITHOUT];
            s.frames++; s.time += took; s.drawing += drawing; s.redrawn += Light.redrawn; s.light += Light.asked; s.kept += Light.kept;
            s.card += Math.max(0, RenderThread.getRenderTime() - RenderThread.getWaitTime());
            if (took > 60_000_000L) s.slow++;
        }
        drawing = 0;
        Light.redrawn = Light.asked = Light.kept = 0;
    }

    private static String line(String name, Sum s) {
        if (s.frames == 0) return name + ": sin datos";
        double n = s.frames;
        return String.format(Locale.ROOT, "%s: %.1f cuadros por segundo, %.1f ms en armar el dibujo, %.1f ms en la placa, %.1f pedazos de mapa rehechos por cuadro, %d de %d cuadros de mas de 60 ms",
            name, n * 1e9 / s.time, s.drawing / n / 1e6, s.card / n / 1e6, s.redrawn / n, s.slow, s.frames);
    }

    /** Las dos lineas del medidor, o nada si no se junto lo suficiente. */
    @LuaMethod(name = "lxsp_report", global = true)
    public static String report() {
        if (SUMS[WITH].frames + SUMS[WITHOUT].frames < 300) return null;
        String text = line("con el mod", SUMS[WITH]) + (SUMS[WITHOUT].frames > 0 ? "\n" + line("sin el mod", SUMS[WITHOUT]) : "")
            + String.format(Locale.ROOT, "\njugadores %d, cambios de luz repartidos %d de %d", IsoPlayer.numPlayers, SUMS[WITH].kept, SUMS[WITH].light);
        return text;
    }

    @LuaMethod(name = "lxsp_restart", global = true)
    public static void restart() { SUMS[WITH] = new Sum(); SUMS[WITHOUT] = new Sum(); last = 0; }
}
