package p.karmancos.gui;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class PagedGuiTest extends GuiTestBase {

    private static final int CONTENT = 7;

    private PagedGui.Builder builder(int items) {
        return PagedGui.builder()
                .setTitle("&8Lista %page%/%total%")
                .setStructure("#.......#", "#<##P#S>#")
                .addIngredient('#', GuiItem.filler(Material.BLACK_STAINED_GLASS_PANE))
                .addSearchButton('S')
                .setEmptyItem(GuiItem.of(Material.BARRIER, "Vacío"))
                .setItems(IntStream.rangeClosed(1, items).boxed().toList(),
                        n -> GuiItem.of(Material.PAPER, "&eItem " + n, n % 2 == 0 ? "par" : "impar"));
    }

    private String title(BaseGui gui) {
        return PlainTextComponentSerializer.plainText().serialize(gui.getTitle());
    }

    private Material at(BaseGui gui, int slot) {
        var item = gui.getInventory().getItem(slot);
        return item == null ? null : item.getType();
    }

    @Test
    void buttonsChangePageAndTitle() {
        PagedGui gui = builder(20).build();
        gui.open(player);
        assertEquals("Lista 1/3", title(gui));
        assertNull(at(gui, 10));
        click(16);
        assertEquals("Lista 2/3", title(gui));
        click(10);
        assertEquals(0, gui.getCurrentPage());
    }

    @Test
    void searchIsReversibleAndLooksAtLore() {
        PagedGui gui = builder(20).build();
        gui.open(player);
        gui.search("ITEM 20");
        assertEquals(1, gui.getContentSize());
        gui.search("impar");
        assertEquals(10, gui.getContentSize());
        gui.search("nada de nada");
        assertEquals(Material.BARRIER, at(gui, 1 + CONTENT / 2));
        gui.search(null);
        assertEquals(20, gui.getContentSize());
    }

    @Test
    void searchButtonAsksInChatAndReopens() {
        PagedGui gui = builder(20).build();
        gui.open(player);
        click(15);
        assertFalse(isViewing(gui));
        ChatPrompt.receive(player, "item 7");
        server.getScheduler().performOneTick();
        assertTrue(isViewing(gui));
        assertEquals(1, gui.getContentSize());
        click(15, ClickType.RIGHT, InventoryAction.PICKUP_HALF);
        assertEquals(20, gui.getContentSize());
    }

    @Test
    void orderDoesNotTouchTheContent() {
        PagedGui gui = builder(3).build();
        List<GuiItem> original = gui.getContent();
        gui.setOrder(Comparator.comparing((GuiItem item) -> original.indexOf(item)).reversed());
        gui.open(player);
        assertSame(original.get(2), gui.getItem(1));
        assertEquals(original, gui.getContent());
    }

    @Test
    void asyncContentShowsLoadingThenTheItems() {
        PagedGui gui = builder(0).build();
        gui.loadContent(() -> List.of(GuiItem.of(Material.EMERALD, "Listo")));
        gui.open(player);
        assertTrue(gui.isLoading());
        assertEquals(Material.CLOCK, at(gui, 1 + CONTENT / 2));

        server.getScheduler().performOneTick();
        server.getScheduler().waitAsyncTasksFinished();
        server.getScheduler().performTicks(2);
        assertFalse(gui.isLoading());
        assertEquals(Material.EMERALD, at(gui, 1));
    }

    @Test
    void newContentWinsOverAnOldLoad() {
        PagedGui gui = builder(0).build();
        gui.loadContent(() -> List.of(GuiItem.of(Material.EMERALD, "Viejo")));
        gui.setItems(List.of("a", "b"), name -> GuiItem.of(Material.PAPER, name));
        server.getScheduler().performOneTick();
        server.getScheduler().waitAsyncTasksFinished();
        server.getScheduler().performTicks(2);
        assertEquals(2, gui.getContentSize());
    }
}
