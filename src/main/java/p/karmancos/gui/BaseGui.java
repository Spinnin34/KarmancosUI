package p.karmancos.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import p.karmancos.gui.bedrock.BedrockFormOptions;
import p.karmancos.gui.bedrock.BedrockFormService;
import p.karmancos.gui.utils.ColorTranslator;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Enhanced BaseGui - core of the KarmancosGUI library.
 * <p>
 * Features:
 * - No getInstance() dependency — plugin is injected or resolved automatically
 * - Auto-update system with configurable intervals
 * - Memory-optimized viewer tracking
 * - Slot-level update timestamps
 * - Concurrent access support
 * - Player inventory interaction control
 * - Drag event handling
 * - Structure-based layout support
 * - PreventClose with next-tick reopen
 * - InputSlot support — interactive slots where players can place/take items with anti-dupe protection
 */
public abstract class BaseGui implements InventoryHolder {

    private static final LegacyComponentSerializer LEGACY_TITLE = LegacyComponentSerializer.builder()
            .hexColors().useUnusualXRepeatedCharacterHexFormat().build();

    protected Inventory inventory;
    protected final Map<Integer, GuiItem> items;
    /** Interactive input slots indexed by their slot number. */
    protected final Map<Integer, InputSlot> inputSlots = new LinkedHashMap<>();
    protected Component title;
    private boolean titleChanged = false;
    protected int rows;
    protected InventoryType type;
    protected Consumer<InventoryCloseEvent> closeAction;
    protected Consumer<InventoryOpenEvent> openAction;
    protected Consumer<InventoryClickEvent> outsideClickAction;
    protected Consumer<InventoryClickEvent> playerInventoryClickAction;
    protected Consumer<InventoryDragEvent> dragAction;
    protected boolean preventClose = false;
    protected boolean allowPlayerInventoryClick = false;
    protected boolean allowDrag = false;
    protected final Set<UUID> viewers = ConcurrentHashMap.newKeySet();
    protected BukkitTask updateTask;
    protected boolean autoUpdate = false;
    protected long updateInterval = 20L;
    protected final Map<Integer, Long> slotUpdateTimestamps = new ConcurrentHashMap<>();
    protected UpdatePriority updatePriority = UpdatePriority.NORMAL;
    protected Plugin plugin;
    /** Menu that contains this one, such as the TabGui of a tab. */
    private BaseGui container;

    // ─── Constructors ───────────────────────────────────────────

    public BaseGui(int rows, Component title) {
        this.rows = Math.max(1, Math.min(6, rows));
        this.title = title;
        this.items = new ConcurrentHashMap<>();
        this.inventory = Bukkit.createInventory(this, this.rows * 9, title);
        this.type = InventoryType.CHEST;
    }

    public BaseGui(int rows, String title) {
        this(rows, ColorTranslator.translate(title));
    }

    public BaseGui(InventoryType type, Component title) {
        this.type = type;
        this.title = title;
        this.rows = 0;
        this.items = new ConcurrentHashMap<>();
        this.inventory = Bukkit.createInventory(this, type, title);
    }

    public BaseGui(InventoryType type, String title) {
        this(type, ColorTranslator.translate(title));
    }

    // ─── Plugin injection ───────────────────────────────────────

