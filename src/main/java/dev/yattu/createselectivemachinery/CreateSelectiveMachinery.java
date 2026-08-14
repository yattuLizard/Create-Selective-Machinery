package dev.yattu.createselectivemachinery;

import com.mojang.logging.LogUtils;
import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.stress.BlockStressValues;
import dev.yattu.createselectivemachinery.content.IndividualControlsMovementBehaviour;
import dev.yattu.createselectivemachinery.content.IndividualControlsMovingInteraction;
import dev.yattu.createselectivemachinery.content.SelectiveDrillMovementBehaviour;
import dev.yattu.createselectivemachinery.registry.ModContent;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import org.slf4j.Logger;

@Mod(CreateSelectiveMachinery.MOD_ID)
public final class CreateSelectiveMachinery {
    public static final String MOD_ID = "create_selective_machinery";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreateSelectiveMachinery(IEventBus modEventBus, ModContainer modContainer) {
        ModContent.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::addCreativeTabContents);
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

    private void addCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            event.accept(ModContent.INDIVIDUAL_CONTRAPTION_CONTROLS_ITEM.get());
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModContent.ACTOR_SELECTOR.get());
        }
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModContent.SELECTIVE_DRILL_ITEM.get());
        }
    }
}
