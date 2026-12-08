package com.notmjonter.collectioncases.shop;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ShopItemStacks {
    public static ItemStack create(CollectionShopEntry entry, HolderLookup.Provider registries) {
        if (!entry.gunId().isEmpty()) {
            ResourceLocation gunId = ResourceLocation.parse(entry.gunId());
            var index = TimelessAPI.getCommonGunIndex(gunId);
            if (index.isEmpty()) {
                return ItemStack.EMPTY;
            }
            // Use the gun's supported firing mode and sell it unloaded.
            var modes = index.get().getGunData().getFireModeSet();
            if (modes.isEmpty()) {
                return ItemStack.EMPTY;
            }
            return GunItemBuilder.create().setId(gunId).setCount(1)
                    .setFireMode(modes.getFirst()).setAmmoCount(0).setAmmoInBarrel(false)
                    .build(registries);
        }
        var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(entry.itemId())).orElse(null);
        if (item == null || item == Items.AIR || entry.count() > item.getDefaultMaxStackSize()) {
            return ItemStack.EMPTY;
        }
        if (entry.components().equals("{}")) return new ItemStack(item, entry.count());
        try {
            var json = new com.google.gson.JsonObject();
            json.addProperty("id", entry.itemId());
            json.addProperty("count", entry.count());
            json.add("components", com.google.gson.JsonParser.parseString(entry.components()));
            var ops = registries.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
            ItemStack stack = ItemStack.CODEC.parse(ops, json).result().orElse(ItemStack.EMPTY);
            return stack.getCount() <= stack.getMaxStackSize() ? stack : ItemStack.EMPTY;
        } catch (RuntimeException exception) {
            return ItemStack.EMPTY;
        }
    }

    private ShopItemStacks() {}
}
