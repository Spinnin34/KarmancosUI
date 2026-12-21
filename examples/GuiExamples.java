package com.example.plugins;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import p.karmancos.gui.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ejemplos listos para copiar. Recuerda llamar a KarmancosUI.register(this) en onEnable().
 */
public final class GuiExamples {

    private static final Map<UUID, Boolean> PVP = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> AMOUNT = new ConcurrentHashMap<>();
    private static final Map<UUID, String> LANGUAGE = new ConcurrentHashMap<>();

    private GuiExamples() {
    }

    /** 1. Menú dibujado con texto y navegación a otros menús. */
    public static Menu mainMenu() {
        return Menu.create("&8Menú principal",
                        "#########",
                        "#.J.O.B.#",
                        "####X####")
                .bind('#', Material.GRAY_STAINED_GLASS_PANE)
                .bind('J', Buttons.open(GuiItem.of(Material.PLAYER_HEAD, "&eJugadores"), p -> playersMenu()))
                .bind('O', Buttons.open(GuiItem.of(Material.COMPARATOR, "&bOpciones"), p -> optionsMenu()))
                .bind('B', GuiItem.of(Material.LAVA_BUCKET, "&cBorrar datos", "&7Pide confirmación")
                        .onPress(click -> click.open(deleteMenu())))
                .bind('X', Buttons.close());
    }

    /** 2. Lista con páginas, búsqueda y acción por elemento. */
    public static PagedGui playersMenu() {
        return PagedGui.builder()
                .setTitle("&8Jugadores &7(%page%/%total%)")
                .setStructure(
                        "#########",
                        "#.......#",
                        "#.......#",
                        "V#<#P#>#S")
                .addIngredient('#', GuiItem.filler(Material.BLACK_STAINED_GLASS_PANE))
                .addIngredient('V', Buttons.back())
                .addSearchButton('S')
                .setEmptyItem(GuiItem.of(Material.BARRIER, "&cNo hay resultados"))
                .setItems(Bukkit.getOnlinePlayers(), target -> new GuiItem(
                        ItemBuilder.of(Material.PLAYER_HEAD).setSkullOwner(target).name("&e" + target.getName()))
                        .onPress(click -> click.message("&7Elegiste a &f" + target.getName())))
                .build();
    }

    /** 3. Opciones que leen y guardan tus propios datos. */
    public static Menu optionsMenu() {
        return Menu.create("&8Opciones", "V.P.I.C..")
                .background(Material.GRAY_STAINED_GLASS_PANE)
                .bind('V', Buttons.back())
                .bind('P', Buttons.toggle("&ePvP",
                        p -> PVP.getOrDefault(p.getUniqueId(), false),
                        (p, value) -> PVP.put(p.getUniqueId(), value)))
                .bind('I', Buttons.cycle(Material.BOOK, "&eIdioma", List.of("Español", "English", "Français"),
                        p -> LANGUAGE.getOrDefault(p.getUniqueId(), "Español"),
                        (p, value) -> LANGUAGE.put(p.getUniqueId(), value)))
                .bind('C', Buttons.counter(Material.EMERALD, "&eCantidad", 1, 64,
                        p -> AMOUNT.getOrDefault(p.getUniqueId(), 1),
                        (p, value) -> AMOUNT.put(p.getUniqueId(), value)));
    }

    /** 4. Confirmación: al responder se vuelve al menú anterior. */
    public static ConfirmMenu deleteMenu() {
        return ConfirmMenu.create("&c¿Borrar tus datos?")
                .onConfirm(p -> {
                    PVP.remove(p.getUniqueId());
                    AMOUNT.remove(p.getUniqueId());
                    LANGUAGE.remove(p.getUniqueId());
                    p.sendMessage("Datos borrados");
                });
    }

    /** 5. Pedir un texto por el chat. */
    public static void askName(Player player) {
        ChatPrompt.create("&eEscribe el nombre de tu casa:")
                .validate(text -> text.length() <= 16, "&cMáximo 16 letras")
                .ask(player, text -> player.sendMessage("Casa creada: " + text));
    }

    /** 6. Reloj que se actualiza cada segundo. */
    public static Menu clockMenu() {
        return Menu.create(1, "&8Reloj")
                .refreshEvery(20)
                .set(4, GuiItem.dynamic(p -> ItemBuilder.of(Material.CLOCK)
                        .name("&eHora del mundo")
                        .lore("&f" + p.getWorld().getTime())
                        .build()));
    }

    /** 7. Contenido que tarda en cargar, por ejemplo de una base de datos. */
    public static PagedGui slowMenu() {
        PagedGui gui = PagedGui.builder().setRows(4).setTitle("&8Ranking").autoNavigation().build();
        gui.loadContent(() -> List.of(GuiItem.of(Material.GOLD_INGOT, "&61º puesto")));
        return gui;
    }

    /** 8. Animación por fotogramas. */
    public static AnimatedGui animatedMenu(Plugin plugin) {
        AnimatedGui gui = new AnimatedGui(plugin, 1, "&8Animado");
        gui.addFrame(0, List.of(GuiItem.of(Material.DIAMOND, "&bUno")), 20);
        gui.addFrame(1, List.of(GuiItem.of(Material.EMERALD, "&aDos")), 20);
        return gui;
    }

    /** 9. Slot donde el jugador deja un item. Al cerrar se le devuelve. */
    public static Menu sellMenu() {
        Menu menu = Menu.create(1, "&8Vender diamantes");
        menu.addInputSlot(new InputSlot(4)
                .setValidator(item -> item.getType() == Material.DIAMOND)
                .setPlaceholder(ItemBuilder.of(Material.LIGHT_BLUE_STAINED_GLASS_PANE).name("&7Pon aquí").build()));
        menu.set(8, GuiItem.of(Material.GOLD_INGOT, "&6Vender").onPress(click -> {
            ItemStack item = menu.getInputSlot(4).getCurrentItem();
            if (item == null) {
                click.message("&cPrimero pon diamantes");
                return;
            }
            menu.getInputSlot(4).clearItem();
            click.refresh();
            click.message("&aVendiste " + item.getAmount() + " diamantes");
        }));
        return menu;
    }

    /** 10. Cofre virtual que solo acepta minerales. */
    public static VirtualInventory oreChest() {
        VirtualInventory chest = new VirtualInventory(3, "&8Minerales");
        chest.setItemFilter(item -> item.getType().name().endsWith("_ORE"));
        chest.setOnItemAdd((p, item) -> p.sendMessage("Guardaste " + item.getAmount()));
        return chest;
    }
}
