# KarmancosUI

[![Maven Build](https://github.com/Spinnin34/KarmancosUI/actions/workflows/maven.yml/badge.svg)](https://github.com/Spinnin34/KarmancosUI/actions/workflows/maven.yml)

Librería para crear menús de Minecraft en plugins de Paper: dibujas el menú con texto, pones los botones y lo abres.

```java
Menu.create("&8Tienda",
        "#########",
        "#...D...#",
        "####X####")
    .bind('#', Material.GRAY_STAINED_GLASS_PANE)
    .bind('D', GuiItem.of(Material.DIAMOND, "&bDiamante", "&7Precio: &f100")
        .onPress(click -> click.message("&a¡Comprado!")))
    .bind('X', Buttons.close())
    .open(player);
```

Los clics se cancelan solos, los items no se pueden sacar del menú y el mismo código sirve para jugadores de Java y de Bedrock.

## Índice

- [Instalación](#instalación)
- [¿Qué clase uso?](#qué-clase-uso)
- [Items y clics](#items-y-clics)
- [Botones listos para usar](#botones-listos-para-usar)
- [Ir y volver entre menús](#ir-y-volver-entre-menús)
- [Confirmar y preguntar](#confirmar-y-preguntar)
- [Listas con páginas](#listas-con-páginas)
- [Menús en YAML](#menús-en-yaml)
- [Bedrock](#bedrock)
- [Consejos](#consejos)

## Instalación

Requiere **Java 21** y **Paper 1.21.4** o superior. No funciona en Spigot.

1. Descarga el código e instálalo en tu Maven local:

   ```
   mvn install
   ```

2. Añádelo a tu `pom.xml`:

   ```xml
   <dependency>
       <groupId>p.karmancos</groupId>
       <artifactId>karmancosui</artifactId>
       <version>1.1.0</version>
   </dependency>
   ```

3. Incluye la librería dentro de tu plugin con `maven-shade-plugin`. Cambia `com.tuplugin` por tu paquete; así no choca con otros plugins que también la usen:

   ```xml
   <plugin>
       <groupId>org.apache.maven.plugins</groupId>
       <artifactId>maven-shade-plugin</artifactId>
       <version>3.6.0</version>
       <executions>
           <execution>
               <phase>package</phase>
               <goals><goal>shade</goal></goals>
               <configuration>
                   <relocations>
                       <relocation>
                           <pattern>p.karmancos.gui</pattern>
                           <shadedPattern>com.tuplugin.libs.gui</shadedPattern>
                       </relocation>
                   </relocations>
               </configuration>
           </execution>
       </executions>
   </plugin>
   ```

4. Regístrala una vez en tu plugin:

   ```java
   @Override
   public void onEnable() {
       KarmancosUI.register(this);
   }
   ```

## ¿Qué clase uso?

| Quiero... | Uso |
|---|---|
| Un menú normal | `Menu` |
| Una lista con páginas y búsqueda | `PagedGui` |
| Una lista con desplazamiento | `ScrollGui` |
| Pestañas | `TabGui` |
| Una animación | `AnimatedGui` |
| Un cofre donde guardar items | `VirtualInventory` |
| Una pregunta de sí o no | `ConfirmMenu` |
| Pedir un texto | `ChatPrompt` |
| Menús que se editan sin programar | `YamlMenus` |

En [examples/GuiExamples.java](examples/GuiExamples.java) hay un ejemplo de casi todos.

## Items y clics

```java
// Item fijo
GuiItem.of(Material.EMERALD, "&aComprar", "&7Precio: 100")

// Item distinto para cada jugador, que se redibuja al refrescar
GuiItem.dynamic(player -> ItemBuilder.of(Material.PAPER).name("&e" + player.getName()).build())

// Decoración sin nombre
GuiItem.filler(Material.BLACK_STAINED_GLASS_PANE)
```

`onPress` recibe un `GuiClick` con lo que sueles necesitar:

```java
item.onPress(click -> {
    if (click.isRight()) { ... }   // también isLeft() e isShift()
    click.player();                // el jugador
    click.message("&aHola");       // mensaje con colores
    click.sound("ui.button.click");
    click.refresh();               // redibuja el menú
    click.open(otroMenu);
    click.back();
    click.close();
});
```

Condiciones y límites:

```java
item.requirePermission("tienda.vip")              // todos lo ven, solo algunos lo usan
    .onDenied(p -> p.sendMessage("Solo VIP"))
    .visibleWhen(p -> p.getLevel() >= 10)         // oculto para los demás
    .setCooldown(1000)                            // milisegundos entre clics
    .setClickSound(Sound.UI_BUTTON_CLICK);
```

Los textos aceptan `&a`, `&#ff8800` y MiniMessage (`<gradient:red:blue>texto</gradient>`).

## Botones listos para usar

Leen y guardan el valor con las funciones que les pasas:

```java
Buttons.toggle("&ePvP", p -> datos.pvp(p), (p, activo) -> datos.setPvp(p, activo));

Buttons.cycle(Material.BOOK, "&eIdioma", List.of("Español", "English"),
        p -> datos.idioma(p), (p, idioma) -> datos.setIdioma(p, idioma));

Buttons.counter(Material.EMERALD, "&eCantidad", 1, 64,
        p -> datos.cantidad(p), (p, cantidad) -> datos.setCantidad(p, cantidad));

Buttons.back();
Buttons.close();
```

## Ir y volver entre menús

Abre los menús con `click.open(...)` y pon `Buttons.back()` donde quieras. La librería recuerda el camino:

```java
Menu.create("&8Principal", "....O....")
    .bind('O', Buttons.open(GuiItem.of(Material.COMPARATOR, "&bOpciones"), p -> crearOpciones(p)));
```

## Confirmar y preguntar

```java
click.open(ConfirmMenu.create("&c¿Borrar tu casa?")
    .onConfirm(p -> casas.borrar(p)));
```

Al responder se vuelve al menú anterior. Cerrar sin elegir cuenta como cancelar.

```java
ChatPrompt.create("&eEscribe el nombre de tu casa:")
    .validate(texto -> texto.length() <= 16, "&cMáximo 16 letras")
    .onCancel(p -> menu.open(p))
    .ask(player, texto -> casas.crear(player, texto));
```

Nadie más ve la respuesta, y llega en el hilo principal.

## Listas con páginas

```java
PagedGui gui = PagedGui.builder()
    .setTitle("&8Jugadores &7(%page%/%total%)")
    .setStructure(
        "#########",
        "#.......#",
        "#.......#",
        "V#<#P#>#S")
    .addIngredient('#', GuiItem.filler(Material.BLACK_STAINED_GLASS_PANE))
    .addIngredient('V', Buttons.back())
    .addSearchButton('S')
    .setEmptyItem(GuiItem.of(Material.BARRIER, "&cNo hay resultados"))
    .setItems(Bukkit.getOnlinePlayers(), p -> GuiItem.of(Material.PAPER, p.getName()))
    .build();
```

`.` es el contenido, `<` y `>` cambian de página y `P` muestra la página actual.

```java
gui.search("diamante");         // busca en nombre y lore; search(null) lo quita
gui.setOrder(comparador);       // cambia el orden sin tocar el contenido
gui.loadContent(() -> leerDeLaBaseDeDatos());   // fuera del hilo principal
```

## Menús en YAML

```java
YamlMenus menus = new YamlMenus(this);
menus.registerAction("dar", (click, texto) -> dar(click.player(), texto)); // opcional
menus.setPlaceholders(PlaceholderAPI::setPlaceholders);                    // opcional
menus.loadFolder(new File(getDataFolder(), "menus"));

menus.open(player, "tienda");   // menus/tienda.yml
```

```yaml
title: "&8Tienda de %player%"
layout:
  - "#########"
  - "#...D...#"
  - "#########"
items:
  "#":
    material: GRAY_STAINED_GLASS_PANE
    name: " "
  D:
    material: DIAMOND
    name: "&bDiamante gratis"
    lore: ["&7Clic para recibirlo"]
    cooldown: 1000
    actions:
      - "[console] give %player% diamond 1"
      - "[message] &a¡Disfrútalo!"
      - "[close]"
```

| Acción | Qué hace |
|---|---|
| `[message] texto` | Envía un mensaje al jugador |
| `[player] comando` | El jugador ejecuta un comando |
| `[console] comando` | La consola ejecuta un comando |
| `[sound] nombre` | Reproduce un sonido |
| `[open] menu` | Abre otro menú YAML |
| `[back]` `[refresh]` `[close]` | Volver, redibujar o cerrar |

Todas las opciones están comentadas en [examples/tienda.yml](examples/tienda.yml). Si un archivo tiene un error, la consola dice dónde está y los demás se cargan igual. Para recargar, vuelve a llamar a `loadFolder`.

> No uses en `[console]` variables cuyo texto puedan escribir los jugadores: podrían colar otro comando.

## Bedrock

Con Geyser o Floodgate, `gui.openAdaptive(player)` muestra el menú como formulario a los jugadores de Bedrock y como inventario a los demás. `onPress` funciona en ambos. Más detalles en [BEDROCK-FORMS.md](BEDROCK-FORMS.md).

## Consejos

- **Crea un menú nuevo por jugador** si el contenido depende de quién lo mira. Todos los que abren el mismo objeto comparten items, página y búsqueda.
- `setPreventClose(true)` (o `Menu#locked`) impide cerrar con ESC, pero `click.close()` sigue funcionando.
- Para cambiar un menú abierto, modifica los items con `setItem` o llama a `update()`.

## Desarrollo

```
mvn verify
```

Compila la librería y ejecuta las pruebas en un servidor simulado con MockBukkit. Los cambios de cada versión están en [CHANGELOG.md](CHANGELOG.md).

## Licencia

[Apache 2.0](LICENSE)
