package com.notmjonter.collectioncases.blockentity;

import java.util.Optional;
import java.util.UUID;
import com.notmjonter.collectioncases.caseopening.CaseDefinitionManager;
import com.notmjonter.collectioncases.config.ServerConfig;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import com.notmjonter.collectioncases.registry.ModItems;

import org.jetbrains.annotations.Nullable;

import com.notmjonter.collectioncases.caseopening.CaseResult;
import com.notmjonter.collectioncases.caseopening.CaseRoller;
import com.notmjonter.collectioncases.compat.MCPSkinsCompat;
import com.notmjonter.collectioncases.compat.MCPSkinsCompat.SkinInfo;
import com.notmjonter.collectioncases.registry.ModBlockEntities;
import com.notmjonter.collectioncases.compat.MCPSkinsCompat.RewardResult;

import com.notmjonter.collectioncases.registry.ModSounds;
import net.minecraft.sounds.SoundSource;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.particles.ParticleTypes;

public class CollectionCaseBlockEntity extends BlockEntity {

    private static final String COLLECTION_TAG = "Collection";
    private static final String STATE_TAG = "CaseState";
    private static final String OPENER_TAG = "Opener";
    private static final String PENDING_SKIN_TAG = "PendingSkin";
    private static final String PENDING_RARITY_TAG = "PendingRarity";
    private static final String OPENING_START_TAG = "OpeningStart";
    private static final String CASE_COLOR_TAG = "CaseColor";
    private int caseColor = 0xFFFFFF;
    
    public static final double SHAKE_END_TICK = 8.0D;
    public static final double FAST_CYCLE_END_TICK = 70.0D;
    public static final double MEDIUM_CYCLE_END_TICK = 95.0D;
    public static final double SLOW_CYCLE_END_TICK = 110.0D;
    public static final double WINNER_TICK = 120.0D;
    public static final long REMOVE_TICK = 180L;
    public static final long REVEAL_DELAY = REMOVE_TICK;

    public enum CaseState {
        CLOSED,
        OPENING,
        REVEALED
    }

    private String collection = "";

    private CaseState caseState =
            CaseState.CLOSED;

    @Nullable
    private UUID openerUuid;

    private String pendingSkinId = "";
    private String pendingRarityId = "";
    private double pendingChance = -1.0D;

    public double getPendingChance() {
        return pendingChance;
    }

    private long openingStartGameTime = 0L;
    private long keyHintStartGameTime = -1L;

    public long getKeyHintStartGameTime() {
        return keyHintStartGameTime;
    }

    public CollectionCaseBlockEntity(
            BlockPos pos,
            BlockState state
    ) {
        super(
                ModBlockEntities.COLLECTION_CASE.get(),
                pos,
                state
        );
    }


    public String getCollection() {
        return collection;
    }

    public boolean hasCollection() {
        return collection != null
                && !collection.isBlank();
    }
    
    public int getCaseColor() {
        return caseColor;
    }

    public String getPendingSkinId() {
        return pendingSkinId;
    }

    public long getOpeningStartGameTime() {
        return openingStartGameTime;
    }

    public boolean isClosed() {
        return caseState == CaseState.CLOSED;
    }

    public boolean isOpening() {
        return caseState == CaseState.OPENING;
    }

    public boolean isRevealed() {
        return caseState == CaseState.REVEALED;
    }
    
    // Set the collection and color, then sync them to clients.
    public void initializeCase(
            @Nullable String collection,
            int caseColor
    ) {

        this.collection =
                collection == null
                        ? ""
                        : collection;

        this.caseColor =
                caseColor & 0xFFFFFF;

        setChanged();

        if (level != null
                && !level.isClientSide) {

            level.sendBlockUpdated(
                    worldPosition,
                    getBlockState(),
                    getBlockState(),
                    Block.UPDATE_CLIENTS
            );
        }
    }


    public boolean beginOpening(
            ServerPlayer player,
            InteractionHand hand
    ) {

        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }

        if (isOpening()) {

            player.displayClientMessage(
                    Component.literal(
                            "Case is already opening."
                    ),
                    true
            );

            return false;
        }

