package p.karmancos.gui;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Enhanced GuiItem with multi-click support, cooldowns, and sounds.
 */
public class GuiItem {

    private final ItemProvider itemProvider;
    private Consumer<InventoryClickEvent> action;
    private Consumer<GuiClick> pressAction;
    private final Map<ClickType, Consumer<InventoryClickEvent>> clickActions = new HashMap<>();
    private Sound clickSound;
    private float clickSoundVolume = 1.0f;
    private float clickSoundPitch = 1.0f;
    private Consumer<Player> bedrockAction;
    private String bedrockName;
    private String bedrockImageUrl;
    private Predicate<Player> visibility;
    private Predicate<Player> requirement;
    private Consumer<Player> deniedAction;
    private long cooldownMs = 0;
    private final Map<String, Long> lastClick = new HashMap<>();

    // ─── Constructors ───────────────────────────────────────────

    public GuiItem(ItemStack itemStack) {
        this(itemStack, null);
    }

    public GuiItem(ItemStack itemStack, Consumer<InventoryClickEvent> action) {
        this.itemProvider = player -> itemStack;
        this.action = action;
    }

    public GuiItem(ItemBuilder itemBuilder) {
        this(itemBuilder.build(), null);
    }

    public GuiItem(ItemBuilder itemBuilder, Consumer<InventoryClickEvent> action) {
        this(itemBuilder.build(), action);
    }

    public GuiItem(ItemProvider itemProvider) {
        this(itemProvider, null);
    }

    public GuiItem(ItemProvider itemProvider, Consumer<InventoryClickEvent> action) {
        this.itemProvider = itemProvider;
        this.action = action;
    }

    // ─── Shortcuts ──────────────────────────────────────────────

    /**
     * Create an item in one line: {@code GuiItem.of(Material.DIAMOND, "&bDiamante", "&7Precio: 100")}.
     */
    public static GuiItem of(Material material, String name, String... lore) {
        return new GuiItem(ItemBuilder.of(material).name(name).lore(lore));
    }

    /**
     * Create an item that is rendered again for each player and on every refresh.
     */
    public static GuiItem dynamic(ItemProvider provider) {
        return new GuiItem(provider);
    }

    /**
     * Decoration without name, tooltip or action.
     */
    public static GuiItem filler(Material material) {
        return new GuiItem(ItemBuilder.of(material).name(" ").modifyMeta(meta -> meta.setHideTooltip(true)));
    }

    // ─── Item stack ─────────────────────────────────────────────

    public ItemStack getItemStack(Player player) {
        return isVisibleTo(player) ? itemProvider.getItem(player) : null;
    }

    public ItemStack getItemStack() {
        return getItemStack(null);
    }

    // ─── Conditions ─────────────────────────────────────────────

    /**
     * Show the item only to players that pass the condition. When hidden, the slot is empty and
     * clicks do nothing.
     */
    public GuiItem visibleWhen(Predicate<Player> condition) {
        this.visibility = condition;
        return this;
    }

    public boolean isVisibleTo(Player player) {
        return visibility == null || (player != null && visibility.test(player));
    }

    /**
     * Everyone sees the item, but only players that pass the condition can use it.
     */
    public GuiItem requires(Predicate<Player> condition) {
        this.requirement = condition;
        return this;
    }

    /**
     * Everyone sees the item, but only players with the permission can use it.
     */
    public GuiItem requirePermission(String permission) {
        return requires(player -> player.hasPermission(permission));
    }

    /**
     * What happens when a player fails {@link #requires} or {@link #requirePermission}.
     */
    public GuiItem onDenied(Consumer<Player> action) {
        this.deniedAction = action;
        return this;
    }

    private boolean canUse(Player player) {
        if (!isVisibleTo(player)) {
            return false;
        }
        if (requirement != null && !requirement.test(player)) {
            if (deniedAction != null) deniedAction.accept(player);
            return false;
        }
        return true;
    }

    // ─── Click handling ─────────────────────────────────────────

    /**
     * Set click action for a specific click type.
     */
    public GuiItem onClick(ClickType clickType, Consumer<InventoryClickEvent> action) {
        clickActions.put(clickType, action);
        return this;
    }

    /**
     * Set default click action.
     */
    public GuiItem onClick(Consumer<InventoryClickEvent> action) {
        this.action = action;
        return this;
    }

