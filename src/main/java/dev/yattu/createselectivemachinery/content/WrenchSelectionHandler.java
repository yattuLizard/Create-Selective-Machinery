package dev.yattu.createselectivemachinery.content;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import dev.yattu.createselectivemachinery.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

public final class WrenchSelectionHandler {
    private static final String BINDING_KEY = "CreateSelectiveMachineryBinding";
    private static final int MAX_DISTANCE = 128;

    private WrenchSelectionHandler() {
    }

    /**
     * Handles Individual Contraption Controls selection mode for Create's wrench.
     * Returning PASS lets the wrench continue with its normal Create behaviour.
     */
    public static InteractionResult handle(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || !player.mayBuild()) {
            return InteractionResult.PASS;
        }

        BlockPos clickedPos = context.getClickedPos();
        BlockState clickedState = level.getBlockState(clickedPos);
        ItemStack wrench = context.getItemInHand();

        if (clickedState.is(ModContent.INDIVIDUAL_CONTRAPTION_CONTROLS.get())) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            if (!(level.getBlockEntity(clickedPos) instanceof IndividualContraptionControlsBlockEntity panel)) {
                return InteractionResult.FAIL;
            }

            if (player.isShiftKeyDown()) {
                panel.clearSelections();
                bind(wrench, level, clickedPos);
                player.displayClientMessage(Component.translatable(
                        "message.create_selective_machinery.cleared"), true);
            } else if (isBoundTo(wrench, level, clickedPos)) {
                clearBinding(wrench);
                player.displayClientMessage(Component.translatable(
                        "message.create_selective_machinery.unbound"), true);
            } else {
                bind(wrench, level, clickedPos);
                player.displayClientMessage(Component.translatable(
                        "message.create_selective_machinery.bound", panel.getSelectedCount()), true);
            }
            return InteractionResult.SUCCESS;
        }

        Optional<Binding> binding = getBinding(wrench);
        if (binding.isEmpty()) {
            return InteractionResult.PASS;
        }

        MovementBehaviour behaviour = MovementBehaviour.REGISTRY.get(clickedState);
        if (behaviour == null) {
            return InteractionResult.PASS;
        }

        if (AllBlocks.CONTRAPTION_CONTROLS.has(clickedState)) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable(
                        "message.create_selective_machinery.not_disableable"), true);
            }
            return InteractionResult.SUCCESS;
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
            clearBinding(wrench);
            player.displayClientMessage(Component.translatable(
                    "message.create_selective_machinery.panel_missing"), true);
            return InteractionResult.FAIL;
        }
        if (panelPos.distSqr(clickedPos) > (double) MAX_DISTANCE * MAX_DISTANCE) {
            player.displayClientMessage(Component.translatable(
                    "message.create_selective_machinery.too_far"), true);
            return InteractionResult.FAIL;
        }

        IndividualContraptionControlsBlockEntity.SelectionResult result =
                panel.toggleTarget(clickedPos);
        Component targetName = clickedState.getBlock().getName();
        switch (result) {
            case ADDED -> player.displayClientMessage(Component.translatable(
                    "message.create_selective_machinery.added",
                    targetName, panel.getSelectedCount()), true);
            case REMOVED -> player.displayClientMessage(Component.translatable(
                    "message.create_selective_machinery.removed",
                    targetName, panel.getSelectedCount()), true);
            case LIMIT -> player.displayClientMessage(Component.translatable(
                    "message.create_selective_machinery.limit"), true);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * The control panel this wrench is bound to in the given level, if selection mode is active.
     * Safe to call on the client: the binding lives in the stack's custom data, which is synced.
     */
    public static Optional<BlockPos> getBoundPanelPos(ItemStack stack, Level level) {
        return getBinding(stack)
                .filter(binding -> binding.dimension().equals(level.dimension().location().toString()))
                .map(Binding::pos);
    }

    private static boolean isBoundTo(ItemStack stack, Level level, BlockPos pos) {
        return getBinding(stack)
                .map(binding -> binding.dimension().equals(level.dimension().location().toString())
                        && binding.pos().equals(pos))
                .orElse(false);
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

    private static void clearBinding(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.remove(BINDING_KEY));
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
