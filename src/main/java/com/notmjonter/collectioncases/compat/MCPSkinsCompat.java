package com.notmjonter.collectioncases.compat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import org.minechestplate.mcpskins.skin.SkinComponents;

import org.minechestplate.mcpskins.skin.SkinAttachment;
import org.minechestplate.mcpskins.skin.SkinDataModels;
import org.minechestplate.mcpskins.skin.SkinManager;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class MCPSkinsCompat {

    public record SkinInfo(
            String id,
            String name,
            String rarityId,
            String collection,
            int weight
    ) {
    }

    // Group the currently loaded skins by collection.
    public static Map<String, List<SkinInfo>> getCollections() {

        Map<String, List<SkinInfo>> collections =
                new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (SkinDataModels.WeaponSkins weapon :
                SkinManager.INSTANCE.getRegistry().values()) {

            for (SkinDataModels.SkinEntry skin : weapon.skins()) {

                // Skip synthetic default skins because they cannot be unlocked.
                if (SkinAttachment.isDefaultEntry(skin.id())) {
                    continue;
                }

                // Skip skins without a collection.
                if (!skin.hasCollection()) {
                    continue;
                }

                String collection = skin.collection().trim();

                SkinInfo info = new SkinInfo(
                        skin.id(),
                        skin.name(),
                        skin.rarityId(),
                        collection,
                        skin.weight()
                );

                collections
                        .computeIfAbsent(
                                collection,
                                ignored -> new ArrayList<>()
                        )
                        .add(info);
            }
        }

        // Keep collection entries sorted by name.
        collections.replaceAll(
                (collection, skins) ->
                        skins.stream()
                                .sorted(
                                        Comparator.comparing(
                                                SkinInfo::name,
                                                String.CASE_INSENSITIVE_ORDER
                                        )
                                )
                                .toList()
        );

        return Collections.unmodifiableMap(collections);
    }

    public static List<String> getCollectionNames() {
        return getCollections()
                .keySet()
                .stream()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    // Match collection names without case sensitivity and return the registered spelling.
    public static Optional<String> resolveCollection(String name) {

        if (name == null || name.isBlank()) {
            return Optional.empty();
        }

        return getCollections()
                .keySet()
                .stream()
                .filter(collection ->
                        collection.equalsIgnoreCase(name.trim()))
                .findFirst();
    }

    public static List<SkinInfo> getSkinsInCollection(String name) {

        Optional<String> resolved = resolveCollection(name);

        if (resolved.isEmpty()) {
            return List.of();
        }

        return getCollections().getOrDefault(
                resolved.get(),
                List.of()
        );
    }
    
    public static Optional<SkinInfo> getSkinById(String skinId) {

        if (skinId == null || skinId.isBlank()) {
            return Optional.empty();
        }

        for (SkinDataModels.WeaponSkins weapon :
                SkinManager.INSTANCE.getRegistry().values()) {

            for (SkinDataModels.SkinEntry skin : weapon.skins()) {

                if (SkinAttachment.isDefaultEntry(skin.id())) {
                    continue;
                }

                if (skin.id().equals(skinId)) {

                    return Optional.of(
                            new SkinInfo(
                                    skin.id(),
                                    skin.name(),
                                    skin.rarityId(),
                                    skin.collection(),
                                    skin.weight()
                            )
                    );
                }
            }
        }

        return Optional.empty();
    }
    public enum RewardResult {
        SKIN_ITEM,
        INVALID_SKIN
    }

    public static Optional<String> getBaseGunForSkin(
            String skinId
    ) {

        if (skinId == null || skinId.isBlank()) {
            return Optional.empty();
        }

        SkinDataModels.SkinLookupResult result =
                SkinManager.INSTANCE.findSkin(skinId);

        if (result == null) {
            return Optional.empty();
        }

        return Optional.of(
                result.weapon().baseGun()
        );
    }
    
    
    public static ItemStack applyPreviewSkin(
            ItemStack baseStack,
            String skinId
    ) {

        if (baseStack == null
                || baseStack.isEmpty()
                || skinId == null
                || skinId.isBlank()) {

            return baseStack;
        }

        if (SkinManager.INSTANCE.findSkin(skinId) == null) {
            return baseStack;
        }

        // Copy the cached gun before applying a skin.
        ItemStack previewStack =
                baseStack.copy();

        previewStack.set(
                SkinComponents.SKIN_ID.get(),
                skinId
        );

        return previewStack;
    }

    // Give every reward as an MCPSkins item for unlocking or trading up.
    public static RewardResult grantCaseReward(
            ServerPlayer player,
            String skinId
    ) {

        if (skinId == null
                || skinId.isBlank()
                || SkinAttachment.isDefaultEntry(skinId)
                || SkinManager.INSTANCE.findSkin(skinId) == null) {

            return RewardResult.INVALID_SKIN;
        }

        ItemStack rewardStack =
                new ItemStack(
                        org.minechestplate.mcpskins.item.ModItems
                                .SKIN_UNLOCK_ITEM
                                .get()
                );

        CompoundTag tag =
                new CompoundTag();

        tag.putString(
                "SkinToUnlock",
                skinId
        );

        rewardStack.set(
                DataComponents.CUSTOM_DATA,
                CustomData.of(tag)
        );

        if (!player.getInventory().add(rewardStack)) {

            player.drop(
                    rewardStack,
                    false
            );
        }

        // Sync the inventory after adding the unlock item.
        player.containerMenu.broadcastChanges();

        return RewardResult.SKIN_ITEM;
    }

    private MCPSkinsCompat() {
    }
}