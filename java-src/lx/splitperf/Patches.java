package lx.splitperf;

import me.zed_0xff.zombie_buddy.Patch;

/**
 * Donde se engancha cada cosa. Las cuentas estan en Frames y en Light. Aca no se nombran clases del juego: se cargarian
 * mientras ZombieBuddy parcha otra, y a una clase que se carga en ese momento no le pone los parches.
 */
public final class Patches {
    private Patches() {}

    @Patch(className = "zombie.gameStates.IngameState", methodName = "renderInternal")
    public static class Frame {
        @Patch.OnEnter
        public static void onEnter() { Frames.begin(); }

        @Patch.OnExit(onThrowable = Throwable.class)
        public static void onExit() { Frames.end(); }
    }

    @Patch(className = "zombie.iso.IsoWorld", methodName = "sceneCullZombies")
    public static class Zombies {
        @Patch.OnEnter(skipOn = true)
        public static boolean onEnter() { return Frames.zombiesDone(); }
    }

    @Patch(className = "zombie.iso.IsoWorld", methodName = "sceneCullAnimals")
    public static class Animals {
        @Patch.OnEnter(skipOn = true)
        public static boolean onEnter() { return Frames.animalsDone(); }
    }

    @Patch(className = "zombie.iso.fboRenderChunk.FBORenderCell", methodName = "RenderTiles")
    public static class View {
        @Patch.OnEnter
        public static void onEnter() { Light.look(); }

        @Patch.OnExit(onThrowable = Throwable.class)
        public static void onExit() { Light.leave(); }
    }

    @Patch(className = "zombie.iso.fboRenderChunk.FBORenderCell", methodName = "performRenderTiles")
    public static class Draw {
        @Patch.OnEnter
        public static void onEnter(@Patch.Argument(0) int playerIndex) { Light.draw(playerIndex); }

        @Patch.OnExit(onThrowable = Throwable.class)
        public static void onExit() { Light.drawn(); }
    }

    @Patch(className = "zombie.iso.fboRenderChunk.FBORenderLevels", methodName = "isDirty")
    public static class Dirty {
        @Patch.OnExit
        public static void onExit(@Patch.This Object self, @Patch.Argument(0) int level, @Patch.Argument(1) float zoom, @Patch.Return(readOnly = false) boolean result) {
            result = Light.dirty(self, level, zoom, result);
        }
    }

    @Patch(className = "zombie.iso.fboRenderChunk.FBORenderLevels", methodName = "invalidateLevel")
    public static class Changed {
        @Patch.OnEnter
        public static void onEnter(@Patch.Argument(1) long flags, @Patch.Local("lxClear") boolean clear) { clear = Light.changing(flags); }

        @Patch.OnExit(onThrowable = Throwable.class)
        public static void onExit(@Patch.Local("lxClear") boolean clear) { if (clear) Light.changed(); }
    }
}
