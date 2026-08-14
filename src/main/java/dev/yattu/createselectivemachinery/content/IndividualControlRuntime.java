package dev.yattu.createselectivemachinery.content;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import dev.yattu.createselectivemachinery.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.apache.commons.lang3.tuple.MutablePair;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class IndividualControlRuntime {
    private static final Map<Contraption, Set<BlockPos>> PREVIOUSLY_MANAGED =
            Collections.synchronizedMap(new WeakHashMap<>());

    private IndividualControlRuntime() {
    }

    public static void recompute(Contraption contraption) {
        if (contraption == null) {
            return;
        }

        Map<BlockPos, MutablePair<StructureBlockInfo, MovementContext>> actorsByPosition = new HashMap<>();
        for (MutablePair<StructureBlockInfo, MovementContext> actor : contraption.getActors()) {
            actorsByPosition.put(actor.left.pos(), actor);
        }

        Set<BlockPos> allSelected = new HashSet<>();
        Set<BlockPos> disabledSelected = new HashSet<>();

        for (Map.Entry<BlockPos, StructureBlockInfo> entry : contraption.getBlocks().entrySet()) {
            BlockPos panelPos = entry.getKey();
            StructureBlockInfo panelInfo = entry.getValue();
            BlockState panelState = panelInfo.state();
            if (!panelState.is(ModContent.INDIVIDUAL_CONTRAPTION_CONTROLS.get())) {
                continue;
            }

            ResourceLocation targetBlockId = SelectionData.readTargetBlock(panelInfo.nbt());
            if (targetBlockId == null) {
                continue;
            }

            boolean panelDisabled = panelState.getValue(IndividualContraptionControlsBlock.DISABLED);
            for (BlockPos storedOffset : SelectionData.readOffsets(panelInfo.nbt())) {
                BlockPos localOffset = SelectionData.fromControllerFrame(
                        storedOffset, panelState.getValue(IndividualContraptionControlsBlock.FACING));
                BlockPos targetPos = panelPos.offset(localOffset);
                MutablePair<StructureBlockInfo, MovementContext> actor = actorsByPosition.get(targetPos);
                if (actor == null || actor.right == null) {
                    continue;
                }
                if (!SelectionData.blockId(actor.left.state().getBlock()).equals(targetBlockId)) {
                    continue;
                }

                allSelected.add(targetPos);
                if (panelDisabled) {
                    disabledSelected.add(targetPos);
                }
            }
        }

        Set<BlockPos> previous = PREVIOUSLY_MANAGED.getOrDefault(contraption, Set.of());
        Set<BlockPos> positionsToRefresh = new HashSet<>(previous);
        positionsToRefresh.addAll(allSelected);

        for (BlockPos actorPos : positionsToRefresh) {
            MutablePair<StructureBlockInfo, MovementContext> pair = actorsByPosition.get(actorPos);
            if (pair == null || pair.right == null) {
                continue;
            }

            MovementBehaviour behaviour = MovementBehaviour.REGISTRY.get(pair.left.state());
            if (behaviour == null) {
                continue;
            }
            MovementContext context = pair.right;
            ItemStack controlStack = behaviour.canBeDisabledVia(context);
            if (controlStack == null) {
                // MovementContext#disabled belongs to the contraption-controls mechanism.
                // An Actor that is no longer controllable must not keep a stale custom state.
                context.disabled = false;
                continue;
            }

            boolean disabledByStandardControls =
                    contraption.isActorTypeDisabled(ItemStack.EMPTY)
                            || contraption.isActorTypeDisabled(controlStack);
            boolean shouldBeDisabled = disabledByStandardControls || disabledSelected.contains(actorPos);
            if (!context.disabled && shouldBeDisabled) {
                behaviour.onDisabledByControls(context);
            }
            context.disabled = shouldBeDisabled;
        }

        if (allSelected.isEmpty()) {
            PREVIOUSLY_MANAGED.remove(contraption);
        } else {
            PREVIOUSLY_MANAGED.put(contraption, Set.copyOf(allSelected));
        }
    }
}
