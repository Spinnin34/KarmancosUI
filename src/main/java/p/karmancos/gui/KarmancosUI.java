package p.karmancos.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;
import p.karmancos.gui.bedrock.BedrockFormService;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Punto de entrada de la librería. Llama a {@link #register(Plugin)} una vez en {@code onEnable()}.
 */
public final class KarmancosUI {

    private static final Map<Plugin, GuiListener> REGISTERED = new LinkedHashMap<>();

    private KarmancosUI() {
    }

    /**
     * Register the global GUI listener once for the given plugin.
     * <p>
     * Several plugins may share the same copy of the library: only one listener
     * handles the events, so clicks are never processed twice.
     *
     * @return true when a new listener was registered, false if it was already registered
     */
    public static synchronized boolean register(Plugin plugin) {
        if (plugin == null || REGISTERED.containsKey(plugin)) {
            return false;
        }
        GuiListener listener = new GuiListener(plugin);
        REGISTERED.put(plugin, listener);
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        return true;
    }

    /**
     * The plugin the library runs under, or null when {@link #register(Plugin)} was never called.
     */
    public static synchronized Plugin getPlugin() {
        for (Plugin plugin : REGISTERED.keySet()) {
            if (plugin.isEnabled()) {
                return plugin;
            }
        }
        return null;
    }

    /**
     * The KarmancosUI menu the player is looking at, or null.
     */
    public static BaseGui getOpenGui(Player player) {
        Inventory top = player.getOpenInventory().getTopInventory();
        return top != null && top.getHolder() instanceof BaseGui gui ? gui : null;
    }

    /**
     * Whether Geyser/Floodgate classes are visible and Bedrock forms can be attempted.
     */
    public static boolean isBedrockFormsAvailable() {
        return BedrockFormService.isAvailable();
    }

    /** Close every menu that belongs to a plugin that is being disabled and forget the plugin. */
    static void handleDisable(Plugin plugin) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            BaseGui gui = getOpenGui(player);
            if (gui != null && gui.getPlugin() == plugin) {
                gui.close(player);
            }
        }
        ChatPrompt.forgetAll(plugin);
        synchronized (KarmancosUI.class) {
            REGISTERED.remove(plugin);
        }
    }
}
