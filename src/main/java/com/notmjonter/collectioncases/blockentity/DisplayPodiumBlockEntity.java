package com.notmjonter.collectioncases.blockentity;

import com.notmjonter.collectioncases.registry.ModBlockEntities;
import com.notmjonter.collectioncases.menu.WeaponDisplayMenu;
import com.tacz.guns.api.item.IGun;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class DisplayPodiumBlockEntity extends BlockEntity implements Container, MenuProvider {
    private ItemStack gun = ItemStack.EMPTY;
    public DisplayPodiumBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.DISPLAY_PODIUM.get(), pos, state); }
    public ItemStack getGun() { return gun; }
    @Override public int getContainerSize() { return 1; }
    @Override public int getMaxStackSize() { return 1; }
    @Override public boolean isEmpty() { return gun.isEmpty(); }
    @Override public ItemStack getItem(int slot) { return slot == 0 ? gun : ItemStack.EMPTY; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == 0 && stack.getItem() instanceof IGun; }
    @Override public ItemStack removeItem(int slot, int count) {
        if (slot != 0 || count <= 0) return ItemStack.EMPTY;
        ItemStack result = gun.split(count);
        setChanged();
        return result;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (slot != 0) return ItemStack.EMPTY;
        ItemStack result = gun;
        gun = ItemStack.EMPTY;
        return result;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot != 0) return;
        gun = stack;
        setChanged();
    }
    @Override public void clearContent() { gun = ItemStack.EMPTY; setChanged(); }
    @Override public boolean stillValid(Player player) { return !isRemoved() && Container.stillValidBlockEntity(this, player); }
    @Override public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }
    @Override public Component getDisplayName() { return Component.translatable("block.collectioncases.display_podium"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new WeaponDisplayMenu(id, inventory, this); }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        // Empty update tags are ignored by NeoForge, so always include the slot.
        tag.put("Gun", gun.isEmpty() ? new CompoundTag() : gun.save(registries));
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        gun = tag.contains("Gun") ? ItemStack.parseOptional(registries, tag.getCompound("Gun")) : ItemStack.EMPTY;
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
