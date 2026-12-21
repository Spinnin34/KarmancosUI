package p.karmancos.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * Botones listos para usar. Los que guardan un valor lo leen y escriben con las
 * funciones que les pasas, así que tus datos siguen siendo la única fuente de verdad.
 */
public final class Buttons {

    private Buttons() {
    }

    /** Botón que cierra el menú. */
    public static GuiItem close() {
        return GuiItem.of(Material.BARRIER, "&cCerrar").onPress(GuiClick::close);
    }

    /** Botón que vuelve al menú anterior, o cierra si no hay ninguno. */
    public static GuiItem back() {
        return GuiItem.of(Material.ARROW, "&eVolver").onPress(GuiClick::back);
    }

    /** Botón que abre otro menú. Se crea en cada clic, así que siempre está actualizado. */
    public static GuiItem open(GuiItem item, Function<Player, BaseGui> menu) {
        return item.onPress(click -> click.open(menu.apply(click.player())));
    }

    /**
     * Interruptor activado/desactivado.
     *
     * <pre>{@code
     * Buttons.toggle("&ePvP", p -> datos.pvp(p), (p, activo) -> datos.setPvp(p, activo))
     * }</pre>
     */
    public static GuiItem toggle(String name, Predicate<Player> getter, BiConsumer<Player, Boolean> setter) {
        return toggle(
                ItemBuilder.of(Material.LIME_DYE).name(name).lore("&aActivado", "", "&7Clic para desactivar"),
                ItemBuilder.of(Material.GRAY_DYE).name(name).lore("&cDesactivado", "", "&7Clic para activar"),
                getter, setter);
    }

    /** Interruptor con un aspecto propio para cada estado. */
    public static GuiItem toggle(ItemBuilder on, ItemBuilder off,
                                 Predicate<Player> getter, BiConsumer<Player, Boolean> setter) {
        return GuiItem.dynamic(player -> (getter.test(player) ? on : off).build())
                .onPress(click -> {
                    setter.accept(click.player(), !getter.test(click.player()));
                    click.refresh();
                });
    }

    /** Selector entre varias opciones, mostradas con {@code toString()}. */
    public static <T> GuiItem cycle(Material material, String name, List<T> options,
                                    Function<Player, T> getter, BiConsumer<Player, T> setter) {
        return cycle(material, name, options, String::valueOf, getter, setter);
    }

    /**
     * Selector entre varias opciones: clic izquierdo avanza y clic derecho retrocede.
     *
     * @param label texto que se muestra para cada opción
     */
    public static <T> GuiItem cycle(Material material, String name, List<T> options, Function<T, String> label,
                                    Function<Player, T> getter, BiConsumer<Player, T> setter) {
        if (options.isEmpty()) {
            throw new IllegalArgumentException("El selector \"" + name + "\" necesita al menos una opción");
        }
        List<T> values = List.copyOf(options);
        return GuiItem.dynamic(player -> {
            T selected = getter.apply(player);
            List<String> lore = new ArrayList<>();
            for (T value : values) {
                lore.add((value.equals(selected) ? "&a▶ " : "&8  ") + label.apply(value));
            }
            lore.add("");
            lore.add("&7Clic izquierdo: siguiente");
            lore.add("&7Clic derecho: anterior");
            return ItemBuilder.of(material).name(name).setLoreFromStrings(lore).build();
        }).onPress(click -> {
            int current = values.indexOf(getter.apply(click.player()));
            int next = current + (click.isRight() ? -1 : 1);
            setter.accept(click.player(), values.get(Math.floorMod(next, values.size())));
            click.refresh();
        });
    }

    /**
     * Contador: clic izquierdo suma y clic derecho resta (de 10 en 10 con shift), sin salir de los límites.
     */
    public static GuiItem counter(Material material, String name, int min, int max,
                                  ToIntFunction<Player> getter, BiConsumer<Player, Integer> setter) {
        if (min > max) {
            throw new IllegalArgumentException("El mínimo (" + min + ") es mayor que el máximo (" + max + ")");
        }
        return GuiItem.dynamic(player -> {
            int value = getter.applyAsInt(player);
            return ItemBuilder.of(material).name(name).amount(value)
                    .lore("&7Valor: &f" + value, "", "&7Clic izquierdo: &a+1 &7(shift: &a+10&7)",
                            "&7Clic derecho: &c-1 &7(shift: &c-10&7)")
                    .build();
        }).onPress(click -> {
            long step = (click.isShift() ? 10 : 1) * (click.isRight() ? -1 : 1);
            long value = getter.applyAsInt(click.player()) + step;
            setter.accept(click.player(), (int) Math.max(min, Math.min(max, value)));
            click.refresh();
        });
    }
}
