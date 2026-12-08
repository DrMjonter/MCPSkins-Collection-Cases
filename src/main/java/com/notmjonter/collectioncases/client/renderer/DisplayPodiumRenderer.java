package com.notmjonter.collectioncases.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.notmjonter.collectioncases.block.DisplayPodiumBlock;
import com.notmjonter.collectioncases.blockentity.DisplayPodiumBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;

public final class DisplayPodiumRenderer implements BlockEntityRenderer<DisplayPodiumBlockEntity> {
    public DisplayPodiumRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public void render(DisplayPodiumBlockEntity podium, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        if (podium.getGun().isEmpty() || podium.getLevel() == null) return;
        pose.pushPose();
        pose.translate(0.5D, 1.35D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(-podium.getBlockState().getValue(DisplayPodiumBlock.FACING).toYRot()));
        pose.scale(0.8F, 0.8F, 0.8F);
        Minecraft.getInstance().getItemRenderer().renderStatic(podium.getGun(), ItemDisplayContext.FIXED,
                light, overlay, pose, buffers, podium.getLevel(), podium.getBlockPos().hashCode());
        pose.popPose();
    }

    @Override public AABB getRenderBoundingBox(DisplayPodiumBlockEntity podium) {
        return new AABB(podium.getBlockPos()).inflate(1.0D);
    }
}
