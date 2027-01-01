package adamsmods.adamsarsplus.mixin;

import adamsmods.adamsarsplus.common.entity.EyeOfSoulSeeking;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EyeOfEnder.class)
public abstract class MixinEyeOfEnder {
    @Shadow private boolean surviveAfterDeath;

    @Inject(method = "tick", at = @At("HEAD"), require = 1)
    private void adamsarsplus$keepSoulSeekingEyes(CallbackInfo ci) {
        // Vanilla does not persist this flag when an eye reloads mid-flight.
        if ((Object) this instanceof EyeOfSoulSeeking) surviveAfterDeath = true;
    }
}
