package dev.yattu.createselectivemachinery.content;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

public class IndividualControlsMovementBehaviour implements MovementBehaviour {
    @Override
    public ItemStack canBeDisabledVia(MovementContext context) {
        return null;
    }

    @Override
    public void tick(MovementContext context) {
        if (!context.world.isClientSide()) {
            return;
        }

        Contraption contraption = context.contraption;
        if (!(contraption.getBlockEntityClientSide(context.localPos)
                instanceof IndividualContraptionControlsBlockEntity blockEntity)) {
            return;
        }

        StructureBlockInfo info = contraption.getBlocks().get(context.localPos);
        if (info == null || !info.state().hasProperty(IndividualContraptionControlsBlock.DISABLED)) {
            return;
        }

        blockEntity.tickAnimations();
        int value = info.state().getValue(IndividualContraptionControlsBlock.DISABLED) ? 4 * 45 : 0;
        blockEntity.indicator.setValue(value);
        blockEntity.indicator.updateChaseTarget(value);
    }
}
