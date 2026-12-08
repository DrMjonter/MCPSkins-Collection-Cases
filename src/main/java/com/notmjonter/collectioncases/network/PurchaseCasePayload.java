package com.notmjonter.collectioncases.network;

import com.notmjonter.collectioncases.CollectionCases;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PurchaseCasePayload(
        String collection,
        boolean itemEntry
) implements CustomPacketPayload {

    public PurchaseCasePayload(String collection) {
        this(collection, false);
    }

    public static final Type<PurchaseCasePayload> TYPE =
            new Type<>(
                    ResourceLocation.fromNamespaceAndPath(
                            CollectionCases.MOD_ID,
                            "purchase_case"
                    )
            );


    public static final StreamCodec<
            ByteBuf,
            PurchaseCasePayload
            > STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8,
                    PurchaseCasePayload::collection,
                    ByteBufCodecs.BOOL,
                    PurchaseCasePayload::itemEntry,
                    PurchaseCasePayload::new
            );


    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}