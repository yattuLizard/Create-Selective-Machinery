package dev.yattu.createselectivemachinery.content;

import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Shared conversion and matching logic for stationary and moving drills. */
final class SelectiveDrillFilterMatcher {
    /**
     * Create's {@code ScrollValueBehaviour} persists the drill's filter mode as an ordinal under
     * this top-level block-entity key. An absent key reads back as {@code 0}, which is
     * {@link DrillFilterMode#WHITELIST}, so drills assembled before the mode existed keep behaving
     * the same way.
     */
    private static final String MODE_KEY = "ScrollValue";

    private SelectiveDrillFilterMatcher() {
    }

    static ItemStack blockItem(BlockState state) {
        Item item = state.getBlock().asItem();
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    static boolean matches(MovementContext context, BlockState state) {
        if (context.blockEntityData == null) {
            return false;
        }
        FilterItemStack filter = context.getFilterFromBE();
        return matches(context.world, filter, isBlacklist(context.blockEntityData), state);
    }

    static boolean matches(Level level, @Nullable CompoundTag blockEntityData, BlockState state) {
        if (blockEntityData == null) {
            return false;
        }
        FilterItemStack filter = FilterItemStack.of(
                level.registryAccess(),
                blockEntityData.getCompound("Filter"));
        return matches(level, filter, isBlacklist(blockEntityData), state);
    }

    private static boolean isBlacklist(CompoundTag blockEntityData) {
        return blockEntityData.getInt(MODE_KEY) == DrillFilterMode.BLACKLIST.ordinal();
    }

    private static boolean matches(Level level, FilterItemStack filter, boolean blacklist,
                                   BlockState state) {
        if (filter.isEmpty()) {
            // No filter configured: behave like a plain Mechanical Drill in both modes.
            return true;
        }
        ItemStack candidate = blockItem(state);
        if (candidate.isEmpty()) {
            // No item form, so the block can never appear in the filter and is never excluded.
            return blacklist;
        }
        return filter.test(level, candidate) != blacklist;
    }
}
