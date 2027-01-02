package adamsmods.adamsarsplus.common.glyphs.effect_glyph;

import adamsmods.adamsarsplus.common.glyphs.augment_glyph.*;
import adamsmods.adamsarsplus.util.SpiritRules;
import adamsmods.adamsarsplus.util.CursedSpirits;
import com.hollingsworth.arsnouveau.api.spell.*;
import com.hollingsworth.arsnouveau.common.spell.augment.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.Map;
import java.util.Set;

import static adamsmods.adamsarsplus.AdamsArsPlus.prefix;

public final class EffectCursedSpiritManipulation extends AbstractEffect {
    public static final EffectCursedSpiritManipulation INSTANCE = new EffectCursedSpiritManipulation();
    private ModConfigSpec.IntValue base, step, cap;

    private EffectCursedSpiritManipulation() {
        super(prefix("glyph_effectcursedspiritmanipulation"), "Cursed Spirit Manipulation");
    }

    @Override
    public void buildConfig(ModConfigSpec.Builder builder) {
        super.buildConfig(builder);
        base = builder.comment("Capture threshold as a percentage of maximum health.").defineInRange("capturePercent", 10, 0, 100);
        step = builder.comment("Percentage points added per Amplify.").defineInRange("percentPerAmplify", 2, 0, 100);
        cap = builder.comment("Maximum capture threshold in percent.").defineInRange("maxCapturePercent", 30, 0, 100);
    }

    @Override
    public void onResolve(HitResult hit, Level world, LivingEntity shooter, SpellStats stats, SpellContext context, SpellResolver resolver) {
        if (!(world instanceof ServerLevel level) || !(shooter instanceof ServerPlayer player)
                || player instanceof FakePlayer || !player.isAlive()) return;
        if (hit instanceof EntityHitResult entity && entity.getEntity() == player) {
            CursedSpirits.recall(player);
            return;
        }
        boolean search = hit.getType() == HitResult.Type.BLOCK && stats.hasBuff(AugmentRandomize.INSTANCE);
        boolean extract = stats.hasBuff(AugmentExtract.INSTANCE);
        int slot = -1;
        if (extract && !search) {
            // Equipment bonuses must never move a player's chosen storage slot.
            int column = stats.getBuffCount(AugmentAOE.INSTANCE) + 2 * stats.getBuffCount(AugmentAOETwo.INSTANCE)
                    + 4 * stats.getBuffCount(AugmentAOEThree.INSTANCE) - stats.getBuffCount(AugmentLesserAOE.INSTANCE);
            slot = SpiritRules.slot(column, stats.getBuffCount(AugmentPierce.INSTANCE));
            if (slot < 0) {
                CursedSpirits.message(player, "slot");
                return;
            }
        }
        int amp = stats.getBuffCount(AugmentAmplify.INSTANCE) + 2 * stats.getBuffCount(AugmentAmplifyTwo.INSTANCE)
                    + 4 * stats.getBuffCount(AugmentAmplifyThree.INSTANCE);
        if (hit instanceof EntityHitResult entity) {
            CursedSpirits.capture(player, entity.getEntity(), slot, SpiritRules.threshold(base.get(), step.get(), cap.get(), amp));
        } else if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            CursedSpirits.deploy(player, level, block, slot, amp, stats.getBuffCount(AugmentSplit.INSTANCE),
                    search, extract);
        }
    }

    @Override public int getDefaultManaCost() { return 150; }
    @Override public SpellTier defaultTier() { return SpellTier.THREE; }
    @Override protected Set<SpellSchool> getSchools() { return setOf(SpellSchools.CONJURATION, SpellSchools.MANIPULATION); }
    @Override public Set<AbstractAugment> getCompatibleAugments() {
        return augmentSetOf(AugmentAmplify.INSTANCE, AugmentSplit.INSTANCE, AugmentRandomize.INSTANCE, AugmentExtract.INSTANCE, AugmentAOE.INSTANCE, AugmentPierce.INSTANCE);
    }
    @Override public void addDefaultAugmentLimits(Map<ResourceLocation, Integer> limits) {
        limits.put(AugmentRandomize.INSTANCE.getRegistryName(), 1);
        limits.put(AugmentExtract.INSTANCE.getRegistryName(), 1);
        limits.put(AugmentAOE.INSTANCE.getRegistryName(), 8);
        limits.put(AugmentPierce.INSTANCE.getRegistryName(), 2);
    }
    @Override public String getBookDescription() {
        return "Capture a creature in an empty Containment Jar. Each point of Spell Power lets you capture it with 1 more HP. Cast on a block with a filled jar in hand to deploy an ally and recover the empty jar. Cast on yourself to recall spirits, using one empty jar each. Spirits keep their health and die permanently.";
    }
    @Override public void addAugmentDescriptions(Map<AbstractAugment, String> map) {
        super.addAugmentDescriptions(map);
        map.put(AugmentAmplify.INSTANCE, "Raises the capture threshold. Deployed spirits gain half an armor point per Amplify and one Strength level per four, rounded up.");
        map.put(AugmentSplit.INSTANCE, "Deploy one additional copy per Split for (maximum health / 4) squared mana each. Self dismisses copies without jars.");
        map.put(AugmentRandomize.INSTANCE, "Deploy the first usable filled jar in inventory order. With Extract, search the Ender Chest instead, ignoring AoE and Pierce.");
        map.put(AugmentExtract.INSTANCE, "Use a specific Ender Chest slot for capture or deployment, starting at the top left.");
        map.put(AugmentAOE.INSTANCE, "With Extract, move one column right per AoE, up to column nine.");
        map.put(AugmentPierce.INSTANCE, "With Extract, move one row down per Pierce, up to row three.");
    }
}
