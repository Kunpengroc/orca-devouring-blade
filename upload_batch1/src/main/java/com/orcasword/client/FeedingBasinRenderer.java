package com.orcasword.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orcasword.FeedingBasinBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Floats the waiting food above the basin so the block actually shows what it holds. */
public class FeedingBasinRenderer implements BlockEntityRenderer<FeedingBasinBlockEntity> {
    private final ItemRenderer itemRenderer;

    public FeedingBasinRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemRenderer = ctx.getItemRenderer();
    }

    @Override
    public void render(FeedingBasinBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int light, int overlay) {
        ItemStack food = be.getFood();
        if (food.isEmpty() || be.getLevel() == null) {
            return;
        }
        float time = be.getLevel().getGameTime() + partialTick;
        float bob = (float) Math.sin(time / 12.0D) * 0.06F;
        pose.pushPose();
        pose.translate(0.5D, 0.62D + bob, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(time * 2.0F));
        pose.scale(0.72F, 0.72F, 0.72F);
        itemRenderer.renderStatic(food, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
                pose, buffer, be.getLevel(), 0);
        pose.popPose();
    }
}