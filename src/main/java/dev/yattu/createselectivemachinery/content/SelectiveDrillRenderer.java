package dev.yattu.createselectivemachinery.content;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** Renders the rotating drill head and the configured filter item. */
public final class SelectiveDrillRenderer
        extends KineticBlockEntityRenderer<SelectiveDrillBlockEntity> {
    public SelectiveDrillRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected SuperByteBuffer getRotatedModel(SelectiveDrillBlockEntity blockEntity,
                                               BlockState state) {
        return CachedBuffers.partialFacing(AllPartialModels.DRILL_HEAD, state);
    }

    @Override
    protected void renderSafe(SelectiveDrillBlockEntity blockEntity, float partialTicks,
                              PoseStack poseStack, MultiBufferSource buffer, int light,
                              int overlay) {
        // This custom block-entity type has no Flywheel visual registration，so the drill
        // head is rendered here explicitly together with Create's filter item renderer.
        BlockState state = blockEntity.getBlockState();
        renderRotatingBuffer(
                blockEntity,
                getRotatedModel(blockEntity, state),
                poseStack,
                buffer.getBuffer(getRenderType(blockEntity, state)),
                light);
        FilteringRenderer.renderOnBlockEntity(
                blockEntity, partialTicks, poseStack, buffer, light, overlay);
    }
}
