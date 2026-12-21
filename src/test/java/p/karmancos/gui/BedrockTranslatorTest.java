package p.karmancos.gui;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import p.karmancos.gui.bedrock.BedrockFormButton;
import p.karmancos.gui.bedrock.BedrockFormOptions;
import p.karmancos.gui.bedrock.BedrockMenuTranslator;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BedrockTranslatorTest extends GuiTestBase {

    @Test
    void onlyActionableItemsBecomeButtonsWithNameAndImage() {
        BaseGui gui = new BaseGui(1, "Tienda") {};
        gui.setItem(0, new GuiItem(new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE)));
        gui.setItem(1, new GuiItem(new ItemBuilder(Material.DIAMOND).setDisplayName("&bJava"))
                .setBedrockName("Comprar")
                .setBedrockImageUrl("https://example.com/diamond.png")
                .onBedrockClick(p -> { }));

        List<BedrockFormButton> buttons = BedrockMenuTranslator
                .translate(gui, player, BedrockFormOptions.defaults()).buttons();

        assertEquals(1, buttons.size());
        assertEquals("Comprar", buttons.getFirst().text());
        assertEquals("https://example.com/diamond.png", buttons.getFirst().imageUrl());
    }
}
