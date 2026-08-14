package dev.yattu.createselectivemachinery.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

public final class SelectionData {
    public static final String TARGET_BLOCK_KEY = "IndividualControlTargetBlock";
    public static final String TARGETS_KEY = "IndividualControlTargets";
    public static final int MAX_TARGETS = 64;

    private SelectionData() {
    }

    public static void write(CompoundTag tag, @Nullable ResourceLocation targetBlockId,
                             Collection<BlockPos> controllerFrameOffsets) {
        if (targetBlockId == null) {
            tag.remove(TARGET_BLOCK_KEY);
        } else {
            tag.putString(TARGET_BLOCK_KEY, targetBlockId.toString());
        }

        ListTag targets = new ListTag();
        for (BlockPos offset : controllerFrameOffsets) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("X", offset.getX());
            entry.putInt("Y", offset.getY());
            entry.putInt("Z", offset.getZ());
            targets.add(entry);
        }
        tag.put(TARGETS_KEY, targets);
    }

    @Nullable
    public static ResourceLocation readTargetBlock(@Nullable CompoundTag tag) {
        if (tag == null || !tag.contains(TARGET_BLOCK_KEY, Tag.TAG_STRING)) {
            return null;
        }
        return ResourceLocation.tryParse(tag.getString(TARGET_BLOCK_KEY));
    }

    public static Set<BlockPos> readOffsets(@Nullable CompoundTag tag) {
        Set<BlockPos> offsets = new LinkedHashSet<>();
        if (tag == null || !tag.contains(TARGETS_KEY, Tag.TAG_LIST)) {
            return offsets;
        }

        ListTag targets = tag.getList(TARGETS_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(targets.size(), MAX_TARGETS); i++) {
            CompoundTag entry = targets.getCompound(i);
            offsets.add(new BlockPos(entry.getInt("X"), entry.getInt("Y"), entry.getInt("Z")));
        }
        return offsets;
    }

    public static ResourceLocation blockId(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block);
    }

    /**
     * Converts a world/local-space offset to a frame in which the controller faces north.
     * This lets selections survive rotating the assembled structure as a whole.
     */
    public static BlockPos toControllerFrame(BlockPos offset, Direction controllerFacing) {
        return switch (controllerFacing) {
            case NORTH -> offset;
            case EAST -> new BlockPos(offset.getZ(), offset.getY(), -offset.getX());
            case SOUTH -> new BlockPos(-offset.getX(), offset.getY(), -offset.getZ());
            case WEST -> new BlockPos(-offset.getZ(), offset.getY(), offset.getX());
            default -> offset;
        };
    }

    /** Converts an offset stored in the north-facing controller frame back to local space. */
    public static BlockPos fromControllerFrame(BlockPos offset, Direction controllerFacing) {
        return switch (controllerFacing) {
            case NORTH -> offset;
            case EAST -> new BlockPos(-offset.getZ(), offset.getY(), offset.getX());
            case SOUTH -> new BlockPos(-offset.getX(), offset.getY(), -offset.getZ());
            case WEST -> new BlockPos(offset.getZ(), offset.getY(), -offset.getX());
            default -> offset;
        };
    }
}
