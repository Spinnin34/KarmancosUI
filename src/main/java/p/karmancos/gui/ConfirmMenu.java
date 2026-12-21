package p.karmancos.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Pregunta de sí o no. Cerrar el inventario sin elegir cuenta como cancelar.
 *
 * <pre>{@code
 * click.open(ConfirmMenu.create("&c¿Borrar tu casa?")
 *     .onConfirm(player -> casas.borrar(player)));
 * }</pre>
 *
 * Si se abre con {@link GuiClick#open(BaseGui)}, al responder se vuelve al menú anterior,
 * salvo que {@code onConfirm} abra otro.
 */
public class ConfirmMenu extends Menu {

    private static final int CONFIRM_SLOT = 11;
    private static final int SUBJECT_SLOT = 13;
    private static final int CANCEL_SLOT = 15;

    private final Set<UUID> undecided = new HashSet<>();
    private Consumer<Player> confirmAction = player -> { };
    private Consumer<Player> cancelAction = player -> { };

    protected ConfirmMenu(String title) {
        super(3, title);
        background(Material.GRAY_STAINED_GLASS_PANE);
        buttons(GuiItem.of(Material.LIME_CONCRETE, "&aConfirmar"), GuiItem.of(Material.RED_CONCRETE, "&cCancelar"));
    }

    public static ConfirmMenu create(String title) {
        return new ConfirmMenu(title);
    }

    /** Item del centro, para mostrar sobre qué se pregunta. */
    public ConfirmMenu subject(GuiItem item) {
        setItem(SUBJECT_SLOT, item);
        return this;
    }

    /** Cambia el aspecto de los botones. Su acción {@code onPress} se reemplaza. */
    public ConfirmMenu buttons(GuiItem confirm, GuiItem cancel) {
        setItem(CONFIRM_SLOT, confirm.onPress(this::confirm));
        setItem(CANCEL_SLOT, cancel.onPress(this::cancel));
        return this;
    }

    public ConfirmMenu onConfirm(Consumer<Player> action) {
        this.confirmAction = action;
        return this;
    }

    public ConfirmMenu onCancel(Consumer<Player> action) {
        this.cancelAction = action;
        return this;
    }

    private void confirm(GuiClick click) {
        undecided.remove(click.player().getUniqueId());
        confirmAction.accept(click.player());
        // En Bedrock el formulario ya se cerró y no se puede saber si la acción abrió otro
        if (!click.isBedrock() && isViewing(click.player())) {
            click.back();
        }
    }

    private void cancel(GuiClick click) {
        undecided.remove(click.player().getUniqueId());
        cancelAction.accept(click.player());
        if (click.isBedrock() || isViewing(click.player())) {
            click.back();
        }
    }

    @Override
    public void open(Player player) {
        super.open(player);
        if (isViewing(player)) {
            undecided.add(player.getUniqueId());
        }
    }

    @Override
    public void handleClose(InventoryCloseEvent event) {
        super.handleClose(event);
        Player player = (Player) event.getPlayer();
        if (undecided.remove(player.getUniqueId())) {
            cancelAction.accept(player);
        }
    }
}
