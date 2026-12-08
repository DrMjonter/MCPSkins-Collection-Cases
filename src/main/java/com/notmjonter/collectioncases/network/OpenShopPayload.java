package com.notmjonter.collectioncases.network;

import java.util.List;

import io.netty.buffer.ByteBuf;

import com.notmjonter.collectioncases.CollectionCases;
import com.notmjonter.collectioncases.shop.CollectionShopEntry;
import com.notmjonter.collectioncases.shop.ShopTab;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OpenShopPayload(
        List<CollectionShopEntry> entries,
        List<ShopTab> tabs,
        String hash,
        boolean includesCatalog
) implements CustomPacketPayload {

    public OpenShopPayload(List<CollectionShopEntry> entries, List<ShopTab> tabs) {
        this(List.copyOf(entries), List.copyOf(tabs), catalogHash(entries, tabs), true);
    }

    public OpenShopPayload withoutCatalog() {
        return new OpenShopPayload(List.of(), List.of(), hash, false);
    }

    public static String catalogHash(List<CollectionShopEntry> entries, List<ShopTab> tabs) {
        var buffer = io.netty.buffer.Unpooled.buffer();
        try {
            CollectionShopEntry.STREAM_CODEC.apply(ByteBufCodecs.list(4096)).encode(buffer, entries);
            ShopTab.STREAM_CODEC.apply(ByteBufCodecs.list(128)).encode(buffer, tabs);
            byte[] bytes = new byte[buffer.readableBytes()];
            buffer.readBytes(bytes);
            return java.util.HexFormat.of().formatHex(
                    java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        } finally {
            buffer.release();
        }
    }

    public static final Type<OpenShopPayload> TYPE =
            new Type<>(
                    ResourceLocation.fromNamespaceAndPath(
                            CollectionCases.MOD_ID,
                            "open_shop"
                    )
            );


    public static final StreamCodec<ByteBuf, OpenShopPayload>
            STREAM_CODEC =
            StreamCodec.composite(
                    CollectionShopEntry.STREAM_CODEC.apply(
                            ByteBufCodecs.list(4096)
                    ),
                    OpenShopPayload::entries,
                    ShopTab.STREAM_CODEC.apply(ByteBufCodecs.list(128)),
                    OpenShopPayload::tabs,
                    ByteBufCodecs.stringUtf8(64), OpenShopPayload::hash,
                    ByteBufCodecs.BOOL, OpenShopPayload::includesCatalog,
                    OpenShopPayload::new
            );


    @Override
    public Type<? extends CustomPacketPayload> type() {

        return TYPE;
    }
}