package adamsmods.adamsarsplus.datagen;

import adamsmods.adamsarsplus.AdamsArsPlus;
import com.hollingsworth.arsnouveau.common.lib.PotionEffectTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

import static adamsmods.adamsarsplus.registry.ModPotions.*;

public class AdamsPotionEffectTagProvider extends TagsProvider<MobEffect> {
    public AdamsPotionEffectTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
                                         ExistingFileHelper files) {
        super(output, Registries.MOB_EFFECT, lookup, AdamsArsPlus.MODID, files);
    }

    @Override
    protected void addTags(HolderLookup.Provider lookup) {
        tag(PotionEffectTags.DISPEL_DENY).add(
                ABYSSAL_DOMINATION_EFFECT.getKey(), DOMAIN_BURNOUT_EFFECT.getKey(),
                DISRUPTION_EFFECT.getKey(), EARTHEN_HEART_EFFECT.getKey(),
                FLAME_DEITY_EFFECT.getKey(), HOLY_LEGION_EFFECT.getKey(),
                ICEBURST_EFFECT.getKey(), LEAP_FATIGUE_EFFECT.getKey(),
                LIMITLESS_EFFECT.getKey(), MANA_EXHAUST_EFFECT.getKey(),
                SIMPLE_DOMAIN_EFFECT.getKey(), SOUL_RIME_EFFECT.getKey(),
                TENSHADOWS_EFFECT.getKey(), TS_DIVINE_DOGS_EFFECT.getKey(),
                TS_NUE_EFFECT.getKey(), TS_RABBIT_ESCAPE_EFFECT.getKey(),
                TS_ROUND_DEER_EFFECT.getKey(), TS_MAHORAGA_EFFECT.getKey());
    }
}
