package adamsmods.adamsarsplus.mixin;

import adamsmods.adamsarsplus.event.Restriction;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.IWrappedCaster;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = SpellResolver.class, remap = false)
public abstract class MixinRestrictionResolver {
    @Shadow public SpellContext spellContext;

    @WrapOperation(method = "enoughMana", require = 1, at = @At(value = "INVOKE",
            target = "Lcom/hollingsworth/arsnouveau/api/spell/wrapped_caster/IWrappedCaster;enoughMana(I)Z"))
    private boolean adamsarsplus$check(IWrappedCaster caster, int cost, Operation<Boolean> original) {
        return Restriction.canUseTool(spellContext, cost) || original.call(caster, cost);
    }

    // Probing costs and cancelled casts never reach the payment hook.
    @WrapOperation(method = "expendMana", require = 1, at = @At(value = "INVOKE",
            target = "Lcom/hollingsworth/arsnouveau/api/spell/wrapped_caster/IWrappedCaster;expendMana(I)V"))
    private void adamsarsplus$pay(IWrappedCaster caster, int cost, Operation<Void> original) {
        if (!Restriction.payWithCooldown(spellContext, cost)) original.call(caster, cost);
    }
}