    /**
     * Set the action to run when the item is pressed, on Java and Bedrock alike.
     * This is the recommended way to handle clicks; see {@link GuiClick}.
     * <p>
     * On Bedrock forms {@link #onBedrockClick(Consumer)} takes priority when both are set.
     */
    public GuiItem onPress(Consumer<GuiClick> action) {
        this.pressAction = action;
        return this;
    }

    /**
     * Get the default click action (may be null).
     */
    public Consumer<InventoryClickEvent> getAction() {
        return this.action;
    }

    /**
     * Set an action that can be executed from a Bedrock form.
     * <p>
     * Bedrock forms do not create Bukkit InventoryClickEvent instances, so
     * callbacks that need only the Player should be registered here.
     */
    public GuiItem onBedrockClick(Consumer<Player> action) {
        this.bedrockAction = action;
        return this;
    }

    /**
     * Get the Bedrock form action, or null when this item only supports Java inventory clicks.
     */
    public Consumer<Player> getBedrockAction() {
        return bedrockAction;
    }

    /**
     * Whether this item does something when pressed from a Bedrock form.
     */
    public boolean isBedrockClickable() {
        return bedrockAction != null || pressAction != null;
    }

    /**
     * Set a custom name for this item when it is rendered as a Bedrock form button.
     */
    public GuiItem setBedrockName(String bedrockName) {
        this.bedrockName = bedrockName;
        return this;
    }

    /**
     * Get the custom Bedrock form button name, or null to use the item display name.
     */
    public String getBedrockName() {
        return bedrockName;
    }

    /**
     * Set a URL image shown next to this item in Bedrock forms.
     */
    public GuiItem setBedrockImageUrl(String bedrockImageUrl) {
        this.bedrockImageUrl = bedrockImageUrl;
        return this;
    }

    /**
     * Get the URL image shown next to this item in Bedrock forms, or null for no image.
     */
    public String getBedrockImageUrl() {
        return bedrockImageUrl;
    }

    /**
     * Execute the Bedrock form action if one is registered.
     *
     * @return true if an action was executed
     */
    public boolean handleBedrockClick(Player player) {
        return handleBedrockClick(player, null);
    }

    /**
     * Execute the Bedrock form action of this item inside the given menu.
     *
     * @return true if an action was executed
     */
    public boolean handleBedrockClick(Player player, BaseGui gui) {
        if (!isBedrockClickable() || player == null) {
            return false;
        }
        if (!canUse(player) || !passesCooldown(player)) {
            return true;
        }
        playClickSound(player);
        if (bedrockAction != null) {
            bedrockAction.accept(player);
        } else {
            pressAction.accept(new GuiClick(player, gui, null));
        }
        return true;
    }

    /**
     * Set click sound.
     */
    public GuiItem setClickSound(Sound sound) {
        this.clickSound = sound;
        return this;
    }

    /**
     * Set click sound with volume and pitch.
     */
    public GuiItem setClickSound(Sound sound, float volume, float pitch) {
        this.clickSound = sound;
        this.clickSoundVolume = volume;
        this.clickSoundPitch = pitch;
        return this;
    }

    /**
     * Set cooldown in milliseconds.
     */
    public GuiItem setCooldown(long cooldownMs) {
        this.cooldownMs = cooldownMs;
        return this;
    }

    /**
     * Handle click event with cooldown, sound, and multi-click support.
     */
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (!canUse(player) || !passesCooldown(player)) {
            return;
        }

        playClickSound(player);

        // Try specific click type action first
        ClickType clickType = event.getClick();
        Consumer<InventoryClickEvent> specificAction = clickActions.get(clickType);
        if (specificAction != null) {
            specificAction.accept(event);
            return;
        }

        // Fallback to default action
        if (action != null) {
            action.accept(event);
        }
        if (pressAction != null) {
            BaseGui gui = event.getInventory().getHolder() instanceof BaseGui holder ? holder : null;
            pressAction.accept(new GuiClick(player, gui, event));
        }
    }

    private boolean passesCooldown(Player player) {
        if (cooldownMs <= 0) {
            return true;
        }
        String key = player.getUniqueId().toString();
        long now = System.currentTimeMillis();
        Long last = lastClick.get(key);
        if (last != null && (now - last) < cooldownMs) {
            return false;
        }
        lastClick.put(key, now);
        return true;
    }

    private void playClickSound(Player player) {
        if (clickSound != null) {
            player.playSound(player.getLocation(), clickSound, clickSoundVolume, clickSoundPitch);
        }
    }
}
