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
        return matches(context.world, filter, state);
    }

    static boolean matches(Level level, @Nullable CompoundTag blockEntityData, BlockState state) {
        if (blockEntityData == null) {
            return false;
        }
        FilterItemStack filter = FilterItemStack.of(
                level.registryAccess(),
                blockEntityData.getCompound("Filter"));
        return matches(level, filter, state);
    }

    private static boolean matches(Level level, FilterItemStack filter, BlockState state) {
        if (filter.isEmpty()) {
            return false;
        }
        ItemStack candidate = blockItem(state);
        return !candidate.isEmpty() && filter.test(level, candidate);
    }
}
