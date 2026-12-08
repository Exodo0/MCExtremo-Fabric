# Changelog

## v2.7.0 - Combate de Trials y mejoras de equipo

- El panel de estado se puede mostrar u ocultar con H, una tecla configurable.
- Zombis, esqueletos y tejedoras de Trial preparan sus ataques con poses propias.
- El Coloso anuncia carriles, arcos y círculos en el suelo antes del impacto. Las arenas ganan iluminación, decoración y efectos ambientales.
- `/mce upgrade` muestra el equipo, las probabilidades y los requisitos de cada mejora.

## v2.6.4 - Baneos limitados a servidores dedicados

- Perder las vidas en un mundo individual ya no agrega al anfitrion a la lista de baneos ni lo expulsa; permanece en modo espectador o puede completar la prueba de recuperacion.
- Las expulsiones por agotamiento de vidas o por fallar el Trial se aplican solo en servidores dedicados.
- Al abrir un mundo individual se limpia un baneo persistido por versiones anteriores de MCExtremo para que el anfitrion pueda volver a entrar.

## v2.6.3 - Menu de configuracion legible y adaptable

- Los titulos de los ajustes tienen una fila propia sobre los campos y botones para evitar superposiciones.
- Navegacion de apartados, paginas de ajustes y estado de guardado usan espacios separados; las flechas indican visualmente si estan desactivadas.
- El menu usa un selector superior de apartados cuando la ventana es estrecha y conserva los valores escritos al navegar o redimensionar.
- Las rutas de configuracion se muestran en ayudas emergentes y los mensajes presentan los saltos de linea como `\n` editable.
- Se corrige la actualizacion de valores de texto vacios tras guardarlos.
- Se comprueba la geometria del menu en 194 combinaciones de resolucion y escala de GUI.

## v2.6.2 - Correccion de memoria al abrir configuracion

- Se corrige la causa del bloqueo de `/mce config`: el listado incluia el campo estatico `instance` y recorria la misma configuracion indefinidamente.
- Menu, lista y sugerencias solo consultan campos publicos editables; las rutas estaticas y privadas se rechazan tambien al leer o cambiar valores.
- La lectura detecta referencias ciclicas para terminar sin agotar la memoria.
- Se añade una regresion con heap de 64 MiB que repite 2000 lecturas, verifica el contenido exportado y comprueba el rechazo de rutas internas y la deteccion de ciclos.

## v2.6.1 - Menor carga de render del menu

- El fondo compartido de las pantallas reduce a 48 los puntos decorativos dibujados por frame, incluso en resoluciones altas.
- El menu de configuracion reutiliza las opciones de la seccion activa en vez de reconstruir la lista durante cada frame.
- El menu pausa el mundo integrado mientras esta abierto.

## v2.6.0 - Menu visual de configuracion y mobs revelados

- `/mce config` abre un menu visual organizado por apartados; los operadores cambian valores y el servidor los valida y guarda.
- Se conservan los subcomandos `list`, `get`, `set`, `reload` y `reset` para administracion por consola.
- La barra de Tormenta de Horda conserva el nombre de su nivel de respaldo y deja de mostrar `null` antes del dia inicial configurado.
- Todos los mobs hostiles generados por eventos mundiales reciben el contorno blanco de Glowing durante el evento.
- Los zombies de Tormenta de Horda conservan el contorno mientras dure la horda y lo pierden al terminar.

## v2.5.0 - Dificultad gradual y recompensas del Trial

- Todos los enemigos, elites y jefes de Trials reciben el contorno blanco del efecto Glowing, visible a traves de paredes.
- Se suaviza el inicio: los zombies conservan atributos vanilla antes del dia de inicio configurado.
- Los mobs de Trial usan la misma curva configurable, sin el antiguo minimo forzado de dia 35.
- La dificultad progresa por dias y por el mayor nivel XP alcanzado por jugadores no creativos; el record se guarda con los datos del mundo.
- Operadores pueden ajustar con `/mce config set` el dia inicial, dias por fase, aporte de XP, tope y aumentos de vida/dano/velocidad/alcance/armadura.
- Los eventos automaticos respetan un dia minimo configurable; cooldown, intervalo de revision, probabilidad y cuenta regresiva quedan ajustables.
- Mobs normales y elites de ambos Trials pueden dejar Fragmentos de Horda; los jefes dejan una recompensa garantizada por defecto.
- Rediseño de `horde_shard.png` como cristal violeta y `life_heart.png` como reliquia roja con marco dorado.
- `/mce days` muestra el nivel de progresion y los aportes actuales de dias y experiencia.

