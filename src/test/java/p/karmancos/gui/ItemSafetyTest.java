package p.karmancos.gui;

import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ItemSafetyTest extends GuiTestBase {

    /** Primer slot del inventario del jugador visto desde un menú de una fila. */
    private static final int PLAYER_SLOT = 9;

    private void giveAtPlayerSlot(ItemStack item) {
        player.getOpenInventory().setItem(PLAYER_SLOT, item);
    }

    @Test
    void shiftClickAndDoubleClickNeverMoveItemsIntoTheMenu() {
        BaseGui gui = new BaseGui(1, "Test") {};
        gui.setAllowPlayerInventoryClick(true);
        gui.open(player);
        giveAtPlayerSlot(new ItemStack(Material.DIAMOND));

        assertTrue(click(PLAYER_SLOT, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY).isCancelled());
        assertTrue(click(PLAYER_SLOT, ClickType.DOUBLE_CLICK, InventoryAction.COLLECT_TO_CURSOR).isCancelled());
        assertFalse(click(PLAYER_SLOT).isCancelled());
    }

    @Test
    void shiftClickSkipsInputSlotsThatRejectTheItem() {
        BaseGui gui = new BaseGui(1, "Test") {};
        InputSlot onlyGold = new InputSlot(0).setValidator(i -> i.getType() == Material.GOLD_INGOT);
        InputSlot onlyDiamond = new InputSlot(1).setValidator(i -> i.getType() == Material.DIAMOND);
        gui.addInputSlot(onlyGold).addInputSlot(onlyDiamond);
        gui.open(player);
        giveAtPlayerSlot(new ItemStack(Material.DIAMOND, 5));

        InventoryClickEvent event = click(PLAYER_SLOT, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY);

        assertTrue(event.isCancelled());
        assertTrue(onlyGold.isEmpty());
        assertEquals(5, onlyDiamond.getCurrentItem().getAmount());
        ItemStack left = event.getCurrentItem();
        assertTrue(left == null || left.getType().isAir());
    }

    @Test
    void virtualInventoryFilterCoversShiftClick() {
        VirtualInventory chest = new VirtualInventory(1, "Cofre");
        chest.setItemFilter(i -> i.getType() == Material.DIAMOND);
        chest.open(player);

        giveAtPlayerSlot(new ItemStack(Material.DIRT));
        assertTrue(click(PLAYER_SLOT, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY).isCancelled());
        giveAtPlayerSlot(new ItemStack(Material.DIAMOND));
        assertFalse(click(PLAYER_SLOT, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY).isCancelled());
    }

    @Test
    void virtualInventoryReportsPartialChangesAndReturnsExcess() {
        List<Integer> added = new ArrayList<>();
        VirtualInventory chest = new VirtualInventory(1, "Cofre");
        chest.setMaxStackSize(0, 10);
        chest.setOnItemAdd((p, item) -> added.add(item.getAmount()));
        chest.addItem(new ItemStack(Material.DIAMOND, 4));
        chest.open(player);

        click(0);
        chest.getInventory().setItem(0, new ItemStack(Material.DIAMOND, 30));
        server.getScheduler().performTicks(2);

        assertEquals(List.of(6), added);
        assertEquals(10, chest.count(new ItemStack(Material.DIAMOND)));
        assertTrue(player.getInventory().containsAtLeast(new ItemStack(Material.DIAMOND), 20));
    }

    @Test
    void sortingMergesOrdersAndKeepsButtons() {
        VirtualInventory chest = new VirtualInventory(1, "Cofre");
        GuiItem button = new GuiItem(new ItemBuilder(Material.BARRIER));
        chest.setItem(0, button);
        chest.getInventory().setItem(3, new ItemStack(Material.STONE, 40));
        chest.getInventory().setItem(5, new ItemStack(Material.APPLE, 2));
        chest.getInventory().setItem(7, new ItemStack(Material.STONE, 40));
        chest.sortInventory();

        assertSame(button, chest.getItem(0));
        assertEquals(Material.BARRIER, chest.getInventory().getItem(0).getType());
        assertEquals(Material.APPLE, chest.getInventory().getItem(1).getType());
        assertEquals(64, chest.getInventory().getItem(2).getAmount());
        assertEquals(16, chest.getInventory().getItem(3).getAmount());
        assertFalse(chest.getStoredItems().containsKey(0));
    }
}
