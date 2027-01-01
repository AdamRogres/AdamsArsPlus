package adamsmods.adamsarsplus.mixin;

import adamsmods.adamsarsplus.util.CursedSpirits;
import com.hollingsworth.arsnouveau.common.ritual.RitualMobCapture;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RitualMobCapture.class)
public abstract class MixinRitualMobCapture {
    @Inject(method = "canJar", at = @At("HEAD"), remap = false, cancellable = true, require = 1)
    private void adamsarsplus$excludeSpiritCopies(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (CursedSpirits.isCopy(entity)) result.setReturnValue(false);
    }
}