## v2.4.0 - Luna roja y Trials protegidos

- Luna roja con crateres, relieve, mares oscuros y halo; todas las fases muestran el disco completo durante el eclipse.
- El eclipse transforma cielo, nubes, niebla y luz del terreno con transicion gradual, y restaura el ambiente al terminar o cambiar de dimension.
- Nuevos materiales de armadura, mascara, nucleo y placas para el Coloso y las tejedoras; UV por cara y ojos/nucleo emisivos.
- Las oleadas humanoides reciben armadura visual completa, ribetes por rango y particulas al aparecer.
- Ambas arenas tienen suelo continuo, base de bedrock y perimetro cerrado sobre suelo solido.
- Los jugadores y enemigos que escapan vuelven a una posicion segura sin curarse ni avanzar la oleada; se reinicia la caida y se bloquean muertes por caida/vacio durante el Trial.
- El retorno del Event Trial conserva salud y comida; romper o colocar bloques durante la prueba se impide para conservar el suelo y los accesos.
- Regresion nativa de generacion de ambas arenas y recuperacion de jugadores/enemigos sin recompensa por escapar.

## v2.3.1 - Correccion de arranque del cliente

- El mixin del Eclipse Sangriento selecciona la firma completa del render de cielo para no confundirse con el metodo auxiliar homonimo.
- La configuracion de mixins del cliente carga el refmap generado para su propio source set.

## v2.3.0 - Eclipse Sangriento y Luna Corrupta

- El Eclipse Sangriento reemplaza las fases lunares por una luna roja sincronizada desde el servidor.
- Niebla, cielo cercano y particulas toman tonos rojizos mientras dura el eclipse.
- Aparecen zombies, esqueletos, arañas, husks y creepers en mayor numero; llegan refuerzos cada minuto y los hostiles causan mas daño.
- La Luna Corrupta desgasta cada 45 segundos la armadura puesta y las herramientas/armas en ambas manos de los participantes.
- Se avisa al jugador al empezar y cuando la corrupcion consume durabilidad.

## v2.2.2 - Invocacion de eventos

- `/mce event start` muestra instrucciones cuando falta el tipo.
- `/mce event start <type> force` permite omitir horario y Amenaza para invocaciones administrativas.
- Cada rechazo indica el motivo: tipo desconocido, configuracion, evento existente, jugadores, noche, Amenaza o PvP.
- La carga del Director se completa antes de invocar para que su primer tick no sustituya una cuenta regresiva nueva y lea la Amenaza persistida.
- Los eventos desactivados se rechazan en lugar de dejar una cuenta regresiva detenida.
- `event stop` informa cuando no hay un evento que detener; `event status` incluye el horario y la activacion del sistema.
- Regresion nativa de comandos, cuenta regresiva, activacion y restricciones de eventos.

## v2.2.1 - HUD adaptable

- El HUD permanece visible al abrir el chat.
- Ajuste de escala y posicion segun ventana y escala de GUI, con panel compacto para areas pequenas.
- Reserva de espacio para la barra inferior y recolocacion sobre chats anchos cuando hay espacio.

## v2.2.0 - Bienvenida y regreso seguro

- HUD de supervivencia con fondo legible, barras y estado de evento ajustado al ancho, sincronizado desde servidor.
- Libro escrito con instrucciones, accesos a comandos y entrega unica persistente; `/mce guide` permite pedir otra copia.
- Comandos en ingles: `missions`, `event` para eventos mundiales y `trial event` para el Trial grupal. Los tipos de eventos tambien se sugieren en ingles.
- Retorno persistente antes de teletransportar a arenas, recuperacion al reconectar y busqueda de suelo seguro en el spawn.
- Recuperacion de posiciones antiguas sobre el vacio en las zonas de Trial.
- Restaurar un inventario ya recuperado conserva los objetos; las recuperaciones guardan playerdata antes de consumir marcadores.
- Prueba de regresion con servidor nativo para desconexion, persistencia, inventarios, guia, comandos y protocolo del HUD.

