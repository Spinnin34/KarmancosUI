# Changelog

Todos los cambios notables en este proyecto serán documentados en este archivo.

## [1.1.0] - 2026-12-21

### Agregado
- `Menu`: menús dibujados con texto y configurados en una sola expresión
- `GuiItem.of`, `dynamic`, `filler` y `onPress`, que sirve para Java y Bedrock
- `Buttons`: interruptor, selector, contador, abrir, volver y cerrar
- Condiciones por jugador: `visibleWhen`, `requires`, `requirePermission` y `onDenied`
- Historial de navegación con `GuiClick#open` y `GuiClick#back`
- `ConfirmMenu` y `ChatPrompt`
- `PagedGui`: `setItems`, `search`, `setFilter`, `setOrder`, `loadContent`, botón de búsqueda, item de vacío y título por página
- `YamlMenus`: menús en archivos YAML
- `BaseGui#setTitle` con el menú abierto
- `ItemBuilder`: nombres cortos y `setSkullTexture`
- Nombre e imagen propios para los botones de Bedrock
- Pruebas automáticas con MockBukkit

### Cambiado
- `setPreventClose` solo reacciona cuando cierra el jugador; cerrar desde código funciona
- `ItemBuilder#build` devuelve una copia
- `PagedGui#getContentSize` cuenta los items que pasan el filtro; `getContent` devuelve todos
- Los formularios de Bedrock solo muestran items con acción
- `BedrockFormButton` tiene un campo nuevo, `imageUrl`
- Shift-click y doble clic hacia un menú se cancelan siempre, aunque se permita usar el inventario propio

### Corregido
- Duplicación y pérdida de items con shift-click, doble clic y límites de slot
- Clics procesados dos veces cuando varios plugins compartían la librería
- Tareas programadas a nombre de un plugin cualquiera
- Los títulos perdían los colores hex
- Reabrir un menú detenía su actualización automática
- El orden de `VirtualInventory` era aleatorio
- La pausa de `AnimatedGui` se cancelaba sola

## [1.0.0] - 2026-03-09

### Agregado
- BaseGui - Clase base para crear GUIs personalizadas
- PagedGui - Sistema de paginación de contenido
- ScrollGui - GUIs con desplazamiento horizontal/vertical
- AnimatedGui - Soporte para animaciones frame-by-frame
- TabGui - Sistema de pestañas
- VirtualInventory - Inventarios virtuales sin límites
- GuiBuilder - Constructor fluido para crear GUIs fácilmente
- GuiItem - Items interactivos con manejo de eventos
- ItemBuilder - Constructor para ItemStacks
- ItemProvider - Interface para proveedores dinámicos de items
- CachedItemProvider - Proveedor con caché integrado
- ColorTranslator - Traducción de códigos de color legacy

### Características
- Sistema de actualización automática de GUIs
- Manejo completo de eventos (clic, drag, apertura, cierre)
- Control de acceso a inventario del jugador
- Prevención de cierre de inventario
- Soporte para múltiples tipos de inventarios
- Rastreo de visualizadores
- Thread-safe con ConcurrentHashMap
- Documentación completa con Javadoc
- Archivos JAR con código fuente incluido

### Técnico
- Java 21+
- Paper API 1.21.4
- Maven para construcción
- Soporte para JitPack