    public void setPlugin(Plugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Plugin used to schedule tasks: the injected one, the one registered through
     * {@link KarmancosUI#register(Plugin)} or the plugin that contains this library.
     */
    protected Plugin getPlugin() {
        if (plugin != null) return plugin;
        Plugin registered = KarmancosUI.getPlugin();
        if (registered != null) return registered;
        try {
            return JavaPlugin.getProvidingPlugin(BaseGui.class);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return null;
        }
    }

    // ─── Navigation ─────────────────────────────────────────────

    void setContainer(BaseGui container) {
        this.container = container;
    }

    /** The menu to open in order to come back here. */
    BaseGui navigationTarget() {
        return container != null ? container.navigationTarget() : this;
    }

    // ─── Item management ────────────────────────────────────────

    /**
     * Set an item at a specific slot. A null item clears the slot.
     * Slots used by an {@link InputSlot} are left untouched.
     */
    public void setItem(int slot, GuiItem item) {
        if (slot < 0 || slot >= inventory.getSize() || inputSlots.containsKey(slot)) return;
        if (item == null) {
            removeItem(slot);
            return;
        }
        items.put(slot, item);
        slotUpdateTimestamps.put(slot, System.currentTimeMillis());

        Player viewer = firstViewer();
        if (viewer != null) {
            inventory.setItem(slot, item.getItemStack(viewer));
            return;
        }
        try {
            inventory.setItem(slot, item.getItemStack(null));
        } catch (RuntimeException e) {
            // Item provider requires player — resolved on open()
            inventory.setItem(slot, null);
        }
    }

    Player firstViewer() {
        for (UUID viewerId : viewers) {
            Player viewer = Bukkit.getPlayer(viewerId);
            if (viewer != null) return viewer;
        }
        return null;
    }

    /**
     * Set an item at row, column (0-based).
     */
    public void setItem(int row, int col, GuiItem item) {
        setItem(row * 9 + col, item);
    }

    /**
     * Remove an item from a slot.
     */
    public void removeItem(int slot) {
        items.remove(slot);
        if (slot >= 0 && slot < inventory.getSize()) {
            inventory.setItem(slot, null);
        }
    }

    /**
     * Get the GuiItem at a specific slot.
     */
    public GuiItem getItem(int slot) {
        return items.get(slot);
    }

    /**
     * Return an immutable view of the regular GUI items, indexed by inventory slot.
     */
    public Map<Integer, GuiItem> getItems() {
        return Collections.unmodifiableMap(items);
    }

    /**
     * Update a single slot for all viewers.
     */
    public void updateSlot(int slot) {
        GuiItem item = items.get(slot);
        if (item == null) return;

        for (UUID viewerId : viewers) {
            Player viewer = Bukkit.getPlayer(viewerId);
            if (viewer != null && viewer.isOnline()) {
                ItemStack itemStack = item.getItemStack(viewer);
                inventory.setItem(slot, itemStack);
            }
        }
        slotUpdateTimestamps.put(slot, System.currentTimeMillis());
    }

    /**
     * Update a specific slot for a specific player.
     */
    public void updateSlot(int slot, Player player) {
        GuiItem item = items.get(slot);
        if (item == null) return;

        ItemStack itemStack = item.getItemStack(player);
        if (player.getOpenInventory().getTopInventory().equals(inventory)) {
            inventory.setItem(slot, itemStack);
        }
        slotUpdateTimestamps.put(slot, System.currentTimeMillis());
    }

    /**
     * Add an item to the first empty slot.
     */
    public void addItem(GuiItem item) {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack is = inventory.getItem(slot);
            if (!items.containsKey(slot) && !inputSlots.containsKey(slot)
                    && (is == null || is.getType().isAir())) {
                setItem(slot, item);
                return;
            }
        }
    }

    /**
     * Fill all empty slots with an item.
     */
    public void fill(GuiItem item) {
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack is = inventory.getItem(i);
            // A registered item may still be invisible because it needs a player to render
            if (!items.containsKey(i) && (is == null || is.getType().isAir())) {
                setItem(i, item);
            }
        }
    }

    /**
     * Fill the border of the inventory.
     */
    public void fillBorder(GuiItem item) {
        if (type != InventoryType.CHEST || rows == 0) return;

        int size = inventory.getSize();
        int rowCount = size / 9;

        for (int i = 0; i < 9; i++) {
            setItem(i, item);
            setItem(size - 9 + i, item);
        }

        for (int i = 1; i < rowCount - 1; i++) {
            setItem(i * 9, item);
            setItem(i * 9 + 8, item);
        }
    }

    /**
     * Fill a specific row (0-based).
     */
    public void fillRow(int row, GuiItem item) {
        if (row < 0 || row >= rows) return;
        int startSlot = row * 9;
        for (int i = 0; i < 9; i++) {
            setItem(startSlot + i, item);
        }
    }