## v2.1.0 - El Velo

- Tema compartido para Diario, arbol de habilidades y anuncios de combate.
- Diario adaptable con navegacion por teclado, listas desplazables y textos largos sin superposiciones.
- Confirmacion para reconfigurar habilidades y mejor distribucion de detalles del arbol.
- Arena grupal con cuatro accesos, anillos de circulacion, gradas y coberturas; generacion repartida por ticks.
- Portales, pilonos y barricadas como plantillas NBT nativas, editables con bloques de estructura o datapacks.
- Nuevas siluetas y zonas emisivas para Coloso y araña guardiana; tejedoras propias para oleadas.
- Identidad visual de enemigos humanoides mediante tabardos y ribetes de armadura.
- Hitos regionales mas visibles y correccion del marcador PvP manual y orden de filas del scoreboard.
- Guia tecnica y validador de estructuras, animaciones y metadata emisiva.

## v2.0.0 - V2 Core

### Arquitectura y estabilidad
- Se reorganizaron las clases de entidades, jugadores, progresion, Trials, eventos y zombies en paquetes por dominio.
- Los comandos se separaron en modulos de jugador, progresion y administracion; `/mce` muestra ayuda ampliada y sugerencias contextuales.
- Los listeners y manejadores de red reciben las dependencias que necesitan, reduciendo el uso del singleton global.
- La carga de datos de una sesion impide que el servidor continue si el progreso persistido no puede leerse con seguridad.
- Los cambios de configuracion validan rutas y tipos, informan de fallos de guardado y restauran el valor anterior.
- Se respeta `vidas.perderEnMuerteNatural` y se aplican las opciones de activacion de inteligencia y escalado zombie.

### Scoreboard y compatibilidad
- Se retiro del scoreboard la fila de Puntos de Control y se limpian las filas residuales de versiones anteriores.
- Se mantienen intactos los datos y bloques antiguos de Puntos de Control; la mision retirada `capture_control_point` conserva su migracion.
- La distribucion sigue siendo un solo JAR para cliente y servidor en Fabric 1.20.4.

## v1.2.3 - Barra del Skill Tree

### Correcciones
- La barra de progreso del Skill Tree ocupa una fila propia debajo del resumen de puntos.
- Ya no se superpone al contador de nodos y maneja correctamente el progreso en cero.

## v1.2.2 - Render de interfaces

### Correcciones
- Journal y Skill Tree normalizan el color global del shader antes de dibujarse.
- El contenido personalizado se renderiza despues de la fase base de `Screen`, evitando una atenuacion posterior.
- Se restablece el blending estandar para mantener brillo y opacidad consistentes en Fabric y Lunar Client.

## v1.2.1 - Diario legible

### Interfaz
- El Diario de Supervivencia usa un fondo menos opaco y paneles oscuros de alto contraste.
- Se reemplazaron los colores heredados del texto por una paleta explicita y mas legible.
- Las filas, pestanas, separadores y barras de progreso tienen estados visuales mejor definidos.

## v1.2.0 - Convergencia

### Progresion y especializaciones
- Skill Tree 2.0 con 49 nodos: nucleo y seis especializaciones (Vanguardia, Furia, Cazador, Explorador, Artifice y Guardian).
- La progresion usa puntos obtenidos por hitos de supervivencia, hordas, Trials, eventos y contratos semanales.
- Los arboles antiguos se convierten de forma automatica a puntos y reciben una reconfiguracion gratuita; no se intentan mapear nodos incompatibles uno a uno.
- Cada rama incluye una habilidad activa. `K` abre el arbol y `V` usa la activa equipada.
- La pantalla conserva desplazamiento y zoom al desbloquear, muestra rutas exclusivas, puntos disponibles y activa equipada.
- Reconfiguracion con cooldown y costo de niveles configurable.

