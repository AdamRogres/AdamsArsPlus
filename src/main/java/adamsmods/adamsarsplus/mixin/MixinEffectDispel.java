package adamsmods.adamsarsplus.mixin;

import com.hollingsworth.arsnouveau.common.lib.PotionEffectTags;
import com.hollingsworth.arsnouveau.common.spell.effect.EffectDispel;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EffectDispel.class)
public abstract class MixinEffectDispel {
    // Ars 5.11 compares the tag entry's value to a Holder. Check membership before
    // either removal path runs, so protected effects never lose their modifiers.
    @WrapOperation(method = "onResolveEntity", remap = false, require = 1,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;removeEffect(Lnet/minecraft/core/Holder;)Z"))
    private boolean adamsarsplus$checkDispelDeny(LivingEntity target, Holder<MobEffect> effect,
                                                Operation<Boolean> original) {
        return !effect.is(PotionEffectTags.DISPEL_DENY) && original.call(target, effect);
    }
}
