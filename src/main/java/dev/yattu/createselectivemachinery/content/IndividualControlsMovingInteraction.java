package dev.yattu.createselectivemachinery.content;

import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.tuple.MutablePair;

public class IndividualControlsMovingInteraction extends MovingInteractionBehaviour {
    @Override
    public boolean handlePlayerInteraction(Player player, InteractionHand activeHand, BlockPos localPos,
                                           AbstractContraptionEntity contraptionEntity) {
        Contraption contraption = contraptionEntity.getContraption();
        MutablePair<StructureBlockInfo, MovementContext> actor = contraption.getActorAt(localPos);
        if (actor == null || actor.right == null) {
            return false;
        }

        if (contraptionEntity.level().isClientSide()) {
            if (contraption.getBlockEntityClientSide(localPos)
                    instanceof IndividualContraptionControlsBlockEntity blockEntity) {
                blockEntity.pressButton();
            }
            return true;
        }

        StructureBlockInfo oldInfo = contraption.getBlocks().get(localPos);
        if (oldInfo == null || !oldInfo.state().hasProperty(IndividualContraptionControlsBlock.DISABLED)) {
            return false;
        }

        BlockState newState = oldInfo.state().cycle(IndividualContraptionControlsBlock.DISABLED);
        StructureBlockInfo newInfo = new StructureBlockInfo(oldInfo.pos(), newState, oldInfo.nbt());
        setContraptionBlockData(contraptionEntity, localPos, newInfo);

        int actorIndex = contraption.getActors().indexOf(actor);
        if (actorIndex >= 0) {
            actor.right.state = newState;
            setContraptionActorData(contraptionEntity, actorIndex, newInfo, actor.right);
        }

        IndividualControlRuntime.recompute(contraption);

        boolean disabled = newState.getValue(IndividualContraptionControlsBlock.DISABLED);
        int count = SelectionData.readOffsets(oldInfo.nbt()).size();
        player.displayClientMessage(Component.translatable(
                disabled
                        ? "message.create_selective_machinery.disabled"
                        : "message.create_selective_machinery.enabled",
                count), true);
        AllSoundEvents.CONTROLLER_CLICK.play(player.level(), null,
                BlockPos.containing(contraptionEntity.toGlobalVector(Vec3.atCenterOf(localPos), 1)),
                1, disabled ? 0.8F : 1.5F);
        return true;
    }
}
