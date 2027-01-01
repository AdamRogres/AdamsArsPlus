package adamsmods.adamsarsplus.datagen;

import adamsmods.adamsarsplus.AdamsArsPlus;
import com.hollingsworth.arsnouveau.ArsNouveau;
import com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

import static adamsmods.adamsarsplus.AdamsArsPlus.MODID;
import static adamsmods.adamsarsplus.registry.ModItems.*;
import static com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry.MANIPULATION_ESSENCE;

public class AdamsItemTagsProvider extends IntrinsicHolderTagsProvider<Item> {

    public static final TagKey<Item> MAGIC_HOOD = ItemTags.create(ArsNouveau.prefix("hood"));
    public static final TagKey<Item> MAGIC_ROBE = ItemTags.create(ArsNouveau.prefix("robe"));
    public static final TagKey<Item> MAGIC_LEG  = ItemTags.create(ArsNouveau.prefix("legs"));
    public static final TagKey<Item> MAGIC_BOOT = ItemTags.create(ArsNouveau.prefix("boot"));

    public static final TagKey<Item> MAGE_HOOD_A = ItemTags.create(AdamsArsPlus.prefix("hood_a"));
    public static final TagKey<Item> MAGE_HOOD_B = ItemTags.create(AdamsArsPlus.prefix("hood_b"));
    public static final TagKey<Item> MAGE_ROBE_A = ItemTags.create(AdamsArsPlus.prefix("robe_a"));
    public static final TagKey<Item> MAGE_ROBE_B = ItemTags.create(AdamsArsPlus.prefix("robe_b"));
    public static final TagKey<Item> MAGE_LEG_A  = ItemTags.create(AdamsArsPlus.prefix("legs_a"));
    public static final TagKey<Item> MAGE_LEG_B  = ItemTags.create(AdamsArsPlus.prefix("legs_b"));
    public static final TagKey<Item> MAGE_BOOT_A = ItemTags.create(AdamsArsPlus.prefix("boot_a"));
    public static final TagKey<Item> MAGE_BOOT_B = ItemTags.create(AdamsArsPlus.prefix("boot_b"));

    public static final TagKey<Item> MAGE_RITUAL = ItemTags.create(AdamsArsPlus.prefix("mage_r"));
    public static final TagKey<Item> TS_RITUAL = ItemTags.create(AdamsArsPlus.prefix("ts_r"));

    public static final TagKey<Item> ELEMENTAL_A = ItemTags.create(AdamsArsPlus.prefix("ele_a"));
    public static final TagKey<Item> ELEMENTAL_B = ItemTags.create(AdamsArsPlus.prefix("ele_b"));


