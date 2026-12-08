package com.notmjonter.collectioncases.caseopening;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.notmjonter.collectioncases.CollectionCases;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

public final class CaseDefinitionManager
        extends SimpleJsonResourceReloadListener {

    private static final Gson GSON =
            new GsonBuilder().create();

    public static final CaseDefinitionManager INSTANCE =
            new CaseDefinitionManager();

    private static final Map<String, Integer> BUILTIN_RARITY_WEIGHTS =
            Map.of(
            	    "common", 55,
            	    "uncommon", 27,
            	    "rare", 12,
            	    "epic", 5,
            	    "legendary", 1
            );

    private static Map<String, CaseDefinition> definitions =
            Map.of();

    private CaseDefinitionManager() {
        super(GSON, "collection_cases");
    }

    public static void onAddReloadListeners(
            AddReloadListenerEvent event
    ) {
        event.addListener(INSTANCE);
    }
    
    // Load definitions when datapacks reload.

    @Override
    protected void apply(
            Map<ResourceLocation, JsonElement> objects,
            ResourceManager resourceManager,
            ProfilerFiller profiler
    ) {

        Map<String, CaseDefinition> loaded =
                new HashMap<>();

        objects.forEach((location, element) -> {

            try {
                JsonObject json =
                        element.getAsJsonObject();

                if (!json.has("collection")) {
                    CollectionCases.LOGGER.warn(
                            "Collection case definition {} has no collection.",
                            location
                    );
                    return;
                }

                String collection =
                        json.get("collection")
                                .getAsString()
                                .trim();

                Map<String, Integer> rarityWeights =
                        new HashMap<>();

                if (json.has("rarity_weights")) {

                    JsonObject weights =
                            json.getAsJsonObject(
                                    "rarity_weights"
                            );

                    weights.entrySet().forEach(entry -> {

                        int weight =
                                entry.getValue().getAsInt();

                        if (weight >= 0) {
                            rarityWeights.put(
                                    entry.getKey()
                                            .toLowerCase(Locale.ROOT),
                                    weight
                            );
                        }
                    });
                }

                Set<String> excludedSkins =
                        new HashSet<>();

                if (json.has("excluded_skins")) {

                    json.getAsJsonArray("excluded_skins")
                            .forEach(value ->
                                    excludedSkins.add(
                                            value.getAsString()
                                    )
                            );
                }
                Integer caseColor = null;

                if (json.has("case_color")) {

                    String rawColor =
                            json.get("case_color")
                                    .getAsString()
                                    .trim();

                    if (rawColor.startsWith("#")) {
                        rawColor = rawColor.substring(1);
                    }

                    if (rawColor.matches("[0-9a-fA-F]{6}")) {

                        caseColor =
                                Integer.parseInt(
                                        rawColor,
                                        16
                                );

                    } else {

                        CollectionCases.LOGGER.warn(
                                "Invalid case_color '{}' in {}. Expected #RRGGBB.",
                                rawColor,
                                location
                        );
                    }
                }
                
                String title =
                        null;

                if (json.has("title")) {

                    String value =
                            json.get("title")
                                    .getAsString()
                                    .trim();

                    if (!value.isBlank()) {
                        title = value;
                    }
                }


                String description =
                        null;

                if (json.has("description")) {

                    String value =
                            json.get("description")
                                    .getAsString()
                                    .trim();

                    if (!value.isBlank()) {
                        description = value;
                    }
                }
                 // A missing price inherits the global or built-in price.
                int price =
                        -1;

                if (json.has("price")) {

                    int rawPrice =
                            json.get("price")
                                    .getAsInt();

                    if (rawPrice >= 0) {

                        price =
                                rawPrice;

                    } else {

                        CollectionCases.LOGGER.warn(
                                "Invalid negative price {} in {}.",
                                rawPrice,
                                location
                        );
                    }
                }
                String shopIcon =
                        null;

                if (json.has("shop_icon")) {

                    String rawIcon =
                            json.get("shop_icon")
                                    .getAsString()
                                    .trim();

                    if (!rawIcon.isBlank()
                            && ResourceLocation.tryParse(
                                    rawIcon
                            ) != null) {

                        shopIcon =
                                rawIcon;

                    } else {

                        CollectionCases.LOGGER.warn(
                                "Invalid shop_icon '{}' in {}.",
                                rawIcon,
                                location
                        );
                    }
                }
                
                // Leave omitted values unset so they inherit the defaults.
                Boolean requiresKey = null;
                if (json.has("requiresKey")) {
                    JsonElement value = json.get("requiresKey");
                    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
                        throw new IllegalArgumentException("requiresKey must be true or false");
                    }
                    requiresKey = value.getAsBoolean();
                }

                loaded.put(
                        normalize(collection),
                        new CaseDefinition(
                                rarityWeights,
                                excludedSkins,
                                caseColor,
                                price,
                                shopIcon,
                                title,
                                description,
                                requiresKey
                        )
                );

                CollectionCases.LOGGER.info(
                        "Loaded Collection Case settings for {}",
                        collection
                );

            } catch (Exception exception) {

                CollectionCases.LOGGER.error(
                        "Failed to load Collection Case definition {}",
                        location,
                        exception
                );
            }
        });

        definitions = Map.copyOf(loaded);

        CollectionCases.LOGGER.info(
                "Loaded {} Collection Case override definitions.",
                definitions.size()
        );
    }

    public CaseDefinition getDefinition(
            String collection
    ) {

    	int caseColor = 0xFFFFFF;
    	int price = net.neoforged.fml.ModList.get().isLoaded("numismatics") ? 4096 : 1024;
    	String shopIcon =
    	        null;
    	String title =
    	        null;
    	String description =
    	        null;
        boolean requiresKey = true;
        Map<String, Integer> weights =
                new HashMap<>(BUILTIN_RARITY_WEIGHTS);

        Set<String> exclusions =
                new HashSet<>();

        // Apply the wildcard datapack defaults first.
        CaseDefinition global =
                definitions.get("*");

        if (global != null) {
            if (global.requiresKey() != null) {
                requiresKey = global.requiresKey();
            }

            weights.putAll(
                    global.rarityWeights()
            );

            exclusions.addAll(
                    global.excludedSkins()
            );

            if (global.caseColor() != null) {
                caseColor = global.caseColor();
            };
            if (global.price() >= 0) {
                price = global.price();
            };
            if (global.shopIcon() != null
                    && !global.shopIcon().isBlank()) {

                shopIcon =
                        global.shopIcon();
            };
            if (global.title() != null) {
                title = global.title();
            };

            if (global.description() != null) {
                description = global.description();
            };
            
        }
        

        // Apply collection overrides after the global defaults.
        CaseDefinition specific =
                definitions.get(
                        normalize(collection)
                );

        if (specific != null) {
            if (specific.requiresKey() != null) {
                requiresKey = specific.requiresKey();
            }

            weights.putAll(
                    specific.rarityWeights()
            );

            exclusions.addAll(
                    specific.excludedSkins()
            );

            if (specific.caseColor() != null) {
                caseColor = specific.caseColor();
            };
            if (specific.price() >= 0) {
                price = specific.price();
            };
            if (specific.shopIcon() != null
                    && !specific.shopIcon().isBlank()) {

                shopIcon =
                        specific.shopIcon();
            };
            if (specific.title() != null) {
                title = specific.title();
            };

            if (specific.description() != null) {
                description = specific.description();
            };
        }
        

        return new CaseDefinition(
                weights,
                exclusions,
                caseColor,
                price,
                shopIcon,
                title,
                description,
                requiresKey
        );
    }

    
    private static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