        if (isRevealed()) {

            // Let the opener reclaim a reward after reconnecting.
            return deliverReward(
                    serverLevel,
                    player
            );
        }

        boolean requiresKey = ServerConfig.REQUIRES_KEY.get()
                && CaseDefinitionManager.INSTANCE.getDefinition(collection).requiresKey();
        ItemStack key = player.getItemInHand(hand);
        if (requiresKey && !key.is(ModItems.CASE_KEY.get())) {
            keyHintStartGameTime = serverLevel.getGameTime();
            markUpdated();
            return false;
        }

        if (!hasCollection()) {

            player.displayClientMessage(
                    Component.literal(
                            "This case has no collection assigned."
                    ),
                    true
            );

            return false;
        }

        Optional<CaseResult> rolled =
                CaseRoller.roll(
                        collection,
                        serverLevel.getRandom()
                );

        if (rolled.isEmpty()) {

            player.displayClientMessage(
                    Component.literal(
                            "ERROR: No valid skins could be rolled from collection: "
                                    + collection
                    ),
                    false
            );

            return false;
        }

        CaseResult result = rolled.get();

        // Save the rarity odds with the reward so reloads cannot change the reveal.
        pendingChance = result.chance();

        // Decide the reward before starting the animation.
        pendingSkinId =
                result.skin().id();

        pendingRarityId =
                result.rarity();

        openerUuid =
                player.getUUID();

        openingStartGameTime =
                serverLevel.getGameTime();

        caseState =
                CaseState.OPENING;

        if (requiresKey) {
            key.shrink(1);
            player.containerMenu.broadcastChanges();
        }
        keyHintStartGameTime = -1L;
        player.awardStat(com.notmjonter.collectioncases.registry.ModStats.CASES_OPENED.get());

        markUpdated();
        
        serverLevel.playSound(
                null,
                worldPosition,
                ModSounds.CASE_OPEN.get(),
                SoundSource.BLOCKS,
                1.0F,
                1.0F
        );

