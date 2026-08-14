package dev.yattu.createselectivemachinery.content;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.yattu.createselectivemachinery.registry.ModContent;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class IndividualContraptionControlsBlockEntity extends SmartBlockEntity {
    public static final int MAX_TARGETS = SelectionData.MAX_TARGETS;

    private final Set<BlockPos> targetOffsets = new LinkedHashSet<>();
    private boolean powered;

    public final LerpedFloat indicator;
    public final LerpedFloat button;

    public IndividualContraptionControlsBlockEntity(BlockPos pos, BlockState state) {
        this(ModContent.INDIVIDUAL_CONTRAPTION_CONTROLS_BLOCK_ENTITY.get(), pos, state);
    }

    public IndividualContraptionControlsBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        indicator = LerpedFloat.angular().startWithValue(0);
        button = LerpedFloat.linear().startWithValue(0).chase(0, 0.125F, Chaser.EXP);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    public void pressButton() {
        button.setValue(1);
    }

    public void tickAnimations() {
        button.tickChaser();
        indicator.tickChaser();
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || !level.isClientSide()) {
            return;
        }
        tickAnimations();
        int value = isDisabled() ? 4 * 45 : 0;
        indicator.setValue(value);
        indicator.updateChaseTarget(value);
    }

    @Override
    public void initialize() {
        super.initialize();
        updatePoweredState();
    }

    public void updatePoweredState() {
        if (level == null || level.isClientSide()) {
            return;
        }

        boolean hasSignal = level.hasNeighborSignal(worldPosition);
        if (powered == hasSignal) {
            return;
        }
        powered = hasSignal;

        BlockState state = getBlockState();
        if (state.hasProperty(IndividualContraptionControlsBlock.DISABLED)
                && state.getValue(IndividualContraptionControlsBlock.DISABLED) != hasSignal) {
            level.setBlock(worldPosition,
                    state.setValue(IndividualContraptionControlsBlock.DISABLED, hasSignal),
                    Block.UPDATE_ALL);
        }
        notifyUpdate();
    }

    public boolean isDisabled() {
        BlockState state = getBlockState();
        return state.hasProperty(IndividualContraptionControlsBlock.DISABLED)
                && state.getValue(IndividualContraptionControlsBlock.DISABLED);
    }

    public int getSelectedCount() {
        return targetOffsets.size();
    }

    /**
     * Resolves the stored controller-frame offsets back into world positions.
     * Selections are synced to the client, so this also drives the selection highlight.
     */
    public Set<BlockPos> getSelectedWorldPositions() {
        Direction facing = getBlockState().getValue(IndividualContraptionControlsBlock.FACING);
        Set<BlockPos> positions = new LinkedHashSet<>();
        for (BlockPos stored : targetOffsets) {
            positions.add(worldPosition.offset(SelectionData.fromControllerFrame(stored, facing)));
        }
        return positions;
    }

    public SelectionResult toggleTarget(BlockPos targetWorldPos) {
        Direction facing = getBlockState().getValue(IndividualContraptionControlsBlock.FACING);
        BlockPos worldOffset = targetWorldPos.subtract(worldPosition);
        BlockPos storedOffset = SelectionData.toControllerFrame(worldOffset, facing).immutable();

        if (targetOffsets.contains(storedOffset)) {
            targetOffsets.remove(storedOffset);
            setChanged();
            notifyUpdate();
            return SelectionResult.REMOVED;
        }

        if (targetOffsets.size() >= MAX_TARGETS) {
            return SelectionResult.LIMIT;
        }

        targetOffsets.add(storedOffset);
        setChanged();
        notifyUpdate();
        return SelectionResult.ADDED;
    }

    public void clearSelections() {
        targetOffsets.clear();
        setChanged();
        notifyUpdate();
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        powered = tag.getBoolean("Powered");
        targetOffsets.clear();
        targetOffsets.addAll(SelectionData.readOffsets(tag));
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("Powered", powered);
        SelectionData.write(tag, targetOffsets);
    }

    public enum SelectionResult {
        ADDED,
        REMOVED,
        LIMIT
    }
}
