package adamsmods.adamsarsplus.mixin;

import adamsmods.adamsarsplus.event.Restriction;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.IWrappedCaster;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.hollingsworth.arsnouveau.common.items.SpellCrossbow;
import com.llamalad7.mixinextras.sugar.Local;

@Mixin(value = SpellCrossbow.class, remap = false)
public abstract class MixinRestrictionCrossbow {
    // The crossbow checks its caster directly before it asks the resolver to load the spell.
    @WrapOperation(method = "tryLoadProjectiles", require = 1, at = @At(value = "INVOKE",
            target = "Lcom/hollingsworth/arsnouveau/api/spell/wrapped_caster/IWrappedCaster;enoughMana(I)Z"))
    private boolean adamsarsplus$load(IWrappedCaster caster, int cost, Operation<Boolean> original,
                                      @Local SpellContext context) {
        return Restriction.canUseTool(context, cost) || original.call(caster, cost);
    }
}
