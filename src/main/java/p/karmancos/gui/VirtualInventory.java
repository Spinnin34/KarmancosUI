package p.karmancos.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Predicate;


public class VirtualInventory extends BaseGui {

    private final Map<Integer, ItemStack> storedItems;
    private final Map<Integer, Integer> maxStackSizes;
    private int defaultMaxStackSize = 64;
    private Predicate<ItemStack> itemFilter;
    private BiConsumer<Player, ItemStack> onItemAdd;
    private BiConsumer<Player, ItemStack> onItemRemove;
    private boolean autoSort = false;

    public VirtualInventory(int rows, Component title) {
        super(rows, title);
        this.storedItems = new HashMap<>();
        this.maxStackSizes = new HashMap<>();
    }

    public VirtualInventory(int rows, String title) {
        super(rows, title);
        this.storedItems = new HashMap<>();
        this.maxStackSizes = new HashMap<>();
    }

    /**
     * Set default maximum stack size for all slots
     */
    public void setDefaultMaxStackSize(int size) {
        this.defaultMaxStackSize = Math.max(1, Math.min(64, size));
        inventory.setMaxStackSize(this.defaultMaxStackSize);
    }

    /**
     * Set maximum stack size for a specific slot
     */
    public void setMaxStackSize(int slot, int size) {
        maxStackSizes.put(slot, Math.max(1, Math.min(64, size)));
    }

    /**
     * Set item filter to restrict which items can be placed
     */
    public void setItemFilter(Predicate<ItemStack> filter) {
        this.itemFilter = filter;
    }

    /**
     * Set callback when item is added
     */
    public void setOnItemAdd(BiConsumer<Player, ItemStack> callback) {
        this.onItemAdd = callback;
    }

    /**
     * Set callback when item is removed
     */
    public void setOnItemRemove(BiConsumer<Player, ItemStack> callback) {
        this.onItemRemove = callback;
    }

    /**
     * Enable/disable auto-sorting
     */
    public void setAutoSort(boolean autoSort) {
        this.autoSort = autoSort;
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (event.getClickedInventory() == null || !(event.getWhoClicked() instanceof Player player)) {
            super.handleClick(event);
            return;
        }

        boolean clickedMenu = event.getClickedInventory() == inventory;
        GuiItem button = clickedMenu ? items.get(event.getSlot()) : null;
        if (button != null) {
            event.setCancelled(true);
            button.handleClick(event);
            return;
        }

        ItemStack incoming = findIncomingItem(event, player, clickedMenu);
        if (incoming != null && !isAllowed(incoming)) {
            event.setCancelled(true);
            return;
        }
        // Buttons are real stacks: shift-click could merge into them and double click could collect them
        ItemStack touched = switch (event.getAction()) {
            case MOVE_TO_OTHER_INVENTORY -> clickedMenu ? null : event.getCurrentItem();
            case COLLECT_TO_CURSOR -> event.getCursor();
            default -> null;
        };
        if (touched != null && matchesButton(touched)) {
            event.setCancelled(true);
            return;
        }

        trackChanges(player);
    }

    @Override
    public void handleDrag(InventoryDragEvent event) {
        boolean touchesMenu = event.getRawSlots().stream().anyMatch(slot -> slot < inventory.getSize());
        if (touchesMenu && !isAllowed(event.getOldCursor())) {
            event.setCancelled(true);
            return;
        }
        super.handleDrag(event);
        if (touchesMenu && !event.isCancelled() && event.getWhoClicked() instanceof Player player) {
            trackChanges(player);
        }
    }

    /** The item this click would put inside the menu, or null. */
    private ItemStack findIncomingItem(InventoryClickEvent event, Player player, boolean clickedMenu) {
        if (!clickedMenu) {
            return event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY ? cloneOrNull(event.getCurrentItem()) : null;
        }
        return cloneOrNull(switch (event.getClick()) {
            case NUMBER_KEY -> player.getInventory().getItem(event.getHotbarButton());
            case SWAP_OFFHAND -> player.getInventory().getItemInOffHand();
            default -> event.getAction() == InventoryAction.COLLECT_TO_CURSOR ? null : event.getCursor();
        });
    }

    private boolean isAllowed(ItemStack item) {
        return itemFilter == null || itemFilter.test(item);
    }

    private boolean matchesButton(ItemStack item) {
        return items.keySet().stream()
                .map(inventory::getItem)
                .anyMatch(shown -> shown != null && shown.isSimilar(item));
    }

    /** Compare the contents one tick later, once Bukkit has applied the interaction. */
    private void trackChanges(Player player) {
        Plugin p = getPlugin();
        if (p == null) return;
        ItemStack[] before = getContents();
        Bukkit.getScheduler().runTaskLater(p, () -> {
            for (int slot = 0; slot < before.length; slot++) {
                if (items.containsKey(slot)) continue;
                returnExcess(player, slot);
                notifyChange(player, before[slot], cloneOrNull(inventory.getItem(slot)));
            }
            syncStoredItems();
            if (autoSort) {
                sortInventory();
            }
        }, 1L);
    }

    /** Give back whatever exceeds the slot limit instead of destroying it. */
    private void returnExcess(Player player, int slot) {
        ItemStack item = cloneOrNull(inventory.getItem(slot));
        int limit = maxStackSizes.getOrDefault(slot, defaultMaxStackSize);
        if (item == null || item.getAmount() <= limit) return;

        ItemStack excess = item.clone();
        excess.setAmount(item.getAmount() - limit);
        item.setAmount(limit);
        inventory.setItem(slot, item);
        player.getInventory().addItem(excess).values()
                .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
    }

