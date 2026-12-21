package p.karmancos.gui;

import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MenuTest extends GuiTestBase {

    @Test
    void layoutPlacesItemsAndPressReceivesTheClick() {
        List<String> presses = new ArrayList<>();
        Menu menu = Menu.create("&8Tienda",
                        "# # # # # # # # #",
                        "#...D...#",
                        "#########")
                .bind('#', Material.GRAY_STAINED_GLASS_PANE)
                .bind('D', GuiItem.of(Material.DIAMOND, "&bDiamante").onPress(click ->
                        presses.add(click.player().getName() + click.isRight() + (click.gui() != null))));
        menu.open(player);

        assertEquals(3, menu.getRows());
        assertEquals(21, menu.getItems().size());
        assertTrue(click(13, ClickType.RIGHT, InventoryAction.PICKUP_HALF).isCancelled());
        assertEquals(List.of(player.getName() + "truetrue"), presses);
    }

    @Test
    void pressAlsoWorksFromBedrock() {
        List<Boolean> bedrock = new ArrayList<>();
        GuiItem item = GuiItem.of(Material.STONE, "x").onPress(click -> bedrock.add(click.isBedrock()));
        assertTrue(item.handleBedrockClick(player));
        assertEquals(List.of(true), bedrock);
    }

    @Test
    void backgroundOnlyUsesEmptySlots() {
        GuiItem item = GuiItem.of(Material.DIAMOND, "x");
        Menu menu = Menu.create(1, "Test").background(Material.BLACK_STAINED_GLASS_PANE).set(4, item);
        menu.open(player);
        assertSame(item, menu.getItem(4));
        assertEquals(9, menu.getItems().size());
    }

    @Test
    void refreshRedrawsDynamicItems() {
        int[] count = {1};
        Menu menu = Menu.create(1, "Test").set(0, GuiItem
                .dynamic(p -> ItemBuilder.of(Material.PAPER).amount(count[0]).build())
                .onPress(click -> {
                    count[0]++;
                    click.refresh();
                }));
        menu.open(player);
        click(0);
        assertEquals(2, menu.getInventory().getItem(0).getAmount());
    }

    @Test
    void mistakesInTheLayoutAreExplained() {
        String message = assertThrows(IllegalArgumentException.class,
                () -> Menu.create("x", "#########", "####")).getMessage();
        assertTrue(message.contains("fila 2"), message);
        assertThrows(IllegalArgumentException.class, () -> Menu.create("x", "#########").bind('Z', Material.STONE));
        assertThrows(IllegalStateException.class, () -> Menu.create(1, "x").bind('#', Material.STONE));
    }

    @Test
    void skullTextureAcceptsUrlAndRejectsGarbage() {
        ItemBuilder head = ItemBuilder.of(Material.PLAYER_HEAD);
        assertNotNull(head.setSkullTexture("https://textures.minecraft.net/texture/abc").build());
        assertThrows(IllegalArgumentException.class, () -> head.setSkullTexture("no válida"));
    }
}
