# LX Split-Screen Performance

Smoother split-screen for Project Zomboid Build 42. The game draws the world once per player, and keeps each piece of map already painted, one copy for each view. Walking, turning or carrying a torch changes the light of almost every piece, and the game repaints them all at once, in both views. This spreads those repaints over a few frames: the piece you stand on and anything that really changes (an object, a door, a wall being cut away) is always repainted at once. It also stops the second view from repeating what the first one already worked out. Nothing in your saved game changes and it can be turned off while playing, in Options - Mods. For the first 4 minutes of each game it alternates with and without the mod and writes both results to console.txt, so you can see what it does on your PC.

Needs [ZombieBuddy](https://steamcommunity.com/sharedfiles/filedetails/?id=3619862853). Game 42.23.

## Español

Pantalla dividida más fluida para Project Zomboid Build 42. El juego dibuja el mundo una vez por jugador y guarda ya pintado cada pedazo de mapa, uno para cada vista. Caminar, girar o llevar una linterna cambia la luz de casi todos, y el juego los repinta todos juntos en las dos vistas. Esto reparte esos repintados en unos pocos cuadros: el pedazo donde estás parado y lo que cambia de verdad (un objeto, una puerta, una pared que se corta) se repintan siempre en el momento. También evita que la segunda vista repita cuentas que ya hizo la primera. No cambia nada de tu partida y se apaga mientras jugás, en Opciones - Mods. Los primeros 4 minutos de cada partida alterna con y sin el mod y anota los dos resultados en console.txt, para ver cuánto ahorra en tu PC.

## Cómo está hecho

- `java-src/lx/splitperf/Light.java`: qué pedazos de mapa se repintan en cada cuadro.
- `java-src/lx/splitperf/Frames.java`: lo que se hace una vez por cuadro, la comparación y el medidor.
- `java-src/lx/splitperf/Patches.java`: dónde se engancha en el juego.
- `42/media/lua/client/LXSP_Options.lua`: opciones y líneas `medidor:` de `console.txt`.
