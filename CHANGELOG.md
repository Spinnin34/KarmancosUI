# Changelog

Todos los cambios notables en este proyecto serán documentados en este archivo.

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

