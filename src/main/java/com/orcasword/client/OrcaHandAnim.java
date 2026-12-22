package com.orcasword.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.orcasword.OrcaBladeItem;
import com.orcasword.OrcaSwordMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/**
 * 三段攻击动作（第一人称）＋ 挥砍时的水波。
 * 每次挥剑换下一段：①横扫 ②下劈 ③突刺，各自带一点水花。
 */
@EventBusSubscriber(modid = OrcaSwordMod.MODID, value = Dist.CLIENT)
public final class OrcaHandAnim {

    private static int stage = 0;
    private static int lastSwingTime = -1;

    private OrcaHandAnim() {
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof OrcaBladeItem)) {
            return;
        }
        float p = event.getSwingProgress();
        if (p <= 0.02F || p >= 0.995F) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        int st = player.swingTime;
        if (st > lastSwingTime) {
            stage = (stage + 1) % 3;   // 新的一次挥砍 → 下一段
        }
        lastSwingTime = st;

        float t = (float) Math.sin(p * Math.PI);
        PoseStack pose = event.getPoseStack();
        switch (stage) {
            case 0 -> {      // 横扫
                pose.mulPose(Axis.ZP.rotationDegrees(-55.0F * t));
                pose.mulPose(Axis.XP.rotationDegrees(12.0F * t));
            }
            case 1 -> {      // 下劈
                pose.mulPose(Axis.XP.rotationDegrees(-42.0F * t));
                pose.mulPose(Axis.YP.rotationDegrees(16.0F * t));
            }
            default -> {     // 突刺
                pose.translate(0.0F, 0.02F * t, -0.30F * t);
                pose.mulPose(Axis.YP.rotationDegrees(26.0F * t));
            }
        }

        // 水波
        var level = player.level();
        var look = player.getLookAngle();
        for (int i = 0; i < 3; i++) {
        }
    }
}