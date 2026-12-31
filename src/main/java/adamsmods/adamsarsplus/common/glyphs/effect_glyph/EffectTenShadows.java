package adamsmods.adamsarsplus.common.glyphs.effect_glyph;

import adamsmods.adamsarsplus.common.capability.TSrankCap;
import adamsmods.adamsarsplus.util.TenShadowsState;
import adamsmods.adamsarsplus.common.entity.custom.*;
import com.hollingsworth.arsnouveau.api.spell.*;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentAmplify;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentDurationDown;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentExtendTime;
import com.hollingsworth.arsnouveau.common.spell.effect.EffectLinger;
import com.hollingsworth.arsnouveau.common.spell.effect.EffectWall;
import com.hollingsworth.arsnouveau.common.util.PortUtil;
import com.hollingsworth.arsnouveau.setup.registry.ModPotions;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static adamsmods.adamsarsplus.AdamsArsPlus.prefix;
import static adamsmods.adamsarsplus.common.capability.TSrankCap.getTsTier;
import static adamsmods.adamsarsplus.registry.ModPotions.TENSHADOWS_EFFECT;

public class EffectTenShadows extends AbstractEffect{


    public static EffectTenShadows INSTANCE = new EffectTenShadows(prefix("glyph_effecttenshadows"), "Ten Shadows");

    public EffectTenShadows(ResourceLocation prefix, String s) {
        super(prefix,s);
    }

    @Override
    public void addAugmentDescriptions(Map<AbstractAugment, String> map) {
        super.addAugmentDescriptions(map);
        map.put(AugmentAmplify.INSTANCE,"Alters which shikigami is summoned, order is: Divine Dogs, Nue, Rabbit Escape, Round Deer, Mahoraga");
    }

    private static boolean isShikigami(LivingEntity caster) {
        return caster instanceof DivineDogEntity || caster instanceof NueEntity || caster instanceof RabbitEEntity
                || caster instanceof RDeerEntity || caster instanceof MahoragaEntity;
    }

    public void onResolve(HitResult rayTraceResult, Level world, @Nullable LivingEntity shooter, SpellStats spellStats, SpellContext spellContext, SpellResolver resolver) {

        if (world.isClientSide() || shooter == null) return;
        // Summoning Focus can redirect the spell context to a summon.
        if (isShikigami(shooter) || isShikigami(spellContext.getUnwrappedCaster())) return;
        TenShadowsState.migrateLegacy(shooter);
        int rank = Math.max(0, Math.min(4, tenShadowsRank(shooter, spellStats)));
        if (shooter.hasEffect(TenShadowsState.effect(rank))) {
            TenShadowsState.dismiss(shooter, rank);
            return;
        }
        if (TenShadowsState.coolingDown(shooter, rank)) return;
        int duration = -1;
        TenShadowsState.activate(shooter, rank, duration);
        if (!shooter.hasEffect(TenShadowsState.effect(rank))) return;
        {
            Vec3 vector3d = this.safelyGetHitPos(rayTraceResult);
            BlockPos pos = BlockPos.containing(vector3d);
            BlockPos blockpos = pos.offset(-2 + shooter.getRandom().nextInt(5), 2, -2 + shooter.getRandom().nextInt(5));

            switch(rank){
                case 4 -> {
                    // Mahoraga
                    MahoragaEntity tsentity = new MahoragaEntity(world, shooter, true);
                    adamsmods.adamsarsplus.util.WheelAdaptation.inherit(shooter, tsentity);
                    tsentity.moveTo(blockpos, 0.0F, 0.0F);
                    tsentity.finalizeSpawn((ServerLevelAccessor) world, world.getCurrentDifficultyAt(blockpos), MobSpawnType.MOB_SUMMONED, (SpawnGroupData) null, (CompoundTag) null);
                    tsentity.setOwner(shooter);
                    this.summonLivingEntity(rayTraceResult, world, shooter, spellStats, spellContext, resolver, tsentity);
                    if (tsentity.isAddedToLevel()) {
                        TenShadowsState.track(shooter, tsentity, rank);
                        adamsmods.adamsarsplus.util.WheelAdaptation.consume(shooter);
                    }


                }
                case 3 -> {
                    // Round Deer
                    RDeerEntity tsentity = new RDeerEntity(world, shooter, true);
                    tsentity.moveTo(blockpos, 0.0F, 0.0F);
                    tsentity.finalizeSpawn((ServerLevelAccessor) world, world.getCurrentDifficultyAt(blockpos), MobSpawnType.MOB_SUMMONED, (SpawnGroupData) null);
                    tsentity.setOwner(shooter);
                    this.summonLivingEntity(rayTraceResult, world, shooter, spellStats, spellContext, resolver, tsentity);
                    if (tsentity.isAddedToLevel()) TenShadowsState.track(shooter, tsentity, rank);


                }
                case 2 -> {
                    // Rabbit Escape
                    RabbitEEntity tsentity = new RabbitEEntity(world, shooter, true, "main", false);
                    tsentity.moveTo(blockpos, 0.0F, 0.0F);
                    tsentity.finalizeSpawn((ServerLevelAccessor) world, world.getCurrentDifficultyAt(blockpos), MobSpawnType.MOB_SUMMONED, (SpawnGroupData) null);
                    tsentity.setOwner(shooter);
                    this.summonLivingEntity(rayTraceResult, world, shooter, spellStats, spellContext, resolver, tsentity);
                    if (tsentity.isAddedToLevel()) TenShadowsState.track(shooter, tsentity, rank);


                }
                case 1 -> {
                    // Nue
                    NueEntity tsentity = new NueEntity(world, shooter, true);
                    tsentity.moveTo(blockpos, 0.0F, 0.0F);
                    tsentity.finalizeSpawn((ServerLevelAccessor) world, world.getCurrentDifficultyAt(blockpos), MobSpawnType.MOB_SUMMONED, (SpawnGroupData) null);
                    tsentity.setOwner(shooter);
                    this.summonLivingEntity(rayTraceResult, world, shooter, spellStats, spellContext, resolver, tsentity);
                    if (tsentity.isAddedToLevel()) TenShadowsState.track(shooter, tsentity, rank);


                }
                default -> {
                    // Divine Dogs
                    String[] ddColor = {"white","black"};

                    for(int i = 0; i < 2; ++i) {
                        DivineDogEntity tsentity = new DivineDogEntity(world, shooter, ddColor[i], true);
                        tsentity.moveTo(blockpos.offset(i, 0, 0), 0.0F, 0.0F);
                        tsentity.finalizeSpawn((ServerLevelAccessor) world, world.getCurrentDifficultyAt(blockpos), MobSpawnType.MOB_SUMMONED, (SpawnGroupData) null);
                        tsentity.setOwner(shooter);
                        this.summonLivingEntity(rayTraceResult, world, shooter, spellStats, spellContext, resolver, tsentity);
                    if (tsentity.isAddedToLevel()) TenShadowsState.track(shooter, tsentity, rank);
                    }

                }
            }
            TenShadowsState.finishSummoning(shooter, rank, duration);
        }
    }

