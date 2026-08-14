package dev.yattu.createselectivemachinery.client;

import com.simibubi.create.AllSpecialTextures;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
import dev.yattu.createselectivemachinery.CreateSelectiveMachinery;
import dev.yattu.createselectivemachinery.content.IndividualContraptionControlsBlockEntity;
import dev.yattu.createselectivemachinery.content.WrenchSelectionHandler;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Optional;
import java.util.Set;

/**
 * Outlines the actors currently registered to the bound control panel while a Create Wrench is in
 * selection mode.
 * <p>
 * Blocks in the level cannot carry the vanilla enchantment glint, so this uses Create's own
 * {@link Outliner} with the {@link AllSpecialTextures#SELECTION} face texture, matching how Create
 * highlights chassis ranges and glue selections. The outline is re-issued every client tick because
 * outline entries fade out once they stop being refreshed.
 */
@EventBusSubscriber(modid = CreateSelectiveMachinery.MOD_ID, value = Dist.CLIENT)
public final class SelectionHighlightHandler {
    private static final Object OUTLINE_SLOT = CreateSelectiveMachinery.MOD_ID + ":selection";
    private static final int OUTLINE_COLOR = 0xB388FF;
    private static final float LINE_WIDTH = 1 / 16F;

    private SelectionHighlightHandler() {
    }

    @SubscribeEvent
    public static void highlightSelection(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        LocalPlayer player = minecraft.player;
        if (level == null || player == null || minecraft.isPaused()) {
            return;
        }

        Set<BlockPos> selection = selectionFor(player, level);
        if (selection.isEmpty()) {
            Outliner.getInstance().remove(OUTLINE_SLOT);
            return;
        }

        Outliner.getInstance()
                .showCluster(OUTLINE_SLOT, selection)
                .colored(OUTLINE_COLOR)
                .lineWidth(LINE_WIDTH)
                .withFaceTexture(AllSpecialTextures.SELECTION);
    }

    private static Set<BlockPos> selectionFor(LocalPlayer player, Level level) {
        for (ItemStack held : player.getHandSlots()) {
            if (!(held.getItem() instanceof WrenchItem)) {
                continue;
            }
            Optional<BlockPos> boundPanel = WrenchSelectionHandler.getBoundPanelPos(held, level);
            if (boundPanel.isEmpty()) {
                continue;
            }
            BlockPos panelPos = boundPanel.get();
            if (!level.isLoaded(panelPos)) {
                continue;
            }
            if (level.getBlockEntity(panelPos) instanceof IndividualContraptionControlsBlockEntity panel) {
                return panel.getSelectedWorldPositions();
            }
        }
        return Set.of();
    }
}
