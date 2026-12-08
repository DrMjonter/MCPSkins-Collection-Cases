package com.notmjonter.collectioncases.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record RequestCaseOddsPayload(String collection) implements CustomPacketPayload {
    public static final Type<RequestCaseOddsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("collectioncases", "request_case_odds"));
    public static final StreamCodec<ByteBuf, RequestCaseOddsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(256), RequestCaseOddsPayload::collection, RequestCaseOddsPayload::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
