package com.notmjonter.collectioncases.caseopening;

import com.notmjonter.collectioncases.compat.MCPSkinsCompat.SkinInfo;

public record CaseResult(String collection, String rarity, SkinInfo skin, double chance) {
}