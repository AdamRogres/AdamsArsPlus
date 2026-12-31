package adamsmods.adamsarsplus.common.glyphs.effect_glyph;

import com.hollingsworth.arsnouveau.api.spell.*;
import com.hollingsworth.arsnouveau.api.util.DamageUtil;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentAccelerate;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentAmplify;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.Set;

import static adamsmods.adamsarsplus.AdamsArsPlus.prefix;

public class EffectDismantle extends AbstractEffect implements IDamageEffect {

    public static final EffectDismantle INSTANCE = new EffectDismantle(prefix("glyph_effectdismantle"), "Dismantle");


    public EffectDismantle(ResourceLocation prefix, String s) {
        super(prefix,s);
    }

    @Override
    public void addAugmentDescriptions(Map<AbstractAugment, String> map) {
        super.addAugmentDescriptions(map);
        map.put(AugmentAmplify.INSTANCE,"Increases Damage");
        map.put(AugmentAccelerate.INSTANCE,"Reduces I-frames however Damage will diminish the quicker an enemy is hit.");
    }

    @Override
    public String getBookDescription() {
        return "Shreds the target with invisible blades.";
    }

    @Override
    public void onResolveEntity(EntityHitResult rayTraceResult, Level world, @Nonnull LivingEntity shooter, SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {
        Entity entity = rayTraceResult.getEntity();
        if (entity instanceof LivingEntity living && world instanceof ServerLevel level) {

            Vec3 livingEyes = living.getEyePosition();
            double x = livingEyes.x;
            double y = livingEyes.y;
            double z = livingEyes.z;

            level.sendParticles(ParticleTypes.SWEEP_ATTACK, x, y, z, 1, 0, 0, 0, 1);

            float damage = (float) (4 + (2 * (spellStats.getAmpMultiplier())));

            DamageSource dShred = DamageUtil.source(level, DamageTypes.MOB_ATTACK, shooter);
            adamsmods.adamsarsplus.event.DismantleDamageEvents.attempt(living, dShred,
                    () -> attemptDamage(world, shooter, spellStats, spellContext, resolver, entity, dShred, damage));

            entity.invulnerableTime = Math.max(2,(int)(entity.invulnerableTime - Math.min(spellStats.getAccMultiplier()/4, 2)));
        }
    }

    @Override
    public void buildConfig(ModConfigSpec.Builder builder) {
        super.buildConfig(builder);
        addDamageConfig(builder, 4);
        addAmpConfig(builder, 2);
    }

    @Nonnull
    @Override
    public Set<AbstractAugment> getCompatibleAugments() {
        return augmentSetOf(AugmentAmplify.INSTANCE, AugmentAccelerate.INSTANCE);
    }

    @Override
    public SpellTier defaultTier() {
        return SpellTier.THREE;
    }

    @Override
    public int getDefaultManaCost() {
        return 500;
    }

    @Override
    protected @NotNull Set<SpellSchool> getSchools() {
        return this.setOf(SpellSchools.ELEMENTAL_AIR);
    }
    @Override
    public void addDefaultAugmentLimits(Map<ResourceLocation, Integer> defaults) {
        defaults.put(AugmentAmplify.INSTANCE.getRegistryName(),4);

    }
}
