package com.notmjonter.collectioncases.mixin;

import com.notmjonter.collectioncases.client.gui.CollectionCasePreviewScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.minechestplate.mcpskins.client.gui.Item3DPodiumWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Item3DPodiumWidget.class, remap = false)
public abstract class Item3DPodiumWidgetMixin {
    @Unique
    private static final float collectioncases$MELEE_PIVOT_Y = 10.0F / 16.0F;

    @Shadow
    public abstract ItemStack getStack();

    @Inject(method = "renderItem3D", at = @At(value = "INVOKE",
            target = "Lorg/minechestplate/mcpskins/client/gui/Item3DPodiumWidget;applyAttachmentCentering(Lcom/mojang/blaze3d/vertex/PoseStack;)V"),
            require = 0)
    private void collectioncases$centerMelee(GuiGraphics graphics, int centerX, int centerY,
                                            float scale, CallbackInfo ci) {
        if (!(Minecraft.getInstance().screen instanceof CollectionCasePreviewScreen)) return;
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(getStack().getItem());
        if (!itemId.equals(ResourceLocation.fromNamespaceAndPath("lrtactical", "melee"))) return;

        // Center Y 10 on the rotation origin after applying the viewer's yaw and pitch.
        graphics.pose().translate(0.0F, -collectioncases$MELEE_PIVOT_Y, 0.0F);
    }
}
