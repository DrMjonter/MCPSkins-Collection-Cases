package com.notmjonter.collectioncases.caseopening;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import com.notmjonter.collectioncases.compat.MCPSkinsCompat;
import com.notmjonter.collectioncases.compat.MCPSkinsCompat.SkinInfo;

import net.minecraft.util.RandomSource;

public final class CaseRoller {

    public static Optional<CaseResult> roll(
            String collection,
            RandomSource random
    ) {

        CaseDefinition definition =
                CaseDefinitionManager.INSTANCE
                        .getDefinition(collection);

        List<SkinInfo> collectionSkins =
                MCPSkinsCompat.getSkinsInCollection(
                        collection
                );

        if (collectionSkins.isEmpty()) {
            return Optional.empty();
        }

        Map<String, List<SkinInfo>> skinsByRarity =
                new HashMap<>();

        for (SkinInfo skin : collectionSkins) {

            if (definition.excludedSkins()
                    .contains(skin.id())) {
                continue;
            }

            String rarity =
                    skin.rarityId()
                            .toLowerCase(Locale.ROOT);

            skinsByRarity
                    .computeIfAbsent(
                            rarity,
                            ignored -> new ArrayList<>()
                    )
                    .add(skin);
        }

        Map<String, Integer> availableRarities = availableRarities(definition, skinsByRarity);

        if (availableRarities.isEmpty()) {
            return Optional.empty();
        }

        String rolledRarity =
                rollRarity(
                        availableRarities,
                        random
                );

        List<SkinInfo> candidates =
                skinsByRarity.get(rolledRarity);

        SkinInfo rolledSkin =
                rollSkin(
                        candidates,
                        random
                );

        return Optional.of(
                new CaseResult(
                        collection,
                        rolledRarity,
                        rolledSkin,
                        rarityChance(availableRarities, rolledRarity)
                )
        );
    }

    private static Map<String, Integer> availableRarities(CaseDefinition definition,
            Map<String, List<SkinInfo>> skinsByRarity) {
        Map<String, Integer> result = new HashMap<>();
        definition.rarityWeights().forEach((rarity, weight) -> {
            if (weight > 0 && !skinsByRarity.getOrDefault(rarity, List.of()).isEmpty()) result.put(rarity, weight);
        });
        return result;
    }

    public static Map<String, Double> rarityChances(String collection) {
        return rarityChances(CaseDefinitionManager.INSTANCE.getDefinition(collection),
                MCPSkinsCompat.getSkinsInCollection(collection));
    }

    public static Map<String, Double> rarityChances(CaseDefinition definition, List<SkinInfo> skins) {
        Map<String, List<SkinInfo>> eligible = new HashMap<>();
        for (SkinInfo skin : skins) {
            if (!definition.excludedSkins().contains(skin.id())) {
                eligible.computeIfAbsent(skin.rarityId().toLowerCase(Locale.ROOT), ignored -> new ArrayList<>()).add(skin);
            }
        }
        Map<String, Integer> weights = availableRarities(definition, eligible);
        Map<String, Double> chances = new java.util.TreeMap<>();
        for (SkinInfo skin : skins) {
            String rarity = skin.rarityId().toLowerCase(Locale.ROOT);
            chances.put(rarity, weights.containsKey(rarity) ? rarityChance(weights, rarity) : 0.0D);
        }
        return Map.copyOf(chances);
    }

    public static double rarityChance(Map<String, Integer> availableRarities, String rarity) {
        double total = availableRarities.values().stream().mapToDouble(Integer::doubleValue).sum();
        return availableRarities.get(rarity) / total;
    }

    private static String rollRarity(
            Map<String, Integer> weights,
            RandomSource random
    ) {

        int totalWeight =
                weights.values()
                        .stream()
                        .mapToInt(Integer::intValue)
                        .sum();

        int roll =
                random.nextInt(totalWeight);

        int current = 0;

        for (Map.Entry<String, Integer> entry :
                weights.entrySet()) {

            current += entry.getValue();

            if (roll < current) {
                return entry.getKey();
            }
        }

        throw new IllegalStateException(
                "Failed to select rarity."
        );
    }

    private static SkinInfo rollSkin(
            List<SkinInfo> skins,
            RandomSource random
    ) {

        int totalWeight =
                skins.stream()
                        .mapToInt(skin ->
                                Math.max(
                                        1,
                                        skin.weight()
                                )
                        )
                        .sum();

        int roll =
                random.nextInt(totalWeight);

        int current = 0;

        for (SkinInfo skin : skins) {

            current += Math.max(
                    1,
                    skin.weight()
            );

            if (roll < current) {
                return skin;
            }
        }

        throw new IllegalStateException(
                "Failed to select skin."
        );
    }

    private CaseRoller() {
    }
}