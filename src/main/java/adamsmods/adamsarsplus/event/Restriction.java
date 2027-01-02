package adamsmods.adamsarsplus.event;

import adamsmods.adamsarsplus.AdamsArsPlus;
import adamsmods.adamsarsplus.ConfigHandler;
import adamsmods.adamsarsplus.network.RestrictionMove.Action;
import adamsmods.adamsarsplus.registry.ModItems;
import adamsmods.adamsarsplus.registry.ModPotions;
import adamsmods.adamsarsplus.util.RestrictionRules;
import com.hollingsworth.arsnouveau.api.event.MaxManaCalcEvent;
import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.hollingsworth.arsnouveau.api.util.ManaUtil;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.common.items.*;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = AdamsArsPlus.MODID)
public final class Restriction {
    private static final ResourceLocation ID = AdamsArsPlus.prefix("heavenly_restriction");
    private static final ResourceLocation EARTH_MANA = AdamsArsPlus.prefix("earthen_heart_mana");
    private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

    private static final class State {
        int sacrificed, remaining;
        boolean active, jumped;
        long nextDash;
        long doubleJumpTick = -1;
    }

    public static boolean wearing(LivingEntity entity) {
        return entity instanceof Player && CuriosApi.getCuriosInventory(entity)
                .map(inv -> inv.isEquipped(ModItems.HEAVENLY_RESTRICTION.get())).orElse(false);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void maximum(MaxManaCalcEvent event) {
        if (!wearing(event.getEntity())) return;
        if (event.getEntity() instanceof ServerPlayer player) {
            State state = STATES.computeIfAbsent(player, ignored -> new State());
            state.remaining = Math.max(0, new ManaUtil.Mana(event.getMax(), event.getReserve()).getRealMax());
            var attr = player.getAttribute(PerkAttributes.MAX_MANA);
            // Earthen Heart already converted half the pool. Add that half back only for focus scaling.
            boolean earth = attr != null && attr.getModifier(EARTH_MANA) != null;
            state.sacrificed = RestrictionRules.sacrificed(state.remaining, earth);
        }
        event.setMax(0);
        event.setReserve(0);
    }

    @SubscribeEvent
    public static void fall(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !event.getSource().is(DamageTypeTags.IS_FALL)) return;
        State state = STATES.get(p);
        if (state == null || !state.active || !wearing(p)) return;
        float multiplier = RestrictionRules.fallMultiplier(state.sacrificed);
        if (multiplier == 0) event.setCanceled(true);
        else event.setAmount(event.getAmount() * multiplier);
    }

    private static final String TOOL_READY = "adamsarsplus.restriction_tool_ready";

    // ICasterTool also includes books, tomes and curios. Check the actual casting item.
    private static boolean tool(SpellContext context) {
        var item = context.getCasterTool().getItem();
        return item instanceof EnchantersSword || item instanceof EnchantersGauntlet
                || item instanceof EnchantersMirror || item instanceof EnchantersFishingRod
                || item instanceof SpellBow || item instanceof SpellCrossbow || item instanceof Wand;
    }

    public static boolean canUseTool(SpellContext context, int cost) {
        if (!tool(context) || !(context.getUnwrappedCaster() instanceof Player player)
                || player.isCreative() || !wearing(player)) return false;
        // Allow the client to start drawing a bow. Only the server can authorize a spell.
        if (player.level().isClientSide()) return true;
        if (!(player instanceof ServerPlayer p)) return false;
        State state = STATES.get(p);
        return state != null && state.active && RestrictionRules.canCast(state.sacrificed, cost,
                p.level().getGameTime(), p.getPersistentData().getLong(TOOL_READY));
    }

    public static boolean payWithCooldown(SpellContext context, int cost) {
        if (!tool(context) || !(context.getUnwrappedCaster() instanceof ServerPlayer p)
                || p.isCreative() || !wearing(p)) return false;
        State state = STATES.get(p);
        if (state == null || !state.active || state.sacrificed < 1200) return false;
        var data = p.getPersistentData();
        data.putLong(TOOL_READY, Math.max(data.getLong(TOOL_READY),
                p.level().getGameTime() + RestrictionRules.cooldown(cost)));
        return true;
    }

