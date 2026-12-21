package p.karmancos.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;

import java.util.List;
import java.util.function.Consumer;

/**
 * La forma más sencilla de crear un menú.
 *
 * <pre>{@code
 * Menu.create("&8Tienda",
 *         "#########",
 *         "#...D...#",
 *         "#########")
 *     .bind('#', Material.GRAY_STAINED_GLASS_PANE)
 *     .bind('D', GuiItem.of(Material.DIAMOND, "&bDiamante", "&7Precio: &f100")
 *             .onPress(click -> click.message("&a¡Comprado!")))
 *     .open(player);
 * }</pre>
 *
 * Crea un menú nuevo por jugador si su contenido depende del jugador: todos los que
 * miran el mismo menú comparten los mismos items.
 */
public class Menu extends BaseGui {

    private Layout layout;
    private GuiItem background;

    protected Menu(int rows, String title) {
        super(rows, title);
    }

    protected Menu(int rows, Component title) {
        super(rows, title);
    }

    protected Menu(InventoryType type, String title) {
        super(type, title);
    }

    // ─── Crear ──────────────────────────────────────────────────

    /** Menú vacío de 1 a 6 filas. */
    public static Menu create(int rows, String title) {
        return new Menu(rows, title);
    }

    public static Menu create(int rows, Component title) {
        return new Menu(rows, title);
    }

    /** Menú con otra forma: tolva, dispensador, etc. */
    public static Menu create(InventoryType type, String title) {
        return new Menu(type, title);
    }

    /** Menú dibujado con texto; el número de filas sale del dibujo. Ver {@link #bind(char, GuiItem)}. */
    public static Menu create(String title, String... rows) {
        Layout layout = Layout.of(rows);
        Menu menu = new Menu(layout.rows(), title);
        menu.layout = layout;
        return menu;
    }

    // ─── Contenido ──────────────────────────────────────────────

    /** Pone el item en todos los slots del dibujo que tengan ese carácter. */
    public Menu bind(char key, GuiItem item) {
        for (int slot : slotsOf(key)) {
            setItem(slot, item);
        }
        return this;
    }

    /** Decoración sin nombre ni acción. */
    public Menu bind(char key, Material decoration) {
        return bind(key, GuiItem.filler(decoration));
    }

    /** Reparte los items, en orden, entre los slots con ese carácter. Los que no caben se ignoran. */
    public Menu bind(char key, List<GuiItem> items) {
        List<Integer> slots = slotsOf(key);
        for (int i = 0; i < slots.size(); i++) {
            setItem(slots.get(i), i < items.size() ? items.get(i) : null);
        }
        return this;
    }

    /** Pone un item en un slot (el primero es el 0). */
    public Menu set(int slot, GuiItem item) {
        setItem(slot, item);
        return this;
    }

    /** Pone un item por fila y columna (las primeras son la 0). */
    public Menu set(int row, int column, GuiItem item) {
        setItem(row, column, item);
        return this;
    }

    /** Rodea el menú con una decoración. */
    public Menu border(Material material) {
        fillBorder(GuiItem.filler(material));
        return this;
    }

    /** Rellena los huecos al abrir, así que da igual en qué orden se llame. */
    public Menu background(Material material) {
        this.background = GuiItem.filler(material);
        return this;
    }

    private List<Integer> slotsOf(char key) {
        if (layout == null) {
            throw new IllegalStateException("bind() necesita un dibujo: usa Menu.create(titulo, filas...)");
        }
        List<Integer> slots = layout.slots(key);
        if (slots.isEmpty()) {
            throw new IllegalArgumentException("El dibujo del menú no contiene el carácter '" + key + "'");
        }
        return slots;
    }

    // ─── Comportamiento ─────────────────────────────────────────

    public Menu onOpen(Consumer<Player> action) {
        setOpenAction(event -> action.accept((Player) event.getPlayer()));
        return this;
    }

    public Menu onClose(Consumer<Player> action) {
        setCloseAction(event -> action.accept((Player) event.getPlayer()));
        return this;
    }

    /** Redibuja el menú cada cierto tiempo (20 ticks = 1 segundo). Útil con items dinámicos. */
    public Menu refreshEvery(long ticks) {
        setUpdatePriority(UpdatePriority.IMMEDIATE);
        setAutoUpdate(true, ticks);
        return this;
    }

    /** El jugador no puede cerrar el menú con ESC; solo se cierra desde código. */
    public Menu locked() {
        setPreventClose(true);
        return this;
    }

    @Override
    public void open(Player player) {
        if (background != null) {
            fill(background);
        }
        super.open(player);
    }
}
