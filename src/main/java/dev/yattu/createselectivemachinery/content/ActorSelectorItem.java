package dev.yattu.createselectivemachinery.content;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import dev.yattu.createselectivemachinery.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

public class ActorSelectorItem extends Item {
    private static final String BINDING_KEY = "CreateSelectiveMachineryBinding";
    private static final int MAX_DISTANCE = 128;

    public ActorSelectorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        BlockPos clickedPos = context.getClickedPos();
        BlockState clickedState = level.getBlockState(clickedPos);
        ItemStack selector = context.getItemInHand();

        if (clickedState.is(ModContent.INDIVIDUAL_CONTRAPTION_CONTROLS.get())) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            if (!(level.getBlockEntity(clickedPos) instanceof IndividualContraptionControlsBlockEntity panel)) {
                return InteractionResult.FAIL;
            }

            if (player.isShiftKeyDown()) {
                panel.clearSelections();
                bind(selector, level, clickedPos);
                player.displayClientMessage(Component.translatable(
                        "message.create_selective_machinery.cleared"), true);
            } else {
                bind(selector, level, clickedPos);
                player.displayClientMessage(Component.translatable(
                        "message.create_selective_machinery.bound", panel.getSelectedCount()), true);
            }
            return InteractionResult.SUCCESS;
        }

        Optional<Binding> binding = getBinding(selector);
        if (binding.isEmpty()) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable(
                        "message.create_selective_machinery.no_binding"), true);
            }
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        Binding targetBinding = binding.get();
        if (!targetBinding.dimension().equals(level.dimension().location().toString())) {
            player.displayClientMessage(Component.translatable(
                    "message.create_selective_machinery.wrong_dimension"), true);
            return InteractionResult.FAIL;
        }

        BlockPos panelPos = targetBinding.pos();
        if (!level.hasChunkAt(panelPos)) {
            player.displayClientMessage(Component.translatable(
                    "message.create_selective_machinery.panel_unloaded"), true);
            return InteractionResult.FAIL;
        }
        if (!(level.getBlockEntity(panelPos) instanceof IndividualContraptionControlsBlockEntity panel)) {
            player.displayClientMessage(Component.translatable(
                    "message.create_selective_machinery.panel_missing"), true);
            return InteractionResult.FAIL;
        }
        if (panelPos.distSqr(clickedPos) > (double) MAX_DISTANCE * MAX_DISTANCE) {
            player.displayClientMessage(Component.translatable(
                    "message.create_selective_machinery.too_far"), true);
            return InteractionResult.FAIL;
        }

        MovementBehaviour behaviour = MovementBehaviour.REGISTRY.get(clickedState);
        if (behaviour == null) {
            player.displayClientMessage(Component.translatable(
                    "message.create_selective_machinery.not_actor"), true);
            return InteractionResult.FAIL;
        }
        if (AllBlocks.CONTRAPTION_CONTROLS.has(clickedState)
                || clickedState.is(ModContent.INDIVIDUAL_CONTRAPTION_CONTROLS.get())) {
            player.displayClientMessage(Component.translatable(
                    "message.create_selective_machinery.not_disableable"), true);
            return InteractionResult.FAIL;
        }

        IndividualContraptionControlsBlockEntity.SelectionResult result =
                panel.toggleTarget(clickedPos, clickedState);
        Component targetName = clickedState.getBlock().getName();
        switch (result) {
            case ADDED -> player.displayClientMessage(Component.translatable(
                    "message.create_selective_machinery.added",
                    targetName, panel.getSelectedCount()), true);
            case REMOVED -> player.displayClientMessage(Component.translatable(
                    "message.create_selective_machinery.removed",
                    targetName, panel.getSelectedCount()), true);
            case WRONG_TYPE -> {
                ResourceLocation expected = panel.getTargetBlockId();
                String expectedName = expected == null ? "?" : expected.toString();
                player.displayClientMessage(Component.translatable(
                        "message.create_selective_machinery.wrong_type", expectedName), true);
            }
            case LIMIT -> player.displayClientMessage(Component.translatable(
                    "message.create_selective_machinery.limit"), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getBinding(stack).isPresent() || super.isFoil(stack);
    }

    private static void bind(ItemStack stack, Level level, BlockPos pos) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> {
            CompoundTag binding = new CompoundTag();
            binding.putString("Dimension", level.dimension().location().toString());
            binding.putInt("X", pos.getX());
            binding.putInt("Y", pos.getY());
            binding.putInt("Z", pos.getZ());
            root.put(BINDING_KEY, binding);
        });
    }

    private static Optional<Binding> getBinding(ItemStack stack) {
        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!root.contains(BINDING_KEY, Tag.TAG_COMPOUND)) {
            return Optional.empty();
        }
        CompoundTag binding = root.getCompound(BINDING_KEY);
        if (!binding.contains("Dimension", Tag.TAG_STRING)
                || !binding.contains("X", Tag.TAG_INT)
                || !binding.contains("Y", Tag.TAG_INT)
                || !binding.contains("Z", Tag.TAG_INT)) {
            return Optional.empty();
        }
        return Optional.of(new Binding(
                binding.getString("Dimension"),
                new BlockPos(binding.getInt("X"), binding.getInt("Y"), binding.getInt("Z"))));
    }

    private record Binding(String dimension, BlockPos pos) {
    }
}
