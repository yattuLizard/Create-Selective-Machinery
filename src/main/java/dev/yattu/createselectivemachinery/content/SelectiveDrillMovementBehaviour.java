package dev.yattu.createselectivemachinery.content;

import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.kinetics.drill.DrillMovementBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Reuses Create's drill breaking implementation while supplying the current
 * MovementContext to its context-free canBreak hook.
 */
public final class SelectiveDrillMovementBehaviour extends DrillMovementBehaviour {
    private static final ThreadLocal<MovementContext> ACTIVE_CONTEXT = new ThreadLocal<>();

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        withContext(context, () -> super.visitNewPosition(context, pos));
    }

    @Override
    public void tickBreaker(MovementContext context) {
        withContext(context, () -> super.tickBreaker(context));
    }

    @Override
    public boolean canBreak(Level level, BlockPos breakingPos, BlockState state) {
        if (!super.canBreak(level, breakingPos, state)) {
            return false;
        }
        MovementContext context = ACTIVE_CONTEXT.get();
        return context != null && SelectiveDrillFilterMatcher.matches(context, state);
    }

    /**
     * Collision checks happen before actor ticking and therefore have no
     * MovementContext. The collider mixin supplies the captured block-entity
     * data through this explicit path.
     */
    public boolean canBreakWithFilter(Level level, BlockPos breakingPos, BlockState state,
                                      @Nullable CompoundTag blockEntityData) {
        return super.canBreak(level, breakingPos, state)
                && SelectiveDrillFilterMatcher.matches(level, blockEntityData, state);
    }

    @Override
    protected boolean shouldDestroyStartBlock(BlockState stateToBreak) {
        MovementContext context = ACTIVE_CONTEXT.get();
        return super.shouldDestroyStartBlock(stateToBreak)
                && context != null
                && SelectiveDrillFilterMatcher.matches(context, stateToBreak);
    }


    private static void withContext(MovementContext context, Runnable action) {
        MovementContext previous = ACTIVE_CONTEXT.get();
        ACTIVE_CONTEXT.set(context);
        try {
            action.run();
        } finally {
            if (previous == null) {
                ACTIVE_CONTEXT.remove();
            } else {
                ACTIVE_CONTEXT.set(previous);
            }
        }
    }
}
