package p.karmancos.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import p.karmancos.gui.utils.ColorTranslator;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Pide un texto al jugador por el chat. Su mensaje no lo ve nadie más y la respuesta
 * llega en el hilo principal, así que se puede abrir un menú directamente.
 *
 * <pre>{@code
 * ChatPrompt.create("&eEscribe el nombre de tu casa:")
 *     .validate(texto -> texto.length() <= 16, "&cMáximo 16 letras")
 *     .onCancel(p -> menu.open(p))
 *     .ask(player, texto -> casas.crear(player, texto));
 * }</pre>
 */
public final class ChatPrompt {

    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();

    private record Pending(ChatPrompt prompt, Plugin plugin, Consumer<String> answer, BukkitTask timeout) {
    }

    private final String question;
    private Predicate<String> validator = text -> true;
    private String errorMessage = "&cEse texto no es válido, inténtalo de nuevo.";
    private String cancelWord = "cancelar";
    private int timeoutSeconds = 60;
    private Consumer<Player> cancelAction = player -> { };

    private ChatPrompt(String question) {
        this.question = question;
    }

    public static ChatPrompt create(String question) {
        return new ChatPrompt(question);
    }

    /** Si el texto no pasa la condición se muestra el error y se sigue esperando. */
    public ChatPrompt validate(Predicate<String> validator, String errorMessage) {
        this.validator = validator;
        this.errorMessage = errorMessage;
        return this;
    }

    /** Palabra que cancela la pregunta (por defecto "cancelar"). */
    public ChatPrompt cancelWord(String word) {
        this.cancelWord = word;
        return this;
    }

    /** Segundos de espera antes de cancelar (por defecto 60). */
    public ChatPrompt timeout(int seconds) {
        this.timeoutSeconds = Math.max(1, seconds);
        return this;
    }

    /** Se ejecuta si el jugador cancela, tarda demasiado, se desconecta o recibe otra pregunta. */
    public ChatPrompt onCancel(Consumer<Player> action) {
        this.cancelAction = action;
        return this;
    }

    /** Cierra el inventario, envía la pregunta y espera la respuesta. */
    public void ask(Player player, Consumer<String> answer) {
        Plugin plugin = KarmancosUI.getPlugin();
        if (plugin == null) {
            throw new IllegalStateException("Llama a KarmancosUI.register(plugin) antes de usar ChatPrompt");
        }
        cancel(player);
        player.closeInventory();
        BukkitTask timeout = Bukkit.getScheduler().runTaskLater(plugin, () -> cancel(player), timeoutSeconds * 20L);
        PENDING.put(player.getUniqueId(), new Pending(this, plugin, answer, timeout));
        player.sendMessage(ColorTranslator.translate(question));
        player.sendMessage(ColorTranslator.translate("&7Escribe &f" + cancelWord + " &7para cancelar."));
    }

    /**
     * Recibe un mensaje de chat, desde cualquier hilo.
     *
     * @return true si era la respuesta a una pregunta y no debe mostrarse en el chat
     */
    static boolean receive(Player player, String text) {
        Pending pending = PENDING.get(player.getUniqueId());
        if (pending == null) return false;
        Bukkit.getScheduler().runTask(pending.plugin(), () -> pending.prompt().process(player, text.trim(), pending));
        return true;
    }

    private void process(Player player, String text, Pending pending) {
        if (PENDING.get(player.getUniqueId()) != pending) return; // ya respondida o cancelada
        if (text.equalsIgnoreCase(cancelWord)) {
            cancel(player);
        } else if (!validator.test(text)) {
            player.sendMessage(ColorTranslator.translate(errorMessage));
        } else {
            PENDING.remove(player.getUniqueId());
            pending.timeout().cancel();
            pending.answer().accept(text);
        }
    }

    /** Cancela la pregunta pendiente del jugador, si tiene alguna. */
    public static void cancel(Player player) {
        Pending pending = PENDING.remove(player.getUniqueId());
        if (pending != null) {
            pending.timeout().cancel();
            pending.prompt().cancelAction.accept(player);
        }
    }

    static void forgetAll(Plugin plugin) {
        PENDING.values().removeIf(pending -> pending.plugin() == plugin);
    }
}
