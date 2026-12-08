package com.notmjonter.collectioncases.menu;

import com.notmjonter.collectioncases.registry.ModMenus;
import com.tacz.guns.api.item.IGun;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

public final class WeaponDisplayMenu extends AbstractContainerMenu {
    private final Container display;
    public WeaponDisplayMenu(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(1)); }
    public WeaponDisplayMenu(int id, Inventory inventory, Container display) {
        super(ModMenus.WEAPON_DISPLAY.get(), id);
        this.display = display;
        checkContainerSize(display, 1);
        addSlot(new Slot(display, 0, 80, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof IGun; }
            @Override public int getMaxStackSize() { return 1; }
        });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
    }
    @Override public boolean stillValid(Player player) { return display.stillValid(player); }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!(stack.getItem() instanceof IGun) || !moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
