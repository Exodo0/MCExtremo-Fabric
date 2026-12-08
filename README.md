# MCExtremo Fabric

Guia oficial de MCExtremo `v2.7.0` para Minecraft `1.20.4`.

MCExtremo transforma Survival en una experiencia cooperativa de dificultad progresiva: vidas limitadas, zombies inteligentes, hordas, eventos mundiales, Trials, jefes animados, misiones y un arbol de especializaciones persistente.

## Indice

- [Requisitos](#requisitos)
- [Instalacion](#instalacion)
- [Primeros pasos](#primeros-pasos)
- [Arquitectura](#arquitectura)
- [Controles](#controles)
- [Comandos](#comandos)
- [Sistema de vidas](#sistema-de-vidas)
- [Zombies y hordas](#zombies-y-hordas)
- [Recompensas y mejoras](#recompensas-y-mejoras)
- [Skill Tree 2.0](#skill-tree-20)
- [Misiones y contratos](#misiones-y-contratos)
- [Trial de revive](#trial-de-revive)
- [Event Trial grupal](#event-trial-grupal)
- [Trial de la Fortaleza](#trial-de-la-fortaleza)
- [Director de eventos](#director-de-eventos)
- [Configuracion](#configuracion)
- [Persistencia](#persistencia)
- [Administracion y balance](#administracion-y-balance)
- [Compilacion](#compilacion)
- [Problemas comunes](#problemas-comunes)

## Requisitos

| Componente | Version |
|---|---:|
| Minecraft | 1.20.4 |
| Java | 17 |
| Fabric Loader | 0.15.9 o superior compatible |
| Fabric API | 0.97.3+1.20.4 |
| Cloth Config | 13.0.121 |
| GeckoLib | 4.4.4 o superior para 1.20.4 |
| Satin | 1.16.0, incluido dentro del JAR para el postprocesado del cliente |
| YetAnotherConfigLib (YACL) | Opcional en el cliente, para abrir las preferencias visuales con `P` |

El mod debe estar instalado en ambos lados:

- Servidor dedicado Fabric o Arclight: obligatorio.
- Cliente de cada jugador: obligatorio.
- SinglePlayer: compatible; el servidor integrado ejecuta toda la logica autoritativa.
- LAN: el host integrado funciona localmente y los invitados deben instalar exactamente la misma version.

## Arquitectura

La guia de [interfaces, criaturas y estructuras](docs/VISUALS.md) explica el estilo visual, las plantillas NBT editables y su validacion.

MCExtremo se distribuye como un solo JAR Fabric para Minecraft `1.20.4` y Java `17`. El cliente y el servidor usan el mismo artefacto: las reglas del mundo, persistencia, vidas, progresion, Trials y comandos se ejecutan en el servidor; las pantallas, modelos y renderizado viven en el source set cliente.

El codigo se organiza por dominios para mantener juntas las responsabilidades relacionadas:

| Paquete | Responsabilidad |
|---|---|
| `command` | Registro y acciones de comandos para jugadores, progresion y administracion |
| `content` | Entidades, jefes e items registrados |
| `data` | Persistencia de perfiles y estado del mundo |
| `event.world` | Director de eventos mundiales |
| `player` | Vidas, PvP, scoreboard y eventos del jugador |
| `progression` | Habilidades, misiones, recompensas y mejoras |
| `trial` | Trials de revive y grupales, sus arenas y efectos visuales |
| `zombie` | Escalado, hordas e inteligencia de zombies |
| `util` | Utilidades compartidas |

La ayuda se consulta con `/mce`; el resto de comandos conserva sus nombres y argumentos. Las sugerencias de jugadores, estados PvP, eventos y rutas de configuracion se generan desde el estado actual del servidor.

Servidor y cliente deben usar el mismo JAR. El handshake distingue entre cliente desactualizado, servidor desactualizado y version desconocida.

## Instalacion

### Servidor

1. Instala Fabric Loader o Arclight para Minecraft 1.20.4.
2. Coloca Fabric API, Cloth Config, GeckoLib y MCExtremo en `mods/`.
3. Inicia el servidor con Java 17.
4. Detenlo despues del primer arranque para revisar `config/mcextremo.json`.
5. Reinicia y comprueba `/mce status` y `/mce days`.

### Cliente

1. Instala Fabric 1.20.4 y las mismas dependencias. Satin ya viene dentro del JAR de MCExtremo.
2. Coloca el mismo JAR de MCExtremo en la carpeta `mods/` del perfil.
3. Elimina JARs antiguos para evitar IDs duplicados o un handshake incorrecto.
4. Instala YACL en el cliente si quieres abrir el panel local de preferencias con `P`.
5. Configura las teclas `K`, `V`, `J`, `H` y `P` desde Controles.

### SinglePlayer

Instala el mod y dependencias en el cliente. Cada mundo guarda su progreso por separado dentro de su propia carpeta de save. Survival no esta bloqueado y el propietario local no es expulsado por el handshake.

## Primeros pasos

1. Usa `/mce status` para revisar vidas, dia, PvP y sistemas activos.
2. Abre el Diario con `J`; resume misiones, Amenaza y progresion.
3. Abre el Skill Tree con `K` e invierte los tres puntos iniciales.
4. Completa misiones y hordas para conseguir Fragmentos de Horda.
5. Usa `/mce upgrade` y selecciona el equipo que quieras mejorar.
6. Consume Corazones de Vida con clic derecho para aumentar la vida maxima permanente.
7. Usa `/mce trial` si necesitas recuperar una vida y el Trial voluntario esta disponible.

El ciclo principal es sobrevivir al paso de los dias, completar objetivos, mejorar equipo y prepararse para Trials y eventos de mayor Amenaza.

## Controles

| Tecla predeterminada | Accion |
|---|---|
| `K` | Abrir Skill Tree 2.0 |
| `V` | Usar la habilidad activa equipada |
| `J` | Abrir Diario de Supervivencia |
| `H` | Mostrar u ocultar el HUD de MCExtremo |
| `P` | Abrir preferencias visuales locales (requiere YACL opcional) |

Los controles son configurables. El servidor valida desbloqueos, cooldowns, misiones, recompensas y activaciones. Las preferencias de `P` se guardan en `config/mcextremo-client.json` y nunca se envian al servidor. Permiten activar o ajustar la intensidad del filtro rojo de la Blood Moon y reducir movimiento. Si no instalas YACL, el mod conserva los valores predeterminados y el resto de MCExtremo sigue funcionando.

## Guia de bienvenida y HUD

En su primera entrada despues de instalar esta revision, cada jugador recibe una guia escrita de nueve paginas. La entrega queda registrada y no se repite al reconectar. Si esta en un Trial o su inventario esta lleno, se aplaza hasta que termine la prueba o haya espacio. `/mce guide` entrega otra copia cuando se solicita.

Pulsa **H** para mostrar u ocultar el panel. Puedes cambiar la tecla en **Controles → MCExtremo**.

El panel de supervivencia se dibuja como HUD en el cliente y recibe vidas, PvP, temporizador, dia, Amenaza y evento desde el servidor una vez por segundo. `scoreboard.activado` y `scoreboard.titulo` siguen controlando su disponibilidad y titulo. En la configuracion local del cliente, `scoreboard.hudScale` ajusta la escala (0.6–1.5) y `scoreboard.hudOpacity` el fondo (0.65–1). Permanece visible al abrir el chat; se oculta con F1, F3 y otras pantallas. Se adapta al tamano de ventana y a la escala de GUI, con una distribucion compacta en areas pequenas.

Las rutas estan en ingles: `/mce missions`, `/mce event start <type> [force]` para eventos mundiales y `/mce trial event start` para la prueba grupal. Los tipos se sugieren en ingles: `void_breach`, `refuge_siege`, `herald_hunt`, `shard_rain`, `blood_eclipse`, `horde_storm`, `corrupt_moon`, `infernal_invasion`, `end_convergence` y `hunting_hour`.

## Comandos

Todos los comandos estan bajo `/mce`. El alias historico `/mcextremo` no se registra.

### Jugadores

| Comando | Uso |
|---|---|
| `/mce` | Mostrar ayuda resumida |
| `/mce guide` | Recibir otra copia de la guia escrita |
| `/mce lives [player]` | Consultar vidas propias o de un jugador conocido |
| `/mce status` | Ver estado completo personal y del mundo |
| `/mce hearts` | Consultar corazones permanentes |
| `/mce days` | Ver dia, nivel progresivo, XP registrado y siguiente fase |
| `/mce journal` | Abrir Diario de Supervivencia |
| `/mce missions` | Mostrar misiones diarias y contrato semanal en chat |
| `/mce missions reroll` | Reemplazar una mision incompleta; una vez por dia |
| `/mce skills` | Abrir Skill Tree 2.0 |
| `/mce skills info` | Listar nodos, puntos y habilidades desbloqueadas |
| `/mce upgrade` | Abrir el menú de mejoras y elegir equipo |
| `/mce trial` | Iniciar Trial voluntario para recuperar una vida |
| `/mce trial dungeon` | Entrar al Trial individual de la Fortaleza del Velo |
| `/mce trial dungeon leave` | Abandonar el Trial y volver al punto de entrada |
| `/mce trial dungeon status` | Consultar tu sala y estado actual |

### Administradores

Requieren nivel de permiso 2.

| Comando | Uso |
|---|---|
| `/mce setlives <player> <amount>` | Establecer vidas, permitiendo cero |
| `/mce addlives <player> <amount>` | Agregar vidas |
| `/mce revive <player>` | Revivir, desbanear y restaurar al jugador |
| `/mce status <player>` | Ver estado persistido de otro jugador |
| `/mce hearts <player>` | Consultar corazones de otro jugador |
| `/mce dead` | Listar jugadores eliminados |
| `/mce trial start <player>` | Forzar un Trial individual |
| `/mce trial event start` | Iniciar Event Trial grupal |
| `/mce trial event stop` | Detener Event Trial grupal |
| `/mce trial event status` | Consultar Event Trial grupal |
| `/mce trial dungeon set` | Guardar dimension y ubicacion base de la Fortaleza |
| `/mce event start <type> [force]` | Iniciar un evento; `force` omite horario y Amenaza |
| `/mce event stop` | Detener el evento mundial actual |
| `/mce event status` | Ver Director, objetivo y Amenaza |
| `/mce skipdays <amount>` | Avanzar dias artificialmente |
| `/mce skills reset <player>` | Reiniciar el arbol de un jugador |
| `/mce pvp <on|off>` | Forzar estado PvP |
| `/mce scoreboard` | Refrescar scoreboard |
| `/mce reload` | Recargar configuracion |
| `/mce update` | Consultar el ultimo GitHub Release |
| `/mce spawnzombie` | Crear zombie de prueba con IA del dia actual |
| `/mce zombieinfo` | Inspeccionar zombies cercanos |
| `/mce revivearena set` | Guardar posicion base de Revive Trial |
| `/mce revivearena test` | Probar la arena configurada |
| `/mce config` | Abrir el menu visual de configuracion |
| `/mce config list` | Listar rutas configurables |
| `/mce config get <path>` | Leer un valor |
| `/mce config set <path> <value>` | Cambiar un valor |
| `/mce config reload` | Recargar config desde disco |
| `/mce config reset` | Restaurar valores predeterminados |

Ejemplos de balance para operadores:

```text
/mce config set dificultad.diaInicio 4
/mce config set dificultad.diasPorNivel 16
/mce config set dificultad.nivelesXpPorNivel 30
/mce config set eventosMundo.diaMinimoAutomatico 7
/mce config set eventosMundo.cooldownEntreEventosMinutos 90
/mce config set eventosMundo.checkCadaMinutos 20
/mce config set eventosMundo.probabilidadEvento 0.35
```

`/mce reducedays` fue retirado. `/mce days` y `/mce skipdays` permanecen disponibles.

### Invocar eventos manualmente

```text
/mce event start blood_eclipse force
/mce event start void_breach
/mce event status
/mce event stop
```

`start` requiere el tipo; Tab muestra los nombres disponibles. Los eclipses y lunas corruptas requieren noche, `infernal_invasion` requiere Amenaza 25 y `end_convergence` requiere 45. Agregar `force` permite al administrador omitir esos requisitos de horario y progresion. Respeta la activacion global, la activacion de cada tipo, la existencia de jugadores disponibles y el PvP requerido por `hunting_hour`.

Si se rechaza una invocacion, el comando indica el motivo y una accion para resolverlo. No se acepta un numero despues del tipo: usa `force` o termina el comando ahi. Para la arena grupal usa `/mce trial event start`.

## Sistema de vidas

- Cada jugador comienza con 3 vidas por defecto.
- Una muerte natural consume una vida si `vidas.perderEnMuerteNatural=true`.
- Al llegar a cero comienza el Trial de revive cuando esta habilitado.
- El Trial automatico tiene dos intentos predeterminados.
- Si el jugador agota sus intentos puede quedar eliminado y baneado.
- Un administrador puede restaurarlo con `/mce revive <player>`.
- El revive cancela cualquier Trial activo, limpia sus mobs, restaura inventario y devuelve al jugador a Survival.
- PvP y Trials aplican sus propias transiciones de gamemode; no son bloqueos generales de SinglePlayer.

Las vidas representan intentos de supervivencia. Los Corazones de Vida aumentan salud maxima, pero no sustituyen vidas perdidas.

## Zombies y hordas

### Dificultad progresiva

La presion empieza en el dia 4 por defecto. Sube un nivel cada 16 dias y tambien por la experiencia: cada 30 niveles XP del mayor nivel alcanzado por un jugador no creativo agrega un nivel, hasta el limite configurado. Estos aportes se suman y el record de XP se conserva en los datos del mundo.

Antes del inicio, los zombies mantienen sus atributos vanilla. Cada nivel aumenta gradualmente su vida, dano, velocidad, alcance y armadura; las fases tambien habilitan coordinacion y habilidades de IA. `/mce days` muestra el dia, la fase, los aportes por dias/XP y el siguiente umbral.

El staff configura el inicio, ritmo, peso del XP, limite y aumentos con `dificultad.*` en `/mce config set`. `zombies.romperBloques.diaInicio`, `zombies.construirBloques.diaInicio` y `zombies.horda.diaInicio` siguen actuando como requisitos minimos para esas capacidades.

### IA

- Abre y rompe puertas segun configuracion.
- Coordina zombies cercanos y comparte objetivos.
- Comprueba linea de vision antes de romper bloques.
- Construye escalones cuando el objetivo esta elevado.
- Detecta atascos, cambia posicion de construccion y aplica cooldown al fallar.
- Respeta limites de altura, soporte y distancia.
- No destruye contenedores salvo que se habilite expresamente.

### Hordas

Una horda puede comenzar cuando un zombie detecta a un jugador elegible. No se inicia si el jugador esta dentro de Revive Trial o Event Trial.

- Escala entre mini, normal, grande, masiva y extrema.
- Los mobs se rastrean por UUID y reciben objetivo inmediato.
- Los que se alejan demasiado se reposicionan cerca del combate.
- El ultimo enemigo vivo recibe Glowing para evitar busquedas largas.
- El timeout entrega recompensa parcial en lugar de dejar la horda sin cierre.
- Existe limite global y cooldown individual para proteger rendimiento.

## Recompensas y mejoras

### Fragmento de Horda

Se obtiene de hordas, misiones, contratos, eventos y Trials. Los enemigos de Trials tambien pueden dejar fragmentos fisicos: mobs normales tienen 15% de probabilidad de soltar 1; elites, 50% de soltar 1-2; el jefe, 100% de soltar 8. El staff puede cambiar probabilidades y cantidades en `trialDrops.*`. Si una recompensa directa no cabe en el inventario, cae junto al jugador.

Abre `/mce upgrade`, elige una pieza y revisa las probabilidades de cada categoría antes de confirmar. Cada compra aplica un encantamiento compatible o sube su nivel en uno.

| Categoría | Coste base | Requisitos |
|---|---:|---|
| Básica | 4 fragmentos | Disponible desde el inicio |
| Avanzada | 12 fragmentos | Día 7 del mundo |
| Máxima | 24 fragmentos | Día 14 y una victoria personal en un Trial |

El staff puede ajustar los umbrales y costes en `mejoras.*`. Artífice conserva sus descuentos y su bonificación de Irrompibilidad básica.

### Corazon de Vida

- Se consume con clic derecho.
- Otorga 2 puntos de salud, equivalentes a un corazon visual, por defecto.
- Cura al jugador al maximo al consumirse.
- Limite predeterminado: 10 corazones permanentes por jugador.
- Puede aparecer como recompensa de horda, mision o Event Trial.

## Skill Tree 2.0

El arbol contiene 49 nodos: raiz, seis nodos de nucleo y seis especializaciones. El limite predeterminado es 28 puntos, por lo que no es posible adquirir todo.

### Obtencion de puntos

- 3 puntos iniciales al crear o migrar el perfil.
- 1 punto por completar por primera vez cada tier de horda.
- 2 puntos por la primera victoria de Revive Trial.
- 3 puntos por la primera victoria de Event Trial.
- 1 punto por cada tipo de evento mundial superado por primera vez.
- 1 punto al alcanzar 3, 7, 14, 30 y 60 dias personales sobrevividos.
- 1 punto por completar cada contrato semanal.

Los hitos son persistentes y no se pueden cobrar repetidamente.

### Especializaciones

| Rama | Rol | Habilidad activa |
|---|---|---|
| Vanguardia | Vida, armadura, provocacion y resistencia | Baluarte: resistencia y provocacion durante 8 s |
| Furia | Dano, velocidad de ataque y recuperacion por bajas | Frenesi: fuerza y velocidad durante 10 s a cambio de hambre |
| Cazador | Municion, hordas, marcas y objetivos prioritarios | Marcar Presa: aumenta el dano grupal contra un objetivo |
| Explorador | Movilidad, caidas y limpieza de controles | Paso Espectral: impulso dirigido y proteccion de caida |
| Artifice | Fragmentos, mejoras y durabilidad | Sobrecarga: prisa y velocidad de ataque durante 12 s |
| Guardian | Soporte, curacion, absorcion y rescate | Reagrupar: regeneracion y absorcion para aliados cercanos |

Los caminos intermedios incluyen elecciones exclusivas. Al desbloquear una activa, haz clic en ella para equiparla y usa `V` para activarla.

### Reconfiguracion

- `X` dentro del arbol solicita reconfiguracion.
- La primera migracion antigua puede recibir un respec gratuito.
- Despues cuesta 15 niveles y tiene cooldown de 30 minutos por defecto.
- Devuelve los puntos invertidos sin repetir recompensas de hitos.

## Misiones y contratos

Cada dia se asignan tres misiones deterministas sin repetir. El reroll gratuito sustituye la primera mision incompleta y solo puede usarse una vez al dia.

El pool incluye:

- Eliminar zombies, esqueletos, aranas o cualquier hostil.
- Sobrevivir o completar hordas.
- Conseguir fragmentos.
- Jugar 30 minutos online.
- Sobrevivir el dia sin morir.
- Conseguir una baja PvP cuando PvP esta activo.
- Superar evento mundial o Trial.
- Usar la habilidad activa.
- Mejorar equipo.

La mision PvP no se asigna en SinglePlayer integrado con un solo jugador.

Recompensas diarias: entre 5 y 20 fragmentos segun objetivo, con posibilidades adicionales de Corazon de Vida o botellas de experiencia.

### Contratos semanales

| Contrato | Objetivo |
|---|---|
| Rompehordas | Completar 5 hordas |
| Veterano de eventos | Superar 3 eventos mundiales |
| Exterminador | Derrotar 150 hostiles |
| Maestro del Trial | Completar 2 Trials |
| Cazador de fragmentos | Conseguir 80 fragmentos |

Un contrato completado entrega 24 fragmentos, 16 botellas de experiencia y 1 punto de habilidad. La semana se calcula en bloques de siete dias del mundo.

## Trial de revive

El Trial individual usa una isla generada en el End con barrera exterior, estructuras de cobertura, altar central y arena navegable.

### Inicio automatico

1. El jugador pierde su ultima vida.
2. Su inventario y posicion original se guardan de forma persistente.
3. Recibe un kit temporal y entra a la isla.
4. Debe superar cinco oleadas; la ultima contiene al Guardian del Vacio.
5. Los enemigos, elites y jefes muestran el contorno blanco tipo flecha espectral para encontrarlos en la arena.
6. Al ganar recupera 2 vidas por defecto y vuelve con su inventario original.
7. Si agota los intentos, se aplica eliminacion y baneo segun configuracion.

### Trial voluntario

- Se inicia con `/mce trial`.
- Cooldown predeterminado: 30 minutos.
- Al ganar recupera 1 vida.
- Al fallar no pierde vidas, pero conserva el cooldown.

### Kit predeterminado

- Armadura de hierro encantada y escudo.
- Espada de hierro encantada.
- 48 panes y 32 filetes cocinados.
- 16 manzanas doradas.
- 8 pociones arrojadizas de curacion.
- En la oleada del jefe cambia a armadura de diamante y espada mejorada.

El kit se elimina al salir. El inventario original se restaura al ganar, fallar, cancelar, revivir por admin o recuperarse de una interrupcion.

### Mutadores

A partir del dia 7, el Trial puede recibir una variante determinista:

- Implacables: enemigos mas rapidos.
- Coraza del Vacio: armadura adicional.
- Luna de Sangre: mayor dano.
- Tocados por el Velo: resistencia y brillo.

Completar un Trial mutado entrega fragmentos adicionales.

## Event Trial grupal

No debe confundirse con un evento mundial. Se administra con `/mce trial event`.

- Reune jugadores elegibles en una arena del End de radio 80 por defecto.
- Oculta temporalmente sus inventarios y entrega kit grupal.
- Usa seis oleadas, mobs variados y limite de 120 actores activos.
- Las oleadas, minions y jefes quedan marcados con el contorno blanco mientras dure el Trial.
- Cada participante aporta tres tokens de reingreso por defecto.
- Incluye cinematica de entrada, camara central y aterrizajes separados.
- El jefe final tiene fases, minions, ataques de evoker, fuego, skulls, aura y Guardian del Velo.
- El jefe puede consumir minions y recuperarse un maximo de dos veces; la tercera muerte es definitiva.
- Los proyectiles temporales, cofres y actores se limpian al terminar.

### Kit grupal

- Armadura de diamante con Proteccion II.
- Espada de diamante Filo III.
- Arco Poder II, 64 flechas y escudo.
- 64 panes, 32 filetes y 24 manzanas doradas.
- 12 pociones arrojadizas de curacion y 4 pociones de regeneracion.

### Victoria

- Restaura inventario y devuelve al jugador.
- Agrega 1 vida, sin superar el maximo normal.
- Entrega fragmentos escalados por participantes, Corazones de Vida, experiencia y una manzana encantada.
- Puede entregar un Totem de la Inmortalidad.
- Otorga progreso de misiones, contrato semanal y Skill Tree.

## Trial de la Fortaleza

`/mce trial dungeon` inicia una prueba individual en una fortaleza modular generada en seis salones. Los primeros cinco tienen temas, guardianes y portones de combate propios; al limpiar cada oleada, el siguiente porton se abre y el jugador debe cruzar fisicamente al salon siguiente. El sexto contiene al Coloso del Velo, que reutiliza los ataques anunciados y las animaciones del jefe. Los enemigos tienen el contorno blanco y preparan sus ataques antes del impacto.

La construccion se distribuye entre varios ticks del servidor para evitar pausas largas. La mazmorra ocupa una instancia separada por jugador dentro de la dimension configurada. Las oleadas y el Coloso usan el escalado compartido por dia y experiencia; desde el dia minimo tambien pueden recibir un mutador. Si el jugador cae, se desconecta o el servidor se reinicia, vuelve a una posicion segura sin perder vidas; abandonar no entrega la recompensa. Completarla registra una victoria personal de Trial y entrega Fragmentos de Horda configurables, con bonus si el Trial tenia mutador.

El staff puede editar `dungeonTrial` desde `/mce config` o usar `/mce trial dungeon set` para guardar la dimension y las coordenadas base desde su ubicacion actual. El apartado permite ajustar activacion, preparacion, cantidad de enemigos, separacion de instancias, salud, dano y armadura del Coloso, y fragmentos por victoria.

## Director de eventos

El Director programa eventos temporales y mantiene una Amenaza global de 0 a 100.

- Revisa eventos cada 20 minutos por defecto.
- Probabilidad por revision: 35%.
- Cooldown predeterminado entre eventos: 90 minutos.
- Los eventos automaticos esperan al dia 7 por defecto; el staff puede cambiarlo o permitirlos desde el dia 0.
- Anuncia una cuenta regresiva de 5 minutos.
- Escala objetivos para 1 a 6 jugadores y con la Amenaza.
- Excluye jugadores que estan dentro de Trials.
- Ganar reduce 6 puntos de Amenaza; fallar aumenta 8.
- Fallar no elimina vidas ni inventarios directamente.

### Eventos regionales

| Evento | Objetivo |
|---|---|
| Brecha del Vacio | Eliminar oleada mixta de zombies, esqueletos y aranas |
| Asedio del Refugio | Resistir pillagers, vindicators, zombies y ravagers |
| Caceria del Heraldo | Derrotar al Heraldo de la Convergencia |
| Lluvia de Fragmentos | Estabilizar pulsos permaneciendo cerca del nucleo |

Los regionales anuncian coordenadas y crean decoracion temporal solo sobre aire. La decoracion se elimina unicamente si el bloque esperado sigue en esa posicion.

### Eventos globales

| Evento | Condicion o efecto principal |
|---|---|
| Eclipse Sangriento | Solo de noche; luna roja detallada, cielo/nubes/iluminacion carmesi, oleadas reforzadas y mobs con mas daño |
| Tormenta de Horda | Fuerza hordas simultaneas en participantes elegibles |
| Luna Corrupta | Solo de noche; objetivo cooperativo de bajas y desgaste de armadura/equipo en manos cada 45 segundos |
| Invasion Infernal | Disponible desde Amenaza 25; blazes, magma cubes y wither skeletons |
| Convergencia del End | Disponible desde Amenaza 45; shulkers, endermen y esqueletos |
| Hora de Caza | PvP global; desactivado por defecto y requiere PvP activo |

Si el servidor se detiene durante un evento, la sesion siguiente restaura el terreno temporal y entra en cooldown para no dejar un objetivo imposible.

Las dos clases de Trial usan suelo continuo y un perimetro cerrado. Si un jugador o enemigo sale del campo de combate, vuelve con la misma salud y sin perder intentos ni conceder bajas. No se pueden romper ni colocar bloques durante la prueba; la caida y el vacio no permiten saltar oleadas.

## Configuracion

Archivo principal: `config/mcextremo.json`.

`/mce config` abre el menu visual para operadores. Elige un apartado, edita un valor y pulsa Guardar; los interruptores se guardan al pulsarlos. El servidor valida y guarda cada cambio. El menu conserva los valores escritos al cambiar de pagina, adapta la navegacion al ancho de la ventana y muestra las rutas tecnicas en ayudas emergentes. En los mensajes, `\n` representa un salto de linea.

Tambien puedes editar el archivo con el servidor detenido. Si lo editas mientras esta en marcha, usa `/mce config reload` o `/mce reload` para recargarlo.

### Secciones

| Seccion | Controla |
|---|---|
| `vidas` | Vidas iniciales y perdida por muerte natural |
| `baneo` | Eliminacion final y mensaje de expulsion |
| `mensajes` | Textos de vidas y eliminacion |
| `pvpProgramado` | Intervalos PvP/no-PvP y anuncios |
| `hardcore` | Dificultad, gamemode y gamerules iniciales |
| `dificultad` | Inicio, ritmo, aporte de niveles XP y aumentos de cada fase |
| `scoreboard` | Activacion y titulo del HUD; escala y opacidad en cliente |
| `zombies.inteligencia` | Puertas, salto y coordinacion |
| `zombies.agresividad` | Escalado general por dias |
| `zombies.romperBloques` | Dia de inicio, radio, tiempo y bloques permitidos |
| `zombies.construirBloques` | Dia, altura, soporte, atasco y cooldown |
| `zombies.horda` | Tamanos, duraciones, caps, cooldowns y recompensas |
| `skillTree` | Maximo de puntos, activas y costo/cooldown de respec |
| `corazones` | HP por corazon y limite permanente |
| `mejoras` | Costo y niveles maximos de encantamientos |
| `reviveTrial` | Mundo, arena, oleadas, intentos, kit y vidas |
| `eventTrial` | Arena grupal, oleadas, tokens, intro y caps |
| `trialMutators` | Dia minimo y recompensa adicional |
| `trialDrops` | Probabilidad y cantidad de fragmentos que dejan mobs, elites y jefes de Trials |
| `visuals` | Cinematicas, efectos y presupuesto de particulas |
| `misionesDiarias` | Cantidad, reset, reroll y contrato semanal |
| `eventosMundo` | Dia minimo automatico, frecuencia, Amenaza, limites y eventos habilitados |

### Valores de rendimiento importantes

- `zombies.horda.maxGlobal=35`
- `zombies.horda.cooldownSegundos=45`
- `eventosMundo.maxMobsRegional=48`
- `eventosMundo.maxMobsGlobal=68`
- `eventTrial.maxMobsActivos=120`
- `visuals.maxVisualParticlesPerTick=80`

Los principales controles de dificultad son `dificultad.activada`, `diaInicio`, `diasPorNivel`, `nivelesXpPorNivel`, `aporteXpMaximo`, `nivelMaximo`, `vidaPorNivel`, `danoPorNivel`, `velocidadPorNivel`, `alcancePorNivel` y `armaduraPorNivel`.

Para el director automatico: `eventosMundo.diaMinimoAutomatico`, `cooldownEntreEventosMinutos`, `checkCadaMinutos`, `probabilidadEvento` y `cuentaRegresivaMinutos`. Las probabilidades y cantidades de fragmentos de Trials se ajustan en `trialDrops.probabilidad*` y `trialDrops.fragmentos*`.

No uses `/mce config reset` sin revisar los valores, porque reemplaza la configuracion personalizada por defaults.

## Persistencia

### Servidor dedicado

- Config: `config/mcextremo.json`
- Jugadores, vidas, Trials, misiones, eventos y record de nivel XP: `config/mcextremo/data.json`
- Skill Tree: `config/mcextremo/skills.json`

### SinglePlayer

- Datos y record de nivel XP: `<save>/mcextremo/data.json`
- Skill Tree: `<save>/mcextremo/skills.json`

Cada mundo integrado tiene datos aislados. Al cambiar de mundo se guarda y cierra la sesion anterior antes de cargar la nueva ruta.

### Seguridad de datos

Entrar a un Trial registra un retorno pendiente. Al reconectar se comprueba la posicion antes de reanudar la prueba o devolver al jugador al mundo. Se busca suelo firme junto al spawn; el progreso y el inventario guardado se conservan. Las cuentas antiguas dejadas sobre el vacio dentro de las coordenadas de arenas tambien se recuperan. El retorno se confirma despues de guardar una posicion segura en playerdata.

- Los JSON se escriben primero en `.tmp` y se reemplazan atomicamente cuando el filesystem lo permite.
- Una carga parcial o invalida bloquea el guardado para no sustituir datos validos por estado vacio.
- Inventarios de Trial se serializan en NBT Base64.
- Estados de Trial sobreviven reinicios y desconexiones.
- Campos antiguos desconocidos se toleran al leer.
- La mision retirada `capture_control_point` se reemplaza sin borrar las demas misiones ni entregar recompensa.

Puntos de Control y generacion de villas ya no tienen codigo ejecutable. Estructuras antiguas pueden permanecer como residuos visuales inertes; el mod no borra bloques ni aldeanos existentes.

## Administracion y balance

### Servidor con lag

1. Baja `eventTrial.maxMobsActivos`.
2. Baja `eventosMundo.maxMobsRegional` y `maxMobsGlobal`.
3. Baja `zombies.horda.maxGlobal`.
4. Sube `zombies.horda.cooldownSegundos`.
5. Baja `visuals.maxVisualParticlesPerTick` en clientes modestos.
6. Aumenta `zombies.construirBloques.pausaEntreBloquesTicks`.

### Dificultad excesiva

- Reduce tamanos de hordas grandes, masivas y extremas.
- Retrasa `romperBloques.diaInicio` o `construirBloques.diaInicio`.
- Mantiene `romperSoloBloquesBlandos=true`.
- Aumenta kit, intentos o vidas entregadas por Trial.
- Reduce caps de Event Trial y eventos mundiales.

### Progresion demasiado rapida

- Aumenta `mejoras.materialesPorNivel`.
- Baja probabilidades de Corazon en hordas.
- Reduce `corazones.maxCorazonesPorJugador`.
- Reduce `skillTree.maxPoints` con cuidado: perfiles existentes se normalizan al cap.
- Aumenta costo y cooldown del respec.

## Compilacion

```bash
JAVA_HOME=/usr/lib/jvm/java-17-openjdk ./gradlew clean build
```

Artefacto remapeado:

```text
build/libs/mcextremo-fabric-1.20.4-v<version>.jar
```

Para servidor de desarrollo:

```bash
JAVA_HOME=/usr/lib/jvm/java-17-openjdk ./gradlew runServer
```

El workflow `Build` compila cada branch y pull request. El workflow `Release` solo crea una publicacion cuando se empuja un tag `v*`; tags beta, alpha o rc se publican como prerelease y draft.

## Problemas comunes

### Cliente o servidor desactualizado

El mensaje indica ambas versiones. Elimina todos los JARs viejos e instala exactamente el mismo archivo en ambos lados.

### El cliente aparece como version desconocida

- Confirma que el JAR contiene el entrypoint cliente.
- Evita launchers que impidan cargar entrypoints Fabric.
- Revisa errores anteriores en el log; un mod que falla durante inicializacion puede interrumpir otros entrypoints.

### El Trial no restaura inventario

No borres `data.json`. Reinicia con el mismo mundo y usa `/mce revive <player>` si el Trial quedo activo. El revive administrativo cancela la prueba antes de restaurar estado.

### Una horda anuncia inicio pero no encuentro enemigos

Los mobs deben reposicionarse y el ultimo queda marcado. Revisa caps globales, claims de plugins y que el mundo permita spawn de hostiles.

### El Skill Tree o Journal se ven oscuros

Usa `v1.2.2` o superior. Las pantallas normalizan color de shader y blending. `v1.2.3` tambien corrige la posicion de la barra de progreso.

### Arclight

MCExtremo se prueba en Arclight 1.20.4, pero plugins de claims, proteccion, inventario o baneo pueden interceptar acciones del mod. Valida Trials, rotura/construccion zombie y teletransportes con el conjunto real de plugins.

## Licencia

MIT. Consulta [LICENSE](LICENSE).