    public AdamsItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> future, ExistingFileHelper helper) {
        super(output, Registries.ITEM, future, (item) -> item.builtInRegistryHolder().key(), MODID, helper);
    }

    @Override
    protected void addTags(HolderLookup.@NotNull Provider provider) {
        this.tag(ItemTags.BOOKSHELF_BOOKS).add(KING_SPELL_BOOK.get(), EMPEROR_SPELL_BOOK.get(), GOD_SPELL_BOOK.get());
        this.tag(ItemTags.LECTERN_BOOKS).add(KING_SPELL_BOOK.get(), EMPEROR_SPELL_BOOK.get(), GOD_SPELL_BOOK.get());

        this.tag(Tags.Items.ARMORS).add(
                CADE_BOOTS.get(), CADE_BOOTS_A.get(), CADE_LEGGINGS.get(), CADE_LEGGINGS_A.get(), CADE_ROBES.get(), CADE_ROBES_A.get(), CADE_HOOD.get(), CADE_HOOD_A.get(),
                RYAN_BOOTS.get(), RYAN_BOOTS_A.get(), RYAN_LEGGINGS.get(), RYAN_LEGGINGS_A.get(), RYAN_ROBES.get(), RYAN_ROBES_A.get(), RYAN_HOOD.get(), RYAN_HOOD_A.get(),
                NICK_BOOTS.get(), NICK_BOOTS_A.get(), NICK_LEGGINGS.get(), NICK_LEGGINGS_A.get(), NICK_ROBES.get(), NICK_ROBES_A.get(), NICK_HOOD.get(), NICK_HOOD_A.get(),
                CAMR_BOOTS.get(), CAMR_BOOTS_A.get(), CAMR_LEGGINGS.get(), CAMR_LEGGINGS_A.get(), CAMR_ROBES.get(), CAMR_ROBES_A.get(), CAMR_HOOD.get(), CAMR_HOOD_A.get(),
                MATT_BOOTS.get(), MATT_BOOTS_A.get(), MATT_LEGGINGS.get(), MATT_LEGGINGS_A.get(), MATT_ROBES.get(), MATT_ROBES_A.get(), MATT_HOOD.get(), MATT_HOOD_A.get(),
                ADAM_BOOTS.get(), ADAM_BOOTS_A.get(), ADAM_LEGGINGS.get(), ADAM_LEGGINGS_A.get(), ADAM_ROBES.get(), ADAM_ROBES_A.get(), ADAM_HOOD.get(), ADAM_HOOD_A.get()
        );
        this.tag(ItemTags.FOOT_ARMOR).add(
                CADE_BOOTS.get(), CADE_BOOTS_A.get(),
                RYAN_BOOTS.get(), RYAN_BOOTS_A.get(),
                NICK_BOOTS.get(), NICK_BOOTS_A.get(),
                CAMR_BOOTS.get(), CAMR_BOOTS_A.get(),
                MATT_BOOTS.get(), MATT_BOOTS_A.get(),
                ADAM_BOOTS.get(), ADAM_BOOTS_A.get()
        );
        this.tag(ItemTags.LEG_ARMOR).add(
                CADE_LEGGINGS.get(), CADE_LEGGINGS_A.get(),
                RYAN_LEGGINGS.get(), RYAN_LEGGINGS_A.get(),
                NICK_LEGGINGS.get(), NICK_LEGGINGS_A.get(),
                CAMR_LEGGINGS.get(), CAMR_LEGGINGS_A.get(),
                MATT_LEGGINGS.get(), MATT_LEGGINGS_A.get(),
                ADAM_LEGGINGS.get(), ADAM_LEGGINGS_A.get()
        );
        this.tag(ItemTags.CHEST_ARMOR).add(
                CADE_ROBES.get(), CADE_ROBES_A.get(),
                RYAN_ROBES.get(), RYAN_ROBES_A.get(),
                NICK_ROBES.get(), NICK_ROBES_A.get(),
                CAMR_ROBES.get(), CAMR_ROBES_A.get(),
                MATT_ROBES.get(), MATT_ROBES_A.get(),
                ADAM_ROBES.get(), ADAM_ROBES_A.get()
        );
        this.tag(ItemTags.HEAD_ARMOR).add(
                CADE_HOOD.get(), CADE_HOOD_A.get(),
                RYAN_HOOD.get(), RYAN_HOOD_A.get(),
                NICK_HOOD.get(), NICK_HOOD_A.get(),
                CAMR_HOOD.get(), CAMR_HOOD_A.get(),
                MATT_HOOD.get(), MATT_HOOD_A.get(),
                ADAM_HOOD.get(), ADAM_HOOD_A.get()
        );

                // Adam's tags
        tag(MAGIC_HOOD).add(ItemsRegistry.BATTLEMAGE_HOOD.get(), ItemsRegistry.ARCANIST_HOOD.get(), ItemsRegistry.SORCERER_HOOD.get());
        tag(MAGIC_ROBE).add(ItemsRegistry.BATTLEMAGE_ROBES.get(), ItemsRegistry.ARCANIST_ROBES.get(), ItemsRegistry.SORCERER_ROBES.get());
        tag(MAGIC_LEG).add(ItemsRegistry.BATTLEMAGE_LEGGINGS.get(), ItemsRegistry.ARCANIST_LEGGINGS.get(), ItemsRegistry.SORCERER_LEGGINGS.get());
        tag(MAGIC_BOOT).add(ItemsRegistry.BATTLEMAGE_BOOTS.get(), ItemsRegistry.ARCANIST_BOOTS.get(), ItemsRegistry.SORCERER_BOOTS.get());

        tag(MAGE_HOOD_A).add(RYAN_HOOD_A.get(),CADE_HOOD_A.get(),NICK_HOOD_A.get());
        tag(MAGE_HOOD_B).add(CAMR_HOOD_A.get(),MATT_HOOD_A.get());

        tag(MAGE_ROBE_A).add(RYAN_ROBES_A.get(),CADE_ROBES_A.get(),NICK_ROBES_A.get());
        tag(MAGE_ROBE_B).add(CAMR_ROBES_A.get(),MATT_ROBES_A.get());

        tag(MAGE_LEG_A).add(RYAN_LEGGINGS_A.get(),CADE_LEGGINGS_A.get(),NICK_LEGGINGS_A.get());
        tag(MAGE_LEG_B).add(CAMR_LEGGINGS_A.get(),MATT_LEGGINGS_A.get());

        tag(MAGE_BOOT_A).add(RYAN_BOOTS_A.get(),CADE_BOOTS_A.get(),NICK_BOOTS_A.get());
        tag(MAGE_BOOT_B).add(CAMR_BOOTS_A.get(),MATT_BOOTS_A.get());

        tag(MAGE_RITUAL).add(EYE_OF_FLAME.get(), EYE_OF_FROST.get(), EYE_OF_EARTH.get(), EYE_OF_LIGHTNING.get(), EYE_OF_HOLY.get(), EYE_OF_VOID.get(), MANIPULATION_ESSENCE.get());
        tag(TS_RITUAL).add(MANA_DIAMOND.get());
        tag(ELEMENTAL_A).add(FROST_SOUL.get(), FLAME_SOUL.get(), EARTH_SOUL.get());
        tag(ELEMENTAL_B).add(HERO_SOUL.get(), LIGHTNING_SOUL.get());
    }

    @Override
    public @NotNull String getName() {
        return "ArsPlus Item Tags";
    }

}
