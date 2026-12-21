package p.karmancos.gui;

import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Recuerda por qué menús ha pasado cada jugador. Se usa a través de
 * {@link GuiClick#open(BaseGui)}, {@link GuiClick#back()} y {@link Buttons#back()}.
 * <p>
 * El recorrido solo vale si el jugador sigue en el último menú al que navegó; si abrió otro
 * por su cuenta (con un comando, por ejemplo) se empieza de cero.
 */
final class MenuHistory {

    private static final int MAX_DEPTH = 32;
    private static final Map<UUID, Trail> TRAILS = new HashMap<>();

    private static final class Trail {
        private final Deque<BaseGui> previous = new ArrayDeque<>();
        private BaseGui current;
    }

    private MenuHistory() {
    }

    /** Anota que el jugador pasa de un menú a otro. */
    static void navigate(Player player, BaseGui from, BaseGui to) {
        Trail trail = TRAILS.computeIfAbsent(player.getUniqueId(), id -> new Trail());
        BaseGui origin = from.navigationTarget();
        if (trail.current != origin) {
            trail.previous.clear();
        }
        trail.previous.push(origin);
        if (trail.previous.size() > MAX_DEPTH) {
            trail.previous.removeLast();
        }
        trail.current = to.navigationTarget();
    }

    static boolean canGoBack(Player player, BaseGui from) {
        Trail trail = TRAILS.get(player.getUniqueId());
        return trail != null && from != null
                && trail.current == from.navigationTarget() && !trail.previous.isEmpty();
    }

    /** Saca y devuelve el menú anterior, o null si no hay ninguno. */
    static BaseGui goBack(Player player, BaseGui from) {
        if (!canGoBack(player, from)) return null;
        Trail trail = TRAILS.get(player.getUniqueId());
        trail.current = trail.previous.pop();
        return trail.current;
    }

    static void forget(Player player) {
        TRAILS.remove(player.getUniqueId());
    }
}
