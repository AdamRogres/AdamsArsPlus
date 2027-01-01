package adamsmods.adamsarsplus.common.glyphs.effect_glyph;

import adamsmods.adamsarsplus.event.Gamble;
import adamsmods.adamsarsplus.util.GambleRules;
import com.hollingsworth.arsnouveau.api.spell.*;
import com.hollingsworth.arsnouveau.common.spell.augment.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Map;
import java.util.Set;

import static adamsmods.adamsarsplus.AdamsArsPlus.prefix;

public final class EffectIdleDeathGamble extends AbstractEffect {
    public static final EffectIdleDeathGamble INSTANCE = new EffectIdleDeathGamble();
    private ModConfigSpec.IntValue scale, period, duration;

    private EffectIdleDeathGamble() {
        super(prefix("glyph_effectidledeathgamble"), "Idle Death Gamble");
    }

    @Override public void buildConfig(ModConfigSpec.Builder builder) {
        super.buildConfig(builder);
        scale = builder.comment("Mana cost of the final effect and augments at 50% base success.")
                .defineInRange("halfChanceMana", 120, 1, 100000);
        period = builder.defineInRange("repeatIntervalTicks", 20, 1, 1200);
        duration = builder.defineInRange("successTicks", 200, 1, 72000);
    }

    @Override public void onResolve(HitResult hit, Level world, LivingEntity caster, SpellStats stats,
                                    SpellContext context, SpellResolver resolver) {
        if (!(world instanceof ServerLevel level) || caster == null || !caster.isAlive()) return;
        Spell spell = context.getSpell();
        int index = spell.size() - 1;
        while (index >= context.getCurrentIndex() && spell.get(index) instanceof AbstractAugment) index--;
        if (index < context.getCurrentIndex() || !(spell.get(index) instanceof AbstractEffect effect)
                || effect == this || !effect.isEnabled() || context.tag.contains(Gamble.PENDING)) return;

        Spell tail = spell.setRecipe(spell.unsafeList().subList(index, spell.size()));
        GambleRules rules = GambleRules.calculate(tail.getCost(), scale.get(), period.get(), duration.get(),
                stats.getAmpMultiplier(), stats.getAccMultiplier(), stats.getDurationMultiplier(),
                stats.getBuffCount(AugmentRandomize.INSTANCE));
        boolean won = level.random.nextDouble() < rules.chance();
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                won ? SoundEvents.PLAYER_LEVELUP : SoundEvents.NOTE_BLOCK_BASS.value(),
                SoundSource.PLAYERS, .65f, won ? 1.65f : .7f);
        if (!won) {
            Gamble.fail(caster, context, resolver, rules);
        } else {
            // Let Ars resolve the original chain normally, including the initial final effect.
            Gamble.arm(context, index, rules);
        }
    }

    @Override public int getDefaultManaCost() { return 100; }
    @Override public SpellTier defaultTier() { return SpellTier.THREE; }
    @Override protected Set<SpellSchool> getSchools() {
        return setOf(SpellSchools.MANIPULATION, SpellSchools.ELEMENTAL_FIRE);
    }
    @Override public Set<AbstractAugment> getCompatibleAugments() {
        return augmentSetOf(AugmentAccelerate.INSTANCE, AugmentExtendTime.INSTANCE, AugmentRandomize.INSTANCE,
                AugmentAmplify.INSTANCE, AugmentDampen.INSTANCE);
    }
    @Override public String getBookDescription() {
        return "Place before another effect. Costlier final effects and their augments lower your odds. Win to repeat only the final effect for free every second for ten seconds. A winning final Heal costs no hunger. Lose to cancel the remaining spell, drain your mana and suffer ten seconds of Mana Exhaustion.";
    }
    @Override public void addAugmentDescriptions(Map<AbstractAugment, String> map) {
        super.addAugmentDescriptions(map);
        map.put(AugmentAccelerate.INSTANCE, "Repeat more frequently for a shorter time.");
        map.put(AugmentExtendTime.INSTANCE, "Lengthen both the win and Mana Exhaustion by 50% of their base duration.");
        map.put(AugmentRandomize.INSTANCE, "Lower the odds to recover 25% of the spell cost on failure, up to 100%.");
        map.put(AugmentAmplify.INSTANCE, "Lower the odds for a longer win.");
        map.put(AugmentDampen.INSTANCE, "Improve the odds for a shorter win.");
    }
}
