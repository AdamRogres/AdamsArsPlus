package adamsmods.adamsarsplus.mixin;

import adamsmods.adamsarsplus.event.Gamble;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.common.spell.effect.EffectHeal;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EffectHeal.class)
public abstract class MixinEffectHeal {
    @WrapOperation(method = "onResolveEntity", remap = false, require = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;causeFoodExhaustion(F)V"))
    private void adamsarsplus$winningHeal(Player player, float amount, Operation<Void> original,
                                         @Local(argsOnly = true) SpellContext context) {
        if (!Gamble.freeHeal(context)) original.call(player, amount);
    }
}
