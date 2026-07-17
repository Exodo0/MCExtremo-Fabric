# Changelog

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
