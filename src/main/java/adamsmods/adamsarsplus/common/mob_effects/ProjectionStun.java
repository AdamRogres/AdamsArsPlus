package adamsmods.adamsarsplus.common.mob_effects;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public final class ProjectionStun extends MobEffect {
    public ProjectionStun() { super(MobEffectCategory.HARMFUL, 0x74cfff); }

    @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) { return true; }

    @Override public boolean applyEffectTick(LivingEntity target, int amplifier) {
        target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
        target.setSprinting(false);
        return true;
    }
}
