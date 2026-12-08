# Regresion de lectura de configuracion

Con Java 17, desde la raiz del repositorio:

```bash
./gradlew -I tools/config-regression/regression.init.gradle checkConfigTraversal
```

Ejecuta la clase real `ModConfig` con un heap de 64 MiB y sin iniciar Minecraft. Compara 2000 snapshots con los campos serializados por Gson; comprueba tipos, valores, limites del protocolo, rechazo de rutas estaticas/privadas y terminacion ante una seccion ciclica. Las secciones compartidas deben aparecer bajo sus dos rutas. Las clases de esta comprobacion no se incluyen en el JAR del mod.

Antes de la correccion, una sola llamada a `getAllConfig()` agotaba la memoria al recorrer `instance.instance...`.
