# Comprobacion del HUD adaptable

Con Java 17, desde la raiz del repositorio:

```bash
mkdir -p build/hud-layout-check
javac -d build/hud-layout-check src/client/java/com/egologic/mcextremo/client/ui/StatusHudLayout.java tools/client-layout/StatusHudLayoutCheck.java
java -cp build/hud-layout-check StatusHudLayoutCheck
```

Comprueba margenes, sombra, espacio de barra inferior, escalas no finitas, seleccion del panel compacto y recolocacion con chat ancho en 2304 combinaciones de area de GUI, escala preferida, lineas de evento y chat.

## Menu de configuracion

```bash
mkdir -p build/config-layout-check
javac -d build/config-layout-check src/client/java/com/egologic/mcextremo/client/ui/ConfigMenuLayout.java tools/client-layout/ConfigMenuLayoutCheck.java
java -cp build/config-layout-check ConfigMenuLayoutCheck
```

Comprueba limites y separacion de etiquetas, campos, interruptores, navegacion y estado para distintas resoluciones y escalas de GUI. Incluye las dimensiones de las capturas del fallo y el selector superior para ventanas estrechas.
