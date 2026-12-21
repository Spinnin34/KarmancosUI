package p.karmancos.gui.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import p.karmancos.gui.Layout;
import p.karmancos.gui.Menu;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Un menú ya leído y validado, listo para crear copias. */
record MenuSpec(String title, List<String> layout, long refreshTicks, Map<Character, ItemSpec> items) {

    static MenuSpec parse(String id, ConfigurationSection section, Set<String> knownActions) {
        List<String> rows = section.getStringList("layout");
        Layout layout;
        try {
            layout = Layout.of(rows.toArray(String[]::new));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(id + ".layout: " + ex.getMessage(), ex);
        }

        Map<Character, ItemSpec> items = new LinkedHashMap<>();
        ConfigurationSection itemSection = section.getConfigurationSection("items");
        if (itemSection != null) {
            for (String key : itemSection.getKeys(false)) {
                String path = id + ".items." + key;
                ConfigurationSection item = itemSection.getConfigurationSection(key);
                if (key.length() != 1 || item == null) {
                    throw new IllegalArgumentException(path + ": cada item necesita un solo carácter y sus opciones");
                }
                if (layout.slots(key.charAt(0)).isEmpty()) {
                    throw new IllegalArgumentException(path + ": ese carácter no aparece en el layout");
                }
                items.put(key.charAt(0), ItemSpec.parse(path, item, knownActions));
            }
        }
        return new MenuSpec(section.getString("title", id), rows, section.getLong("refresh", 0), items);
    }

    Menu build(Player player, YamlMenus menus) {
        Menu menu = Menu.create(menus.fill(player, title), layout.toArray(String[]::new));
        items.forEach((key, item) -> menu.bind(key, item.build(menus)));
        if (refreshTicks > 0) {
            menu.refreshEvery(refreshTicks);
        }
        return menu;
    }
}
