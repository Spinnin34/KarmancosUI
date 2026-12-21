package p.karmancos.gui;

import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ButtonsTest extends GuiTestBase {

    private Menu open(GuiItem item) {
        Menu menu = Menu.create(1, "Test").set(0, item);
        menu.open(player);
        return menu;
    }

    private void rightClick() {
        click(0, ClickType.RIGHT, InventoryAction.PICKUP_HALF);
    }

    @Test
    void toggleChangesValueAndLook() {
        AtomicReference<Boolean> value = new AtomicReference<>(false);
        Menu menu = open(Buttons.toggle("PvP", p -> value.get(), (p, v) -> value.set(v)));
        assertEquals(Material.GRAY_DYE, menu.getInventory().getItem(0).getType());
        click(0);
        assertTrue(value.get());
        assertEquals(Material.LIME_DYE, menu.getInventory().getItem(0).getType());
    }

    @Test
    void cycleGoesForwardBackwardAndWraps() {
        AtomicReference<String> value = new AtomicReference<>("a");
        open(Buttons.cycle(Material.CLOCK, "Orden", List.of("a", "b", "c"), p -> value.get(), (p, v) -> value.set(v)));
        rightClick();
        assertEquals("c", value.get());
        click(0);
        assertEquals("a", value.get());
    }

    @Test
    void counterStaysInsideItsLimits() {
        AtomicInteger value = new AtomicInteger(5);
        open(Buttons.counter(Material.EMERALD, "Cantidad", 1, 10, p -> value.get(), (p, v) -> value.set(v)));
        click(0, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY);
        assertEquals(10, value.get());
        rightClick();
        assertEquals(9, value.get());
    }

    @Test
    void permissionBlocksTheActionAndHiddenItemsDoNothing() {
        AtomicInteger used = new AtomicInteger();
        AtomicInteger denied = new AtomicInteger();
        GuiItem item = GuiItem.of(Material.STONE, "x").onPress(c -> used.incrementAndGet())
                .requirePermission("test.usar").onDenied(p -> denied.incrementAndGet());
        Menu menu = open(item);
        click(0);
        assertEquals(0, used.get());
        assertEquals(1, denied.get());

        player.addAttachment(plugin, "test.usar", true);
        click(0);
        assertEquals(1, used.get());

        item.visibleWhen(p -> false);
        menu.update();
        click(0);
        assertNull(menu.getInventory().getItem(0));
        assertEquals(1, used.get());
    }
}
