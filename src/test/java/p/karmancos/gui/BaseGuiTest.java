package p.karmancos.gui;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class BaseGuiTest extends GuiTestBase {

    @Test
    void clickRunsActionAndIsCancelled() {
        AtomicInteger clicks = new AtomicInteger();
        BaseGui gui = new BaseGui(3, "&aTest") {};
        gui.setItem(4, new GuiItem(new ItemBuilder(Material.DIAMOND), event -> clicks.incrementAndGet()));
        gui.open(player);

        assertTrue(isViewing(gui));
        assertTrue(click(4).isCancelled());
        assertEquals(1, clicks.get());
    }

    @Test
    void borderOnlyFillsTheEdges() {
        BaseGui gui = new BaseGui(3, "Test") {};
        gui.fillBorder(new GuiItem(new ItemBuilder(Material.STONE)));

        assertEquals(20, gui.getItems().size());
        assertNull(gui.getItem(13));
    }
}
