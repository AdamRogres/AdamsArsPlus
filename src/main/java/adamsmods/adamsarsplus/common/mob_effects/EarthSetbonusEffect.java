package adamsmods.adamsarsplus.common.mob_effects;

import adamsmods.adamsarsplus.AdamsArsPlus;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import static adamsmods.adamsarsplus.registry.ModItems.*;
import static adamsmods.adamsarsplus.registry.ModPotions.EARTHEN_HEART_EFFECT;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

import static net.minecraft.world.effect.MobEffects.HEALTH_BOOST;

@EventBusSubscriber(modid = AdamsArsPlus.MODID)
public class EarthSetbonusEffect extends MobEffect {
    // Check once per player, even after all four pieces have been removed.
    @SubscribeEvent
    public static void updateSet(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !player.isAlive()) return;
        var current = player.getEffect(EARTHEN_HEART_EFFECT);
        if (!wearingEarthSet(player)) {
            if (current != null) player.removeEffect(EARTHEN_HEART_EFFECT);
        } else if (current == null || !current.isInfiniteDuration()) {
            // Upgrade old timed effects once. Refreshing them repeatedly resets max health.
            player.addEffect(new MobEffectInstance(EARTHEN_HEART_EFFECT, -1, 0, false, false));
        }
    }

    private static boolean wearingEarthSet(Player player) {
        var head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!head.is(NICK_HOOD.get()) && !head.is(NICK_HOOD_A.get())) return false;
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        var legs = player.getItemBySlot(EquipmentSlot.LEGS);
        var feet = player.getItemBySlot(EquipmentSlot.FEET);
        return (chest.is(NICK_ROBES.get()) || chest.is(NICK_ROBES_A.get()))
                && (legs.is(NICK_LEGGINGS.get()) || legs.is(NICK_LEGGINGS_A.get()))
                && (feet.is(NICK_BOOTS.get()) || feet.is(NICK_BOOTS_A.get()));
    }

    private static final ResourceLocation HEALTH_ID = AdamsArsPlus.prefix("earthen_heart_health");

    public EarthSetbonusEffect() {
        super(MobEffectCategory.NEUTRAL, 2039587);
        // Register the ID so vanilla effect removal also removes our dynamic bonus.
        addAttributeModifier(Attributes.MAX_HEALTH, HEALTH_ID, 0, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(com.hollingsworth.arsnouveau.api.perk.PerkAttributes.MAX_MANA,
                AdamsArsPlus.prefix("earthen_heart_mana"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide() || !(entity instanceof Player player)) return true;
        var mana = CapabilityRegistry.getMana(player);
        var calculated = com.hollingsworth.arsnouveau.api.util.ManaUtil.calcMaxMana(player);
        int maxMana = calculated.getRealMax();
        boolean changed = mana.getMaxMana() != maxMana || mana.getReserve() != calculated.Reserve();
        mana.setMaxMana(maxMana);
        mana.setReserve(calculated.Reserve());
        if (mana.getCurrentMana() > maxMana) {
            mana.setMana(maxMana);
            changed = true;
        }
        if (changed && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) mana.syncToClient(serverPlayer);
        var health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return true;

        // Migrate the identifiable infinite, hidden vanilla boost created by the old implementation.
        var legacy = player.getEffect(HEALTH_BOOST);
        if (legacy != null && legacy.isInfiniteDuration() && !legacy.isVisible() && !legacy.showIcon()
                && legacy.getAmplifier() == maxMana) player.removeEffect(HEALTH_BOOST);

        // Convert only the mana sacrificed by the maximum-mana calculation (24 mana per health point).
        int earthMana = adamsmods.adamsarsplus.event.Restriction.beforeRestriction(player, maxMana);
        double bonus = Math.max(0, earthMana) / 24.0;
        var existing = health.getModifier(HEALTH_ID);
        if (existing == null || existing.amount() != bonus) {
            health.removeModifier(HEALTH_ID);
            health.addTransientModifier(new AttributeModifier(HEALTH_ID, bonus, AttributeModifier.Operation.ADD_VALUE));
            if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }
}
