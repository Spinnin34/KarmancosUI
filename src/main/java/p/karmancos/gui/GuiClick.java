package p.karmancos.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import p.karmancos.gui.utils.ColorTranslator;

import java.util.function.Consumer;

/**
 * Un clic sobre un item, con atajos para lo que casi siempre se hace después.
 * Funciona igual en inventarios de Java y en formularios de Bedrock.
 *
 * <pre>{@code
 * GuiItem.of(Material.EMERALD, "&aComprar")
 *     .onPress(click -> {
 *         click.message("&a¡Gracias, " + click.player().getName() + "!");
 *         click.close();
 *     });
 * }</pre>
 */
public final class GuiClick {

    private final Player player;
    private final BaseGui gui;
    private final InventoryClickEvent event;

    GuiClick(Player player, BaseGui gui, InventoryClickEvent event) {
        this.player = player;
        this.gui = gui;
        this.event = event;
    }

    public Player player() {
        return player;
    }

    /** El menú donde se hizo clic. Solo es null si el item se ejecutó fuera de un menú. */
    public BaseGui gui() {
        return gui;
    }

    /** El evento original de Bukkit, o null si el clic viene de un formulario de Bedrock. */
    public InventoryClickEvent event() {
        return event;
    }

    public boolean isBedrock() {
        return event == null;
    }

    /** Tipo de clic. Los formularios de Bedrock siempre cuentan como clic izquierdo. */
    public ClickType type() {
        return event == null ? ClickType.LEFT : event.getClick();
    }

    public boolean isLeft() {
        return type().isLeftClick();
    }

    public boolean isRight() {
        return type().isRightClick();
    }

    public boolean isShift() {
        return type().isShiftClick();
    }

    /** Envía un mensaje con colores: {@code &a}, {@code &#ff8800} o MiniMessage. */
    public void message(String message) {
        player.sendMessage(ColorTranslator.translate(message));
    }

    /** Reproduce un sonido por su nombre de Minecraft, por ejemplo {@code "ui.button.click"}. */
    public void sound(String sound) {
        player.playSound(player.getLocation(), sound, 1f, 1f);
    }

    public void close() {
        player.closeInventory();
    }

    /** Vuelve a dibujar el menú para mostrar cambios. En Bedrock reenvía el formulario. */
    public void refresh() {
        if (gui == null) return;
        if (isBedrock()) {
            gui.tryOpenBedrockForm(player);
        } else {
            gui.updateForPlayer(player);
        }
    }

    /**
     * Abre otro menú, como formulario si el clic vino de Bedrock, y recuerda el actual
     * para poder volver con {@link #back()}.
     */
    public void open(BaseGui next) {
        if (gui != null) {
            MenuHistory.navigate(player, gui, next);
        }
        show(next);
    }

    /** Vuelve al menú anterior. Si no hay ninguno, cierra el actual. */
    public void back() {
        BaseGui previous = MenuHistory.goBack(player, gui);
        if (previous != null) {
            show(previous);
        } else {
            close();
        }
    }

    /** Cierra el menú y pide un texto por el chat. Ver {@link ChatPrompt} para más opciones. */
    public void ask(String question, Consumer<String> answer) {
        ChatPrompt.create(question).ask(player, answer);
    }

    private void show(BaseGui next) {
        if (isBedrock()) {
            next.openAdaptive(player);
        } else {
            next.open(player);
        }
    }
}
