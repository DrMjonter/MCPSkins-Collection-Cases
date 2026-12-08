package com.notmjonter.collectioncases.shop;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.notmjonter.collectioncases.CollectionCases;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

public final class ShopDefinitionManager {
    private static Map<String, ShopTab> customTabs = Map.of();
    private static Map<String, CollectionShopEntry> itemEntries = Map.of();

    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new Loader("shop_tabs", ShopDefinitionManager::loadTabs));
        event.addListener(new Loader("shop_entries", ShopDefinitionManager::loadEntries));
    }

    public static List<ShopTab> getTabs() {
        Map<String, ShopTab> tabs = new HashMap<>();
        tabs.put(ShopTab.TOOLS, new ShopTab(ShopTab.TOOLS, "Tools", 0));
        tabs.put(ShopTab.CASES, new ShopTab(ShopTab.CASES, "Cases", 10));
        tabs.put(ShopTab.MISC, new ShopTab(ShopTab.MISC, "Misc", 20));
        tabs.putAll(customTabs);
        return tabs.values().stream().sorted(Comparator.comparingInt(ShopTab::order)
                .thenComparing(ShopTab::id)).toList();
    }

    public static List<CollectionShopEntry> getEntries() {
        return itemEntries.values().stream().filter(entry -> tabExists(entry.tab()))
                .sorted(Comparator.comparing(CollectionShopEntry::collection)).toList();
    }

    public static CollectionShopEntry getEntry(String id) {
        CollectionShopEntry entry = itemEntries.get(id);
        return entry != null && tabExists(entry.tab()) ? entry : null;
    }

    private static boolean tabExists(String id) {
        return id.equals(ShopTab.TOOLS) || id.equals(ShopTab.CASES)
                || id.equals(ShopTab.MISC) || customTabs.containsKey(id);
    }

    private static void loadTabs(Map<ResourceLocation, JsonElement> resources) {
        Map<String, ShopTab> loaded = new HashMap<>();
        resources.forEach((id, value) -> {
            try {
                JsonObject json = value.getAsJsonObject();
                loaded.put(id.toString(), new ShopTab(id.toString(), text(json, "title", id.getPath(), 80),
                        integer(json, "order", 100, -10000, 10000)));
            } catch (Exception exception) {
                CollectionCases.LOGGER.error("Invalid shop tab {}: {}", id, exception.getMessage());
            }
        });
        if (loaded.size() > 125) {
            CollectionCases.LOGGER.error("Too many shop tabs; at most 125 custom definitions are supported.");
            loaded.clear();
        }
        customTabs = Map.copyOf(loaded);
        CollectionCases.LOGGER.info("Loaded {} shop tab definitions.", customTabs.size());
    }

    private static void loadEntries(Map<ResourceLocation, JsonElement> resources) {
        loadEntries(resources, itemId -> {
            var item = BuiltInRegistries.ITEM.getOptional(itemId).orElse(null);
            return item == null || item == Items.AIR ? 0 : item.getDefaultMaxStackSize();
        });
    }

    static void loadEntries(Map<ResourceLocation, JsonElement> resources, ToIntFunction<ResourceLocation> stackLimit) {
        Map<String, CollectionShopEntry> loaded = new HashMap<>();
        resources.forEach((id, value) -> {
            try {
                JsonObject json = value.getAsJsonObject();
                if (id.toString().equals(CollectionShopEntry.CASE_KEY_ID)) {
                    throw new IllegalArgumentException("The built-in key is configured in the server config");
                }
                ResourceLocation itemId = ResourceLocation.parse(text(json, "item", "", 256));
                int maxStackSize = stackLimit.applyAsInt(itemId);
                if (maxStackSize <= 0) {
                    CollectionCases.LOGGER.warn("Skipping shop entry {}: item {} is not installed.", id, itemId);
                    return;
                }
                int count = integer(json, "count", 1, 1, maxStackSize);
                String gunId = text(json, "gun_id", "", 256);
                if (!gunId.isEmpty()) {
                    gunId = ResourceLocation.parse(gunId).toString();
                    if (!itemId.toString().equals("tacz:modern_kinetic_gun") || count != 1) {
                        throw new IllegalArgumentException("gun_id requires item tacz:modern_kinetic_gun and count 1");
                    }
                }
                // Weapons need an explicit opt-in and a price from the datapack.
                boolean weapon = !gunId.isEmpty() || itemId.toString().equals("tacz:modern_kinetic_gun");
                if (weapon) {
                    JsonElement enabled = json.get("enabled");
                    if (enabled == null) {
                        return;
                    }
                    if (!enabled.isJsonPrimitive() || !enabled.getAsJsonPrimitive().isBoolean()) {
                        throw new IllegalArgumentException("enabled must be a boolean");
                    }
                    if (!enabled.getAsBoolean()) {
                        return;
                    }
                    if (gunId.isEmpty() || !json.has("price")) {
                        throw new IllegalArgumentException("Enabled weapons require gun_id and an explicit price");
                    }
                }
                int price = integer(json, "price", 100, weapon ? 1 : 0, 1000000);
                String tab = text(json, "tab", "misc", 256);
                if (tab.equals("tools") || tab.equals("cases") || tab.equals("misc")) {
                    tab = "collectioncases:" + tab;
                }
                tab = ResourceLocation.parse(tab).toString();
                String color = text(json, "case_color", "#FFFFFF", 7).replace("#", "");
                if (!color.matches("[0-9a-fA-F]{6}")) {
                    throw new IllegalArgumentException("case_color must be #RRGGBB");
                }
                String icon = text(json, "shop_icon", "", 256);
                if (!icon.isEmpty()) {
                    ResourceLocation.parse(icon);
                }
                String components = "{}";
                if (json.has("components")) {
                    if (!json.get("components").isJsonObject()) {
                        throw new IllegalArgumentException("components must be an object");
                    }
                    components = json.getAsJsonObject("components").toString();
                    if (components.length() > 16384) {
                        throw new IllegalArgumentException("components exceeds 16384 characters");
                    }
                    if (!gunId.isEmpty()) {
                        throw new IllegalArgumentException("components cannot be combined with gun_id");
                    }
                }
                loaded.put(id.toString(), new CollectionShopEntry(id.toString(), Integer.parseInt(color, 16),
                        price, icon, text(json, "title", "", 128), text(json, "description", "", 1024),
                        itemId.toString(), count, tab, gunId, components));
            } catch (Exception exception) {
                CollectionCases.LOGGER.error("Invalid shop entry {}: {}", id, exception.getMessage());
            }
        });
        if (loaded.size() > 2048) {
            CollectionCases.LOGGER.error("Too many shop entries; at most 2048 item definitions are supported.");
            loaded.clear();
        }
        itemEntries = Map.copyOf(loaded);
        CollectionCases.LOGGER.info("Loaded {} shop item definitions.", itemEntries.size());
    }

    private static String text(JsonObject json, String key, String fallback, int maxLength) {
        if (!json.has(key)) {
            return fallback;
        }
        JsonElement value = json.get(key);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException(key + " must be a string");
        }
        String text = value.getAsString().trim();
        if (text.length() > maxLength) {
            throw new IllegalArgumentException(key + " is too long");
        }
        return text;
    }

    private static int integer(JsonObject json, String key, int fallback, int min, int max) {
        if (!json.has(key)) {
            return fallback;
        }
        JsonElement value = json.get(key);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException(key + " must be an integer");
        }
        int number = value.getAsBigDecimal().intValueExact();
        if (number < min || number > max) {
            throw new IllegalArgumentException(key + " must be between " + min + " and " + max);
        }
        return number;
    }

    private static final class Loader extends SimpleJsonResourceReloadListener {
        private final Consumer<Map<ResourceLocation, JsonElement>> load;

        private Loader(String folder, Consumer<Map<ResourceLocation, JsonElement>> load) {
            super(new Gson(), folder);
            this.load = load;
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> resources, ResourceManager manager,
                ProfilerFiller profiler) {
            // Replace the old definitions so deleted files disappear after reload.
            load.accept(resources);
        }
    }

    private ShopDefinitionManager() {}
}