    /**
     * Fill a specific column (0-based, 0-8).
     */
    public void fillColumn(int column, GuiItem item) {
        if (column < 0 || column >= 9) return;
        for (int i = 0; i < rows; i++) {
            setItem(i * 9 + column, item);
        }
    }

    /**
     * Fill a rectangular area (inclusive, 0-based).
     */
    public void fillArea(int startRow, int startCol, int endRow, int endCol, GuiItem item) {
        for (int row = startRow; row <= endRow && row < rows; row++) {
            for (int col = startCol; col <= endCol && col < 9; col++) {
                setItem(row * 9 + col, item);
            }
        }
    }

    /**
     * Clear all items.
     */
    public void clear() {
        items.clear();
        inventory.clear();
        slotUpdateTimestamps.clear();
        // Re-render input slot placeholders so they are not wiped
        renderInputSlots();
    }

    // ─── InputSlot management ────────────────────────────────────

    /**
     * Register an {@link InputSlot} in this GUI.
     * An InputSlot is a slot where the player can freely place and take items,
     * with optional validation, placeholder and change callbacks.
     * <p>
     * The slot must not overlap with a normal {@link GuiItem} slot — if it does,
     * the InputSlot takes priority and the GuiItem is removed.
     *
     * @param inputSlot the slot to register
     * @return this (fluent)
     */
    public BaseGui addInputSlot(InputSlot inputSlot) {
        int s = inputSlot.getSlot();
        if (s < 0 || s >= inventory.getSize()) return this;
        // Remove any static GuiItem that was occupying the same slot
        items.remove(s);
        inputSlots.put(s, inputSlot);
        inventory.setItem(s, inputSlot.getRenderedItem());
        return this;
    }

    /**
     * Remove the {@link InputSlot} at the given slot index.
     * Any item currently held in that slot is dropped — see {@link #removeInputSlot(int, Player)}.
     *
     * @param slot the inventory slot index
     */
    public void removeInputSlot(int slot) {
        InputSlot is = inputSlots.remove(slot);
        if (is != null) {
            inventory.setItem(slot, null);
        }
    }

    /**
     * Remove the {@link InputSlot} at the given slot index, returning the stored item to the player.
     *
     * @param slot   the inventory slot index
     * @param player the player that receives the item (if any)
     */
    public void removeInputSlot(int slot, Player player) {
        InputSlot is = inputSlots.remove(slot);
        if (is != null) {
            ItemStack stored = is.getCurrentItem();
            if (stored != null && player != null) {
                Map<Integer, ItemStack> leftover = player.getInventory().addItem(stored);
                // Drop leftovers at feet to prevent item loss
                leftover.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
            }
            inventory.setItem(slot, null);
        }
    }

    /**
     * Get the {@link InputSlot} registered at the given index, or {@code null}.
     *
     * @param slot the inventory slot index
     */
    public InputSlot getInputSlot(int slot) {
        return inputSlots.get(slot);
    }

    /**
     * Return an unmodifiable view of all registered InputSlots.
     */
    public Collection<InputSlot> getInputSlots() {
        return Collections.unmodifiableCollection(inputSlots.values());
    }

    /**
     * Clear every InputSlot, returning all stored items to the given player.
     * Pass {@code null} to drop items at the player's last location instead.
     *
     * @param player the player that receives the items, or {@code null} to discard
     */
    public void clearInputSlots(Player player) {
        for (InputSlot is : inputSlots.values()) {
            ItemStack stored = is.getCurrentItem();
            if (stored != null) {
                if (player != null) {
                    Map<Integer, ItemStack> leftover = player.getInventory().addItem(stored);
                    leftover.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
                }
                is.setCurrentItemSilent(null);
            }
            inventory.setItem(is.getSlot(), is.getRenderedItem());
        }
    }

