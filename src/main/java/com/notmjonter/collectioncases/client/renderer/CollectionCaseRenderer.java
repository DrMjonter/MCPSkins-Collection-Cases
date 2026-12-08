package com.notmjonter.collectioncases.client.renderer;
import net.minecraft.sounds.SoundEvent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.notmjonter.collectioncases.block.CollectionCaseBlock;
import net.minecraft.core.Direction;
import com.notmjonter.collectioncases.blockentity.CollectionCaseBlockEntity;
import com.notmjonter.collectioncases.client.ClientModEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Mth;
import com.mojang.math.Axis;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import java.util.WeakHashMap;
import java.util.Map;
import java.util.List;

import com.notmjonter.collectioncases.registry.ModSounds;

import net.minecraft.sounds.SoundSource;

import com.notmjonter.collectioncases.compat.MCPSkinsCompat;
import com.notmjonter.collectioncases.compat.MCPSkinsCompat.SkinInfo;
import com.notmjonter.collectioncases.client.ClientSkinPreviewHelper;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class CollectionCaseRenderer implements BlockEntityRenderer<CollectionCaseBlockEntity> {

    private final BlockRenderDispatcher blockRenderer;
    
    private final Map<CollectionCaseBlockEntity, Integer> lastSoundCycleStep = new WeakHashMap<>();
    private final Map<CollectionCaseBlockEntity, Boolean> revealSoundPlayed = new WeakHashMap<>();
    
    private static int getRarityColor(String rarityId) {
        if (rarityId == null) {
            return 0xFFFFFF;
        }
        return switch (rarityId.toLowerCase(java.util.Locale.ROOT)) {
            case "uncommon" ->
                    0x55FF55;
            case "rare" ->
                    0x55FFFF;
            case "epic" ->
                    0xFF55FF;
            case "legendary" ->
                    0xFFAA00;
            case "common" ->
                    0xFFFFFF;
            default ->
                    0xFFFFFF;
        };
    }
    private static Vector3f colorToVector(
            int color
    ) {
        float red =
                ((color >> 16) & 0xFF)
                        / 255.0F;
        float green =
                ((color >> 8) & 0xFF)
                        / 255.0F;
        float blue =
                (color & 0xFF)
                        / 255.0F;
        return new Vector3f(
                red,
                green,
                blue
        );
    }
    private SoundEvent getRevealSound(
            String rarityId
    ) {
        if (rarityId == null) {
            return ModSounds.CASE_REVEAL_COMMON.get();
        }
        return switch (
                rarityId.toLowerCase(
                        java.util.Locale.ROOT
                )
        ) {
            case "uncommon" ->
                    ModSounds.CASE_REVEAL_UNCOMMON.get();
            case "rare" ->
                    ModSounds.CASE_REVEAL_RARE.get();
            case "epic" ->
                    ModSounds.CASE_REVEAL_EPIC.get();
            case "legendary" ->
                    ModSounds.CASE_REVEAL_LEGENDARY.get();
            case "common" ->
                    ModSounds.CASE_REVEAL_COMMON.get();
            default ->
                    ModSounds.CASE_REVEAL_COMMON.get();
        };
    }

    // Lid hinge position.
    private static final float HINGE_X = 8.0F / 16.0F;
    private static final float HINGE_Y = 7.0F / 16.0F;
    private static final float HINGE_Z = 14.0F / 16.0F;

    public CollectionCaseRenderer(
            BlockEntityRendererProvider.Context context
    ) {
        this.blockRenderer =
                context.getBlockRenderDispatcher();
    }
    private void renderWinnerText(
            CollectionCaseBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {

        Level level =
                blockEntity.getLevel();
        if (level == null) {
            return;
        }
        if (blockEntity.isClosed()) {
            long hintStart = blockEntity.getKeyHintStartGameTime();
            double hintElapsed = level.getGameTime() - hintStart + partialTick;
            if (hintStart >= 0L && hintElapsed >= 0.0D && hintElapsed < 60.0D) {
                renderAnimatedText(
                        Component.translatable("message.collectioncases.requires_key").getString(),
                        0xFFFFD86B, 0.5F, hintElapsed, hintElapsed,
                        poseStack, bufferSource
                );
            }
            return;
        }
        double elapsed =
                level.getGameTime()
                        - blockEntity.getOpeningStartGameTime()
                        + partialTick;
        if (elapsed < CollectionCaseBlockEntity.WINNER_TICK) {
            return;
        }
        String skinId =
                blockEntity.getPendingSkinId();
        if (skinId == null || skinId.isBlank()) {
            return;
        }
        SkinInfo skin =
                MCPSkinsCompat
                        .getSkinById(skinId)
                        .orElse(null);
        if (skin == null) {
            return;
        }
        float bounceMultiplier =
                switch (
                        skin.rarityId().toLowerCase(
                                java.util.Locale.ROOT
                        )
                ) {
                    case "common" -> 0.5F;
                    case "uncommon" -> 0.75F;
                    case "rare" -> 1.1F;
                    case "epic" -> 1.4F;
                    case "legendary" -> 1.8F;
                    default -> 1.0F;
                };
        var rarity = org.minechestplate.mcpskins.skin.RarityManager.INSTANCE.get(skin.rarityId());
        int textColor = 0xFF000000 | rarity.accentColor();
        double chance = blockEntity.getPendingChance();
        String percentage = chance > 0.0D && chance < 0.0001D ? "<0.01%"
                : String.format(java.util.Locale.ROOT, "%.2f%%", chance * 100.0D);
        String label = chance >= 0.0D ? skin.name() + " [" + percentage + "]" : skin.name();

        renderAnimatedText(label, textColor, bounceMultiplier, elapsed,
                elapsed - CollectionCaseBlockEntity.WINNER_TICK, poseStack, bufferSource);
    }

    private void renderAnimatedText(
            String displayText,
            int textColor,
            float bounceMultiplier,
            double elapsed,
            double revealElapsed,
            PoseStack poseStack,
            MultiBufferSource bufferSource
    ) {
        Font font =
                Minecraft.getInstance().font;

        double bob =
                Math.sin(elapsed * 0.18D)
                        * 0.035D;

        poseStack.pushPose();

        // Position the text above the case.
        poseStack.translate(
                0.5D,
                1.3D + bob,
                0.5D
        );

        // Face the text toward the camera.
        poseStack.mulPose(
                Minecraft.getInstance()
                        .getEntityRenderDispatcher()
                        .cameraOrientation()
        );

        float scale = 0.02F;

        poseStack.scale(
                scale,
                -scale,
                scale
        );
        float totalWidth = font.width(displayText);
        float cursorX = -totalWidth / 2.0F;

        for (int i = 0; i < displayText.length(); i++) {

            String letter =
                    String.valueOf(
                            displayText.charAt(i)
                    );

            float letterWidth =
                    font.width(letter);

            // Stagger the letters as they appear.
            double letterTime =
                    revealElapsed
                            - (i * Math.min(0.75D, 30.0D / Math.max(1, displayText.length())));

            if (letterTime >= 0.0D) {

            	// Let each letter settle after bouncing.
                double bounceStrength =
                        Math.exp(
                                -letterTime * 0.12D
                        );

                float bounceY =
                        (float) (
                                -Math.abs(
                                        Math.sin(
                                                letterTime * 0.75D
                                        )
                                )
                                        * 4.0D
                                        * bounceMultiplier
                                        * bounceStrength
                        );

                font.drawInBatch(
                        Component.literal(letter),
                        cursorX,
                        bounceY,
                        textColor,
                        true,
                        poseStack.last().pose(),
                        bufferSource,
                        Font.DisplayMode.NORMAL,
                        0,
                        0xF000F0
                );
            }

            cursorX += letterWidth;
        }

        poseStack.popPose();
    }
    
    

    @SuppressWarnings("deprecation")
	@Override
    public void render(
            CollectionCaseBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {

        Level level =
                blockEntity.getLevel();

        if (level == null) {
            return;
        }
        
        float shakeAmount =
                getShakeAmount(
                        blockEntity,
                        partialTick
                );
        
        Direction facing =
                blockEntity.getBlockState()
                        .getValue(
                                CollectionCaseBlock.FACING
                        );

        BakedModel baseModel =
                Minecraft.getInstance()
                        .getModelManager()
                        .getModel(
                                ClientModEvents.COLLECTION_CASE_BASE
                        );

        BakedModel lidModel =
                Minecraft.getInstance()
                        .getModelManager()
                        .getModel(
                                ClientModEvents.COLLECTION_CASE_LID
                        );

        float lidProgress =
                getLidProgress(
                        blockEntity,
                        partialTick
                );

        // Ease the lid toward its open position.
        float eased =
                1.0F
                        - (float) Math.pow(
                                1.0F - lidProgress,
                                3.0
                        );

        float lidAngle =
                100.0F * eased;
        
        float lidPushBack =
                eased * (1.0F / 16.0F);
        
        
        poseStack.pushPose();

        // Match the model to the block facing.
        poseStack.translate(
                0.5D,
                0.0D,
                0.5D
        );

        poseStack.mulPose(
                Axis.YP.rotationDegrees(
                        -facing.toYRot()
                )
        );

     // Shake the case before it opens.
        if (shakeAmount > 0.0F) {

            double time =
                    level.getGameTime()
                            + partialTick;

            double shakeX =
                    Math.sin(time * 4.5D)
                            * 0.025D
                            * shakeAmount;

            double shakeZ =
                    Math.cos(time * 5.3D)
                            * 0.018D
                            * shakeAmount;

            float shakeRotation =
                    (float) (
                            Math.sin(time * 5.0D)
                                    * 2.5D
                                    * shakeAmount
                    );

            poseStack.translate(
                    shakeX,
                    0.0D,
                    shakeZ
            );

            poseStack.mulPose(
                    Axis.ZP.rotationDegrees(
                            shakeRotation
                    )
            );
        }

        // Move back from the rotation pivot.
        poseStack.translate(
                -0.5D,
                0.0D,
                -0.5D
        );


        blockRenderer
                .getModelRenderer()
                .tesselateBlock(
                        level,
                        baseModel,
                        blockEntity.getBlockState(),
                        blockEntity.getBlockPos(),
                        poseStack,
                        bufferSource.getBuffer(
                                RenderType.solid()
                        ),
                        false,
                        RandomSource.create(),
                        blockEntity.getBlockState()
                                .getSeed(
                                        blockEntity.getBlockPos()
                                ),
                        packedOverlay
                );


     // Draw the lid separately so it can open.
        poseStack.pushPose();

        // Slide the lid backward as it opens.
        poseStack.translate(
                0.0F,
                0.0F,
                lidPushBack
        );

        // Rotate the lid around its hinge.
        poseStack.translate(
                HINGE_X,
                HINGE_Y,
                HINGE_Z
        );

        poseStack.mulPose(
                Axis.XP.rotationDegrees(
                        lidAngle
                )
        );

        poseStack.translate(
                -HINGE_X,
                -HINGE_Y,
                -HINGE_Z
        );

        blockRenderer
                .getModelRenderer()
                .tesselateBlock(
                        level,
                        lidModel,
                        blockEntity.getBlockState(),
                        blockEntity.getBlockPos(),
                        poseStack,
                        bufferSource.getBuffer(
                                RenderType.solid()
                        ),
                        false,
                        RandomSource.create(),
                        blockEntity.getBlockState()
                                .getSeed(
                                        blockEntity.getBlockPos()
                                ),
                        packedOverlay
                );

        poseStack.popPose();

        poseStack.popPose();

        renderFloatingGun(
                blockEntity,
                partialTick,
                poseStack,
                bufferSource,
                packedLight,
                packedOverlay
        );
        
        renderWinnerText(
                blockEntity,
                partialTick,
                poseStack,
                bufferSource,
                packedLight
        );
       
    }
    
    private static float getShakeAmount(
            CollectionCaseBlockEntity blockEntity,
            float partialTick
    ) {

        if (!blockEntity.isOpening()) {
            return 0.0F;
        }

        Level level =
                blockEntity.getLevel();

        if (level == null) {
            return 0.0F;
        }
       

        double elapsed =
                level.getGameTime()
                        - blockEntity.getOpeningStartGameTime()
                        + partialTick;


        // Stop shaking at the configured end tick.
        if (elapsed >= CollectionCaseBlockEntity.SHAKE_END_TICK) {
            return 0.0F;
        }
        
        float fade =
                1.0F
                        - Mth.clamp(
                                (float) (
                                        elapsed
                                                / CollectionCaseBlockEntity.SHAKE_END_TICK
                                ),
                                0.0F,
                                1.0F
                        );

        return fade;
    }
    
    private void renderFloatingGun(
            CollectionCaseBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
    	
    	Direction facing =
    	        blockEntity.getBlockState()
    	                .getValue(
    	                        CollectionCaseBlock.FACING
    	                );

        if (blockEntity.isClosed()) {
            return;
        }

        Level level =
                blockEntity.getLevel();

        if (level == null) {
            return;
        }

        // Keep opening sounds running even if a preview model is unavailable.
        double elapsed =
                level.getGameTime()
                        - blockEntity.getOpeningStartGameTime()
                        + partialTick;
        updateCycleSound(
                blockEntity,
                elapsed
        );
        updateRevealSound(
                blockEntity,
                elapsed
        );

        String displayedSkinId =
                getDisplayedSkinId(
                        blockEntity,
                        partialTick
                );

        if (displayedSkinId == null) {
            return;
        }

        ItemStack gunStack =
                ClientSkinPreviewHelper.getPreviewSkin(
                        level,
                        displayedSkinId
                );

        if (gunStack.isEmpty()) {
            return;
        }

        if (elapsed < 8.0D) {
            return;
        }

        // Raise the item out of the case.
        float riseProgress =
                Mth.clamp(
                        (float) ((elapsed - 8.0D) / 50.0D),
                        0.0F,
                        1.0F
                );

        float easedRise =
                1.0F
                        - (float) Math.pow(
                                1.0F - riseProgress,
                                3.0D
                        );

        double startY = 0.15D;
        double endY = 0.75D;

        double gunY =
                Mth.lerp(
                        easedRise,
                        startY,
                        endY
                );
        
        double revealLift = 0.0D;

        if (elapsed >= CollectionCaseBlockEntity.WINNER_TICK) {

            float rewardElapsed =
                    (float) (
                            elapsed
                                    - CollectionCaseBlockEntity.WINNER_TICK
                    );

            // Lift the winner as it grows.
            float liftProgress =
                    Mth.clamp(
                            rewardElapsed / 6.0F,
                            0.0F,
                            1.0F
                    );

            float easedLift =
                    1.0F
                            - (float) Math.pow(
                                    1.0F - liftProgress,
                                    3.0D
                            );

            revealLift =
                    Mth.lerp(
                            easedLift,
                            0.0D,
                            0.18D
                    );
        }

        // Bob the gun while it floats.
        double bob =
                Math.sin(elapsed * 0.10D)
                        * 0.025D;

        float rotation = 180.0F;        

        poseStack.pushPose();

 
        poseStack.translate(
                0.5D,
                gunY + bob + revealLift,
                0.5D
        );

        poseStack.mulPose(
                Axis.YP.rotationDegrees(
                        -facing.toYRot()
                )
        );

        poseStack.mulPose(
                Axis.YP.rotationDegrees(
                        rotation
                )
        );

        // Turn melee items sideways for the case display.
        if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(gunStack.getItem())
                .equals(ResourceLocation.fromNamespaceAndPath("lrtactical", "melee"))) {
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        }

        float gunScale = 0.3F;

        if (elapsed >= CollectionCaseBlockEntity.WINNER_TICK) {

            float rewardElapsed =
                    (float) (
                            elapsed
                                    - CollectionCaseBlockEntity.WINNER_TICK
                    );

            if (rewardElapsed < 6.0F) {
                float progress =
                        Mth.clamp(
                                rewardElapsed / 6.0F,
                                0.0F,
                                1.0F
                        );

                float eased =
                        1.0F
                                - (float) Math.pow(
                                        1.0F - progress,
                                        3.0D
                                );

                gunScale =
                        Mth.lerp(
                                eased,
                                0.3F,
                                0.9F
                        );

            } else {

                // Shrink from 0.9 to 0.8 during the second stage.
                float progress =
                        Mth.clamp(
                                (rewardElapsed - 6.0F) / 6.0F,
                                0.0F,
                                1.0F
                        );

                // Ease into the final size.
                float eased =
                        progress * progress
                                * (3.0F - 2.0F * progress);

                gunScale =
                        Mth.lerp(
                                eased,
                                0.9F,
                                0.8F
                        );
            }
        }

        poseStack.scale(
                gunScale,
                gunScale,
                gunScale
        );

        Minecraft.getInstance()
                .getItemRenderer()
                .renderStatic(
                        gunStack,
                        ItemDisplayContext.FIXED,
                        packedLight,
                        packedOverlay,
                        poseStack,
                        bufferSource,
                        level,
                        blockEntity.getBlockPos().hashCode()
                );
        
        

        poseStack.popPose();
    }
    
    private String getDisplayedSkinId(
            CollectionCaseBlockEntity blockEntity,
            float partialTick
    ) {

        Level level =
                blockEntity.getLevel();

        if (level == null) {
            return null;
        }

        double elapsed =
                level.getGameTime()
                        - blockEntity.getOpeningStartGameTime()
                        + partialTick;

        // Show the server-picked winner after cycling finishes.
        if (elapsed >= CollectionCaseBlockEntity.WINNER_TICK) {

            String winningSkin =
                    blockEntity.getPendingSkinId();

            return winningSkin == null
                    || winningSkin.isBlank()
                    ? null
                    : winningSkin;
        }

        List<SkinInfo> availableSkins =
                MCPSkinsCompat
                        .getSkinsInCollection(
                                blockEntity.getCollection()
                        )
                        .stream()
                        .sorted(
                                java.util.Comparator.comparing(
                                        SkinInfo::id
                                )
                        )
                        .toList();

        if (availableSkins.isEmpty()) {
            return null;
        }

        int cycleStep =
                getCycleStep(elapsed);

        if (cycleStep < 0) {
            return null;
        }

        // Seed the cosmetic cycle so clients show the same skin at each step.
        long seed =
                blockEntity.getBlockPos().asLong()
                        ^ blockEntity.getOpeningStartGameTime();

        long mixed =
                mix64(
                        seed
                                + cycleStep
                                * 0x9E3779B97F4A7C15L
                );

        int index =
                (int) Math.floorMod(
                        mixed,
                        availableSkins.size()
                );

        return availableSkins
                .get(index)
                .id();
    }
    
    private void updateRevealSound(
            CollectionCaseBlockEntity blockEntity,
            double elapsed
    ) {

        Level level =
                blockEntity.getLevel();

        if (level == null
                || !level.isClientSide) {
            return;
        }

        if (elapsed < CollectionCaseBlockEntity.WINNER_TICK) {
            return;
        }

        if (revealSoundPlayed.getOrDefault(
                blockEntity,
                false
        )) {
            return;
        }

        revealSoundPlayed.put(
                blockEntity,
                true
        );
        
        String skinId =
                blockEntity.getPendingSkinId();

        if (skinId == null || skinId.isBlank()) {
            return;
        }

        SkinInfo skin =
                MCPSkinsCompat
                        .getSkinById(skinId)
                        .orElse(null);

        if (skin == null) {
            return;
        }

        SoundEvent revealSound =
                getRevealSound(
                        skin.rarityId()
                );

        level.playLocalSound(
                blockEntity.getBlockPos(),
                revealSound,
                SoundSource.BLOCKS,
                1.0F,
                1.0F,
                false
        );
        
        spawnRevealParticles(
                blockEntity
        );
    }
    
    private void spawnRevealParticles(
            CollectionCaseBlockEntity blockEntity
    ) {

        Level level =
                blockEntity.getLevel();

        if (level == null
                || !level.isClientSide) {
            return;
        }

        String skinId =
                blockEntity.getPendingSkinId();

        if (skinId == null
                || skinId.isBlank()) {
            return;
        }

        SkinInfo skin =
                MCPSkinsCompat
                        .getSkinById(skinId)
                        .orElse(null);

        if (skin == null) {
            return;
        }

        int rarityColor =
                getRarityColor(
                        skin.rarityId()
                );

        DustParticleOptions particle =
                new DustParticleOptions(
                        colorToVector(rarityColor),
                        1.25F
                );

        // Center the particles on the winning gun.
        double centerX =
                blockEntity.getBlockPos().getX()
                        + 0.5D;

        double centerY =
                blockEntity.getBlockPos().getY()
                        + 0.4D;

        double centerZ =
                blockEntity.getBlockPos().getZ()
                        + 0.5D;

        RandomSource random =
                RandomSource.create();

        // Spawn the rarity-colored burst.
        for (int i = 0; i < 32; i++) {

            double velocityX =
                    (random.nextDouble() - 0.5D)
                            * 0.18D;

            double velocityY =
                    random.nextDouble()
                            * 0.14D
                            + 0.03D;

            double velocityZ =
                    (random.nextDouble() - 0.5D)
                            * 0.18D;

            level.addParticle(
                    particle,
                    centerX,
                    centerY,
                    centerZ,
                    velocityX,
                    velocityY,
                    velocityZ
            );
        }
    }
    
    private void updateCycleSound(
            CollectionCaseBlockEntity blockEntity,
            double elapsed
    ) {

        Level level =
                blockEntity.getLevel();

        if (level == null
                || !level.isClientSide) {
            return;
        }

        // Stop cycling sounds when the winner appears.
        if (elapsed >= CollectionCaseBlockEntity.WINNER_TICK) {
            return;
        }

        int cycleStep =
                getCycleStep(elapsed);

        if (cycleStep < 0) {
            return;
        }

        Integer previousStep =
                lastSoundCycleStep.get(
                        blockEntity
                );

        // Play one sound per cycle step, not per rendered frame.
        if (previousStep != null
                && previousStep == cycleStep) {
            return;
        }

        lastSoundCycleStep.put(
                blockEntity,
                cycleStep
        );

        level.playLocalSound(
                blockEntity.getBlockPos(),
                ModSounds.CASE_CYCLE.get(),
                SoundSource.BLOCKS,
                0.45F,
                1.0F,
                false
        );
    }
    
    private static int getCycleStep(
            double elapsed
    ) {

        if (elapsed < CollectionCaseBlockEntity.SHAKE_END_TICK) {
            return -1;
        }

        if (elapsed < CollectionCaseBlockEntity.FAST_CYCLE_END_TICK) {

            return (int) (
                    (elapsed
                            - CollectionCaseBlockEntity.SHAKE_END_TICK)
                            / 3.0D
            );
        }

        if (elapsed < CollectionCaseBlockEntity.MEDIUM_CYCLE_END_TICK) {

            return 21
                    + (int) (
                            (elapsed
                                    - CollectionCaseBlockEntity.FAST_CYCLE_END_TICK)
                                    / 5.0D
                    );
        }

        if (elapsed < CollectionCaseBlockEntity.SLOW_CYCLE_END_TICK) {

            return 26
                    + (int) (
                            (elapsed
                                    - CollectionCaseBlockEntity.MEDIUM_CYCLE_END_TICK)
                                    / 7.5D
                    );
        }

        return 28;
    }
    
    private static long mix64(long value) {

        value =
                (value ^ (value >>> 33))
                        * 0xff51afd7ed558ccdL;

        value =
                (value ^ (value >>> 33))
                        * 0xc4ceb9fe1a85ec53L;

        return value
                ^ (value >>> 33);
    }
    
    private static float getLidProgress(
            CollectionCaseBlockEntity blockEntity,
            float partialTick
    ) {

        if (blockEntity.isClosed()) {
            return 0.0F;
        }

        if (blockEntity.isRevealed()) {
            return 1.0F;
        }

        Level level =
                blockEntity.getLevel();

        if (level == null) {
            return 0.0F;
        }

        double elapsed =
                level.getGameTime()
                        - blockEntity.getOpeningStartGameTime()
                        + partialTick;

        double lidElapsed =
                elapsed
                        - CollectionCaseBlockEntity.SHAKE_END_TICK;

        return Mth.clamp(
                (float) (lidElapsed / 15.0D),
                0.0F,
                1.0F
        );
    }
    
    
}
