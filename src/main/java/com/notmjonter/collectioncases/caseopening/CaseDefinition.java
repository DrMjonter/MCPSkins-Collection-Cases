package com.notmjonter.collectioncases.caseopening;

import java.util.Map;
import java.util.Set;

public record CaseDefinition(
        Map<String, Integer> rarityWeights,
        Set<String> excludedSkins,
        Integer caseColor,
        int price,
        String shopIcon,
        String title,
        String description,
        Boolean requiresKey
) {

    public CaseDefinition {
        rarityWeights = Map.copyOf(rarityWeights);
        excludedSkins = Set.copyOf(excludedSkins);
    }
}
