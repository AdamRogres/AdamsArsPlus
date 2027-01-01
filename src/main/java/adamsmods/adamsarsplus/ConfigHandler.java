package adamsmods.adamsarsplus;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.ArrayList;
import java.util.List;

public class ConfigHandler {

    public static final ModConfigSpec SERVER_SPEC;
    public static final ModConfigSpec.IntValue RESTRICTION_STEP, RESTRICTION_JUMP, RESTRICTION_DASH, RESTRICTION_COOLDOWN;
    public static final ModConfigSpec.BooleanValue LIMITLESS_SAFEGUARD;
    public static final ModConfigSpec.IntValue KING_SLOTS, EMPEROR_SLOTS, GOD_SLOTS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Total glyph slots per spell, including the cast method. All books remain Tier 3.").push("spellbooks");
        KING_SLOTS = builder.defineInRange("kingGlyphSlots", 15, 10, 64);
        EMPEROR_SLOTS = builder.defineInRange("emperorGlyphSlots", 20, 10, 64);
        GOD_SLOTS = builder.defineInRange("godGlyphSlots", 25, 10, 64);
        builder.pop();
        builder.push("limitless");
        LIMITLESS_SAFEGUARD = builder.comment("Limit Limitless velocity to 8 blocks per tick and arrow damage to 100.",
                "Set false to allow railguns. Extreme projectile speeds can cause server lag.")
                .define("enableRailgunSafeguard", true);
        builder.pop();
        builder.push("heavenlyRestriction");
        RESTRICTION_STEP = builder.defineInRange("manaPerCombatBonus", 250, 1, 1000000);
        RESTRICTION_JUMP = builder.defineInRange("doubleJumpMana", 500, 0, 1000000);
        RESTRICTION_DASH = builder.defineInRange("dashMana", 800, 0, 1000000);
        RESTRICTION_COOLDOWN = builder.defineInRange("dashCooldownTicks", 20, 1, 1200);
        builder.pop();
        SERVER_SPEC = builder.build();
    }

    public static class Common {

        public static ModConfigSpec.IntValue      MAX_DISCOUNTS;
        public static ModConfigSpec.IntValue      MAX_DOMAIN_ENTITIES;
        public static ModConfigSpec.BooleanValue  DOMAIN_BURNOUT;
        public static ModConfigSpec.BooleanValue  DISCOUNT_BACKLASH;
        public static ModConfigSpec.BooleanValue  COM_MAGES;
        public static ModConfigSpec.BooleanValue  LOCAL_MAGE_POOL;
        public static ModConfigSpec.BooleanValue  MAGES_GRIEF;
        public static ModConfigSpec.BooleanValue  DO_LEAP_FATIGUE;
        public static ModConfigSpec.ConfigValue<List<? extends String>> MAGE_DIMENSION_BLACKLIST;

        public static ModConfigSpec.IntValue      CADE_MAX_MANA;
        public static ModConfigSpec.DoubleValue   CADE_MANA_REGEN;
        public static ModConfigSpec.IntValue      CADE_SPELL_DAMAGE;
        public static ModConfigSpec.IntValue      CADE_WARDING;

        public static ModConfigSpec.IntValue      RYAN_MAX_MANA;
        public static ModConfigSpec.DoubleValue   RYAN_MANA_REGEN;
        public static ModConfigSpec.IntValue      RYAN_SPELL_DAMAGE;
        public static ModConfigSpec.IntValue      RYAN_WARDING;

        public static ModConfigSpec.IntValue      NICK_MAX_MANA;
        public static ModConfigSpec.DoubleValue   NICK_MANA_REGEN;
        public static ModConfigSpec.IntValue      NICK_SPELL_DAMAGE;
        public static ModConfigSpec.IntValue      NICK_WARDING;

        public static ModConfigSpec.IntValue      CAM_MAX_MANA;
        public static ModConfigSpec.DoubleValue   CAM_MANA_REGEN;
        public static ModConfigSpec.IntValue      CAM_SPELL_DAMAGE;
        public static ModConfigSpec.IntValue      CAM_WARDING;

        public static ModConfigSpec.IntValue      MATT_MAX_MANA;
        public static ModConfigSpec.DoubleValue   MATT_MANA_REGEN;
        public static ModConfigSpec.IntValue      MATT_SPELL_DAMAGE;
        public static ModConfigSpec.IntValue      MATT_WARDING;

        public static ModConfigSpec.IntValue      ADAM_MAX_MANA;
        public static ModConfigSpec.DoubleValue   ADAM_MANA_REGEN;
        public static ModConfigSpec.IntValue      ADAM_SPELL_DAMAGE;
        public static ModConfigSpec.IntValue      ADAM_WARDING;

        public static ModConfigSpec.BooleanValue MAGE_SUMMON_STRUCTURE_BYPASS;
        public static ModConfigSpec.IntValue MAGE_SUMMON_BYPASS_EYES;

        public Common(ModConfigSpec.Builder builder) {

            builder.push("Configs for Adams Ars Plus");

            DOMAIN_BURNOUT      = builder.comment("does the domain glyph have a cooldown burnout?").define("doDomainBurnout", true);
            DISCOUNT_BACKLASH   = builder.comment("does the spell efficiency glyph inflict mana exhaustion?").define("doDiscountBacklash", true);
            MAX_DISCOUNTS       = builder.comment("maximum number of times spell efficiency can appear").defineInRange("maxDiscount",5,0,10);
            MAX_DOMAIN_ENTITIES = builder.comment("maximum number of entities a domain can target every spell cast").defineInRange("maxDomainEntities",10,1,100);
            COM_MAGES           = builder.comment("include community spells for the mysterious mage entity?").define("doComMages", true);
            LOCAL_MAGE_POOL     = builder.comment("access pool of possible mage spells from local device (true) or online file (false)?").define("doLocalMagePool", true);
            MAGES_GRIEF         = builder.comment("Allow overworld mages that can mobgrief?").define("doMageGrief", true);
            DO_LEAP_FATIGUE     = builder.comment("Have a cooldown on the leap glyph?").define("doLeapFatigue", false);
            MAGE_DIMENSION_BLACKLIST = builder.comment("Dimensions where mages will not spawn. Ex: [\"minecraft:overworld\", \"undergarden:undergarden\"]. . Run /forge dimensions for a list.").defineList("dimensionBlacklist", new ArrayList<>(), (o) -> true);

            builder.pop();

            builder.push("Mage Summon Ritual");
            MAGE_SUMMON_STRUCTURE_BYPASS = builder.comment("Allow enough matching elemental eyes to bypass the nearby archmage structure requirement.",
                    "When false, the matching structure is always required regardless of eye count.")
                    .define("allowStructureBypass", true);
            MAGE_SUMMON_BYPASS_EYES = builder.comment("Total matching elemental eyes consumed to bypass the structure requirement.",
                    "Applies to Flame, Frost, Earth, Lightning, Holy and Void eyes. Different eye types do not combine.")
                    .defineInRange("structureBypassEyes", 12, 1, Integer.MAX_VALUE);
            builder.pop();
            builder.push("Armor Configs");
            ArmorAttributeConfig.define(builder);

            CADE_MAX_MANA           = builder.comment("Frost Max Mana per tier").defineInRange("cadeMaxMana",40,0,999);
            CADE_MANA_REGEN         = builder.comment("Frost Mana Regen per tier").defineInRange("cadeManaRegen",2.0,0,99);
            CADE_SPELL_DAMAGE       = builder.comment("Frost Spell Damage per tier").defineInRange("cadeSpellDamage",1,0,99);
            CADE_WARDING            = builder.comment("Frost Warding").defineInRange("cadeWarding",0,0,99);

            RYAN_MAX_MANA           = builder.comment("FLAME Max Mana per tier").defineInRange("RYANMaxMana",35,0,999);
            RYAN_MANA_REGEN         = builder.comment("FLAME Mana Regen per tier").defineInRange("RYANManaRegen",1.5,0,99);
            RYAN_SPELL_DAMAGE       = builder.comment("FLAME Spell Damage per tier").defineInRange("RYANSpellDamage",1,0,99);
            RYAN_WARDING            = builder.comment("FLAME Warding").defineInRange("RYANWarding",0,0,99);

            NICK_MAX_MANA           = builder.comment("EARTH Max Mana per tier").defineInRange("NICKMaxMana",30,0,999);
            NICK_MANA_REGEN         = builder.comment("EARTH Mana Regen per tier").defineInRange("NICKManaRegen",1.0,0,99);
            NICK_SPELL_DAMAGE       = builder.comment("EARTH Spell Damage per tier").defineInRange("NICKSpellDamage",1,0,99);
            NICK_WARDING            = builder.comment("EARTH Warding").defineInRange("NICKWarding",0,0,99);

            CAM_MAX_MANA            = builder.comment("LIGHTNING Max Mana per tier").defineInRange("CAMMaxMana",38,0,999);
            CAM_MANA_REGEN          = builder.comment("LIGHTNING Mana Regen per tier").defineInRange("CAMManaRegen",2.5,0,99);
            CAM_SPELL_DAMAGE        = builder.comment("LIGHTNING Spell Damage per tier").defineInRange("CAMSpellDamage",1,0,99);
            CAM_WARDING             = builder.comment("LIGHTNING Warding").defineInRange("CAMWarding",0,0,99);

            MATT_MAX_MANA           = builder.comment("HOLY Max Mana per tier").defineInRange("MATTMaxMana",30,0,999);
            MATT_MANA_REGEN         = builder.comment("HOLY Mana Regen per tier").defineInRange("MATTManaRegen",1.0,0,99);
            MATT_SPELL_DAMAGE       = builder.comment("HOLY Spell Damage per tier").defineInRange("MATTSpellDamage",1,0,99);
            MATT_WARDING            = builder.comment("HOLY Warding").defineInRange("MATTWarding",1,0,99);

            ADAM_MAX_MANA           = builder.comment("VOID Max Mana per tier").defineInRange("ADAMMaxMana",50,0,999);
            ADAM_MANA_REGEN         = builder.comment("VOID Mana Regen per tier").defineInRange("ADAMManaRegen",4.0,0,99);
            ADAM_SPELL_DAMAGE       = builder.comment("VOID Spell Damage per tier").defineInRange("ADAMSpellDamage",1,0,99);
            ADAM_WARDING            = builder.comment("VOID Warding").defineInRange("ADAMWarding",1,0,99);

            builder.pop();

            BossConfig.define(builder);
        }
    }

    public static final Common COMMON;
    public static final ModConfigSpec COMMON_SPEC;

    public static class Client {
        public final ModConfigSpec.BooleanValue godBookGlitch;

        public Client(ModConfigSpec.Builder builder) {
            builder.push("Visual Configs");
            godBookGlitch = builder.comment("Animate brief crimson distortions on the God Spellbook.")
                    .define("godBookGlitch", true);

            builder.pop();
        }
    }

    public static final Client CLIENT;
    public static final ModConfigSpec CLIENT_SPEC;

    public static final Startup STARTUP;
    public static final ModConfigSpec STARTUP_SPEC;

    static {

        final Pair<Common, ModConfigSpec> specPair = new ModConfigSpec.Builder().configure(Common::new);
        COMMON_SPEC = specPair.getRight();
        COMMON = specPair.getLeft();

        final Pair<Client, ModConfigSpec> specClientPair = new ModConfigSpec.Builder().configure(Client::new);
        CLIENT_SPEC = specClientPair.getRight();
        CLIENT = specClientPair.getLeft();

        final Pair<Startup, ModConfigSpec> specStartupPair = new ModConfigSpec.Builder().configure(Startup::new);
        STARTUP_SPEC = specStartupPair.getRight();
        STARTUP = specStartupPair.getLeft();

    }

    public static class Startup {

        public Startup(ModConfigSpec.Builder builder) {


        }
    }

}
