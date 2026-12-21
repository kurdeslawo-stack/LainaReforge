package pl.laina.reforge.service;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Inventory;

import java.util.function.Predicate;

/** Plans inventory changes on a copy before updating the player inventory. */
public final class InventoryStorage {
    private final Inventory inventory;
    private final ItemStack[] contents;

    public InventoryStorage(Inventory inventory) {
        this.inventory = inventory;
        contents = inventory.getStorageContents().clone();
        for (int slot = 0; slot < contents.length; slot++) {
            if (contents[slot] != null) {
                contents[slot] = contents[slot].clone();
            }
        }
    }

    public boolean withdraw(int amount, Predicate<ItemStack> matches) {
        int left = amount;
        for (int slot = 0; slot < contents.length && left > 0; slot++) {
            ItemStack stack = contents[slot];
            if (isEmpty(stack) || !matches.test(stack)) {
                continue;
            }
            int taken = Math.min(left, stack.getAmount());
            left -= taken;
            if (taken == stack.getAmount()) {
                contents[slot] = null;
            } else {
                stack.setAmount(stack.getAmount() - taken);
            }
        }
        return left == 0;
    }

    public boolean add(ItemStack item, int amount) {
        int maxStack = Math.min(item.getMaxStackSize(), inventory.getMaxStackSize());
        int left = amount;
        for (ItemStack stack : contents) {
            if (left == 0) {
                return true;
            }
            if (!isEmpty(stack) && stack.isSimilar(item)) {
                int added = Math.min(left, Math.max(0, maxStack - stack.getAmount()));
                stack.setAmount(stack.getAmount() + added);
                left -= added;
            }
        }
        for (int slot = 0; slot < contents.length && left > 0; slot++) {
            if (isEmpty(contents[slot])) {
                int added = Math.min(left, maxStack);
                ItemStack stack = item.clone();
                stack.setAmount(added);
                contents[slot] = stack;
                left -= added;
            }
        }
        return left == 0;
    }

    public boolean replace(int slot, ItemStack expected, ItemStack replacement) {
        if (slot < 0 || slot >= contents.length || !expected.equals(contents[slot])) return false;
        contents[slot] = replacement.clone();
        return true;
    }

    public void commit() {
        inventory.setStorageContents(contents);
    }

    private static boolean isEmpty(ItemStack item) {
        return item == null || item.getType().isAir() || item.getAmount() <= 0;
    }
}
