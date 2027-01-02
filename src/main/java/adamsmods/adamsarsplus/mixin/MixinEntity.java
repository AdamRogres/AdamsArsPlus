package adamsmods.adamsarsplus.mixin;

import adamsmods.adamsarsplus.util.CursedSpirits;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static adamsmods.adamsarsplus.registry.ModPotions.MARKED_CREMATION_EFFECT;

@Mixin(Entity.class)
public class MixinEntity {
    // MCA drops its inventory after super.die(), outside NeoForge's LivingDropsEvent.
    // Block only items spawned by the copy itself, never other drops at the same location.
    @Inject(method = "spawnAtLocation(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void adamsarsplus$copyDrop(ItemStack stack, float offset, CallbackInfoReturnable<ItemEntity> result) {
        if (CursedSpirits.isCopy((Entity)(Object)this)) result.setReturnValue(null);
    }

    @Inject(at = @At(value = "HEAD"), cancellable = true, method = "fireImmune")
    public void fireImmune0(CallbackInfoReturnable<Boolean> cir){
        if((Object) this instanceof LivingEntity living){
            if(living.hasEffect(MARKED_CREMATION_EFFECT)){
                cir.setReturnValue(false);
            }
        }
    }
}