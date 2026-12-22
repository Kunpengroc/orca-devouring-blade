package com.orcasword.client;

import com.orcasword.OrcaSwordMod;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = OrcaSwordMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class OrcaClientEvents {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(OrcaSwordMod.ORCA_BLADE_ENTITY.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(OrcaSwordMod.FAT_FISH_ENTITY.get(), ThrownItemRenderer::new);
        event.registerBlockEntityRenderer(OrcaSwordMod.BASIN_BE.get(), FeedingBasinRenderer::new);
    }
}