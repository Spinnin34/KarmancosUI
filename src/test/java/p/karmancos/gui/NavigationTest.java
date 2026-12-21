package p.karmancos.gui;

import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NavigationTest extends GuiTestBase {

    private final List<String> log = new ArrayList<>();

    private GuiItem icon() {
        return GuiItem.of(Material.STONE, "x");
    }

    @Test
    void backReturnsThroughEveryMenuAndThenCloses() {
        Menu third = Menu.create(1, "3").set(0, Buttons.back());
        Menu second = Menu.create(1, "2").set(0, Buttons.back()).set(1, Buttons.open(icon(), p -> third));
        Menu first = Menu.create(1, "1").set(0, Buttons.back()).set(1, Buttons.open(icon(), p -> second));

        first.open(player);
        click(1);
        click(1);
        assertTrue(isViewing(third));
        click(0);
        assertTrue(isViewing(second));
        click(0);
        assertTrue(isViewing(first));
        click(0);
        assertNull(KarmancosUI.getOpenGui(player));
    }

    @Test
    void openingAMenuDirectlyForgetsTheOldPath() {
        Menu second = Menu.create(1, "2");
        Menu first = Menu.create(1, "1").set(0, Buttons.back()).set(1, Buttons.open(icon(), p -> second));
        first.open(player);
        click(1);
        first.open(player);
        click(0);
        assertNull(KarmancosUI.getOpenGui(player));
    }

    @Test
    void backReturnsToTheTabThatWasOpen() {
        Menu detail = Menu.create(1, "Detalle").set(0, Buttons.back());
        Menu tabContent = Menu.create(2, "Tab").set(10, Buttons.open(icon(), p -> detail));
        TabGui tabs = new TabGui(2, "Tabs");
        tabs.addTab(0, Menu.create(2, "Otra"), "Otra");
        tabs.addTab(1, tabContent, "Tab");
        tabs.openTab(player, 1);
        click(10);
        assertTrue(isViewing(detail));
        click(0);
        assertTrue(isViewing(tabContent));
    }

    private ConfirmMenu confirm() {
        return ConfirmMenu.create("&c¿Seguro?").onConfirm(p -> log.add("sí")).onCancel(p -> log.add("no"));
    }

    @Test
    void confirmReturnsToThePreviousMenu() {
        Menu menu = Menu.create(1, "Menu").set(0, icon().onPress(click -> click.open(confirm())));
        menu.open(player);
        click(0);
        click(11);
        assertEquals(List.of("sí"), log);
        assertTrue(isViewing(menu));

        click(0);
        click(15);
        assertEquals(List.of("sí", "no"), log);
        assertTrue(isViewing(menu));
    }

    @Test
    void closingTheConfirmationCancelsOnce() {
        confirm().open(player);
        player.closeInventory(InventoryCloseEvent.Reason.PLAYER);
        assertEquals(List.of("no"), log);
    }

    @Test
    void chatPromptValidatesAnswersAndCancels() {
        ChatPrompt prompt = ChatPrompt.create("&eNombre:")
                .validate(text -> text.length() <= 5, "&cMuy largo")
                .onCancel(p -> log.add("cancelado"));

        assertFalse(ChatPrompt.receive(player, "hola"));
        prompt.ask(player, log::add);
        assertTrue(ChatPrompt.receive(player, "demasiado largo"));
        server.getScheduler().performOneTick();
        assertTrue(log.isEmpty());
        assertTrue(ChatPrompt.receive(player, " casa "));
        server.getScheduler().performOneTick();
        assertEquals(List.of("casa"), log);
        assertFalse(ChatPrompt.receive(player, "hola"));

        prompt.ask(player, log::add);
        ChatPrompt.receive(player, "CANCELAR");
        server.getScheduler().performOneTick();
        assertEquals(List.of("casa", "cancelado"), log);

        prompt.timeout(1).ask(player, log::add);
        server.getScheduler().performTicks(25);
        assertEquals(List.of("casa", "cancelado", "cancelado"), log);
    }

    @Test
    void chatEventReachesThePromptAndStaysPrivate() {
        ChatPrompt.create("?").ask(player, log::add);
        player.chat("secreto");
        server.getScheduler().waitAsyncEventsFinished();
        server.getScheduler().performTicks(2);
        assertEquals(List.of("secreto"), log);
    }
}
