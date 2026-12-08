# Interfaces, criaturas y estructuras del Velo

Esta revision usa Minecraft/Fabric 1.20.4, Java 17 y GeckoLib 4.4.4. El mismo JAR se instala en cliente y servidor. No se requieren dependencias adicionales.

## Interfaces

El HUD de supervivencia sustituye al sidebar de scoreboard y usa `HudRenderCallback` de Fabric API 0.97.3 para Minecraft 1.20.4. El servidor publica un snapshot limitado una vez por segundo; el cliente solo dibuja sus valores. La retirada del objetivo antiguo solo afecta a `mcextremo`, para no borrar marcadores de otros mods. Permanece visible en el chat y se oculta en otros menus, F1/F3, al desconectar o si dejan de llegar datos. El tamano se calcula de nuevo en cada frame desde el area de GUI disponible, reservando espacio inferior para la barra de acceso rapido. En ventanas estrechas o con GUI grande usa un panel compacto; el estado del evento se ajusta a dos o tres lineas. Si el chat es ancho, se coloca encima cuando hay espacio.

Se consulto [owo-lib 0.12.6 para 1.20.3–1.20.4](https://modrinth.com/mod/owo-lib/version/Her7Z3CG) y su [documentacion de componentes](https://docs.wispforest.io/owo/ui/). Es una opcion compatible para interfaces basadas en layouts. Para este panel, la API de dibujo y HUD de Fabric ya incluida permite controlar fondo, tipografia, barras y sincronizacion. No se anadieron dependencias externas.

- [HUD de supervivencia](previews/status-hud.png), capturado en un mundo de desarrollo.
- [Libro de bienvenida](previews/welcome-guide.png), abierto en la pantalla nativa de libros.

`ExtremoTheme` centraliza colores, paneles, fondos y barras. El Diario usa widgets nativos para que Tab y Enter funcionen, un area de contenido recortada y desplazamiento con rueda. Los objetivos largos se ajustan al ancho disponible y no pisan los contadores. El arbol conserva desplazamiento y zoom, y solicita confirmacion al reconfigurar. Los anuncios de combate ocupan una banda superior en lugar de oscurecer toda la pantalla.

Los limites se calculan en pixeles de GUI, no en pixeles fisicos de la ventana. Comprobar escalas de interfaz altas permite detectar los mismos problemas que una pantalla pequena.

## Capturas de interfaz

Capturas reales del cliente de desarrollo con datos de ejemplo, en escalas de GUI 2 y 3:

- [Resumen del Diario](previews/journal.png)
- [Misiones con GUI grande](previews/missions-compact.png)
- [Arbol de habilidades](previews/skill-tree.png)
- [Arbol con GUI grande](previews/skill-tree-compact.png)

## Arena grupal

La planta es un anfiteatro circular: cuatro ejes de circulacion, dos anillos, suelo de combate central despejado, ocho coberturas bajas, ocho pilonos y cuatro portales. La proporcion de las piezas depende de `eventTrial.radioArena` (60–120). Las gradas dejan libres los ejes cardinales. Los portales tienen una apertura de cinco bloques de ancho y seis de alto. Se usan bloques luminosos sin fuego para evitar dano decorativo.

La generacion permanece en el hilo del servidor y se reparte entre ticks: limpieza, suelo, decoracion y modulos NBT. Cada lote de columnas o decoracion cede despues de aproximadamente 4 ms; se coloca como maximo un modulo NBT por tick. El limite temporal es cooperativo: no puede interrumpir una llamada de Minecraft que esta cargando un chunk. Los cambios notifican al cliente mediante `Block.NOTIFY_LISTENERS`; no se ejecutan miles de actualizaciones de vecinos en cada columna.

La opcion existente `limpiarArenaAlTerminar` conserva su limpieza inmediata al terminar. El presupuesto descrito corresponde a la construccion del Event Trial. El Revive Trial conserva su generacion inmediata y usa los mismos pilonos y materiales.

## Modulos NBT editables

| Identificador | Tamano | Bloques |
|---|---|---:|
| `mcextremo:trial/processional_gate` | 11 × 10 × 5 | 174 |
| `mcextremo:trial/resonance_pylon` | 5 × 12 × 5 | 60 |
| `mcextremo:trial/broken_barricade` | 7 × 3 × 3 | 32 |

Los archivos estan en `src/main/resources/data/mcextremo/structures/trial/`. Se regeneran con `python3 tools/generate_trial_templates.py`; el resultado es determinista. No contienen entidades, cofres ni loot.

Para editar con Minecraft:

1. En un mundo de desarrollo con permisos, usa `/place template mcextremo:trial/resonance_pylon` (o el identificador de otro modulo).
2. Edita los bloques y guarda la pieza con un bloque de estructura usando el mismo identificador.
3. Copia el NBT guardado desde `generated/mcextremo/structures/trial/` del mundo a la ruta de recursos del proyecto, o a esa ruta relativa dentro de un datapack.
4. Manten la pieza dentro de 16 bloques por eje y conserva el espacio de paso de los portales. Reinicia el mundo de desarrollo para recargar la cache de plantillas y prueba las cuatro orientaciones.

Las piezas rotan alrededor de su centro, omiten las entidades de la plantilla y reciben limites de colocacion dentro de la arena. Un modulo ausente o fuera del limite cancela la construccion grupal con un mensaje y un error en el log antes de trasladar a los participantes.

Los hitos de eventos regionales se colocan solo sobre aire, usan la lista de bloques temporales existente y se retiran con el evento. La plantilla completa del anfiteatro no se pega sobre terreno normal.

## Criaturas

El Coloso incorpora coraza, hombreras, corona, espinas y un nucleo pulsante. La araña guardiana incorpora caparazon, cristal dorsal, colmillos y patas articuladas. Los huesos originales mantienen su nombre para conservar las animaciones existentes.

Las nuevas tejedoras de oleada reutilizan el rig de la guardiana a escalas menores y heredan la IA y atributos vanilla de araña y araña de cueva, incluido el veneno. Son tipos de entidad separados: las arañas normales del mundo mantienen su render vanilla. Sus loot tables delegan en las originales.

`AutoGlowingGeoLayer` obtiene las zonas emisivas de `glowsections` en los archivos `.png.mcmeta`. No se modifica el atlas PNG y no se combina con texturas animadas. El nucleo, ojos y cristales conservan brillo en zonas oscuras; esto no genera luz de bloques.

Los humanoides reciben ribetes y armadura visual completa en las ranuras vacias, con color y casco por rango. Las piezas nuevas tienen una lista vacia de atributos y probabilidad cero de drop. Las armas, atributos de equipo existente y recompensas siguen siendo responsabilidad de los managers. El Coloso y las tejedoras usan un atlas de 512 px con materiales, mascara y nucleo en paneles separados, mapeados por cara. Los ojos y el nucleo usan areas emisivas delimitadas.

## Eclipse Sangriento

La textura lunar es un atlas de 2048 x 1024 con ocho discos completos de 512 px, generados a partir del mismo arte de crateres y mares oscuros. El disco completo evita que una fase creciente o una luna nueva oculten la identidad del evento. El mundo conserva su hora y sus fases normales fuera del eclipse.

`WorldEventVisualClient` interpola la intensidad al recibir el estado del servidor. Los mixins de cliente transforman el cielo, las nubes, la niebla del aire y el lightmap ABGR para iluminar de rojo tanto el fondo como el terreno. El efecto solo se aplica en el Overworld y se restablece al terminar el evento o desconectar. Shaders externos que reemplazan el cielo o la iluminacion pueden sustituir esos pasos de renderizado.

[Captura del eclipse 2.4 en el cliente nativo](previews/blood-moon-2.4.png) y [detalle del Coloso y una criatura de oleada con luz normal](previews/trial-mobs-2.4.png). La comprobacion abre un mundo de desarrollo independiente, invoca el evento y comprueba tambien la restauracion de colores al detenerlo.

## Limites de las arenas

El suelo se prolonga hasta mas alla del muro, con una base continua de bedrock. El limite logico devuelve entidades antes de caer al vacio, conserva su salud y elimina velocidad/distancia de caida. El jugador tambien vuelve si cambia de dimension durante la prueba. El daño por caida/vacio no puede completar oleadas. El retorno del Event Trial no rellena vida ni comida. Los participantes no pueden romper ni colocar bloques, pero conservan la interaccion con los cofres de equipo.

## Validacion

- `python3 tools/verify_visual_assets.py`: formato y dimensiones NBT, coordenadas unicas, apertura de portales, jerarquia de huesos, referencias de animacion y limites de zonas emisivas.
- `./gradlew clean build`: compilacion de cliente/servidor, access widener y JAR remapeado.
- Cliente de desarrollo iniciado y pantallas capturadas con datos de ejemplo; las tres plantillas tambien se leyeron con `NbtIo` y `StructureTemplate` nativos.
- Pendiente de prueba jugando en Minecraft: Diario con objetivos largos y listas desplazables; arbol con GUI alta y baja; `event start` en radios 60 y 120; prueba de oleadas y arañas con y sin shaders.

## Documentacion consultada

- [DrawContext, Yarn 1.20.4](https://maven.fabricmc.net/docs/yarn-1.20.4+build.3/net/minecraft/client/gui/DrawContext.html): recorte, dibujo y coordenadas de GUI.
- [StructureTemplate, Yarn 1.20.4](https://maven.fabricmc.net/docs/yarn-1.20.4+build.3/net/minecraft/structure/StructureTemplate.html): colocacion nativa de plantillas NBT.
- [StructurePlacementData, Yarn 1.20.4](https://maven.fabricmc.net/docs/yarn-1.20.4+build.3/net/minecraft/structure/StructurePlacementData.html): rotacion, pivote, limites y omision de entidades.
- [Flags de Block, Yarn 1.20.4](https://maven.fabricmc.net/docs/yarn-1.20.4+build.3/net/minecraft/block/Block.html): notificaciones al colocar bloques.
- [Emissive Textures, GeckoLib 4](https://github.com/bernie-g/geckolib/wiki/Emissive-Textures-%28Geckolib4%29): capas emisivas. El formato `glowsections` se contrasto con `GeoGlowingTextureMeta` del sources JAR de GeckoLib 4.4.4 usado por el proyecto.

## Regresiones de reconexion y bienvenida

`tools/gametest` contiene un mod de pruebas excluido del JAR distribuido. Se ejecuta en un mundo de pruebas independiente:

```bash
./gradlew -I tools/gametest/regression.init.gradle runServer
```

El informe se escribe en `build/regression/results.xml`. Reproduce la desconexion de un Event Trial y un Trial voluntario, el retorno tras cerrar la prueba con estado ALIVE, la persistencia del retorno, la recuperacion sobre suelo seguro, la restauracion repetida sin perder objetos, la disponibilidad del reintento automatico, las rutas inglesas de comandos, entrega unica del libro y su aplazamiento con inventario lleno, y la serializacion del HUD.

La vista del libro tambien se abrio en cliente y sus nueve paginas se comprobaron con el ancho y alto de texto de Minecraft.

## Ajuste automatico del HUD

`StatusHudLayout` calcula posicion y escala desde las dimensiones logicas de GUI en cada frame. Usa un panel compacto por debajo de 560 px de ancho o 300 px de alto, conserva margenes y reserva 48 px para la barra inferior. La escala configurada funciona como limite preferido dentro del espacio disponible. Al abrir un chat ancho, se intenta colocar el panel encima sin sacarlo de la pantalla.

`tools/client-layout/StatusHudLayoutCheck.java` comprueba 2304 combinaciones de tamano, escala, longitud de evento y chat. Las instrucciones estan en [tools/client-layout/README.md](../tools/client-layout/README.md).

Comprobacion en cliente 1.20.4: HUD sincronizado con un servidor integrado, chat nativo abierto y capturas en areas de GUI 854×480 y 427×240. El cliente termino correctamente.

- [HUD con chat abierto](previews/status-hud-chat.png)
- [HUD compacto con GUI grande y chat](previews/status-hud-compact.png)

## Diagnostico de invocaciones

Los comandos de eventos mundiales usan `/mce event start <type> [force]`; el Trial grupal usa `/mce trial event start`. El Director valida configuracion y participantes y devuelve un motivo concreto de rechazo. `force` omite los requisitos de noche y Amenaza; la seleccion automatica mantiene esas restricciones. La inicializacion del Director se ejecuta antes de validar el comando para cargar el progreso persistido y no reiniciar una cuenta regresiva creada antes del primer tick.

El caso `EventCommandRegression` ejecuta el arbol de comandos registrado y avanza la cuenta regresiva hasta que un eclipse invocado de dia queda activo. Tambien comprueba los diez tipos de evento, errores concretos y los limites del modo forzado.
