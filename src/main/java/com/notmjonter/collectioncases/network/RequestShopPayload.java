package com.notmjonter.collectioncases.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record RequestShopPayload(String hash) implements CustomPacketPayload {
    public static final Type<RequestShopPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("collectioncases", "request_shop"));
    public static final StreamCodec<ByteBuf, RequestShopPayload> STREAM_CODEC =
            StreamCodec.composite(net.minecraft.network.codec.ByteBufCodecs.stringUtf8(64),
                    RequestShopPayload::hash, RequestShopPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
