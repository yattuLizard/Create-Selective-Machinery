package dev.yattu.createselectivemachinery.content;

import com.simibubi.create.content.kinetics.drill.DrillBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Places the filter value box on the left half of any lateral face of the drill casing.
 * <p>
 * Value boxes hit-test as a sphere of {@code scale / 2} = 4 voxels around their centre, and the
 * first matching behaviour wins. This must therefore stay at least 8 voxels from
 * {@link SelectiveDrillModeSlot}, or clicks meant for the mode box would land on the filter.
 */
public final class SelectiveDrillFilterSlot extends ValueBoxTransform.Sided {
    static final float CENTRE_Y = 8.0F;
    static final float SURFACE_Z = 15.5F;

    @Override
    protected Vec3 getSouthLocation() {
        return VecHelper.voxelSpace(4.0F, CENTRE_Y, SURFACE_Z);
    }

    @Override
    protected boolean isSideActive(BlockState state, Direction direction) {
        return isBoxFace(state, direction);
    }

    /**
     * Every face except the drill head, shared with {@link SelectiveDrillModeSlot} so both boxes
     * appear together.
     * <p>
     * The head face is excluded because the drill's collision shape is {@code CASING_12PX}, which
     * stops 12 voxels along the facing axis instead of at the block boundary like every other face.
     * A box positioned for a boundary face would sit 3.5 voxels off that surface and consume almost
     * all of the 4 voxel hit radius, and the spinning head is rendered over it as well.
     */
    static boolean isBoxFace(BlockState state, Direction direction) {
        return direction != state.getValue(DrillBlock.FACING);
    }
}
