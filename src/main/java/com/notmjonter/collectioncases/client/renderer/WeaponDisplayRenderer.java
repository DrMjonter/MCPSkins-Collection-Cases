package com.notmjonter.collectioncases.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.notmjonter.collectioncases.block.WeaponDisplayBlock;
import com.notmjonter.collectioncases.blockentity.WeaponDisplayBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;

public final class WeaponDisplayRenderer implements BlockEntityRenderer<WeaponDisplayBlockEntity> {
    public WeaponDisplayRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public void render(WeaponDisplayBlockEntity display, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        if (display.isEmpty() || display.getLevel() == null) return;
        var facing = display.getBlockState().getValue(WeaponDisplayBlock.FACING);
        var side = facing.getClockWise();
        pose.pushPose();
        pose.translate(0.5D + side.getStepX() * 0.5D - facing.getStepX() * 0.27D, 0.5D,
                0.5D + side.getStepZ() * 0.5D - facing.getStepZ() * 0.27D);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.scale(0.70F, 0.70F, 0.70F);
        Minecraft.getInstance().getItemRenderer().renderStatic(display.getItem(0), ItemDisplayContext.FIXED,
                light, overlay, pose, buffers, display.getLevel(), display.getBlockPos().hashCode());
        pose.popPose();
    }
    @Override public AABB getRenderBoundingBox(WeaponDisplayBlockEntity display) { return new AABB(display.getBlockPos()).inflate(1.0D); }
}
