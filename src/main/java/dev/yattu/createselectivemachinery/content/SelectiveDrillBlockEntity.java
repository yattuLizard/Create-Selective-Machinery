package dev.yattu.createselectivemachinery.content;

import com.simibubi.create.content.kinetics.drill.DrillBlockEntity;
import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import dev.yattu.createselectivemachinery.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class SelectiveDrillBlockEntity extends DrillBlockEntity {
    public FilteringBehaviour filtering;

    public SelectiveDrillBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.SELECTIVE_DRILL_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        filtering = new FilteringBehaviour(this, new SelectiveDrillFilterSlot())
                .withPredicate(SelectiveDrillBlockEntity::isSupportedFilter)
                .withCallback(ignored -> resetBreakingProgress());
        filtering.setLabel(Component.translatable(
                "filter.create_selective_machinery.selective_drill"));
        behaviours.add(filtering);
    }

    @Override
    public boolean canBreak(BlockState stateToBreak, float blockHardness) {
        if (!super.canBreak(stateToBreak, blockHardness)) {
            return false;
        }
        if (filtering == null || filtering.getFilter().isEmpty()) {
            return false;
        }
        ItemStack candidate = SelectiveDrillFilterMatcher.blockItem(stateToBreak);
        return !candidate.isEmpty() && filtering.test(candidate);
    }

    private static boolean isSupportedFilter(ItemStack stack) {
        return stack.getItem() instanceof BlockItem || stack.getItem() instanceof FilterItem;
    }

    private void resetBreakingProgress() {
        if (level != null && !level.isClientSide && breakingPos != null && destroyProgress != 0) {
            level.destroyBlockProgress(breakerId, breakingPos, -1);
        }
        destroyProgress = 0;
        ticksUntilNextProgress = 0;
        setChanged();
    }
}
