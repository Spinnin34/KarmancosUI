package p.karmancos.gui;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;

/**
 * Global listener for all KarmancosUI menus. Use {@link KarmancosUI#register(Plugin)} to install it.
 */
public class GuiListener implements Listener {

    private final Plugin owner;

    /**
     * Listener without owner: always active. Prefer {@link KarmancosUI#register(Plugin)}.
     */
    public GuiListener() {
        this(null);
    }

    GuiListener(Plugin owner) {
        this.owner = owner;
    }

    /** When several plugins share the library only the first one handles events. */
    private boolean isActive() {
        return owner == null || owner == KarmancosUI.getPlugin();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        if (isActive() && event.getInventory().getHolder() instanceof BaseGui gui) {
            gui.handleClick(event);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent event) {
        if (isActive() && event.getInventory().getHolder() instanceof BaseGui gui) {
            gui.handleDrag(event);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (isActive() && event.getInventory().getHolder() instanceof BaseGui gui) {
            gui.handleClose(event);
        }
    }

    @EventHandler
    public void onOpen(InventoryOpenEvent event) {
        if (isActive() && event.getInventory().getHolder() instanceof BaseGui gui) {
            gui.handleOpen(event);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        String text = PlainTextComponentSerializer.plainText().serialize(event.message());
        if (isActive() && ChatPrompt.receive(event.getPlayer(), text)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (isActive()) {
            ChatPrompt.cancel(event.getPlayer());
            MenuHistory.forget(event.getPlayer());
        }
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        if (event.getPlugin() == owner) {
            KarmancosUI.handleDisable(owner);
        }
    }
}
