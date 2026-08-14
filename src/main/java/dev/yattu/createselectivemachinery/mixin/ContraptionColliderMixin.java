package dev.yattu.createselectivemachinery.mixin;

import com.simibubi.create.content.contraptions.ContraptionCollider;
import com.simibubi.create.content.contraptions.TranslatingContraption;
import com.simibubi.create.content.kinetics.base.BlockBreakingMovementBehaviour;
import dev.yattu.createselectivemachinery.content.SelectiveDrillMovementBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Supplies the Selective Drill's captured filter to Create's terrain-collision
 * preflight. Without this bridge，the context-free collision hook cannot tell
 * matching and non-matching blocks apart.
 */
@Mixin(value = ContraptionCollider.class, remap = false)
public abstract class ContraptionColliderMixin {
    @Redirect(
            method = "isCollidingWithWorld",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/simibubi/create/content/kinetics/base/"
                            + "BlockBreakingMovementBehaviour;canBreak("
                            + "Lnet/minecraft/world/level/Level;"
                            + "Lnet/minecraft/core/BlockPos;"
                            + "Lnet/minecraft/world/level/block/state/BlockState;)Z"),
            remap = false)
    private static boolean individualContraptionControls$checkSelectiveDrillCollision(
            BlockBreakingMovementBehaviour behaviour,
            Level level,
            BlockPos breakingPos,
            BlockState state,
            Level world,
            TranslatingContraption contraption,
            BlockPos anchor,
            Direction movementDirection) {
        if (!(behaviour instanceof SelectiveDrillMovementBehaviour selectiveDrill)) {
            return behaviour.canBreak(level, breakingPos, state);
        }

        BlockPos localPos = breakingPos.subtract(anchor);
        StructureBlockInfo drillInfo = contraption.getBlocks().get(localPos);
        if (drillInfo == null) {
            return false;
        }

        return selectiveDrill.canBreakWithFilter(
                level,
                breakingPos,
                state,
                drillInfo.nbt());
    }
}
