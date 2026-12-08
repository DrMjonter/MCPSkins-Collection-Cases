package com.notmjonter.collectioncases.network;

import java.util.Map;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record CaseOddsPayload(String collection, Map<String, Double> chances) implements CustomPacketPayload {
    public static final Type<CaseOddsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("collectioncases", "case_odds"));
    public static final StreamCodec<ByteBuf, CaseOddsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(256), CaseOddsPayload::collection,
            ByteBufCodecs.map(java.util.HashMap::new, ByteBufCodecs.stringUtf8(256), ByteBufCodecs.DOUBLE, 256),
            CaseOddsPayload::chances, CaseOddsPayload::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
