package p.karmancos.gui;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import p.karmancos.gui.config.YamlMenus;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class YamlMenusTest extends GuiTestBase {

    private final List<String> log = new ArrayList<>();
    private YamlMenus menus;

    @BeforeEach
    void createMenus() {
        menus = new YamlMenus(plugin);
        menus.registerAction("log", (click, text) -> log.add(text));
    }

    private void load(String id, String yaml) {
        YamlConfiguration config = new YamlConfiguration();
        try {
            config.loadFromString(yaml);
        } catch (InvalidConfigurationException ex) {
            throw new AssertionError(ex);
        }
        menus.load(id, config);
    }

    private String errorOf(String yaml) {
        return assertThrows(IllegalArgumentException.class, () -> load("malo", yaml)).getMessage();
    }

    @Test
    void theExampleFileLoadsAndOpens() {
        menus.loadFile(new File("examples/tienda.yml"));
        menus.open(player, "tienda");

        BaseGui gui = KarmancosUI.getOpenGui(player);
        assertEquals("Tienda de " + player.getName(),
                PlainTextComponentSerializer.plainText().serialize(gui.getTitle()));
        assertEquals(Material.DIAMOND, gui.getInventory().getItem(12).getType());
        assertEquals(3, gui.getInventory().getItem(12).getAmount());
    }

    @Test
    void actionsUsePlaceholdersClickTypeAndPermission() {
        menus.setPlaceholders((p, text) -> text.replace("%nivel%", "7"));
        load("menu", """
                layout: ["A...B...."]
                items:
                  A:
                    material: stone
                    actions: ["[log] %player% %nivel%"]
                    right-actions: ["[LOG] derecho"]
                  B:
                    material: stone
                    permission: no.tiene
                    actions: ["[log] prohibido"]
                """);
        menus.open(player, "menu");
        click(0);
        click(0, ClickType.RIGHT, InventoryAction.PICKUP_HALF);
        click(4);
        assertEquals(List.of(player.getName() + " 7", "derecho"), log);
    }

    @Test
    void openAndBackConnectMenus() {
        load("uno", "layout: ['A........']\nitems: {A: {material: stone, actions: ['[open] dos']}}");
        load("dos", "layout: ['A........']\nitems: {A: {material: dirt, actions: ['[back]']}}");
        menus.open(player, "uno");
        BaseGui first = KarmancosUI.getOpenGui(player);
        click(0);
        assertNotSame(first, KarmancosUI.getOpenGui(player));
        click(0);
        assertSame(first, KarmancosUI.getOpenGui(player));
    }

    @Test
    void errorsSayWhereTheProblemIs() {
        assertTrue(errorOf("layout: ['A...']").contains("malo.layout: La fila 1"));
        assertTrue(errorOf("layout: ['A........']\nitems: {A: {material: diamnod}}").contains("malo.items.A.material"));
        assertTrue(errorOf("layout: ['A........']\nitems: {B: {material: stone}}").contains("malo.items.B"));
        assertTrue(errorOf("layout: ['A........']\nitems: {A: {material: stone, actions: ['[volar]']}}").contains("[volar]"));
        assertTrue(errorOf("layout: ['A........']\nitems: {A: {material: stone, actions: ['hola']}}").contains("hola"));
    }

    @Test
    void oneBrokenFileDoesNotStopTheOthers(@TempDir Path folder) throws IOException {
        Files.writeString(folder.resolve("bueno.yml"), "layout: ['.........']");
        Files.writeString(folder.resolve("malo.yml"), "layout: [");
        assertEquals(1, menus.loadFolder(folder.toFile()));
        assertEquals("[bueno]", menus.getMenuNames().toString());
        assertThrows(IllegalArgumentException.class, () -> menus.open(player, "malo"));
    }
}