    private void notifyChange(Player player, ItemStack before, ItemStack after) {
        if (before != null && after != null && before.isSimilar(after)) {
            int difference = after.getAmount() - before.getAmount();
            if (difference != 0) {
                ItemStack changed = after.clone();
                changed.setAmount(Math.abs(difference));
                fire(difference > 0 ? onItemAdd : onItemRemove, player, changed);
            }
            return;
        }
        if (before != null) fire(onItemRemove, player, before);
        if (after != null) fire(onItemAdd, player, after);
    }

    private void fire(BiConsumer<Player, ItemStack> callback, Player player, ItemStack item) {
        if (callback != null) callback.accept(player, item.clone());
    }

    /**
     * Merge equal items and sort them by type and amount. Buttons keep their slot.
     */
    public void sortInventory() {
        List<ItemStack> merged = new ArrayList<>();
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (items.containsKey(slot)) continue;
            slots.add(slot);
            ItemStack item = cloneOrNull(inventory.getItem(slot));
            if (item == null) continue;
            ItemStack same = merged.stream().filter(item::isSimilar).findFirst().orElse(null);
            if (same == null) {
                merged.add(item);
            } else {
                same.setAmount(same.getAmount() + item.getAmount());
            }
        }
        merged.sort(Comparator.comparing((ItemStack item) -> item.getType().name())
                .thenComparing(ItemStack::getAmount, Comparator.reverseOrder()));

        Map<Integer, ItemStack> sorted = new HashMap<>();
        Iterator<Integer> free = slots.iterator();
        for (ItemStack item : merged) {
            int amount = item.getAmount();
            while (amount > 0) {
                if (!free.hasNext()) return; // per-slot limits leave no room: keep the current order
                int slot = free.next();
                ItemStack stack = item.clone();
                stack.setAmount(Math.min(amount,
                        Math.min(item.getMaxStackSize(), maxStackSizes.getOrDefault(slot, defaultMaxStackSize))));
                amount -= stack.getAmount();
                sorted.put(slot, stack);
            }
        }

        for (int slot : slots) {
            inventory.setItem(slot, sorted.get(slot));
        }
        syncStoredItems();
    }

    /**
     * Add an item to the inventory
     */
    public boolean addItem(ItemStack item) {
        if (item == null || item.getType().isAir()) return false;
        if (itemFilter != null && !itemFilter.test(item)) return false;

        Map<Integer, ItemStack> leftover = inventory.addItem(item);

        syncStoredItems();

        return leftover.isEmpty();
    }

    /**
     * Remove an item from the inventory
     */
    public boolean removeItem(ItemStack item) {
        if (item == null || item.getType().isAir()) return false;

        Map<Integer, ItemStack> leftover = inventory.removeItem(item);

        syncStoredItems();

        return leftover.isEmpty();
    }

    /**
     * Check if inventory contains an item
     */
    public boolean contains(ItemStack item) {
        return inventory.contains(item);
    }

    /**
     * Count specific item in inventory
     */
    public int count(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return 0;
        }
        int count = 0;
        for (ItemStack stored : inventory.getContents()) {
            if (stored != null && stored.isSimilar(item)) {
                count += stored.getAmount();
            }
        }
        return count;
    }

    /**
     * Get first empty slot
     */
    public int firstEmpty() {
        return inventory.firstEmpty();
    }

    /**
     * Check if inventory is full
     */
    public boolean isFull() {
        return inventory.firstEmpty() == -1;
    }

    /**
     * Clear all items
     */
    public void clearAll() {
        inventory.clear();
        storedItems.clear();
    }

    @Override
    public void handleClose(InventoryCloseEvent event) {
        super.handleClose(event);
        // Save items to map
        syncStoredItems();
    }

    @Override
    public void handleOpen(InventoryOpenEvent event) {
        super.handleOpen(event);
        // Restore items
        for (Map.Entry<Integer, ItemStack> entry : storedItems.entrySet()) {
            if (!items.containsKey(entry.getKey())) {
                inventory.setItem(entry.getKey(), cloneOrNull(entry.getValue()));
            }
        }
    }

    /**
     * Get stored items map
     */
    public Map<Integer, ItemStack> getStoredItems() {
        // Update from current inventory state if open
        if (!viewers.isEmpty()) {
            syncStoredItems();
        }
        Map<Integer, ItemStack> copy = new HashMap<>();
        for (Map.Entry<Integer, ItemStack> entry : storedItems.entrySet()) {
            copy.put(entry.getKey(), cloneOrNull(entry.getValue()));
        }
        return copy;
    }

    /**
     * Get all items as array
     */
    public ItemStack[] getContents() {
        ItemStack[] contents = inventory.getContents();
        ItemStack[] copy = new ItemStack[contents.length];
        for (int i = 0; i < contents.length; i++) {
            copy[i] = cloneOrNull(contents[i]);
        }
        return copy;
    }

    private void syncStoredItems() {
        storedItems.clear();
        for (int i = 0; i < inventory.getSize(); i++) {
            if (!items.containsKey(i)) {
                putStoredItem(i, inventory.getItem(i));
            }
        }
    }

    private void putStoredItem(int slot, ItemStack item) {
        ItemStack copy = cloneOrNull(item);
        if (copy == null) {
            storedItems.remove(slot);
        } else {
            storedItems.put(slot, copy);
        }
    }

    private ItemStack cloneOrNull(ItemStack item) {
        return item != null && !item.getType().isAir() ? item.clone() : null;
    }
}

