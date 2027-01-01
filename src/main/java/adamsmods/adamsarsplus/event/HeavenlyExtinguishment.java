package adamsmods.adamsarsplus.event;

import adamsmods.adamsarsplus.AdamsArsPlus;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

import static adamsmods.adamsarsplus.registry.ModPotions.LIMITLESS_EFFECT;

@EventBusSubscriber(modid = AdamsArsPlus.MODID)
public final class HeavenlyExtinguishment {
    private static final ResourceKey<Enchantment> KEY = ResourceKey.create(Registries.ENCHANTMENT,
            AdamsArsPlus.prefix("heavenly_extinguishment"));

    public static void enchantAxe(LivingEntity owner, ItemStack axe) {
        if (enchanted(owner, axe)) return;
        owner.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(KEY)
                .ifPresent(holder -> axe.enchant(holder, 1));
    }

    private static boolean enchanted(LivingEntity target, ItemStack weapon) {
        if (weapon == null || weapon.isEmpty() || target.level().isClientSide()) return false;
        return target.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(KEY)
                .map(holder -> weapon.getEnchantmentLevel(holder) > 0).orElse(false);
    }

    public static boolean applies(LivingEntity target, DamageSource source) {
        // A spell or reflected damage can also name a living attacker holding a weapon.
        if (!(source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)
                || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO) || source.is(DamageTypes.ARROW)
                || source.is(DamageTypes.TRIDENT))) return false;
        return enchanted(target, source.getWeaponItem());
    }

    // A direct melee attack can be rejected before the incoming damage event.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void attack(AttackEntityEvent event) {
        if (event.getTarget() instanceof LivingEntity target && target.hasEffect(LIMITLESS_EFFECT)
                && enchanted(target, event.getEntity().getMainHandItem())) target.removeEffect(LIMITLESS_EFFECT);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void incoming(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.hasEffect(LIMITLESS_EFFECT) && applies(target, event.getSource()))
            target.removeEffect(LIMITLESS_EFFECT);
    }

    // Only this hook charges mana, once damage has passed shields and hurt cooldowns.
    @SubscribeEvent
    public static void landed(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || (event.getNewDamage() <= 0 && event.getReduction(DamageContainer.Reduction.ABSORPTION) <= 0)
                || !applies(player, event.getSource())) return;
        var mana = CapabilityRegistry.getMana(player);
        if (mana == null) return;
        mana.setMana(Math.max(0, mana.getCurrentMana() - 100));
        mana.syncToClient(player);
    }
}
