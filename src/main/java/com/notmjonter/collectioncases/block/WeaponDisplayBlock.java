package com.notmjonter.collectioncases.block;

import com.mojang.serialization.MapCodec;
import com.notmjonter.collectioncases.blockentity.WeaponDisplayBlockEntity;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class WeaponDisplayBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<WeaponDisplayBlock> CODEC = simpleCodec(WeaponDisplayBlock::new);
    public static final BooleanProperty SECOND = BooleanProperty.create("second");
    public WeaponDisplayBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SECOND, false));
    }
    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, SECOND); }
    public static BlockPos anchor(BlockState state, BlockPos pos) {
        return state.getValue(SECOND) ? pos.relative(state.getValue(FACING).getCounterClockWise()) : pos;
    }
    private static boolean supported(LevelReader level, BlockPos pos, Direction facing) {
        BlockPos behind = pos.relative(facing.getOpposite());
        return level.getBlockState(behind).isFaceSturdy(level, behind, facing);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getClickedFace();
        if (facing.getAxis().isVertical()) return null;
        BlockPos pos = context.getClickedPos();
        BlockPos other = pos.relative(facing.getClockWise());
        Level level = context.getLevel();
        if (!level.getWorldBorder().isWithinBounds(other) || !level.getBlockState(other).canBeReplaced(context)
                || !supported(level, pos, facing) || !supported(level, other, facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state,
            net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) level.setBlock(pos.relative(state.getValue(FACING).getClockWise()), state.setValue(SECOND, true), 3);
    }
    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return supported(level, pos, state.getValue(FACING));
    }
    @Override protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> Block.box(0, 0, 14, 16, 16, 16);
            case SOUTH -> Block.box(0, 0, 0, 16, 16, 2);
            case WEST -> Block.box(14, 0, 0, 16, 16, 16);
            default -> Block.box(0, 0, 0, 2, 16, 16);
        };
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(SECOND) ? null : new WeaponDisplayBlockEntity(pos, state);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server && level.getBlockEntity(anchor(state, pos)) instanceof WeaponDisplayBlockEntity display) {
            server.openMenu(display);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof WeaponDisplayBlockEntity display) Containers.dropContents(level, pos, display);
            BlockPos other = pos.relative(state.getValue(SECOND) ? state.getValue(FACING).getCounterClockWise() : state.getValue(FACING).getClockWise());
            BlockState partner = level.getBlockState(other);
            if (partner.is(this) && partner.getValue(FACING) == state.getValue(FACING)
                    && partner.getValue(SECOND) != state.getValue(SECOND)) level.destroyBlock(other, true);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
