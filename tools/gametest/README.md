# Prueba de regresion nativa

Requiere Java 17. Desde la raiz del proyecto:

```bash
./gradlew -I tools/gametest/regression.init.gradle runServer
```

Fabric GameTest inicia un servidor de pruebas y termina al completar las aserciones. El mundo, configuracion e informe se guardan en `build/regression/`. Las clases y el manifiesto de este mod de pruebas quedan fuera del JAR distribuido.

El caso de reconexion prueba la desconexion de ambas clases de Trial, el retorno diferido despues de terminar la arena, los marcadores tras releer data.json, la conservacion e idempotencia del inventario, el suelo seguro, el estado de reintento, las rutas inglesas, la entrega unica del libro con inventario lleno y el codec del HUD.

El caso de eventos comprueba el comando sin tipo, diagnosticos de horario/Amenaza/configuracion/PvP, invocacion forzada de los diez tipos, activacion real tras la cuenta regresiva, rechazo de un segundo evento, estado persistido antes del primer tick, falta de jugadores y mantenimiento de las condiciones para eventos automaticos.

El caso de seguridad genera ambas arenas y comprueba todas las columnas del suelo y su base de bedrock. Arroja enemigos fuera del campo para verificar su retorno con la misma salud, su inmunidad a caida/vacio y que siguen contando como enemigos vivos. El retorno del jugador conserva salud, comida y tokens.