    public int tenShadowsRank(LivingEntity entity, SpellStats spell){
        AtomicInteger Rank = new AtomicInteger();

        if(entity instanceof Player){
            Player player = (Player)entity;

            Rank.set(getTsTier(player).tsTier);

            if(spell.getAmpMultiplier() > Rank.get()){
                PortUtil.sendMessageNoSpam(player, Component.translatable("adamsarsplus.tenshadows.rankinvalid"));
            }
        } else {
            Rank.set(0);
        }

        int RetRank = (int) Math.min(spell.getAmpMultiplier(), Rank.get());

        return RetRank;
    }

    @Override
    public void buildConfig(ModConfigSpec.Builder builder) {
        super.buildConfig(builder);
        this.addGenericInt(builder, 15, "Base duration in seconds", "duration");
        this.addExtendTimeConfig(builder, 10);
        PER_SPELL_LIMIT = builder.comment("The maximum number of times this glyph may appear in a single spell").defineInRange("per_spell_limit", 1, 1, 1);

    }

    public int getDefaultManaCost() {
        return 150;
    }

    public SpellTier defaultTier() {
        return SpellTier.ONE;
    }

    public @NotNull Set<AbstractAugment> getCompatibleAugments() {
        return this.setOf(new AbstractAugment[]{
                AugmentAmplify.INSTANCE
        });
    }

    public String getBookDescription() {
        return "Summons the shikigami selected by Amplify. Cast the same selection again to dismiss only that group. Different groups can remain active together. Additional shikigami can be tamed through a ritual.";
    }

    public @NotNull Set<SpellSchool> getSchools() {
        return this.setOf(new SpellSchool[]{SpellSchools.CONJURATION});
    }

    @Override
    protected void addDefaultInvalidCombos(Set<ResourceLocation> defaults) {
        defaults.add(EffectLinger.INSTANCE.getRegistryName());
        defaults.add(EffectWall.INSTANCE.getRegistryName());
        defaults.add(EffectDomain.INSTANCE.getRegistryName());
    }
}