### Director de Eventos
- Nueva Amenaza persistente de 0 a 100 con cinco niveles visuales. Ganar eventos la reduce y fallar objetivos la eleva sin quitar vidas ni inventario.
- Cuatro eventos regionales: Brecha del Vacio, Asedio del Refugio, Caceria del Heraldo y Lluvia de Fragmentos.
- Eventos globales ampliados: Eclipse Sangriento, Tormenta de Horda, Luna Corrupta, Invasion Infernal y Convergencia del End.
- Hora de Caza sigue disponible como opcion PvP, desactivada por defecto.
- Escalado cooperativo de 1 a 6 jugadores con limites de mobs configurables.
- Los actores de evento quedan rastreados y regresan al area regional si se alejan.
- Las decoraciones regionales son temporales: solo se colocan sobre aire, se persisten y se limpian al completar, cancelar, reiniciar o cerrar.

### Objetivos y experiencia de usuario
- Diario de Supervivencia con `J`: resumen de vidas, dia, Amenaza, evento activo, misiones, contrato semanal y progresion del arbol.
- Pool diario ampliado a combate variado, Trials, habilidades activas y mejoras de equipo.
- Un reroll gratuito diario mediante `/mce misiones reroll`.
- Contratos semanales persistentes con recompensas de fragmentos, experiencia y un punto de habilidad.
- Mutadores deterministas para Trial normal y Event Trial con bonus de fragmentos.
- Nuevas teclas y traducciones de cliente para espanol e ingles.

### Balance y tecnica
- Bonificaciones antiguas de Cazador/Supervivencia fueron reemplazadas por pasivas coherentes con las seis especializaciones.
- Artifice reduce costos de mejora y aumenta fragmentos; Cazador entrega municion; Guardian aporta supervivencia de grupo.
- El Director se recupera de eventos interrumpidos sin dejar mobs u objetivos imposibles.
- Version de artefacto y nombre visible actualizados a `1.2.0`.

## v1.1.33-beta.2

### Compatibilidad y retiro de sistemas
- SinglePlayer y servidores integrados vuelven a estar habilitados, incluyendo mundos Survival.
- Cada mundo SinglePlayer guarda datos y skills dentro de su propio save; los servidores dedicados conservan las rutas existentes.
- El host del servidor integrado omite el handshake usando la identidad del propietario del servidor; los invitados LAN siguen siendo validados.
- Se retiro la funcionalidad ejecutable de Puntos de Control: captura, buffs, defensas, villas nuevas, comandos, scoreboard y persistencia activa.
- Las villas, bloques y entidades ya existentes no se borran automaticamente. Las entidades etiquetadas quedan como residuos visuales inertes.
- Los campos antiguos `controlPoints` y `controlPointCapture` se toleran al leer JSON, pero ya no se interpretan ni se escriben.
- Una mision antigua `capture_control_point` se elimina sin recompensa. Se preservan las demas misiones y su progreso; solo se agrega una sustituta no repetida cuando hace falta completar el cupo configurado.
- Se retiro unicamente `/mce reducedays`; `/mce days` y `/mce skipdays` permanecen disponibles.
- La carga de datos y skills ahora es transaccional y bloquea el guardado si el archivo no puede interpretarse por completo.

### Correcciones privadas de puntos de control
- Las puertas de las casas ahora se generan con sus mitades superior e inferior y conservan el suelo de entrada.
- Se eliminaron macetas dobles e invalidas que desaparecian al actualizar bloques vecinos.
- La torre, granja, jardines y edificios principales fueron redistribuidos para evitar que se sobrescriban.
- Se redujeron estructuras redundantes para mantener caminos y zonas de combate transitables.
- Los comandos `/mce puntos` permanecen desregistrados mientras el sistema sigue en revision privada.

## v1.1.33-beta.1

### Correcciones
- La Tormenta de Horda ahora respeta el limite global de zombies incluso con varios jugadores.
- Cancelar un evento mundial ya no entrega recompensas de finalizacion.
- Los cooldowns y la Tormenta de Horda se recuperan correctamente despues de reiniciar el servidor.
- Los efectos atmosfericos ahora se generan en la dimension real de cada jugador.
- Los puntos de control solo pueden generarse en el Overworld.
- Las villas interrumpidas por un reinicio reanudan su construccion automaticamente.
- El terreno de las villas se nivela, recibe cimientos y se despeja antes de construir.
- Los buffs de puntos se actualizan al capturar, perder o volver a entrar al servidor.
- Renovar una villa ya no acumula aldeanos persistentes duplicados.
- `misionesDiarias.resetAlCambioDia` ahora controla realmente el reinicio diario.
- `.codex/` queda excluido del repositorio para evitar agregar archivos extraidos por accidente.

