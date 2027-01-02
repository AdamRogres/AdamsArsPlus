package adamsmods.adamsarsplus.datagen;

import adamsmods.adamsarsplus.AdamsArsPlus;
import com.hollingsworth.arsnouveau.api.registry.GlyphRegistry;
import com.hollingsworth.arsnouveau.api.registry.PerkRegistry;
import com.hollingsworth.arsnouveau.api.registry.RitualRegistry;
import com.hollingsworth.arsnouveau.api.spell.AbstractAugment;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.common.items.Glyph;
import com.hollingsworth.arsnouveau.common.items.PerkItem;
import com.hollingsworth.arsnouveau.common.items.RitualTablet;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.data.LanguageProvider;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class AdamLangProvider extends LanguageProvider {
// quick addition reference add("","");
    public AdamLangProvider(PackOutput output, String modid, String locale) {
        super(output, modid, locale);
    }

    @Override
    protected void addTranslations() {
        add("adamsarsplus.spirit.mana", "Created %s of %s copies. Each copy requires %s mana.");
        add("adamsarsplus.spirit.slot", "Extract needs a column from 1 to 9 and a row from 1 to 3.");
        add("adamsarsplus.spirit.invalid", "This creature cannot be contained or deployed.");
        add("adamsarsplus.spirit.health", "Reduce this creature to %s HP or less to capture it.");
        add("adamsarsplus.spirit.empty", "An empty Containment Jar is required.");
        add("adamsarsplus.spirit.filled", "Select a Containment Jar holding a creature.");
        add("adamsarsplus.spirit.space", "The spirit could not be deployed here.");
        add("adamsarsplus.spirit.missing", "Recalled %s. Missing %s empty Containment Jar(s). Remaining spirits are still deployed.");
        add("adamsarsplus.spirit.returned", "Spirits recalled: %s");
        add("ars_nouveau.glyph_name.glyph_effectcursedspiritmanipulation", "Cursed Spirit Manipulation");
        add("ars_nouveau.glyph_desc.glyph_effectcursedspiritmanipulation", "Capture a weakened creature in an empty Containment Jar. Cast on a block with a filled jar in hand to deploy an ally and recover the empty jar. Cast on yourself to recall spirits, using one empty jar each. Spirits keep their health and die permanently.");
        add("ars_nouveau.glyph_name.glyph_effectidledeathgamble", "Idle Death Gamble");
        add("ars_nouveau.glyph_desc.glyph_effectidledeathgamble", "Place before another effect. Costlier final effects and their augments lower your odds. Win to repeat only the final effect for free every second for ten seconds. A winning final Heal costs no hunger. Lose to cancel the remaining spell, drain your mana and suffer ten seconds of Mana Exhaustion.");
        add("enchantment.adamsarsplus.heavenly_extinguishment", "Heavenly Extinguishment");
        add("effect.adamsarsplus.projection_stun", "Projection Stun");
        add("ars_nouveau.glyph_name.glyph_effectprojectionsorcery", "Projection Sorcery");
        add("ars_nouveau.glyph_desc.glyph_effectprojectionsorcery", "Plot a dash to a block or steer with Self. Hold attack to record strikes and crouch to stack frames in place. Exit with momentum. Obstacles and knockback stun you for one second. Cast on an enemy to stun it.");
        add("adamsarsplus.eye.busy", "Too many eyes are searching. Try again shortly.");
        add("adamsarsplus.eye.missing", "No structure found nearby.");
        add("adamsarsplus.eye.searching", "Seeking a soul... Keep the eye in hand.");
        for (RitualTablet i : RitualRegistry.getRitualItemMap().values()) {
            if (i.ritual.getRegistryName().getNamespace().equals(AdamsArsPlus.MODID)) {
                add("adamsarsplus.ritual_desc." + i.ritual.getRegistryName().getPath(), i.ritual.getLangDescription());
                add("item.adamsarsplus." + i.ritual.getRegistryName().getPath(), i.ritual.getLangName());
            }
        }
        for (PerkItem i : PerkRegistry.getPerkItemMap().values()) {
            if (i.perk.getRegistryName().getNamespace().equals(AdamsArsPlus.MODID) && !i.perk.getRegistryName().getPath().equals("blank_thread")) {
                add("adamsarsplus.perk_desc." + i.perk.getRegistryName().getPath(), i.perk.getLangDescription());
                add("item.adamsarsplus." + i.perk.getRegistryName().getPath(), i.perk.getLangName());
            }
        }

        add("adamsarsplus.thread_of", "Thread of %s"); // very important, remember ars additions threads before the latest update? thats what i fixed  =Mojo

        for (Supplier<Glyph> supplier : GlyphRegistry.getGlyphItemMap().values()) {
            Glyph glyph = supplier.get();
            AbstractSpellPart spellPart = glyph.spellPart;
            ResourceLocation registryName = glyph.spellPart.getRegistryName();
            if (registryName.getNamespace().equals(AdamsArsPlus.MODID)) {
                add("adamsarsplus.glyph_desc." + registryName.getPath(), spellPart.getBookDescription());
                add("adamsarsplus.glyph_name." + registryName.getPath(), spellPart.getName());

                Map<AbstractAugment, String> augmentDescriptions = new HashMap<>();
                spellPart.addAugmentDescriptions(augmentDescriptions);

                for (AbstractAugment augment : augmentDescriptions.keySet()) {
                    add("ars_nouveau.augment_desc." + registryName.getPath() + "_" + augment.getRegistryName().getPath(), augmentDescriptions.get(augment));
                }
            }
        }
        add("_commenteffect", "text for the effect group.");
        add("itemGroup.adamsarsplus", "Ars Plus");
        add("item.adamsarsplus.debug", "Ars Plus");
        add("item.adamsarsplus.mana_diamond", "Mana Diamond");
        add("item.adamsarsplus.royal_binding", "Royal Binding");
        add("item.adamsarsplus.imperial_binding", "Imperial Binding");
        add("item.adamsarsplus.divine_binding", "Divine Binding");
        add("item.adamsarsplus.mage_cloth", "Mage Cloth");
        add("item.adamsarsplus.flame_soul", "Flame Soul");
        add("item.adamsarsplus.frost_soul", "Frost Soul");
        add("item.adamsarsplus.earth_soul", "Earth Soul");
        add("item.adamsarsplus.lightning_soul", "Lightning Soul");
        add("item.adamsarsplus.hero_soul", "Holy Soul");
        add("item.adamsarsplus.advanced_clockwork", "Advanced Clockwork");
        add("item.adamsarsplus.elemental_soul", "Elemental Soul");
        add("item.adamsarsplus.true_elemental_soul", "Awakened Elemental Soul");
        add("item.adamsarsplus.void_soul", "Void Soul");
        add("item.adamsarsplus.enchanters_stopwatch", "Enchanter's Stopwatch");
        add("adamsarsplus.book.glyph_slots", "Glyph slots: %s");
        add("item.adamsarsplus.king_spell_book", "King Spellbook");
        add("item.adamsarsplus.emperor_spell_book", "Emperor Spellbook");
        add("item.adamsarsplus.god_spell_book", "God Spellbook");
        add("item.adamsarsplus.mage_tome", "Mage Tome");
        add("item.adamsarsplus.heavenly_restriction", "Heavenly Restriction");
        add("adamsarsplus.restriction.cost", "Sacrifice all mana to evade direct domain targeting.");
        add("adamsarsplus.restriction.stats", "+1 attack damage, armor and warding per %s mana.");
        add("adamsarsplus.restriction.fall", "Fall damage reduced by 25% per 250 mana. Immune at 1,000.");
        add("adamsarsplus.restriction.tools", "At 1,200 mana, Enchanter's tools cast for free up to half your sacrifice.");
        add("adamsarsplus.restriction.cooldown", "Shared tool cooldown of 1 second per 50 mana.");
        add("adamsarsplus.restriction.moves", "Double jump at %s mana. Double-tap to dash at %s.");
        add("ars_nouveau.page.heavenly_restriction", "Wear in a spell focus slot to trade all mana for speed, jumping power, attack damage, armor and warding. Earthen Heart counts toward the sacrifice. Domains cannot target you directly. With enough mana sacrificed, press jump again in midair or double-tap a direction to dash. Fall damage reduced by 25% per 250 mana. Immune at 1,000. At 1,200 mana, Enchanter's tools cast for free up to half your sacrifice. Shared tool cooldown of 1 second per 50 mana.");
        add("item.adamsarsplus.generals_wheel", "General's Wheel");
        add("item.adamsarsplus.eye_of_flame", "Eye Of Flame");
        add("item.adamsarsplus.eye_of_frost", "Eye Of Frost");
        add("item.adamsarsplus.eye_of_earth", "Eye Of Earth");
        add("item.adamsarsplus.eye_of_lightning", "Eye Of Lightning");
        add("item.adamsarsplus.eye_of_holy", "Eye Of Holy");
        add("item.adamsarsplus.eye_of_void", "Eye Of Void");
        add("block.adamsarsplus.domain_shell_block", "Domain Shell");
        add("block.adamsarsplus.auto_turret_block", "Auto Spell Turret");
        add("adamsarsplus.turret.tooltip", "Automatically aims and fires at entities it can see within range while source is provided. Can be configured to target different entity types.");
        add("block.adamsarsplus.fire_soul_brick_block", "Fire Soul Bricks");
        add("block.adamsarsplus.fire_soul_brick_slab", "Fire Soul Brick Slab");
        add("block.adamsarsplus.fire_soul_brick_stair", "Fire Soul Brick Stairs");
        add("block.adamsarsplus.frost_soul_brick_block", "Frost Soul Bricks");
        add("block.adamsarsplus.frost_soul_brick_slab", "Frost Soul Brick Slab");
        add("block.adamsarsplus.frost_soul_brick_stair", "Frost Soul Brick Stairs");
        add("block.adamsarsplus.earth_soul_brick_block", "Earth Soul Bricks");
        add("block.adamsarsplus.earth_soul_brick_slab", "Earth Soul Brick Slab");
        add("block.adamsarsplus.earth_soul_brick_stair", "Earth Soul Brick Stairs");
        add("block.adamsarsplus.lightning_soul_brick_block", "Lightning Soul Bricks");
        add("block.adamsarsplus.lightning_soul_brick_slab", "Lightning Soul Brick Slab");
        add("block.adamsarsplus.lightning_soul_brick_stair", "Lightning Soul Brick Stairs");
        add("block.adamsarsplus.holy_soul_brick_block", "Holy Soul Bricks");
        add("block.adamsarsplus.holy_soul_brick_slab", "Holy Soul Brick Slab");
        add("block.adamsarsplus.holy_soul_brick_stair", "Holy Soul Brick Stairs");
        add("block.adamsarsplus.void_soul_brick_block", "Void Soul Bricks");
        add("block.adamsarsplus.void_soul_brick_slab", "Void Soul Brick Slab");
        add("block.adamsarsplus.void_soul_brick_stair", "Void Soul Brick Stairs");
        add("effect.adamsarsplus.limitless", "Limitless");
        add("effect.adamsarsplus.domain_burnout", "Domain Burnout");
        add("effect.adamsarsplus.mana_exhaust", "Mana Exhaustion");
        add("effect.adamsarsplus.simple_domain", "Simple Domain");
        add("effect.adamsarsplus.eruption", "Eruption");
        add("effect.adamsarsplus.soul_rime", "Soul Rime");
        add("effect.adamsarsplus.fracture", "Fracture");
        add("effect.adamsarsplus.six_eyes", "Six Eyes");
        add("effect.adamsarsplus.mana_health", "Immortal Shield");
        add("effect.adamsarsplus.cloud_steps", "Cloud Steps");
        add("effect.adamsarsplus.ice_burst", "Iceburst Frost");
        add("effect.adamsarsplus.ten_shadows", "Ten Shadows Summon");
        add("effect.adamsarsplus.disruption", "Disruption");
        add("effect.adamsarsplus.leap_fatigue", "Leap Fatigue");
        add("effect.adamsarsplus.flame_deity_aura", "Flame Deity Aura");
        add("effect.adamsarsplus.marked_for_cremation", "Marked For Cremation");
        add("effect.adamsarsplus.walking_blizzard", "Walking Blizzard");
        add("effect.adamsarsplus.earthen_heart", "Earthen Heart");
        add("effect.adamsarsplus.lightning_steps", "Lightning Steps");
        add("effect.adamsarsplus.holy_legion", "Holy Legion");
        add("effect.adamsarsplus.abyssal_domination", "Abyssal Domination");
        add("effect.adamsarsplus.ten_shadows_divine_dogs", "Ten Shadows: Divine Dogs");
        add("effect.adamsarsplus.ten_shadows_nue", "Ten Shadows: Nue");
        add("effect.adamsarsplus.ten_shadows_rabbit_escape", "Ten Shadows: Rabbit Escape");
        add("effect.adamsarsplus.ten_shadows_round_deer", "Ten Shadows: Round Deer");
        add("effect.adamsarsplus.ten_shadows_mahoraga", "Ten Shadows: Mahoraga");
        add("entity.adamsarsplus.ryan", "Ryan: Flame Archmage");
        add("entity.adamsarsplus.cade", "Cade: Frost Archmage");
        add("entity.adamsarsplus.nick", "Nick: Earth Archmage");
        add("entity.adamsarsplus.cam", "Cameron: Lightning Archmage");
        add("entity.adamsarsplus.matt", "Matthew: Holy Archmage");
        add("entity.adamsarsplus.josh", "Josh: Manipulation... mage?");
        add("entity.adamsarsplus.adam", "Adam: Void Archmage");
        add("entity.adamsarsplus.mage", "Mysterious Mage");
        add("entity.adamsarsplus.flame_mage", "Flame Soul Mage");
        add("entity.adamsarsplus.frost_mage", "Frost Soul Mage");
        add("entity.adamsarsplus.earth_mage", "Earth Soul Mage");
        add("entity.adamsarsplus.lightning_mage", "Lightning Soul Mage");
        add("entity.adamsarsplus.holy_mage", "Holy Soul Mage");
        add("entity.adamsarsplus.void_mage", "Void Soul Mage");
        add("entity.adamsarsplus.mage_knight", "Mage Knight");
        add("entity.adamsarsplus.flame_mage_knight", "Flame Soul Mage Knight");
        add("entity.adamsarsplus.frost_mage_knight", "Frost Soul Mage Knight");
        add("entity.adamsarsplus.earth_mage_knight", "Earth Soul Mage Knight");
        add("entity.adamsarsplus.lightning_mage_knight", "Lightning Soul Mage Knight");
        add("entity.adamsarsplus.holy_mage_knight", "Holy Soul Mage Knight");
        add("entity.adamsarsplus.void_mage_knight", "Void Soul Mage Knight");
        add("entity.adamsarsplus.divine_dog", "Divine Dog");
        add("entity.adamsarsplus.nue", "Nue");
        add("entity.adamsarsplus.rabbit_escape", "Rabbit Escape");
        add("entity.adamsarsplus.round_deer", "Round Deer");
        add("entity.adamsarsplus.mahoraga", "Mahoraga");
        add("item.adamsarsplus.cade_boots", "Frost Boots");
        add("item.adamsarsplus.cade_leggings", "Frost Leggings");
        add("item.adamsarsplus.cade_robes", "Frost Chestplate");
        add("item.adamsarsplus.cade_hood", "Frost Helmet");
        add("item.adamsarsplus.ryan_boots", "Flame Boots");
        add("item.adamsarsplus.ryan_leggings", "Flame Leggings");
        add("item.adamsarsplus.ryan_robes", "Flame Chestplate");
        add("item.adamsarsplus.ryan_hood", "Flame Helmet");
        add("item.adamsarsplus.nick_boots", "Earth Boots");
        add("item.adamsarsplus.nick_leggings", "Earth Leggings");
        add("item.adamsarsplus.nick_robes", "Earth Chestplate");
        add("item.adamsarsplus.nick_hood", "Earth Helmet");
        add("item.adamsarsplus.camr_boots", "Lightning Boots");
        add("item.adamsarsplus.camr_leggings", "Lightning Leggings");
        add("item.adamsarsplus.camr_robes", "Lightning Chestplate");
        add("item.adamsarsplus.camr_hood", "Lightning Helmet");
        add("item.adamsarsplus.matt_boots", "Holy Boots");
        add("item.adamsarsplus.matt_leggings", "Holy Leggings");
        add("item.adamsarsplus.matt_robes", "Holy Chestplate");
        add("item.adamsarsplus.matt_hood", "Holy Helmet");
        add("item.adamsarsplus.adam_boots", "Void Archmage Boots");
        add("item.adamsarsplus.adam_leggings", "Void Archmage Leggings");
        add("item.adamsarsplus.adam_robes", "Void Archmage Chestplate");
        add("item.adamsarsplus.adam_hood", "Void Archmage Helmet");
        add("item.adamsarsplus.cade_boots_a", "Awakened Frost Boots");
        add("item.adamsarsplus.cade_leggings_a", "Awakened Frost Leggings");
        add("item.adamsarsplus.cade_robes_a", "Awakened Frost Chestplate");
        add("item.adamsarsplus.cade_hood_a", "Awakened Frost Helmet");
        add("item.adamsarsplus.ryan_boots_a", "Awakened Flame Boots");
        add("item.adamsarsplus.ryan_leggings_a", "Awakened Flame Leggings");
        add("item.adamsarsplus.ryan_robes_a", "Awakened Flame Chestplate");
        add("item.adamsarsplus.ryan_hood_a", "Awakened Flame Helmet");
        add("item.adamsarsplus.nick_boots_a", "Awakened Earth Boots");
        add("item.adamsarsplus.nick_leggings_a", "Awakened Earth Leggings");
        add("item.adamsarsplus.nick_robes_a", "Awakened Earth Chestplate");
        add("item.adamsarsplus.nick_hood_a", "Awakened Earth Helmet");
        add("item.adamsarsplus.camr_boots_a", "Awakened Lightning Boots");
        add("item.adamsarsplus.camr_leggings_a", "Awakened Lightning Leggings");
        add("item.adamsarsplus.camr_robes_a", "Awakened Lightning Chestplate");
        add("item.adamsarsplus.camr_hood_a", "Awakened Lightning Helmet");
        add("item.adamsarsplus.matt_boots_a", "Awakened Holy Boots");
        add("item.adamsarsplus.matt_leggings_a", "Awakened Holy Leggings");
        add("item.adamsarsplus.matt_robes_a", "Awakened Holy Chestplate");
        add("item.adamsarsplus.matt_hood_a", "Awakened Holy Helmet");
        add("item.adamsarsplus.adam_boots_a", "Awakened Void Archmage Boots");
        add("item.adamsarsplus.adam_leggings_a", "Awakened Void Archmage Leggings");
        add("item.adamsarsplus.adam_robes_a", "Awakened Void Archmage Chestplate");
        add("item.adamsarsplus.adam_hood_a", "Awakened Void Archmage Helmet");
        add("adamsarsplus.armor_set.shift_info", "Armor Set Bonus (Shift)");
        add("adamsarsplus.armor_set.ryan_armor", "Flame Deity Aura");
        add("adamsarsplus.armor_set.ryan_armor.desc", "Creates an aura around you that marks the living for cremation allowing you to bypass fire immunity.");
        add("adamsarsplus.armor_set.cade_armor", "Walking Blizzard");
        add("adamsarsplus.armor_set.cade_armor.desc", "Allows you to evade an attack in a burst of snow before this ability goes on cooldown.");
        add("adamsarsplus.armor_set.nick_armor", "Earthen Heart");
        add("adamsarsplus.armor_set.nick_armor.desc", "Converts half of your mana pool into health. 12 mana converts to 1 health.");
        add("adamsarsplus.armor_set.cam_armor", "Lightning Steps");
        add("adamsarsplus.armor_set.cam_armor.desc", "Allows you to use leap multiple times before triggering leap fatigue.");
        add("adamsarsplus.armor_set.matt_armor", "Holy Legion");
        add("adamsarsplus.armor_set.matt_armor.desc", "Summons forth a divine blade to cut down your foes.");
        add("adamsarsplus.armor_set.adam_armor", "Abyssal Domination");
        add("adamsarsplus.armor_set.adam_armor.desc", "Your melee strikes corrupt targets with Disruption, which forcibly prevents beneficial effects.");
        add("adamsarsplus.tenshadows.rankinvalid", "You have not yet tamed this shikigami.");
        add("adamsarsplus.tenshadows.nue_tamed", "You have now tamed: Nue");
        add("adamsarsplus.tenshadows.rabbit_tamed", "You have now tamed: Rabbit Escape");
        add("adamsarsplus.tenshadows.deer_tamed", "You have now tamed: Round Deer");
        add("adamsarsplus.tenshadows.maho_tamed", "You have now tamed: Mahoraga");
        add("adamsarsplus.tenshadows.tame_failed", "Failed to tame. You must first tame the proceeding shikigami");
        add("adamsarsplus.tenshadows.tame_interfere", "Failed to tame. You must tame the shikigami without external help");
        add("adamsarsplus.command.rankchange", "Ten Shadows rank changed to: ");
        add("adamsarsplus.magesummon.nostructure", "Archmagi can only be summoned at their place of final rest.");
        add("adamsarsplus.magesummon.nostructuredim", "Cannot find Archmagi structure in this dimension.");
        add("ars_nouveau.page.adamsarsplus_tweaks", "Ars Plus");
        add("adamsarsplus.page.adamsarsplus_tweaks", "To begin the content of Ars Plus you'll want to hunt the Mysterious Mages that have appeared across your world and obtain their Mage Cloth. Once you're ready, craft a ritual of Mage Summoning to challenge the strongest of mages within their structures and obtain their magecraft.");
        add("adamsarsplus.page.adamsarsplus_tweaks_2", "If you'd like to submit a custom Mysterious Mage of your own, message @th3S3nate on the Ars Nouveau discord under the Ars Plus channel :)");
        add("adamsarsplus.page.elemental_soul", "The culmination of the three elements that formed the material plane. With the basic elements of creation under your control you've gained all you need to take your magecraft to the next tier.");
        add("adamsarsplus.page.true_elemental_soul", "The culmination of the elements that form heaven and earth. With the power of the heavens under your control you've reached the apex of what should be possible with magic... but whispers from the void speak of power beyond comprehension.");
        add("adamsarsplus.page.mage_cloth", "A magically weaved cloth dropped by Mages and Mage Knights. This cloth can be used in rituals to summon mages and archmages or to repair Mage Tomes. Mages can be found rarely in dark places in the overworld or within the final resting place of a great mage.");
        add("adamsarsplus.page.flame_soul", "A soul that was dedicated to the study of flame magecraft in it's life. Dropped by the Archmage of Flame who can be summoned within an Infernal Prison.");
        add("adamsarsplus.page.frost_soul", "A soul that was dedicated to the study of frost magecraft in it's life. Dropped by the Archmage of Frost who can be summoned within a Frozen Library.");
        add("adamsarsplus.page.earth_soul", "A soul that was dedicated to the study of earth magecraft in it's life. Dropped by the Archmage of Earth who can be summoned within an Overgrown Barracks.");
        add("adamsarsplus.page.lightning_soul", "A soul that was dedicated to the study of air magecraft in it's life. Dropped by the Archmage of Lightning who can be summoned within a Nimbostratic Ruins.");
        add("adamsarsplus.page.hero_soul", "A soul that was dedicated to the study of holy magecraft in it's life. Dropped by the Archmage of Holy who can be summoned within a Holy Mausoleum.");
        add("adamsarsplus.page.void_soul", "A soul that was dedicated to the study of void magecraft in it's life. Dropped by the Archmage of Void who can be summoned within a Void Fortress.");
        add("adamsarsplus.page.eye_of_flame", "A Eye that seeks out the nearest place of dense Flame magic. Leads you to the closest Infernal Prison on your dimension.");
        add("adamsarsplus.page.eye_of_frost", "A Eye that seeks out the nearest place of dense Frost magic. Leads you to the closest Frozen Library on your dimension.");
        add("adamsarsplus.page.eye_of_earth", "A Eye that seeks out the nearest place of dense Earth magic. Leads you to the closest Overgrown Barracks on your dimension.");
        add("adamsarsplus.page.eye_of_lightning", "A Eye that seeks out the nearest place of dense Lightning magic. Leads you to the closest Nimbostratic Ruins on your dimension.");
        add("adamsarsplus.page.eye_of_holy", "A Eye that seeks out the nearest place of dense Holy magic. Leads you to the closest Holy Mausoleum on your dimension.");
        add("adamsarsplus.page.eye_of_void", "A Eye that seeks out the nearest place of dense Void magic. Leads you to the closest Void Fortress on your dimension.");
        add("adamsarsplus.page.enchanters_stopwatch", "A charm that repeatedly casts spells on a defined interval. The spell can be set using a scribes table. Holding the charm and using it in the main/offhand can increase/decrease the casting interval.");
        add("adamsarsplus.page.generals_wheel", "A charm that causes summoning sickness to be removed at a faster rate. The rate of reduction is increased by how many of the ten shadows are under the wearers control. At max this charm provides a 50 percent reduction in summoning sickness duration.");
        add("adamsarsplus.page.auto_turret_block", "A spell turret that automatically targets entities within it's range. Clicking the turret while shifting allows you to change the type of targeted entities. The ancient knowledge of how to craft these turrets has been lost to time and they can only be found within the resting places of the archmagi.");
        add("adamsarsplus.page.mage_tome", "A Tome with limited uses that allows you to cast the spell inscribed upon it. This may sometimes drop from a Mage Knight with the spell they know inscribed upon it. Using mage cloth may repair the tome.");
        add("adamsarsplus.page.ryan_hood", "Taking your Tier 3 mage armor you've discovered how to augment it with the elemental flame souls you've obtained to push your magecraft to an elite level.");
        add("adamsarsplus.page.ryan_hood_a", "Using the culmination of the elements composing the material plane you've discovered how to awaken the latent potential within your flame armor and upgrade it to Tier 4.");
        add("adamsarsplus.page.cade_hood", "Taking your Tier 3 mage armor you've discovered how to augment it with the elemental frost souls you've obtained to push your magecraft to an elite level.");
        add("adamsarsplus.page.cade_hood_a", "Using the culmination of the elements composing the material plane you've discovered how to awaken the latent potential within your frost armor and upgrade it to Tier 4.");
        add("adamsarsplus.page.nick_hood", "Taking your Tier 3 mage armor you've discovered how to augment it with the elemental earth souls you've obtained to push your magecraft to an elite level.");
        add("adamsarsplus.page.nick_hood_a", "Using the culmination of the elements composing the material plane you've discovered how to awaken the latent potential within your earth armor and upgrade it to Tier 4.");
        add("adamsarsplus.page.camr_hood", "Taking your Elemental mage armor you've discovered how to augment it with the elemental lightning souls you've obtained to push your magecraft to an ascendant level.");
        add("adamsarsplus.page.camr_hood_a", "Using the culmination of the elements composing the heavenly and material plane you've discovered how to awaken the latent potential within your lightning armor and upgrade it to Tier 5.");
        add("adamsarsplus.page.matt_hood", "Taking your Elemental mage armor you've discovered how to augment it with the elemental ancient souls you've obtained to push your magecraft to an ascendant level.");
        add("adamsarsplus.page.matt_hood_a", "Using the culmination of the elements composing the heavenly and material plane you've discovered how to awaken the latent potential within your hero armor and upgrade it to Tier 5.");
        add("adamsarsplus.page.adam_hood", "Taking your Ascendant mage armor you've discovered how to augment it with the elemental void souls you've obtained to push your magecraft to a level beyond what should be possible.");
        add("adamsarsplus.page.adam_hood_a", "Using the elements of the void plane you've discovered how to awaken the latent potential within your void armor and upgrade it to Tier 6.");
    }
}

