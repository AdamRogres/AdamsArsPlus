package adamsmods.adamsarsplus.mixin;

import adamsmods.adamsarsplus.event.Restriction;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.IWrappedCaster;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.hollingsworth.arsnouveau.common.items.EnchantersFishingRod;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

@Mixin(value = EnchantersFishingRod.class, remap = false)
public abstract class MixinRestrictionRod {
    // The hook normally has no caster tool. Remember the rod, even if the player switches hands.
    @ModifyExpressionValue(method = "use", require = 1, at = @At(value = "NEW",
            target = "com/hollingsworth/arsnouveau/api/spell/SpellContext"))
    private SpellContext adamsarsplus$rod(SpellContext context, Level level, Player player, InteractionHand hand) {
        if (Restriction.wearing(player)) context.setCasterTool(player.getItemInHand(hand).copy());
        return context;
    }
}
