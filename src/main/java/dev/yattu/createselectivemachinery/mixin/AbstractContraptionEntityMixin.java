package dev.yattu.createselectivemachinery.mixin;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import dev.yattu.createselectivemachinery.content.IndividualControlRuntime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AbstractContraptionEntity.class, remap = false)
public abstract class AbstractContraptionEntityMixin {
    @Inject(method = "tickActors", at = @At("HEAD"), remap = false)
    private void individualContraptionControls$applySelectionState(CallbackInfo callbackInfo) {
        AbstractContraptionEntity self = (AbstractContraptionEntity) (Object) this;
        IndividualControlRuntime.recompute(self.getContraption());
    }
}
