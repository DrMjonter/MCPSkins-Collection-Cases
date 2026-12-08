package com.notmjonter.collectioncases.network;

import com.notmjonter.collectioncases.CollectionCases;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PurchaseResultPayload(
        String collection,
        byte result
) implements CustomPacketPayload {

    public static final byte SUCCESS = 0;
    public static final byte NOT_ENOUGH = 1;
    public static final byte NEED_EXACT = 2;
    public static final byte UNAVAILABLE = 3;


    public static final Type<PurchaseResultPayload> TYPE =
            new Type<>(
                    ResourceLocation.fromNamespaceAndPath(
                            CollectionCases.MOD_ID,
                            "purchase_result"
                    )
            );


    public static final StreamCodec<
            ByteBuf,
            PurchaseResultPayload
            > STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8,
                    PurchaseResultPayload::collection,

                    ByteBufCodecs.BYTE,
                    PurchaseResultPayload::result,

                    PurchaseResultPayload::new
            );


    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}