    public static int beforeRestriction(Player player, int maxMana) {
        State state = STATES.get(player);
        return state != null && wearing(player) ? state.remaining : maxMana;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        boolean equipped = p.isAlive() && wearing(p);
        State state = STATES.get(p);
        if (!equipped && state == null) return;
        if (state == null) state = STATES.computeIfAbsent(p, ignored -> new State());
        if (p.onGround()) state.jumped = false;
        if (!equipped || p.onGround()) state.doubleJumpTick = -1;
        if (state.doubleJumpTick >= 0 && RestrictionRules.gravityModifier(p.level().getGameTime() - state.doubleJumpTick) == 0)
            state.doubleJumpTick = -1;
        if (!equipped && !state.active) {
            if (!state.jumped && state.nextDash <= p.level().getGameTime()) STATES.remove(p);
            return;
        }
        state.active = equipped;
        var mana = CapabilityRegistry.getMana(p);
        if (mana != null && p.isAlive()) {
            var calculated = ManaUtil.calcMaxMana(p);
            int max = equipped ? 0 : calculated.getRealMax();
            float reserve = equipped ? 0 : calculated.Reserve();
            if (mana.getMaxMana() != max || mana.getReserve() != reserve || mana.getCurrentMana() > max) {
                mana.setMaxMana(max);
                mana.setReserve(reserve);
                if (mana.getCurrentMana() > max) mana.setMana(max);
                mana.syncToClient(p);
            }
        }
        double bonus = equipped ? RestrictionRules.bonus(state.sacrificed, ConfigHandler.RESTRICTION_STEP.get()) : 0;
        modify(p, Attributes.ATTACK_DAMAGE, bonus, false);
        modify(p, Attributes.ARMOR, bonus, false);
        modify(p, PerkAttributes.WARDING, bonus, false);
        modify(p, Attributes.MOVEMENT_SPEED, equipped ? .25 : 0, true);
        modify(p, Attributes.JUMP_STRENGTH, equipped ? .25 : 0, true);
        if (state.doubleJumpTick < 0) modify(p, Attributes.GRAVITY, 0, true);
    }

    private static void modify(ServerPlayer player, Holder<Attribute> type, double amount, boolean multiply) {
        var attribute = player.getAttribute(type);
        if (attribute == null) return;
        var old = attribute.getModifier(ID);
        if (old != null && old.amount() == amount) return;
        if (old != null) attribute.removeModifier(ID);
        if (amount != 0) attribute.addTransientModifier(new AttributeModifier(ID, amount,
                multiply ? AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL : AttributeModifier.Operation.ADD_VALUE));
    }

    public static void move(ServerPlayer p, Action action) {
        State state = STATES.get(p);
        if (state == null || !state.active || !wearing(p) || !p.isAlive() || p.isSpectator()
                || p.isPassenger() || p.isSleeping() || p.getAbilities().flying || p.isFallFlying()
                || p.hasEffect(ModPotions.PROJECTION_STUN)) return;
        Vec3 current = p.getKnownMovement();
        if (action == Action.JUMP) {
            if (state.sacrificed < ConfigHandler.RESTRICTION_JUMP.get() || state.jumped
                    || p.onGround() || p.isInWaterOrBubble() || p.isInLava() || p.onClimbable()) return;
            state.jumped = true;
            p.setDeltaMovement(current);
            p.jumpFromGround();
            state.doubleJumpTick = p.level().getGameTime();
            modify(p, Attributes.GRAVITY, RestrictionRules.gravityModifier(0), true);
            p.resetFallDistance();
        } else {
            long now = p.level().getGameTime();
            if (state.sacrificed < ConfigHandler.RESTRICTION_DASH.get() || now < state.nextDash) return;
            state.nextDash = now + ConfigHandler.RESTRICTION_COOLDOWN.get();
            p.setDeltaMovement(RestrictionRules.dash(action, p.getYRot(), current.y));
        }
        p.connection.send(new ClientboundSetEntityMotionPacket(p));
        p.hasImpulse = true;
    }
}
