package dev.yattu.createselectivemachinery.mixin;

import com.simibubi.create.content.equipment.wrench.WrenchItem;
import dev.yattu.createselectivemachinery.content.WrenchSelectionHandler;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WrenchItem.class)
public abstract class WrenchItemMixin {
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void createSelectiveMachinery$handleSelection(
            UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult result = WrenchSelectionHandler.handle(context);
        if (result != InteractionResult.PASS) {
            cir.setReturnValue(result);
        }
    }
}
