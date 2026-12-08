package com.notmjonter.collectioncases.block;

import java.util.List;
import com.mojang.serialization.MapCodec;

import org.jetbrains.annotations.Nullable;

import com.notmjonter.collectioncases.blockentity.CollectionCaseBlockEntity;
import com.notmjonter.collectioncases.registry.ModDataComponents;
import com.notmjonter.collectioncases.registry.ModItems;

import com.notmjonter.collectioncases.registry.ModBlockEntities;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.VoxelShape;


public class CollectionCaseBlock extends HorizontalDirectionalBlock implements EntityBlock {
	
	public static final MapCodec<CollectionCaseBlock> CODEC =
			simpleCodec(CollectionCaseBlock::new);

	public CollectionCaseBlock(Properties properties) {
	    super(properties);

	    registerDefaultState(
	            stateDefinition.any()
	                    .setValue(FACING, Direction.NORTH)
	    );
	}
	
	
	private static final VoxelShape SHAPE =
	        Block.box(
	                1.0D,
	                0.0D,
	                1.0D,
	                15.0D,
	                9.0D,
	                15.0D
	        );
	
	@Override
	protected VoxelShape getShape(
	        BlockState state,
	        BlockGetter level,
	        BlockPos pos,
	        CollisionContext context
	) {
	    return SHAPE;
	}
	
	@Override
	protected VoxelShape getCollisionShape(
	        BlockState state,
	        BlockGetter level,
	        BlockPos pos,
	        CollisionContext context
	) {
	    return SHAPE;
	}
	
	

    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CollectionCaseBlockEntity(pos, state);
    }
    
    @Override
    protected void createBlockStateDefinition(
            StateDefinition.Builder<Block, BlockState> builder
    ) {
        builder.add(FACING);
    }
    
    @Override
    public BlockState getStateForPlacement(
            BlockPlaceContext context
    ) {
        return defaultBlockState()
                .setValue(
                        FACING,
                        context.getHorizontalDirection()
                );
    }

    
    @Override
    protected BlockState rotate(
            BlockState state,
            Rotation rotation
    ) {
        return state.setValue(
                FACING,
                rotation.rotate(
                        state.getValue(FACING)
                )
        );
    }
    
    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @SuppressWarnings("deprecation")
	@Override
    protected BlockState mirror(
            BlockState state,
            Mirror mirror
    ) {
        return state.rotate(
                mirror.getRotation(
                        state.getValue(FACING)
                )
        );
    }
    
    @Override
    public void setPlacedBy(
            Level level,
            BlockPos pos,
            BlockState state,
            @Nullable LivingEntity placer,
            ItemStack stack
    ) {

        super.setPlacedBy(
                level,
                pos,
                state,
                placer,
                stack
        );

        if (level.getBlockEntity(pos)
                instanceof CollectionCaseBlockEntity caseBlockEntity) {

            String collection =
                    stack.get(
                            ModDataComponents.COLLECTION.get()
                    );

            Integer caseColor =
                    stack.get(
                            ModDataComponents.CASE_COLOR.get()
                    );

            caseBlockEntity.initializeCase(
                    collection,
                    caseColor == null
                            ? 0xFFFFFF
                            : caseColor
            );
        }
    }

    @Override
    protected List<ItemStack> getDrops(
            BlockState state,
            LootParams.Builder params
    ) {

        BlockEntity blockEntity =
                params.getOptionalParameter(
                        LootContextParams.BLOCK_ENTITY
                );

        // Opened cases must not drop another rollable case.
        if (blockEntity
                instanceof CollectionCaseBlockEntity caseBlockEntity
                && !caseBlockEntity.isClosed()) {

            return List.of();
        }

        List<ItemStack> drops =
                super.getDrops(
                        state,
                        params
                );

        if (blockEntity
                instanceof CollectionCaseBlockEntity caseBlockEntity
                && caseBlockEntity.hasCollection()) {

            for (ItemStack drop : drops) {

                if (drop.is(
                        ModItems.COLLECTION_CASE.get()
                )) {

                    drop.set(
                            ModDataComponents.COLLECTION.get(),
                            caseBlockEntity.getCollection()
                    );
                }
            }
        }

        return drops;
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

        if (!level.isClientSide
                && player instanceof ServerPlayer serverPlayer) {

            tryOpen(
                    level,
                    pos,
                    serverPlayer,
                    hand
            );
        }

        return ItemInteractionResult.SUCCESS;
    }
    @Override
    protected InteractionResult useWithoutItem(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hitResult
    ) {

        if (!level.isClientSide
                && player instanceof ServerPlayer serverPlayer) {

            tryOpen(
                    level,
                    pos,
                    serverPlayer,
                    InteractionHand.MAIN_HAND
            );
        }

        return InteractionResult.sidedSuccess(
                level.isClientSide
        );
    }
    
    private void tryOpen(
            Level level,
            BlockPos pos,
            ServerPlayer player,
            InteractionHand hand
    ) {

        BlockEntity blockEntity =
                level.getBlockEntity(pos);

        if (blockEntity
                instanceof CollectionCaseBlockEntity caseBlockEntity) {

            caseBlockEntity.beginOpening(
                    player,
                    hand
            );
        }
    }
    
    @Override
    public float getDestroyProgress(
            BlockState state,
            Player player,
            BlockGetter level,
            BlockPos pos
    ) {

        if (level.getBlockEntity(pos)
                instanceof CollectionCaseBlockEntity blockEntity) {

            if (blockEntity.isOpening()) {
                return 0.0F;
            }
        }

        return super.getDestroyProgress(
                state,
                player,
                level,
                pos
        );
    }
    
    @Override
    @Nullable
    public <T extends BlockEntity>
            BlockEntityTicker<T> getTicker(
                    Level level,
                    BlockState state,
                    BlockEntityType<T> blockEntityType
            ) {

        // Tick opening logic on the server.
        if (level.isClientSide) {
            return null;
        }

        if (blockEntityType
                != ModBlockEntities.COLLECTION_CASE.get()) {

            return null;
        }

        return (
                tickLevel,
                tickPos,
                tickState,
                blockEntity
        ) -> {

            if (blockEntity
                    instanceof CollectionCaseBlockEntity caseBlockEntity) {

                CollectionCaseBlockEntity.tick(
                        tickLevel,
                        tickPos,
                        tickState,
                        caseBlockEntity
                );
            }
        };
    }
}
