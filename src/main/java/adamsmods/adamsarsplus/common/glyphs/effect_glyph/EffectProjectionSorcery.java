package adamsmods.adamsarsplus.common.glyphs.effect_glyph;

import adamsmods.adamsarsplus.event.Projection;
import adamsmods.adamsarsplus.util.ProjectionRules;
import com.hollingsworth.arsnouveau.api.spell.*;
import com.hollingsworth.arsnouveau.api.util.DamageUtil;
import com.hollingsworth.arsnouveau.common.spell.augment.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.Map;
import java.util.Set;

import static adamsmods.adamsarsplus.AdamsArsPlus.prefix;

public final class EffectProjectionSorcery extends AbstractEffect implements IDamageEffect {
    public static final EffectProjectionSorcery INSTANCE = new EffectProjectionSorcery();
    private static final ResourceKey<DamageType> STRIKE = ResourceKey.create(Registries.DAMAGE_TYPE, prefix("projection_strike"));
    private ModConfigSpec.IntValue frames, perSplit, ticks, range;
    private ModConfigSpec.DoubleValue radius;

    private EffectProjectionSorcery() {
        super(prefix("glyph_effectprojectionsorcery"), "Projection Sorcery");
    }

    @Override public void buildConfig(ModConfigSpec.Builder builder) {
        super.buildConfig(builder);
        addDamageConfig(builder, 4);
        addAmpConfig(builder, 2);
        frames = builder.defineInRange("markers", 12, 1, 64);
        perSplit = builder.defineInRange("markersPerSplit", 4, 1, 32);
        ticks = builder.defineInRange("plotTicks", 40, 1, 400);
        range = builder.defineInRange("pathRange", 24, 1, 64);
        radius = builder.defineInRange("strikeRadius", 2.0, 0.25, 8.0);
    }

    @Override public void onResolve(HitResult hit, Level world, LivingEntity caster, SpellStats stats,
                                    SpellContext context, SpellResolver resolver) {
        if (!(world instanceof ServerLevel level) || caster == null) return;
        LivingEntity subject;
        BlockHitResult fixed = hit instanceof BlockHitResult block ? block : null;
        if (hit instanceof EntityHitResult entity && entity.getEntity() != caster) {
            if (!(entity.getEntity() instanceof LivingEntity enemy) || Projection.ally(caster, enemy)
                    || !(enemy instanceof ServerPlayer || enemy instanceof Mob)) return;
            subject = enemy;
        } else {
            if (!(caster instanceof ServerPlayer) || fixed == null && !(hit instanceof EntityHitResult)) return;
            subject = caster;
        }
        if (subject instanceof FakePlayer || !subject.isAlive() || subject.level() != level) return;
        int count = ProjectionRules.markers(frames.get(), perSplit.get(), stats.getBuffCount(AugmentSplit.INSTANCE));
        var path = ProjectionRules.path(count, ticks.get(), range.get(), stats.getDurationMultiplier(), stats.getAccMultiplier());
        float damage = (float) Math.max(0, DAMAGE.get() + AMP_VALUE.get() * stats.getAmpMultiplier());
        SpellContext attackContext = context.clone();
        Projection.begin(subject, fixed, path.markers(), path.ticks(), path.range(), radius.get(),
                target -> attemptDamage(level, subject, stats, attackContext, resolver, target,
                        DamageUtil.source(level, STRIKE, subject), damage));
    }

    @Override public int getDefaultManaCost() { return 150; }
    @Override public SpellTier defaultTier() { return SpellTier.THREE; }
    @Override protected Set<SpellSchool> getSchools() {
        return setOf(SpellSchools.ELEMENTAL_AIR, SpellSchools.ELEMENTAL_WATER);
    }
    @Override public Set<AbstractAugment> getCompatibleAugments() {
        return augmentSetOf(AugmentAmplify.INSTANCE, AugmentAccelerate.INSTANCE, AugmentDecelerate.INSTANCE,
                AugmentExtendTime.INSTANCE, AugmentDurationDown.INSTANCE, AugmentSplit.INSTANCE);
    }
    @Override public String getBookDescription() {
        return "Plot a dash to a block or steer with Self. Hold attack to record strikes and crouch to stack frames in place. Exit with momentum. Obstacles and knockback stun you for one second. Cast on an enemy to make it plot and perform its own Self dash.";
    }
    @Override public void addAugmentDescriptions(Map<AbstractAugment, String> map) {
        super.addAugmentDescriptions(map);
        map.put(AugmentAmplify.INSTANCE, "Increase the damage of recorded strikes.");
        map.put(AugmentAccelerate.INSTANCE, "Plot the path faster.");
        map.put(AugmentDecelerate.INSTANCE, "Plot the path more slowly.");
        map.put(AugmentExtendTime.INSTANCE, "Increase plotting time, markers and maximum distance by 25% of the base path, up to 64 markers.");
        map.put(AugmentDurationDown.INSTANCE, "Reduce plotting time, markers and maximum distance by 25% of the base path, down to one quarter.");
        map.put(AugmentSplit.INSTANCE, "Add more markers along the same path.");
    }
}