        return true;
    }


    public static void tick(
            Level level,
            BlockPos pos,
            BlockState state,
            CollectionCaseBlockEntity blockEntity
    ) {

        if (level.isClientSide) {
            return;
        }

        if (!blockEntity.isOpening()) {
            return;
        }

        long elapsed =
                level.getGameTime()
                        - blockEntity.openingStartGameTime;

        if (elapsed >= REVEAL_DELAY
                && level instanceof ServerLevel serverLevel) {

            blockEntity.reveal(serverLevel);
        }
    }


    private void reveal(
            ServerLevel serverLevel
    ) {

        if (!isOpening()) {
            return;
        }

        caseState =
                CaseState.REVEALED;

        markUpdated();

        // Deliver now if the opener is online; otherwise keep the reward for them.
        if (openerUuid == null) {
            return;
        }

        ServerPlayer opener =
                serverLevel
                        .getServer()
                        .getPlayerList()
                        .getPlayer(openerUuid);

        if (opener != null) {

            deliverReward(
                    serverLevel,
                    opener
            );
        }
    }


    @Override
    protected void saveAdditional(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {

        super.saveAdditional(
                tag,
                registries
        );

        if (hasCollection()) {
            tag.putString(
                    COLLECTION_TAG,
                    collection
            );
        }
        tag.putInt(
                CASE_COLOR_TAG,
                caseColor
        );
        tag.putString(
                STATE_TAG,
                caseState.name()
        );

        if (openerUuid != null) {
            tag.putUUID(
                    OPENER_TAG,
                    openerUuid
            );
        }

        if (!pendingSkinId.isBlank()) {
            tag.putString(
                    PENDING_SKIN_TAG,
                    pendingSkinId
            );
        }

        if (!pendingRarityId.isBlank()) {
            tag.putString(
                    PENDING_RARITY_TAG,
                    pendingRarityId
            );
        }
        
        tag.putDouble("PendingRarityChance", pendingChance);
        tag.putLong(
                OPENING_START_TAG,
                openingStartGameTime
        );
    }

    @Override
    protected void loadAdditional(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {

        super.loadAdditional(
                tag,
                registries
        );

        keyHintStartGameTime = tag.contains("KeyHintStart")
                ? tag.getLong("KeyHintStart") : -1L;

        collection =
                tag.getString(
                        COLLECTION_TAG
                );
        caseColor =
                tag.contains(CASE_COLOR_TAG)
                        ? tag.getInt(CASE_COLOR_TAG)
                        : 0xFFFFFF;
        pendingSkinId =
                tag.getString(
                        PENDING_SKIN_TAG
                );

        pendingRarityId =
                tag.getString(
                        PENDING_RARITY_TAG
                );
        pendingChance = tag.contains("PendingRarityChance") ? tag.getDouble("PendingRarityChance") : -1.0D;
        openingStartGameTime =
                tag.getLong(
                        OPENING_START_TAG
                );

        openerUuid =
                tag.hasUUID(OPENER_TAG)
                        ? tag.getUUID(OPENER_TAG)
                        : null;

        String storedState =
                tag.getString(
                        STATE_TAG
                );

        try {

            caseState =
                    storedState.isBlank()
                            ? CaseState.CLOSED
                            : CaseState.valueOf(
                                    storedState
                            );

        } catch (IllegalArgumentException exception) {

            caseState =
                    CaseState.CLOSED;
        }
    }


    @Override
    public CompoundTag getUpdateTag(
            HolderLookup.Provider registries
    ) {
        CompoundTag tag = saveWithoutMetadata(
                registries
        );
        tag.putLong("KeyHintStart", keyHintStartGameTime);
        return tag;
    }

    @Override
    @Nullable
    public ClientboundBlockEntityDataPacket
            getUpdatePacket() {

        return ClientboundBlockEntityDataPacket
                .create(this);
    }

    private void markUpdated() {

        setChanged();

        if (level != null) {

            level.sendBlockUpdated(
                    worldPosition,
                    getBlockState(),
                    getBlockState(),
                    Block.UPDATE_CLIENTS
            );
        }
    }
    private boolean deliverReward(
            ServerLevel serverLevel,
            ServerPlayer player
    ) {

        if (!isRevealed()) {
            return false;
        }

        // Only the original opener can claim this reward.
        if (openerUuid == null
                || !openerUuid.equals(
                        player.getUUID()
                )) {

            player.displayClientMessage(
                    Component.literal(
                            "This Collection Case belongs to another player."
                    ),
                    true
            );

            return false;
        }

        if (pendingSkinId == null
                || pendingSkinId.isBlank()) {

            player.sendSystemMessage(
                    Component.literal(
                            "This Collection Case has no valid pending reward."
                    )
            );

            return false;
        }

        Optional<SkinInfo> skin =
                MCPSkinsCompat.getSkinById(
                        pendingSkinId
                );

        if (skin.isEmpty()) {

            // Keep the case so a missing skin pack can be repaired without losing the reward.
            player.sendSystemMessage(
                    Component.literal(
                            "The rolled skin '"
                                    + pendingSkinId
                                    + "' is not currently loaded by MCPSkins."
                    )
            );

            return false;
        }

        RewardResult rewardResult =
                MCPSkinsCompat.grantCaseReward(
                        player,
                        pendingSkinId
                );

        if (rewardResult
                == RewardResult.INVALID_SKIN) {

            player.sendSystemMessage(
                    Component.literal(
                            "Unable to grant the rolled MCPSkins reward."
                    )
            );

            return false;
        }

        
        serverLevel.sendParticles(
                ParticleTypes.POOF,
                worldPosition.getX() + 0.5D,
                worldPosition.getY() + 0.6D,
                worldPosition.getZ() + 0.5D,
                24,
                0.35D,
                0.30D,
                0.35D,
                0.05D
        );

        serverLevel.sendParticles(
                ParticleTypes.CLOUD,
                worldPosition.getX() + 0.5D,
                worldPosition.getY() + 0.5D,
                worldPosition.getZ() + 0.5D,
                8,
                0.25D,
                0.20D,
                0.25D,
                0.025D
        );
        
        serverLevel.playSound(
                null,
                worldPosition,
                ModSounds.CASE_VANISH.get(),
                SoundSource.BLOCKS,
                0.8F,
                1.0F
        );

        // Remove the rewarded case without dropping another case item.
        serverLevel.removeBlock(
                worldPosition,
                false
        );

        return true;
    }
}
