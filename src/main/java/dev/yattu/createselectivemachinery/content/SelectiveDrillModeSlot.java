package dev.yattu.createselectivemachinery.content;

import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Places the filter mode value box on the right half of the same lateral faces as the filter box.
 * <p>
 * Kept 8 voxels from {@link SelectiveDrillFilterSlot} so the two hit spheres, each 4 voxels in
 * radius, do not overlap. When they overlapped, the filter box won every click in the shared band
 * because it is registered first, which made the mode box unusable while holding a filterable item.
 */
public final class SelectiveDrillModeSlot extends ValueBoxTransform.Sided {
    @Override
    protected Vec3 getSouthLocation() {
        return VecHelper.voxelSpace(12.0F,
                SelectiveDrillFilterSlot.CENTRE_Y,
                SelectiveDrillFilterSlot.SURFACE_Z);
    }

    @Override
    protected boolean isSideActive(BlockState state, Direction direction) {
        return SelectiveDrillFilterSlot.isBoxFace(state, direction);
    }
}
