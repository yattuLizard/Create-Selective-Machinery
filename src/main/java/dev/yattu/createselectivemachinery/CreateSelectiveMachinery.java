package dev.yattu.createselectivemachinery;

import com.mojang.logging.LogUtils;
import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.stress.BlockStressValues;
import dev.yattu.createselectivemachinery.content.IndividualControlsMovementBehaviour;
import dev.yattu.createselectivemachinery.content.IndividualControlsMovingInteraction;
import dev.yattu.createselectivemachinery.content.SelectiveDrillMovementBehaviour;
import dev.yattu.createselectivemachinery.registry.ModContent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;

@Mod(CreateSelectiveMachinery.MOD_ID)
public final class CreateSelectiveMachinery {
    public static final String MOD_ID = "create_selective_machinery";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreateSelectiveMachinery(IEventBus modEventBus, ModContainer modContainer) {
        ModContent.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            MovementBehaviour.REGISTRY.register(
                    ModContent.INDIVIDUAL_CONTRAPTION_CONTROLS.get(),
                    new IndividualControlsMovementBehaviour());
            MovingInteractionBehaviour.REGISTRY.register(
                    ModContent.INDIVIDUAL_CONTRAPTION_CONTROLS.get(),
                    new IndividualControlsMovingInteraction());
            MovementBehaviour.REGISTRY.register(
                    ModContent.SELECTIVE_DRILL.get(),
                    new SelectiveDrillMovementBehaviour());
            BlockStressValues.IMPACTS.register(
                    ModContent.SELECTIVE_DRILL.get(),
                    () -> 4.0D);
        });
    }
}