## v1.1.32

### Mejoras
- Se mantuvo una implementacion propia para las villas de puntos de control, sin copiar codigo de mods externos ni adaptar mixins 1.20.1.
- Las villas ahora agregan portones fortificados en las cuatro entradas, techos mas completos, chimeneas, casa principal mas marcada y una zona verde interna.
- El estilo visual se acerca mas a una villa medieval fortificada sin depender de Integrated Villages, Create, Supplementaries o Moonlight.

## v1.1.31

### Mejoras
- Las villas de puntos de control ahora tienen un estilo mas medieval: edificios altos, techos escalonados de terracota, dark oak, taller, casa principal, faroles, bancas, jardineras y calles mas marcadas.
- El radio visual del asentamiento aumento para que se sienta mas como una villa fortificada.

### Correcciones
- `/mce puntos renovar <id>` ya no construye asentamientos en puntos sin dueno. Primero debe capturarse el punto.

## v1.1.30

### Mejoras
- Los comandos de `/mce` ahora autocompletan nombres de jugadores en argumentos administrativos.
- Los comandos de puntos ahora autocompletan IDs existentes, por ejemplo `/mce puntos renovar norte`.
- `/mce evento start` autocompleta tipos de evento mundial.
- `/mce pvp` autocompleta `on` y `off`.
- `/mce config get/set` autocompleta rutas de configuracion disponibles.

## v1.1.29

### Mejoras
- Los asentamientos de puntos de control ahora tienen mas contenido visual: caminos cardinales y diagonales, plaza central, mas casas, jardines, almacen, mercado, pozo, puestos de guardia, barriles, mesas de trabajo y decoracion.
- Nuevo comando admin: `/mce puntos renovar <id>` para reconstruir un asentamiento existente con el nuevo diseno.

### Correcciones
- La captura de puntos ahora se pausa si hay enemigos cerca. El jugador debe limpiar la zona antes de seguir avanzando el progreso.
- Nueva configuracion: `pausarCapturaConEnemigos` y `radioEnemigosCaptura`.

## v1.1.28

### Nuevo
- Los puntos de control ahora levantan un asentamiento al capturarse.
- La construccion del asentamiento es progresiva: murallas, caminos, casas, mercado, pozo, luces y aldeanos aparecen poco a poco con particulas y sonidos.
- Los puntos capturados ahora pueden activar eventos de defensa periodicos si el dueno esta conectado.
- Nuevo comando admin: `/mce puntos defensa <id>` para forzar una defensa de punto.
- Nuevas opciones de configuracion para defensas de puntos: activar/desactivar, frecuencia, duracion y cantidad base de mobs.

### Balance y experiencia
- Defender un punto exitosamente entrega fragmentos de mejora.
- Si un punto no se defiende durante el evento, pierde su dueno y vuelve a estar disponible.
- Los dueños offline no son castigados: el evento se pospone si el propietario no esta conectado.

## v1.1.27

### Sistemas de overworld
- Misiones diarias por jugador con progreso persistente y recompensas de fragmentos, experiencia y corazones.
- Eventos de mundo temporales: Eclipse Sangriento, Tormenta de Horda, Hora de Caza y Luna Corrupta.
- Puntos de control capturables con buffs pasivos segun la cantidad de puntos controlados.

### Bosses, trials y visuales
- Integracion de GeckoLib para bosses animados y placeholders reemplazables desde Blockbench.
- Estados sincronizados de boss desde servidor mediante DataTracker.
- Visual events centralizados para inicio de trial, hordas, cambios de fase, muerte de boss y victoria.
- Mejoras de cinematic networking y separacion cliente/servidor para evitar clases client-only en dedicated server.

### Correcciones recientes
- Limpieza de calaveras de Wither que quedaban flotando.
- Mobs mixtos en el trial normal.
- Mejoras de version handshake entre cliente y servidor.
- Fixes de bosses animados, estados duplicados y edge cases de version desconocida.
