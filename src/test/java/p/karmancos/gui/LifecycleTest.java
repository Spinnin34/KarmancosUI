package p.karmancos.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class LifecycleTest extends GuiTestBase {

    private BaseGui gui() {
        return new BaseGui(1, "Test") {};
    }

    private GuiItem item(Material material) {
        return new GuiItem(new ItemBuilder(material));
    }

    @Test
    void twoPluginsSharingTheLibraryHandleEachClickOnce() {
        KarmancosUI.register(MockBukkit.createMockPlugin("Otro"));
        AtomicInteger clicks = new AtomicInteger();
        BaseGui gui = gui();
        gui.setItem(0, item(Material.STONE).onClick(e -> clicks.incrementAndGet()));
        gui.open(player);
        click(0);
        assertEquals(1, clicks.get());
    }

    @Test
    void preventCloseReopensOnlyWhenThePlayerCloses() {
        BaseGui gui = gui();
        gui.setPreventClose(true);
        gui.open(player);
        player.closeInventory(InventoryCloseEvent.Reason.PLAYER);
        server.getScheduler().performTicks(3);
        assertTrue(isViewing(gui));

        gui.close(player);
        server.getScheduler().performTicks(3);
        assertFalse(isViewing(gui));
    }

    @Test
    void reopeningTheSameMenuKeepsTheViewer() {
        BaseGui gui = gui();
        gui.open(player);
        gui.open(player);
        assertEquals(1, gui.getViewerCount());
    }

    @Test
    void disablingThePluginClosesItsMenus() {
        BaseGui gui = gui();
        gui.open(player);
        // MockBukkit no lanza este evento al desactivar un plugin
        server.getPluginManager().callEvent(new PluginDisableEvent(plugin));
        assertFalse(isViewing(gui));
    }

    @Test
    void nullItemsClearTheSlotAndFillRespectsDynamicItems() {
        BaseGui gui = gui();
        gui.setItem(0, item(Material.STONE));
        gui.setItem(0, null);
        assertNull(gui.getItem(0));

        GuiItem dynamic = new GuiItem(p -> new ItemBuilder(Material.PAPER).setDisplayName(p.getName()).build());
        gui.setItem(1, dynamic);
        gui.fill(item(Material.GLASS));
        assertSame(dynamic, gui.getItem(1));
    }

    @Test
    void framesRespectTheirDelayAndPause() {
        AnimatedGui gui = new AnimatedGui(plugin, 1, Component.text("Anim"));
        gui.setPeriod(1);
        gui.addFrame(0, List.of(item(Material.STONE)), 5);
        gui.addFrame(1, List.of(item(Material.DIRT)), 5);
        gui.open(player);
        server.getScheduler().performTicks(3);
        assertEquals(Material.STONE, gui.getInventory().getItem(0).getType());

        gui.pause();
        server.getScheduler().performTicks(20);
        assertEquals(Material.STONE, gui.getInventory().getItem(0).getType());

        gui.resume();
        server.getScheduler().performTicks(4);
        assertEquals(Material.DIRT, gui.getInventory().getItem(0).getType());
    }
}
