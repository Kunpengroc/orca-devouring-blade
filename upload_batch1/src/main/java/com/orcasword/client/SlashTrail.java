package com.orcasword.client;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.orcasword.OrcaSwordMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * 拔刀剑那种刀光：纯客户端，挥剑就出（砍空气也算）。
 * 一次挥砍甩出 3 段彼此错开 0/3/6 tick 的月牙，倾角、半径、张开方向都不同，连起来就是多段连斩。
 * 只用几何面片，不再发任何粒子。
 */
@EventBusSubscriber(modid = OrcaSwordMod.MODID, value = Dist.CLIENT)
public final class SlashTrail {
    private static final ResourceLocation WHITE =
            ResourceLocation.fromNamespaceAndPath("orcasword", "textures/particle/white.png");

    private static final int LIFE = 9;
    private static final int SEGS = 26;

    /** 一段刀光：位置、朝向、起播 tick（可延后）、绕视线轴的倾角、半径、弧张角、张开方向。 */
    private record Arc(double x, double y, double z, float yaw, float pitch, int born,
                       float roll, float radius, float span, float dir, float width) {}

    private static final List<Arc> ACTIVE = new ArrayList<>();
    private static int lastSwing = -1;
    private static int swingCount = 0;

    private SlashTrail() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        if (player.swingTime == 0 && lastSwing != 0
                && player.getMainHandItem().is(OrcaSwordMod.ORCA_BLADE.get())) {
            spawn(player);
            swingCount++;
        }
        lastSwing = player.swingTime;

        if (!ACTIVE.isEmpty()) {
            int now = player.tickCount;
            ACTIVE.removeIf(a -> now - a.born() > LIFE);
        }
    }

    private static void spawn(LocalPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double x = eye.x + look.x * 1.35D;
        double y = eye.y - 0.15D + look.y * 1.35D;
        double z = eye.z + look.z * 1.35D;
        float yaw = player.getYRot();
        float pitch = player.getXRot() * 0.55F;

        // 奇数刀把倾角反过来，连砍时不会两下长得一模一样
        float flip = (swingCount % 2 == 0) ? 1.0F : -1.0F;
        int t = player.tickCount;

        // 每挥一次只出一段，弧长贴着挥剑的幅度走
        ACTIVE.add(new Arc(x, y, z, yaw, pitch, t, -16.0F * flip, 1.50F, 150.0F, 1.0F, 0.42F));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack ps = event.getPoseStack();

        ByteBufferBuilder bytes = new ByteBufferBuilder(16384);
        MultiBufferSource.BufferSource buffer = MultiBufferSource.immediate(bytes);
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(WHITE));

        int now = player.tickCount;
        for (Arc arc : ACTIVE) {
            float t = (now - arc.born() + partial) / (float) LIFE;
            if (t < 0.0F) {
                continue;
            }
            t = Math.min(1.0F, t);
            float alpha = (float) Math.pow(1.0F - t, 1.6);

            ps.pushPose();
            ps.translate(arc.x() - cam.x, arc.y() - cam.y, arc.z() - cam.z);
            ps.mulPose(Axis.YP.rotationDegrees(-arc.yaw()));
            ps.mulPose(Axis.XP.rotationDegrees(arc.pitch()));
            ps.mulPose(Axis.ZP.rotationDegrees(arc.roll()));
            float grow = 0.75F + 0.75F * t;
            ps.scale(grow, grow, grow);
            crescent(vc, ps.last(), alpha, arc.radius(), arc.span(), arc.dir(), arc.width());
            ps.popPose();
        }

        buffer.endBatch();
        bytes.close();
    }

    private static void crescent(VertexConsumer vc, Pose pose, float alpha,
                                 float radius, float span, float dir, float width) {
        float half = span * 0.5F;
        for (int i = 0; i < SEGS; i++) {
            float a0 = -half + span * i / SEGS;
            float a1 = -half + span * (i + 1) / SEGS;
            float w0 = width * taper(a0, half);
            float w1 = width * taper(a1, half);

            stripe(vc, pose, a0, a1, w0, w1, radius, dir, 0.00F, 0.34F, alpha, 1.00F, 1.00F, 1.00F, 1.00F, 1.00F, 1.00F);
            stripe(vc, pose, a0, a1, w0, w1, radius, dir, 0.34F, 0.72F, alpha, 1.00F, 1.00F, 1.00F, 0.55F, 0.88F, 1.00F);
            stripe(vc, pose, a0, a1, w0, w1, radius, dir, 0.72F, 1.00F, alpha, 0.55F, 0.88F, 1.00F, 0.30F, 0.62F, 1.00F);
        }
    }

    private static void stripe(VertexConsumer vc, Pose pose, float a0, float a1, float w0, float w1,
                               float radius, float dir, float fa, float fb, float alpha,
                               float r0, float g0, float b0, float r1, float g1, float b1) {
        float r0i = radius + (fa - 0.5F) * 2.0F * w0;
        float r0o = radius + (fb - 0.5F) * 2.0F * w0;
        float r1i = radius + (fa - 0.5F) * 2.0F * w1;
        float r1o = radius + (fb - 0.5F) * 2.0F * w1;

        float aStart = fa <= 0.0F ? 1.0F : (1.0F - fa) * 0.85F + 0.15F;
        float aEnd = fb >= 1.0F ? 0.0F : 1.0F;

        float[] cInner = {r0, g0, b0, alpha * aStart};
        float[] cOuter = {r1, g1, b1, alpha * aEnd};

        float x0i = r0i * sin(a0), y0i = r0i * cos(a0), z0i = bow(a0, dir);
        float x0o = r0o * sin(a0), y0o = r0o * cos(a0), z0o = bow(a0, dir);
        float x1i = r1i * sin(a1), y1i = r1i * cos(a1), z1i = bow(a1, dir);
        float x1o = r1o * sin(a1), y1o = r1o * cos(a1), z1o = bow(a1, dir);

        quad(vc, pose, x0i, y0i, z0i, cInner, x1i, y1i, z1i, cInner, x1o, y1o, z1o, cOuter, x0o, y0o, z0o, cOuter);
        quad(vc, pose, x0o, y0o, z0o, cOuter, x1o, y1o, z1o, cOuter, x1i, y1i, z1i, cInner, x0i, y0i, z0i, cInner);
    }

    private static float taper(float a, float half) {
        float k = 1.0F - Math.abs(a) / half;
        return 0.16F + 0.84F * (float) Math.pow(k, 0.7);
    }

    private static float bow(float a, float dir) {
        float k = a / (160.0F * 0.5F);
        return -0.45F * dir * (1.0F - k * k);
    }

    private static float sin(float deg) {
        return (float) Math.sin(Math.toRadians(deg));
    }

    private static float cos(float deg) {
        return (float) Math.cos(Math.toRadians(deg));
    }

    private static void quad(VertexConsumer vc, Pose pose,
                             float x0, float y0, float z0, float[] c0,
                             float x1, float y1, float z1, float[] c1,
                             float x2, float y2, float z2, float[] c2,
                             float x3, float y3, float z3, float[] c3) {
        vert(vc, pose, x0, y0, z0, c0);
        vert(vc, pose, x1, y1, z1, c1);
        vert(vc, pose, x2, y2, z2, c2);
        vert(vc, pose, x3, y3, z3, c3);
    }

    private static void vert(VertexConsumer vc, Pose pose, float x, float y, float z, float[] c) {
        vc.addVertex(pose, x, y, z)
                .setColor(c[0], c[1], c[2], c[3])
                .setUv(0.5F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0.0F, 0.0F, 1.0F);
    }
}