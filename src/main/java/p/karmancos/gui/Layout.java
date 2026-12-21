package p.karmancos.gui;

import java.util.ArrayList;
import java.util.List;

/**
 * Dibujo de un menú con texto: una cadena por fila y un carácter por slot.
 * Los espacios se ignoran, así que {@code "# # #"} y {@code "###"} son iguales.
 */
public final class Layout {

    private static final int COLUMNS = 9;

    private final String slots;

    private Layout(String slots) {
        this.slots = slots;
    }

    /**
     * @throws IllegalArgumentException si hay menos de 1 o más de 6 filas, o una fila no tiene 9 caracteres
     */
    public static Layout of(String... rows) {
        if (rows.length < 1 || rows.length > 6) {
            throw new IllegalArgumentException("Un menú necesita entre 1 y 6 filas, pero tiene " + rows.length);
        }
        StringBuilder slots = new StringBuilder();
        for (int i = 0; i < rows.length; i++) {
            String row = rows[i].replace(" ", "");
            if (row.length() != COLUMNS) {
                throw new IllegalArgumentException("La fila " + (i + 1) + " (\"" + rows[i] + "\") tiene "
                        + row.length() + " caracteres y necesita " + COLUMNS);
            }
            slots.append(row);
        }
        return new Layout(slots.toString());
    }

    public int rows() {
        return slots.length() / COLUMNS;
    }

    /** Slots donde aparece el carácter, de izquierda a derecha y de arriba a abajo. */
    public List<Integer> slots(char key) {
        List<Integer> found = new ArrayList<>();
        for (int slot = 0; slot < slots.length(); slot++) {
            if (slots.charAt(slot) == key) found.add(slot);
        }
        return found;
    }
}
