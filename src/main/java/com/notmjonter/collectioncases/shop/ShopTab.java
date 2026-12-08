package com.notmjonter.collectioncases.shop;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record ShopTab(String id, String title, int order) {
    public static final String TOOLS = "collectioncases:tools";
    public static final String CASES = "collectioncases:cases";
    public static final String MISC = "collectioncases:misc";

    public static final StreamCodec<ByteBuf, ShopTab> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ShopTab::id,
            ByteBufCodecs.STRING_UTF8, ShopTab::title,
            ByteBufCodecs.VAR_INT, ShopTab::order,
            ShopTab::new);
}
