package p.karmancos.gui.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Una línea como {@code "[message] &aHola"}. */
record ActionSpec(String name, String argument) {

    private static final Pattern FORMAT = Pattern.compile("\\[([^\\[\\]\\s]+)]\\s*(.*)");

    static List<ActionSpec> parseAll(String path, List<String> lines, Set<String> known) {
        List<ActionSpec> parsed = new ArrayList<>();
        for (String line : lines) {
            Matcher matcher = FORMAT.matcher(line.trim());
            if (!matcher.matches()) {
                throw new IllegalArgumentException(path + ": la acción \"" + line
                        + "\" debe tener la forma \"[accion] texto\"");
            }
            String name = matcher.group(1).toLowerCase(Locale.ROOT);
            if (!known.contains(name)) {
                throw new IllegalArgumentException(path + ": la acción [" + name + "] no existe. Disponibles: "
                        + String.join(", ", new TreeSet<>(known)));
            }
            parsed.add(new ActionSpec(name, matcher.group(2)));
        }
        return parsed;
    }
}
