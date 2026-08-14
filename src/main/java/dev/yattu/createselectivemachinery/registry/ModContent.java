package dev.yattu.createselectivemachinery.registry;

import dev.yattu.createselectivemachinery.CreateSelectiveMachinery;
import dev.yattu.createselectivemachinery.content.IndividualContraptionControlsBlock;
import dev.yattu.createselectivemachinery.content.IndividualContraptionControlsBlockEntity;
import dev.yattu.createselectivemachinery.content.SelectiveDrillBlock;
import dev.yattu.createselectivemachinery.content.SelectiveDrillBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModContent {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(CreateSelectiveMachinery.MOD_ID);
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(CreateSelectiveMachinery.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateSelectiveMachinery.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateSelectiveMachinery.MOD_ID);

    public static final DeferredBlock<IndividualContraptionControlsBlock> INDIVIDUAL_CONTRAPTION_CONTROLS =
            BLOCKS.register("individual_contraption_controls", () ->
                    new IndividualContraptionControlsBlock(BlockBehaviour.Properties.of()
                            .strength(2.0F)
                            .sound(SoundType.METAL)
                            .noOcclusion()));

    public static final DeferredItem<BlockItem> INDIVIDUAL_CONTRAPTION_CONTROLS_ITEM =
            ITEMS.register("individual_contraption_controls", () ->
                    new BlockItem(INDIVIDUAL_CONTRAPTION_CONTROLS.get(), new Item.Properties()));

    public static final DeferredBlock<SelectiveDrillBlock> SELECTIVE_DRILL =
            BLOCKS.register("selective_drill", () ->
                    new SelectiveDrillBlock(BlockBehaviour.Properties.of()
                            .strength(3.0F)
                            .sound(SoundType.STONE)));

    public static final DeferredItem<BlockItem> SELECTIVE_DRILL_ITEM =
            ITEMS.register("selective_drill", () ->
                    new BlockItem(SELECTIVE_DRILL.get(), new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IndividualContraptionControlsBlockEntity>>
            INDIVIDUAL_CONTRAPTION_CONTROLS_BLOCK_ENTITY = BLOCK_ENTITY_TYPES.register(
                    "individual_contraption_controls",
                    () -> BlockEntityType.Builder.of(
                            IndividualContraptionControlsBlockEntity::new,
                            INDIVIDUAL_CONTRAPTION_CONTROLS.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SelectiveDrillBlockEntity>>
            SELECTIVE_DRILL_BLOCK_ENTITY = BLOCK_ENTITY_TYPES.register(
                    "selective_drill",
                    () -> BlockEntityType.Builder.of(
                            SelectiveDrillBlockEntity::new,
                            SELECTIVE_DRILL.get()).build(null));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB =
            CREATIVE_MODE_TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.create_selective_machinery"))
                    .icon(() -> INDIVIDUAL_CONTRAPTION_CONTROLS_ITEM.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(INDIVIDUAL_CONTRAPTION_CONTROLS_ITEM.get());
                        output.accept(SELECTIVE_DRILL_ITEM.get());
                    })
                    .build());

    private ModContent() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
    }
}
