package dev.yattu.createselectivemachinery.content;

import com.simibubi.create.content.kinetics.drill.DrillBlockEntity;
import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import dev.yattu.createselectivemachinery.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class SelectiveDrillBlockEntity extends DrillBlockEntity {
    public FilteringBehaviour filtering;
    public ScrollOptionBehaviour<DrillFilterMode> filterMode;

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

        filterMode = new ScrollOptionBehaviour<>(DrillFilterMode.class,
                Component.translatable("create_selective_machinery.drill_mode"),
                this, new SelectiveDrillModeSlot());
        // Deliberately not requiresWrench(): the mode box is editable bare-handed.
        filterMode.withCallback(ignored -> resetBreakingProgress());
        behaviours.add(filterMode);
    }

    public boolean isBlacklist() {
        return filterMode != null && filterMode.get() == DrillFilterMode.BLACKLIST;
    }

    @Override
    public boolean canBreak(BlockState stateToBreak, float blockHardness) {
        if (!super.canBreak(stateToBreak, blockHardness)) {
            return false;
        }
        if (filtering == null) {
            return false;
        }

        if (filtering.getFilter().isEmpty()) {
            // No filter configured: behave like a plain Mechanical Drill in both modes.
            return true;
        }

        boolean blacklist = isBlacklist();
        ItemStack candidate = SelectiveDrillFilterMatcher.blockItem(stateToBreak);
        if (candidate.isEmpty()) {
            // No item form, so the block can never appear in the filter and is never excluded.
            return blacklist;
        }
        return filtering.test(candidate) != blacklist;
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
