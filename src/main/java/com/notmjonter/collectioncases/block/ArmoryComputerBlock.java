package com.notmjonter.collectioncases.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import com.notmjonter.collectioncases.shop.ShopCatalogService;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

public class ArmoryComputerBlock
        extends HorizontalDirectionalBlock {

    public static final MapCodec<ArmoryComputerBlock> CODEC =
            simpleCodec(
                    ArmoryComputerBlock::new
            );


    public ArmoryComputerBlock(
            BlockBehaviour.Properties properties
    ) {

        super(properties);

        registerDefaultState(
                stateDefinition
                        .any()
                        .setValue(
                                FACING,
                                net.minecraft.core.Direction.NORTH
                        )
        );
    }


    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {

        return CODEC;
    }


    @Override
    public BlockState getStateForPlacement(
            BlockPlaceContext context
    ) {

        return defaultBlockState()
                .setValue(
                        FACING,
                        context.getHorizontalDirection()
                                .getOpposite()
                );
    }


    @Override
    protected void createBlockStateDefinition(
            StateDefinition.Builder<
                    net.minecraft.world.level.block.Block,
                    BlockState
            > builder
    ) {

        builder.add(
                FACING
        );
    }
    @Override
    protected InteractionResult useWithoutItem(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hitResult
    ) {

        openShop(
                level,
                player
        );

        return InteractionResult.SUCCESS;
    }


    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult
    ) {

        openShop(
                level,
                player
        );

        return ItemInteractionResult.SUCCESS;
    }


    private void openShop(
            Level level,
            Player player
    ) {

        // Build the shop catalog on the server.
        if (level.isClientSide) {
            return;
        }


        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }


        ShopCatalogService.openFor(
                serverPlayer
        );
    }
}