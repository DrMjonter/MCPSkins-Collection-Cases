package com.notmjonter.collectioncases.shop;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record CollectionShopEntry(
        String collection, int caseColor, int price, String shopIcon, String title,
        String description, String itemId, int count, String tab, String gunId, String components
) {
    public static final String CASE_KEY_ID = "collectioncases:case_key";

    public CollectionShopEntry(String collection, int caseColor, int price,
            String shopIcon, String title, String description) {
        this(collection, caseColor, price, shopIcon, title, description, "", 1, ShopTab.CASES);
    }

    public CollectionShopEntry(String collection, int caseColor, int price, String shopIcon,
            String title, String description, String itemId, int count, String tab) {
        this(collection, caseColor, price, shopIcon, title, description, itemId, count, tab, "");
    }

    public CollectionShopEntry(String collection, int caseColor, int price, String shopIcon,
            String title, String description, String itemId, int count, String tab, String gunId) {
        this(collection, caseColor, price, shopIcon, title, description, itemId, count, tab, gunId, "{}");
    }

    public CollectionShopEntry {
        shopIcon = shopIcon == null ? "" : shopIcon;
        title = title == null ? "" : title;
        description = description == null ? "" : description;
    }

    public boolean isCase() {
        return itemId.isEmpty();
    }

    public static CollectionShopEntry caseKey(int price) {
        return new CollectionShopEntry(CASE_KEY_ID, 0xFFD86B, price, "",
                "Case Key", "Opens one Collection Case. Consumed on use.",
                CASE_KEY_ID, 1, ShopTab.TOOLS);
    }

    public static final StreamCodec<ByteBuf, CollectionShopEntry> STREAM_CODEC = StreamCodec.of(
            (buffer, entry) -> {
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.collection());
                ByteBufCodecs.VAR_INT.encode(buffer, entry.caseColor());
                ByteBufCodecs.VAR_INT.encode(buffer, entry.price());
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.shopIcon());
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.title());
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.description());
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.itemId());
                ByteBufCodecs.VAR_INT.encode(buffer, entry.count());
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.tab());
                ByteBufCodecs.STRING_UTF8.encode(buffer, entry.gunId());
                ByteBufCodecs.stringUtf8(16384).encode(buffer, entry.components());
            },
            buffer -> new CollectionShopEntry(
                    ByteBufCodecs.STRING_UTF8.decode(buffer), ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer), ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer), ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer), ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.STRING_UTF8.decode(buffer), ByteBufCodecs.STRING_UTF8.decode(buffer),
                    ByteBufCodecs.stringUtf8(16384).decode(buffer)));
}
