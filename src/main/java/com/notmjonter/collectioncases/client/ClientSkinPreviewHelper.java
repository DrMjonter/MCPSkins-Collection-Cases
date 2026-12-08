package com.notmjonter.collectioncases.client;

import java.util.HashMap;
import java.util.Map;

import com.notmjonter.collectioncases.compat.MCPSkinsCompat;
import com.tacz.guns.api.item.builder.GunItemBuilder;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class ClientSkinPreviewHelper {

    private static final Map<String, ItemStack> GUN_CACHE =
            new HashMap<>();

    private static final Map<String, ItemStack> SKIN_CACHE =
            new HashMap<>();


    private static final java.util.LinkedHashSet<String> PENDING = new java.util.LinkedHashSet<>();
    private static Level cachedLevel;
    private static Object skinRegistry;

    public static void clear() {
        GUN_CACHE.clear();
        SKIN_CACHE.clear();
        PENDING.clear();
        cachedLevel = null;
        skinRegistry = null;
    }

    private static void validate(Level level) {
        Object registry = org.minechestplate.mcpskins.skin.SkinManager.INSTANCE.getRegistry();
        if (cachedLevel != level || skinRegistry != registry) {
            clear();
            cachedLevel = level;
            skinRegistry = registry;
        }
    }

    public static ItemStack request(Level level, String skinId) {
        if (level == null || skinId == null || skinId.isBlank()) return ItemStack.EMPTY;
        validate(level);
        ItemStack stack = SKIN_CACHE.get(skinId);
        if (stack != null) return stack;
        PENDING.addFirst(skinId);
        return ItemStack.EMPTY;
    }

    public static void prefetch(Level level, String skinId) {
        if (level == null) return;
        validate(level);
        if (!SKIN_CACHE.containsKey(skinId) && PENDING.size() < 128) PENDING.add(skinId);
    }

    public static void prepareNext(Level level) {
        if (level == null) return;
        validate(level);
        // Build one preview per frame on the client thread.
        if (!PENDING.isEmpty()) getPreviewSkin(level, PENDING.removeFirst());
    }

    @net.neoforged.fml.common.EventBusSubscriber(modid = "collectioncases",
            value = net.neoforged.api.distmarker.Dist.CLIENT, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.MOD)
    public static final class ReloadHandler {
        @net.neoforged.bus.api.SubscribeEvent
        public static void register(net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager -> clear());
        }
    }

    private ClientSkinPreviewHelper() {
    }


    public static ItemStack getPreviewSkin(
            Level level,
            String skinId
    ) {

        if (level == null
                || skinId == null
                || skinId.isBlank()) {

            return ItemStack.EMPTY;
        }

        validate(level);
        return SKIN_CACHE.computeIfAbsent(
                skinId,
                id -> {

                    ItemStack typedPreview = createTypedPreview(id);
                    if (typedPreview != null) return typedPreview;

                    String baseGun =
                            MCPSkinsCompat
                                    .getBaseGunForSkin(id)
                                    .orElse(null);

                    if (baseGun == null
                            || baseGun.isBlank()) {

                        return ItemStack.EMPTY;
                    }

                    ItemStack baseStack =
                            getPreviewGun(
                                    level,
                                    baseGun
                            );

                    if (baseStack.isEmpty()) {
                        return ItemStack.EMPTY;
                    }

                    return MCPSkinsCompat
                            .applyPreviewSkin(
                                    baseStack,
                                    id
                            );
                }
        );
    }


    private static ItemStack createTypedPreview(String skinId) {
        var result = org.minechestplate.mcpskins.skin.SkinManager.INSTANCE.findSkin(skinId);
        if (result == null) return ItemStack.EMPTY;
        try {
            // Let MCPSkins choose the correct item and data for melee, guns, and attachments.
            var weapon = result.weapon();
            Object target = weapon.getClass().getMethod("target").invoke(weapon);
            Class<?> targetType = Class.forName("org.minechestplate.mcpskins.skin.SkinDataModels$SkinTarget");
            Class<?> helper = Class.forName("org.minechestplate.mcpskins.skin.TACZSkinHelper");
            return (ItemStack) helper.getMethod("createStack", String.class, String.class, targetType)
                    .invoke(null, weapon.baseGun(), skinId, target);
        } catch (NoSuchMethodException | ClassNotFoundException e) {
            // Older MCPSkins versions use the original gun preview path.
            return null;
        } catch (ReflectiveOperationException e) {
            org.slf4j.LoggerFactory.getLogger(ClientSkinPreviewHelper.class)
                    .warn("Could not create skin preview for {}", skinId, e);
            return ItemStack.EMPTY;
        }
    }

    private static ItemStack getPreviewGun(
            Level level,
            String baseGun
    ) {

        if (baseGun == null
                || baseGun.isBlank()) {

            return ItemStack.EMPTY;
        }

        return GUN_CACHE.computeIfAbsent(
                baseGun,
                id -> {

                    ResourceLocation gunId =
                            ResourceLocation.tryParse(id);

                    if (gunId == null) {
                        return ItemStack.EMPTY;
                    }

                    return GunItemBuilder
                            .create()
                            .setId(gunId)
                            .build(
                                    level.registryAccess()
                            );
                }
        );
    }
}