package p.karmancos.gui.config;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import p.karmancos.gui.GuiClick;
import p.karmancos.gui.Menu;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.logging.Level;

/**
 * Menús escritos en archivos YAML, para que se puedan editar sin programar.
 *
 * <pre>{@code
 * YamlMenus menus = new YamlMenus(this);
 * menus.registerAction("dar", (click, texto) -> dar(click.player(), texto));
 * menus.loadFolder(new File(getDataFolder(), "menus"));
 * menus.open(player, "tienda"); // menus/tienda.yml
 * }</pre>
 *
 * Acciones incluidas: {@code [message]}, {@code [player]}, {@code [console]}, {@code [sound]},
 * {@code [open]}, {@code [back]}, {@code [refresh]} y {@code [close]}.
 */
public final class YamlMenus {

    private final Plugin plugin;
    private final Map<String, MenuSpec> menus = new HashMap<>();
    private final Map<String, BiConsumer<GuiClick, String>> actions = new HashMap<>();
    private BiFunction<Player, String, String> placeholders = (player, text) -> text;

    public YamlMenus(Plugin plugin) {
        this.plugin = plugin;
        registerAction("message", GuiClick::message);
        registerAction("player", (click, command) -> click.player().performCommand(command));
        registerAction("console", (click, command) -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
        registerAction("sound", GuiClick::sound);
        registerAction("open", this::openFrom);
        registerAction("back", (click, text) -> click.back());
        registerAction("refresh", (click, text) -> click.refresh());
        registerAction("close", (click, text) -> click.close());
    }

    /**
     * Añade una acción propia: {@code "[dar] DIAMOND 3"} llama a "dar" con el texto {@code "DIAMOND 3"}.
     * Regístrala antes de cargar los menús que la usan.
     */
    public void registerAction(String name, BiConsumer<GuiClick, String> action) {
        actions.put(name.toLowerCase(Locale.ROOT), action);
    }

    /**
     * Función que reemplaza variables en títulos, nombres, lore y acciones, por ejemplo
     * {@code PlaceholderAPI::setPlaceholders}. {@code %player%} siempre funciona.
     * <p>
     * No uses en {@code [console]} variables cuyo texto puedan escribir los jugadores.
     */
    public void setPlaceholders(BiFunction<Player, String, String> placeholders) {
        this.placeholders = placeholders;
    }

    // ─── Cargar ─────────────────────────────────────────────────

    /**
     * Olvida los menús anteriores y carga todos los {@code .yml} de una carpeta; sirve también para recargar.
     * Un archivo con errores se avisa en la consola y no impide cargar los demás.
     *
     * @return cuántos menús se cargaron bien
     */
    public int loadFolder(File folder) {
        menus.clear();
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) {
            plugin.getLogger().warning("No existe la carpeta de menús " + folder);
            return 0;
        }
        for (File file : files) {
            try {
                loadFile(file);
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Menú no cargado: " + ex.getMessage());
            }
        }
        return menus.size();
    }

    /**
     * Carga un archivo. El nombre del menú es el del archivo sin {@code .yml}.
     *
     * @throws IllegalArgumentException si el archivo no se puede leer o tiene errores
     */
    public void loadFile(File file) {
        YamlConfiguration config = new YamlConfiguration();
        try {
            config.load(file);
        } catch (IOException | InvalidConfigurationException ex) {
            throw new IllegalArgumentException(file.getName() + ": " + ex.getMessage(), ex);
        }
        load(file.getName().replaceFirst("\\.yml$", ""), config);
    }

    /**
     * Carga un menú desde una sección de configuración.
     *
     * @throws IllegalArgumentException explicando qué está mal y en qué parte
     */
    public void load(String id, ConfigurationSection section) {
        menus.put(id, MenuSpec.parse(id, section, actions.keySet()));
    }

    public Set<String> getMenuNames() {
        return Collections.unmodifiableSet(menus.keySet());
    }

    // ─── Abrir ──────────────────────────────────────────────────

    /**
     * Crea una copia del menú para este jugador, sin abrirla.
     *
     * @throws IllegalArgumentException si no hay ningún menú con ese nombre
     */
    public Menu create(Player player, String id) {
        MenuSpec spec = menus.get(id);
        if (spec == null) {
            throw new IllegalArgumentException("No hay ningún menú llamado \"" + id + "\"");
        }
        return spec.build(player, this);
    }

    /** Abre el menú, como formulario si el jugador es de Bedrock. */
    public void open(Player player, String id) {
        create(player, id).openAdaptive(player);
    }

    private void openFrom(GuiClick click, String id) {
        if (menus.containsKey(id)) {
            click.open(create(click.player(), id));
        } else {
            plugin.getLogger().warning("Un botón intenta abrir el menú \"" + id + "\", que no existe");
        }
    }

    // ─── Uso interno ────────────────────────────────────────────

    String fill(Player player, String text) {
        return placeholders.apply(player, text.replace("%player%", player.getName()));
    }

    void run(GuiClick click, ActionSpec action) {
        try {
            actions.get(action.name()).accept(click, fill(click.player(), action.argument()));
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.SEVERE, "Error en la acción [" + action.name() + "] de un menú", ex);
        }
    }
}
