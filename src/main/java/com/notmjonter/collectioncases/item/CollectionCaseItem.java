package com.notmjonter.collectioncases.item;

import java.util.List;

import com.notmjonter.collectioncases.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import com.notmjonter.collectioncases.client.CollectionCaseClientHooks;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

public class CollectionCaseItem extends BlockItem {

    public CollectionCaseItem(Block block, Item.Properties properties) {
        super(block, properties);
    }
    
    @Override
    public InteractionResultHolder<ItemStack> use(
            Level level,
            Player player,
            InteractionHand hand
    ) {

        ItemStack stack =
                player.getItemInHand(hand);

        String collection =
                stack.get(
                        ModDataComponents.COLLECTION.get()
                );

        // Cases without a collection have nothing to preview.
        if (collection == null
                || collection.isBlank()) {

            return InteractionResultHolder.pass(
                    stack
            );
        }

        // Open the preview on the client.
        if (level.isClientSide
                && FMLEnvironment.dist == Dist.CLIENT) {

            ItemStack previewStack =
                    stack.copy();

            CollectionCaseClientHooks.openPreview(
                    previewStack
            );
        }

        return InteractionResultHolder.sidedSuccess(
                stack,
                level.isClientSide
        );
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            List<Component> tooltip,
            TooltipFlag flag
    ) {

        String collection =
                stack.get(
                        ModDataComponents.COLLECTION.get()
                );

        if (collection != null
                && !collection.isBlank()) {

            tooltip.add(
                    Component.translatable(
                            "tooltip.collectioncases.collection",
                            collection
                    ).withStyle(
                            ChatFormatting.GRAY
                    )
            );

        } else {

            tooltip.add(
                    Component.translatable(
                            "tooltip.collectioncases.no_collection"
                    ).withStyle(
                            ChatFormatting.DARK_GRAY
                    )
            );
        }


        tooltip.add(
                Component.translatable(
                        "tooltip.collectioncases.place"
                ).withStyle(
                        ChatFormatting.YELLOW
                ).append(
                        Component.translatable(
                                "tooltip.collectioncases.place_hint"
                        ).withStyle(
                                ChatFormatting.GRAY
                        )
                )
        );

        tooltip.add(
                Component.translatable(
                        "tooltip.collectioncases.preview"
                ).withStyle(
                        ChatFormatting.AQUA
                ).append(
                        Component.translatable(
                                "tooltip.collectioncases.preview_hint"
                        ).withStyle(
                                ChatFormatting.GRAY
                        )
                )
        );


        super.appendHoverText(
                stack,
                context,
                tooltip,
                flag
        );
    }
}