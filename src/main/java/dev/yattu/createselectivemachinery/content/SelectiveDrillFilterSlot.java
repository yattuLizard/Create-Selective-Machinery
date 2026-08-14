package dev.yattu.createselectivemachinery.content;

import com.simibubi.create.content.kinetics.drill.DrillBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Places the filter value box on any lateral face of the drill casing. */
public final class SelectiveDrillFilterSlot extends ValueBoxTransform.Sided {
    @Override
    protected Vec3 getSouthLocation() {
        return VecHelper.voxelSpace(8.0F, 8.0F, 15.5F);
    }

    @Override
    protected boolean isSideActive(BlockState state, Direction direction) {
        return direction.getAxis() != state.getValue(DrillBlock.FACING).getAxis();
    }
}
