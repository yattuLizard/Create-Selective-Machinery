package dev.yattu.createselectivemachinery.client;

import dev.yattu.createselectivemachinery.CreateSelectiveMachinery;
import dev.yattu.createselectivemachinery.content.IndividualControlsRenderer;
import dev.yattu.createselectivemachinery.content.SelectiveDrillRenderer;
import dev.yattu.createselectivemachinery.registry.ModContent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(
        modid = CreateSelectiveMachinery.MOD_ID,
        bus = EventBusSubscriber.Bus.MOD,
        value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                ModContent.INDIVIDUAL_CONTRAPTION_CONTROLS_BLOCK_ENTITY.get(),
                IndividualControlsRenderer::new);
        event.registerBlockEntityRenderer(
                ModContent.SELECTIVE_DRILL_BLOCK_ENTITY.get(),
                SelectiveDrillRenderer::new);
    }
}
