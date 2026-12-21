package p.karmancos.gui.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import p.karmancos.gui.GuiItem;
import p.karmancos.gui.ItemBuilder;
import p.karmancos.gui.utils.ColorTranslator;

import java.util.List;
import java.util.Set;

/** Un item de un menú YAML ya leído y validado. */
record ItemSpec(Material material, int amount, String name, List<String> lore, boolean glow, int modelData,
                String texture, String permission, String deniedMessage, String viewPermission, long cooldown,
                List<ActionSpec> actions, List<ActionSpec> rightActions) {

    static ItemSpec parse(String path, ConfigurationSection section, Set<String> knownActions) {
        String materialName = section.getString("material", "");
        Material material = Material.matchMaterial(materialName);
        if (material == null || material.isAir() || !material.isItem()) {
            throw new IllegalArgumentException(path + ".material: \"" + materialName + "\" no es un item de Minecraft");
        }
        String texture = section.getString("texture");
        if (texture != null) {
            try {
                ItemBuilder.of(Material.PLAYER_HEAD).setSkullTexture(texture);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException(path + ".texture: " + ex.getMessage(), ex);
            }
        }
        return new ItemSpec(material, section.getInt("amount", 1), section.getString("name"),
                section.getStringList("lore"), section.getBoolean("glow"), section.getInt("model-data", 0),
                texture, section.getString("permission"),
                section.getString("denied-message", "&cNo tienes permiso para usar esto."),
                section.getString("view-permission"), section.getLong("cooldown", 0),
                ActionSpec.parseAll(path + ".actions", section.getStringList("actions"), knownActions),
                ActionSpec.parseAll(path + ".right-actions", section.getStringList("right-actions"), knownActions));
    }

    GuiItem build(YamlMenus menus) {
        // Sin jugador no se pueden resolver las variables: se dibuja al abrir
        GuiItem item = GuiItem.dynamic(player -> player == null ? null : render(player, menus));
        if (viewPermission != null) {
            item.visibleWhen(player -> player.hasPermission(viewPermission));
        }
        if (permission != null) {
            item.requirePermission(permission)
                    .onDenied(player -> player.sendMessage(ColorTranslator.translate(deniedMessage)));
        }
        if (!actions.isEmpty() || !rightActions.isEmpty()) {
            item.setCooldown(cooldown).onPress(click -> {
                boolean useRight = click.isRight() && !rightActions.isEmpty();
                (useRight ? rightActions : actions).forEach(action -> menus.run(click, action));
            });
        }
        return item;
    }

    private ItemStack render(Player player, YamlMenus menus) {
        ItemBuilder builder = ItemBuilder.of(material).amount(amount);
        if (name != null) builder.name(menus.fill(player, name));
        if (!lore.isEmpty()) {
            builder.setLoreFromStrings(lore.stream().map(line -> menus.fill(player, line)).toList());
        }
        if (glow) builder.glow();
        if (modelData != 0) builder.setCustomModelData(modelData);
        if (texture != null) builder.setSkullTexture(texture);
        return builder.build();
    }
}
