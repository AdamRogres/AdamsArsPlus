package adamsmods.adamsarsplus.event;

import adamsmods.adamsarsplus.AdamsArsPlus;
import adamsmods.adamsarsplus.registry.ModPotions;
import adamsmods.adamsarsplus.util.GambleRules;
import com.hollingsworth.arsnouveau.api.event.EffectResolveEvent;
import com.hollingsworth.arsnouveau.api.spell.*;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;

@EventBusSubscriber(modid = AdamsArsPlus.MODID)
public final class Gamble {
    public static final String PENDING = "adamsarsplus:gamble";
    private static final String REPEAT = "adamsarsplus:gamble_repeat";
    private static final List<Win> WINS = new ArrayList<>();
    private static final Map<LivingEntity, Double> REFUNDS = new HashMap<>();

    public static void fail(LivingEntity caster, SpellContext context, SpellResolver resolver, GambleRules rules) {
        double refund = rules.refund() == 0 ? 0 : Math.max(0, resolver.getExpendedCost()) * rules.refund();
        context.stop();
        caster.addEffect(new MobEffectInstance(ModPotions.MANA_EXHAUST_EFFECT, rules.exhaustion()));
        var mana = CapabilityRegistry.getMana(caster);
        if (mana == null) return;
        mana.setMana(0);
        // Instant methods can charge after resolution. Settle once the cast has finished.
        REFUNDS.put(caster, refund);
    }

    public static void arm(SpellContext context, int index, GambleRules rules) {
        CompoundTag win = new CompoundTag();
        win.putInt("index", index);
        win.putInt("period", rules.interval());
        win.putInt("duration", rules.duration());
        context.tag.put(PENDING, win);
    }

    public static boolean freeHeal(SpellContext context) {
        return context.tag.getBoolean(REPEAT) || context.tag.contains(PENDING)
                && context.getCurrentIndex() == context.tag.getCompound(PENDING).getInt("index") + 1;
    }

    // Wait for the final effect so an intervening delay, cancellation or retarget is respected.
    @SubscribeEvent public static void resolved(EffectResolveEvent.Post event) {
        SpellContext context = event.context;
        if (!(event.world instanceof ServerLevel level) || event.shooter == null
                || !context.tag.contains(PENDING)) return;
        CompoundTag win = context.tag.getCompound(PENDING);
        int index = win.getInt("index");
        if (context.getCurrentIndex() != index + 1 || index >= event.spell.size()
                || event.spell.get(index) != event.resolveEffect) return;
        context.tag.remove(PENDING);
        if (context.isCanceled() || event.rayTraceResult == null) return;
        Spell tail = event.spell.setRecipe(event.spell.unsafeList().subList(index, event.spell.size()));
        SpellContext template = context.clone().withSpell(tail);
        template.setCurrentIndex(0);
        template.tag.putBoolean(REPEAT, true);
        WINS.add(new Win(level, event.shooter, event.rayTraceResult, template, level.getGameTime(),
                win.getInt("period"), win.getInt("duration")));
    }

    private record Win(ServerLevel level, LivingEntity caster, HitResult hit, SpellContext template,
                       long start, int period, int duration) {
        boolean advance() {
            long age = level.getGameTime() - start;
            if (level.getServer().getLevel(level.dimension()) != level || age > duration
                    || !caster.isAlive() || caster.level() != level
                    || caster instanceof ServerPlayer p && p.hasDisconnected()) return false;
            if (age <= 0 || age % period != 0) return true;
            HitResult target = hit;
            if (hit instanceof EntityHitResult entity) {
                var victim = entity.getEntity();
                if (!victim.isAlive() || victim.level() != level) return false;
                target = new EntityHitResult(victim);
            } else if (hit instanceof BlockHitResult block && !level.hasChunkAt(block.getBlockPos())) return false;
            // Resolve directly, bypassing the cast method and its mana payment.
            new SpellResolver(template.clone()).onResolveEffect(level, target);
            return age < duration;
        }
    }

    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        for (int i = WINS.size() - 1; i >= 0; i--) {
            if (!WINS.get(i).advance()) WINS.remove(i);
        }
        REFUNDS.forEach((caster, refund) -> {
            var mana = CapabilityRegistry.getMana(caster);
            if (mana != null && caster.isAlive()) {
                mana.setMana(refund);
                if (caster instanceof ServerPlayer player) mana.syncToClient(player);
            }
        });
        REFUNDS.clear();
    }

    @SubscribeEvent public static void stop(ServerStoppedEvent event) {
        WINS.clear();
        REFUNDS.clear();
    }
}