    /** Re-render every InputSlot in the inventory (placeholder or real item). */
    protected void renderInputSlots() {
        for (InputSlot is : inputSlots.values()) {
            inventory.setItem(is.getSlot(), is.getRenderedItem());
        }
    }

    // ─── Open / Close ───────────────────────────────────────────

    /**
     * Open the GUI for a player.
     */
    public void open(Player player) {
        for (Map.Entry<Integer, GuiItem> entry : items.entrySet()) {
            inventory.setItem(entry.getKey(), entry.getValue().getItemStack(player));
        }
        // Render input slots (real item or placeholder) on top of static items
        renderInputSlots();

        viewers.add(player.getUniqueId());
        player.openInventory(inventory);

        // Reopening the same menu fires a close event that removes the viewer, and another
        // plugin may cancel the opening: trust what the player is really looking at.
        if (!isViewing(player)) {
            viewers.remove(player.getUniqueId());
            return;
        }
        viewers.add(player.getUniqueId());
        if (titleChanged) {
            sendTitle(player);
        }

        if (autoUpdate && updateTask == null) {
            startAutoUpdate();
        }
    }

    /**
     * Whether the player is looking at this inventory right now.
     */
    public boolean isViewing(Player player) {
        return inventory.equals(player.getOpenInventory().getTopInventory());
    }

    /**
     * Open as a Bedrock form when the player is detected as Bedrock, otherwise
     * open the regular Java inventory.
     */
    public void openAdaptive(Player player) {
        openAdaptive(player, BedrockFormOptions.defaults());
    }

    /**
     * Open as a Bedrock form with custom translation options when possible,
     * otherwise open the regular Java inventory.
     */
    public void openAdaptive(Player player, BedrockFormOptions options) {
        if (player == null) {
            return;
        }
        if (!tryOpenBedrockForm(player, options)) {
            open(player);
        }
    }

    /**
     * Try to open this GUI as a Bedrock SimpleForm.
     *
     * @return true when a form was sent through Geyser/Floodgate
     */
    public boolean tryOpenBedrockForm(Player player) {
        return tryOpenBedrockForm(player, BedrockFormOptions.defaults());
    }

    /**
     * Try to open this GUI as a Bedrock SimpleForm with custom translation options.
     *
     * @return true when a form was sent through Geyser/Floodgate
     */
    public boolean tryOpenBedrockForm(Player player, BedrockFormOptions options) {
        if (player == null) {
            return false;
        }
        prepareForBedrockForm(player);
        return BedrockFormService.open(this, player, options);
    }

    /**
     * Hook for dynamic GUI implementations that need to render their current
     * state before being translated into a Bedrock form.
     */
    protected void prepareForBedrockForm(Player player) {
    }

    /**
     * Close the GUI for a specific player, even when {@link #setPreventClose(boolean)} is enabled.
     */
    public void close(Player player) {
        viewers.remove(player.getUniqueId());
        player.closeInventory();

        if (viewers.isEmpty() && updateTask != null) {
            stopAutoUpdate();
        }
    }

    /**
     * Close the GUI for all viewers.
     */
    public void closeAll() {
        for (UUID viewerId : new ArrayList<>(viewers)) {
            Player viewer = Bukkit.getPlayer(viewerId);
            if (viewer != null && viewer.isOnline()) {
                viewer.closeInventory();
            }
        }
        viewers.clear();
        stopAutoUpdate();
    }

    // ─── Update system ──────────────────────────────────────────

    /**
     * Update all items for all viewers.
     */
    public void update() {
        for (UUID viewerId : viewers) {
            Player viewer = Bukkit.getPlayer(viewerId);
            if (viewer != null && viewer.isOnline()) {
                updateForPlayer(viewer);
            }
        }
    }

    /**
     * Update all items for a specific player.
     */
    public void updateForPlayer(Player player) {
        if (!viewers.contains(player.getUniqueId())) return;

        for (Map.Entry<Integer, GuiItem> entry : items.entrySet()) {
            // Skip slots occupied by an InputSlot so we don't overwrite the player's item
            if (inputSlots.containsKey(entry.getKey())) continue;
            inventory.setItem(entry.getKey(), entry.getValue().getItemStack(player));
        }
        renderInputSlots();
    }

