package dev.yattu.createselectivemachinery.content;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllShapes;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsBlock;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
import com.simibubi.create.foundation.block.IBE;
import dev.yattu.createselectivemachinery.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

public class IndividualContraptionControlsBlock extends ControlsBlock
        implements IBE<IndividualContraptionControlsBlockEntity> {
    public static final BooleanProperty DISABLED = BooleanProperty.create("disabled");
    public static final MapCodec<IndividualContraptionControlsBlock> CODEC =
            simpleCodec(IndividualContraptionControlsBlock::new);

    public IndividualContraptionControlsBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(DISABLED, false));
    }

    /**
     * Hands a Create Wrench click straight to the item so that {@code WrenchItemMixin} can toggle
     * selection mode.
     * <p>
     * Vanilla runs {@code useItemOn} first and, on
     * {@link ItemInteractionResult#PASS_TO_DEFAULT_BLOCK_INTERACTION}, falls through to
     * {@link #useWithoutItem} even when the player is holding an item. That path consumes the click
     * and toggles this panel, so {@code WrenchItem#useOn} would never run.
     * {@link ItemInteractionResult#SKIP_DEFAULT_BLOCK_INTERACTION} skips the block interaction
     * without consuming the click, letting the stack's own use reach the wrench.
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.getItem() instanceof WrenchItem) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hitResult) {
        return onBlockEntityUse(level, pos, blockEntity -> {
            blockEntity.pressButton();
            if (!level.isClientSide()) {
                boolean disabled = !state.getValue(DISABLED);
                level.setBlock(pos, state.setValue(DISABLED, disabled), Block.UPDATE_ALL);
                blockEntity.notifyUpdate();
                player.displayClientMessage(Component.translatable(
                        disabled
                                ? "message.create_selective_machinery.disabled"
                                : "message.create_selective_machinery.enabled",
                        blockEntity.getSelectedCount()), true);
                AllSoundEvents.CONTROLLER_CLICK.play(level, null, pos, 1,
                        disabled ? 0.8F : 1.5F);
            }
            return InteractionResult.SUCCESS;
        });
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block sourceBlock,
                                BlockPos sourcePos, boolean isMoving) {
        withBlockEntityDo(level, pos, IndividualContraptionControlsBlockEntity::updatePoweredState);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DISABLED);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AllShapes.CONTRAPTION_CONTROLS.get(state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return AllShapes.CONTRAPTION_CONTROLS_COLLISION.get(state.getValue(FACING));
    }

    @Override
    public Class<IndividualContraptionControlsBlockEntity> getBlockEntityClass() {
        return IndividualContraptionControlsBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends IndividualContraptionControlsBlockEntity> getBlockEntityType() {
        return ModContent.INDIVIDUAL_CONTRAPTION_CONTROLS_BLOCK_ENTITY.get();
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }
}
