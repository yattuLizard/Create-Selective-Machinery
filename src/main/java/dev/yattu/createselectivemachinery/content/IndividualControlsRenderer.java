/*
 * SPDX-License-Identifier: Apache-2.0
 * Portions adapted from Create's ContraptionControlsRenderer.
 * Copyright (c) The Create Team / The Creators of Create.
 * The adapted Create portions are licensed under MIT; see NOTICE.
 */
package dev.yattu.createselectivemachinery.content;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.math.VecHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class IndividualControlsRenderer
        extends SmartBlockEntityRenderer<IndividualContraptionControlsBlockEntity> {
    public IndividualControlsRenderer(Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(IndividualContraptionControlsBlockEntity blockEntity, float partialTicks,
                              PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        BlockState blockState = blockEntity.getBlockState();
        Direction facing = blockState.getValue(IndividualContraptionControlsBlock.FACING).getOpposite();
        Vec3 buttonMovementAxis = VecHelper.rotate(
                new Vec3(0, 1, -0.325), AngleHelper.horizontalAngle(facing), Axis.Y);
        Vec3 buttonMovement = buttonMovementAxis.scale(
                -0.07F + -1 / 24F * blockEntity.button.getValue(partialTicks));
        Vec3 buttonOffset = buttonMovementAxis.scale(0.07F);

        poseStack.pushPose();
        poseStack.translate(buttonMovement.x, buttonMovement.y, buttonMovement.z);
        super.renderSafe(blockEntity, partialTicks, poseStack, buffer, light, overlay);
        poseStack.translate(buttonOffset.x, buttonOffset.y, buttonOffset.z);

        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.solid());
        CachedBuffers.partialFacing(AllPartialModels.CONTRAPTION_CONTROLS_BUTTON, blockState, facing)
                .light(light)
                .renderInto(poseStack, vertexConsumer);
        poseStack.popPose();

        int indicatorIndex = (((int) blockEntity.indicator.getValue(partialTicks) / 45) % 8) + 8;
        CachedBuffers.partialFacing(
                        AllPartialModels.CONTRAPTION_CONTROLS_INDICATOR.get(indicatorIndex % 8),
                        blockState, facing)
                .light(light)
                .renderInto(poseStack, vertexConsumer);
    }
}