    /**
     * Enable auto-update with custom interval.
     */
    public void setAutoUpdate(boolean autoUpdate, long intervalTicks) {
        this.autoUpdate = autoUpdate;
        this.updateInterval = Math.max(1, intervalTicks);

        if (autoUpdate && !viewers.isEmpty() && updateTask == null) {
            startAutoUpdate();
        } else if (!autoUpdate && updateTask != null) {
            stopAutoUpdate();
        }
    }

    protected void startAutoUpdate() {
        Plugin p = getPlugin();
        if (p == null) return;

        updateTask = Bukkit.getScheduler().runTaskTimer(p, this::update,
                updatePriority.getDelayTicks(), updateInterval);
    }

    protected void stopAutoUpdate() {
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
    }

    // ─── Configuration setters ──────────────────────────────────

    public void setCloseAction(Consumer<InventoryCloseEvent> closeAction) {
        this.closeAction = closeAction;
    }

    public void setOpenAction(Consumer<InventoryOpenEvent> openAction) {
        this.openAction = openAction;
    }

    public void setOutsideClickAction(Consumer<InventoryClickEvent> outsideClickAction) {
        this.outsideClickAction = outsideClickAction;
    }

    public void setPlayerInventoryClickAction(Consumer<InventoryClickEvent> action) {
        this.playerInventoryClickAction = action;
    }

    public void setDragAction(Consumer<InventoryDragEvent> dragAction) {
        this.dragAction = dragAction;
    }

    public void setAllowPlayerInventoryClick(boolean allow) {
        this.allowPlayerInventoryClick = allow;
    }

    public void setAllowDrag(boolean allow) {
        this.allowDrag = allow;
    }

    /**
     * Reopen the menu when the player closes it by hand. Closing it from code or
     * opening another inventory still works.
     */
    public void setPreventClose(boolean preventClose) {
        this.preventClose = preventClose;
    }

    public void setUpdatePriority(UpdatePriority priority) {
        this.updatePriority = priority;
        if (updateTask != null) {
            stopAutoUpdate();
            if (autoUpdate && !viewers.isEmpty()) {
                startAutoUpdate();
            }
        }
    }

    public boolean isPreventClose() {
        return preventClose;
    }

    public Set<UUID> getViewers() {
        return Collections.unmodifiableSet(viewers);
    }

    public int getViewerCount() {
        return viewers.size();
    }

    public int getRows() {
        return rows;
    }

    public int getSize() {
        return inventory.getSize();
    }

    public Component getTitle() {
        return title;
    }

    /**
     * Change the title, also for players that already have the menu open.
     */
    public void setTitle(Component title) {
        if (title.equals(this.title)) return;
        this.title = title;
        this.titleChanged = true;
        for (UUID viewerId : viewers) {
            Player viewer = Bukkit.getPlayer(viewerId);
            if (viewer != null && isViewing(viewer)) {
                sendTitle(viewer);
            }
        }
    }

    public void setTitle(String title) {
        setTitle(ColorTranslator.translate(title));
    }

    @SuppressWarnings("deprecation") // Bukkit has no Component version of InventoryView#setTitle
    private void sendTitle(Player player) {
        player.getOpenInventory().setTitle(LEGACY_TITLE.serialize(title));
    }

    // ─── Event handlers ─────────────────────────────────────────

