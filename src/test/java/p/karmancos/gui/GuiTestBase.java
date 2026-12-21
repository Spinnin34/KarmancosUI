package p.karmancos.gui;

import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryView;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * Arranca un servidor simulado con la librería registrada y un jugador conectado.
 */
abstract class GuiTestBase {

    protected ServerMock server;
    protected Plugin plugin;
    protected PlayerMock player;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin();
        KarmancosUI.register(plugin);
        player = server.addPlayer();
    }

    @AfterEach
    void stopServer() {
        // MockBukkit no lanza PluginDisableEvent, así que limpiamos el registro a mano
        for (Plugin loaded : server.getPluginManager().getPlugins()) {
            KarmancosUI.handleDisable(loaded);
        }
        MockBukkit.unmock();
    }

    protected InventoryClickEvent click(int rawSlot) {
        return click(rawSlot, ClickType.LEFT, InventoryAction.PICKUP_ALL);
    }

    protected InventoryClickEvent click(int rawSlot, ClickType type, InventoryAction action) {
        InventoryView view = player.getOpenInventory();
        InventoryClickEvent event = new InventoryClickEvent(
                view, InventoryType.SlotType.CONTAINER, rawSlot, type, action);
        server.getPluginManager().callEvent(event);
        return event;
    }

    protected boolean isViewing(BaseGui gui) {
        return player.getOpenInventory().getTopInventory() == gui.getInventory();
    }
}