    /**
     * Handle click events.
     */
    public void handleClick(InventoryClickEvent event) {
        if (event.getClickedInventory() == inventory) {
            int slot = event.getSlot();

            // ── InputSlot takes priority ──────────────────────────
            InputSlot inputSlot = inputSlots.get(slot);
            if (inputSlot != null) {
                inputSlot.handleClick(event);
                // Sync rendered item back to inventory after the interaction
                inventory.setItem(slot, inputSlot.getRenderedItem());
                return;
            }

            // ── Normal GuiItem ────────────────────────────────────
            event.setCancelled(true);
            GuiItem item = items.get(slot);
            if (item != null) {
                item.handleClick(event);
            }
        } else if (event.getClickedInventory() == event.getWhoClicked().getInventory()) {
            // Shift-click never moves items by itself: it is redirected to the first InputSlot that
            // accepts the item. COLLECT_TO_CURSOR (double click) would pull items out of the menu.
            if (event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
                event.setCancelled(true);
                ItemStack moved = event.getCurrentItem();
                for (InputSlot is : inputSlots.values()) {
                    if (is.isEmpty() && tryDepositIntoInputSlot(is, moved, (Player) event.getWhoClicked())) {
                        event.setCurrentItem(null); // remove from player inv
                        return;
                    }
                }
            } else if (event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
                event.setCancelled(true);
            }

            if (!allowPlayerInventoryClick) {
                event.setCancelled(true);
            }
            if (playerInventoryClickAction != null) {
                playerInventoryClickAction.accept(event);
            }
        } else if (event.getClickedInventory() == null) {
            if (outsideClickAction != null) {
                outsideClickAction.accept(event);
            }
        }
    }

    /**
     * Attempt to deposit {@code item} into {@code inputSlot} on behalf of {@code player}.
     * Returns {@code true} if the item was accepted.
     */
    private boolean tryDepositIntoInputSlot(InputSlot inputSlot, ItemStack item, Player player) {
        if (item == null || item.getType().isAir()) return false;
        // Run the InputSlot's validator (package-private accessor)
        java.util.function.Predicate<ItemStack> validator = inputSlot.getValidator();
        if (validator != null && !validator.test(item)) return false;

        inputSlot.setCurrentItemSilent(item);
        inventory.setItem(inputSlot.getSlot(), inputSlot.getRenderedItem());
        inputSlot.fireOnChangeExternal(player, item);
        return true;
    }

    /**
     * Handle drag events.
     */
    public void handleDrag(InventoryDragEvent event) {
        // Block drags that touch any InputSlot or (if !allowDrag) any GUI slot
        for (int slot : event.getRawSlots()) {
            if (slot < inventory.getSize()) {
                if (inputSlots.containsKey(slot) || !allowDrag) {
                    event.setCancelled(true);
                    return;
                }
            }
        }
        if (dragAction != null) {
            dragAction.accept(event);
        }
    }

    /**
     * Handle close events with preventClose support.
     */
    public void handleClose(InventoryCloseEvent event) {
        Player player = (Player) event.getPlayer();
        viewers.remove(player.getUniqueId());

        if (preventClose && event.getReason() == InventoryCloseEvent.Reason.PLAYER) {
            Plugin p = getPlugin();
            if (p != null) {
                Bukkit.getScheduler().runTaskLater(p, () -> {
                    if (player.isOnline() && KarmancosUI.getOpenGui(player) == null) {
                        open(player);
                    }
                }, 1L);
                return;
            }
        }

        // Return items stored in InputSlots to the player who closed the GUI
        if (!inputSlots.isEmpty()) {
            for (InputSlot is : inputSlots.values()) {
                ItemStack stored = is.getCurrentItem();
                if (stored != null) {
                    Map<Integer, ItemStack> leftover = player.getInventory().addItem(stored);
                    leftover.values().forEach(item ->
                            player.getWorld().dropItemNaturally(player.getLocation(), item));
                    is.setCurrentItemSilent(null);
                    inventory.setItem(is.getSlot(), is.getRenderedItem());
                }
            }
        }

        if (closeAction != null) {
            closeAction.accept(event);
        }

        if (viewers.isEmpty()) {
            stopAutoUpdate();
            cleanup();
        }
    }

    public void handleOpen(InventoryOpenEvent event) {
        if (openAction != null) {
            openAction.accept(event);
        }
    }

    /**
     * Cleanup resources when GUI is closed.
     */
    protected void cleanup() {
        stopAutoUpdate();
        slotUpdateTimestamps.clear();
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
