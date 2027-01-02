package adamsmods.adamsarsplus.util;

import adamsmods.adamsarsplus.AdamsArsPlus;
import com.hollingsworth.arsnouveau.common.items.MobJarItem;
import com.hollingsworth.arsnouveau.common.items.data.MobJarData;
import com.hollingsworth.arsnouveau.common.ritual.RitualMobCapture;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.lang.ref.WeakReference;
import java.util.*;

@EventBusSubscriber(modid = AdamsArsPlus.MODID)
public final class CursedSpirits extends SavedData {
    private static final String MARK = "adamsarsplus_spirit";
    private static final RitualMobCapture RITUAL = new RitualMobCapture();
    private final CompoundTag records = new CompoundTag();

    private static final String COPY = "adamsarsplus_spirit_copy";
    private static final String DATA_NAME = "adamsarsplus_spirits";
    private static final Factory<CursedSpirits> FACTORY = new Factory<>(CursedSpirits::new, (tag, provider) -> {
            CursedSpirits data = new CursedSpirits();
            data.records.merge(tag.getCompound("spirits"));
            return data;
        });

    private static CursedSpirits data(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    @Override public boolean isDirty() {
        // Loaded mobs can change equipment or health without changing their deployment token.
        return super.isDirty() || !live.isEmpty();
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        live.entrySet().removeIf(pair -> {
            Mob mob = pair.getValue().get();
            if (mob == null || mob.isRemoved()) return true;
            CompoundTag entry = records.getCompound(pair.getKey());
            if (entry.getBoolean("copy")) return false;
            CompoundTag current = snapshot(mob, entry);
            if (current != null) entry.put("mob", current);
            return false;
        });
        tag.put("spirits", records.copy());
        return tag;
    }

    public static void message(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("adamsarsplus.spirit." + key, args), true);
    }

    private record Jar(Container inventory, int index) {
        ItemStack stack() { return inventory.getItem(index); }
        MobJarData contents() { return stack().get(DataComponentRegistry.MOB_JAR); }
        boolean matches(boolean filled) {
            if (!(stack().getItem() instanceof MobJarItem)) return false;
            var data = contents();
            return filled == (data != null && data.entityTag().filter(t -> !t.isEmpty()).isPresent());
        }
        void replace(ServerPlayer player, ItemStack result) {
            if (stack().getCount() == 1) inventory.setItem(index, result);
            else {
                inventory.removeItem(index, 1);
                ItemHandlerHelper.giveItemToPlayer(player, result);
            }
            inventory.setChanged();
        }
    }

    private static Jar find(ServerPlayer player, int slot, boolean filled) {
        if (slot >= 0) {
            Jar jar = new Jar(player.getEnderChestInventory(), slot);
            return jar.matches(filled) ? jar : null;
        }
        Inventory inv = player.getInventory();
        for (int i : new int[]{inv.selected, Inventory.SLOT_OFFHAND}) {
            Jar jar = new Jar(inv, i);
            if (jar.matches(filled)) return jar;
        }
        if (!filled) {
            for (int i = 0; i < inv.items.size(); i++) {
                Jar jar = new Jar(inv, i);
                if (jar.matches(false)) return jar;
            }
        }
        return null;
    }

    private static ItemStack filled(Jar jar, CompoundTag tag) {
        ItemStack result = jar.stack().copyWithCount(1);
        MobJarData old = jar.contents();
        result.set(DataComponentRegistry.MOB_JAR, new MobJarData(Optional.of(tag),
                old == null ? Optional.empty() : old.extraDataTag()));
        return result;
    }

    private static void poof(ServerLevel level, Vec3 pos) {
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y + .5, pos.z, 25, .35, .45, .35, .03);
    }

    public static void capture(ServerPlayer player, Entity target, int slot, int percent) {
        if (!(target instanceof Mob mob) || !mob.isAlive() || !RITUAL.canJar(mob)
                || mob.getPersistentData().contains(MARK) || mob.getEncodeId() == null) {
            message(player, "invalid");
            return;
        }
        var power = player.getAttribute(PerkAttributes.SPELL_DAMAGE_BONUS);
        double limit = SpiritRules.captureLimit(mob.getMaxHealth(), percent, power == null ? 0 : power.getValue());
        if (mob.getHealth() > limit) {
            message(player, "health", java.math.BigDecimal.valueOf(limit)
                    .setScale(2, java.math.RoundingMode.DOWN).stripTrailingZeros().toPlainString());
            return;
        }
        Jar jar = find(player, slot, false);
        if (jar == null) {
            message(player, "empty");
            return;
        }
        mob.ejectPassengers();
        mob.stopRiding();
        if (!mob.shouldBeSaved()) {
            message(player, "invalid");
            return;
        }
        if (mob.isLeashed()) mob.dropLeash(true, true);
        if (mob instanceof Raider raider && raider.hasActiveRaid()) raider.getCurrentRaid().removeFromRaid(raider, true);
        if (mob instanceof Villager villager) {
            villager.releasePoi(MemoryModuleType.HOME);
            villager.releasePoi(MemoryModuleType.JOB_SITE);
            villager.releasePoi(MemoryModuleType.POTENTIAL_JOB_SITE);
            villager.releasePoi(MemoryModuleType.MEETING_POINT);
        }
        CompoundTag tag = new CompoundTag();
        if (!mob.save(tag)) {
            message(player, "invalid");
            return;
        }
        ItemStack result = filled(jar, tag);
        poof((ServerLevel) mob.level(), mob.position());
        mob.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        jar.replace(player, result);
    }

    public static void deploy(ServerPlayer player, ServerLevel level, BlockHitResult hit, int slot, int amp,
                              int split, boolean search, boolean extract) {
        BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
        if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) {
            message(player, "space");
            return;
        }
        if (!search) {
            Jar jar = find(player, slot, true);
            messageIfFailed(player, jar == null ? "filled" : release(player, level, pos, jar, slot, amp, split));
            return;
        }
        Container storage = extract ? player.getEnderChestInventory() : player.getInventory();
        int size = extract ? storage.getContainerSize() : player.getInventory().items.size();
        String failure = "filled";
        for (int i = 0; i <= size; i++) {
            int index = SpiritRules.searchSlot(i, size, extract ? -1 : Inventory.SLOT_OFFHAND);
            if (index < 0) break;
            Jar jar = new Jar(storage, index);
            if (!jar.matches(true)) continue;
            String error = release(player, level, pos, jar, extract ? index : -1, amp, split);
            if (error == null) return;
            if (!failure.equals("space")) failure = error;
        }
        message(player, failure);
    }

    private static void messageIfFailed(ServerPlayer player, String failure) {
        if (failure != null) message(player, failure);
    }

    // A failed candidate leaves the jar and Split queue untouched. Only report after the scan.
    private static String release(ServerPlayer player, ServerLevel level, BlockPos pos, Jar jar,
                                  int slot, int amp, int split) {
        CompoundTag tag = jar.contents().entityTag().orElseThrow().copy();
        if (tag.contains("Passengers") || tag.getCompound("NeoForgeData").contains(MARK)
                || tag.hasUUID("UUID") && level.getEntity(tag.getUUID("UUID")) != null) return "invalid";
        Entity entity = EntityType.loadEntityRecursive(tag, level, e -> e);
        if (!(entity instanceof Mob mob) || !mob.isAlive() || !RITUAL.canJar(mob)) return "invalid";
        mob.moveTo(pos.getX()+.5, pos.getY(), pos.getZ()+.5, player.getYRot(), 0);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.fallDistance = 0;
        if (!level.getWorldBorder().isWithinBounds(mob.getBoundingBox())
                || !level.noCollision(mob, mob.getBoundingBox())) return "space";
        CursedSpirits store = data(level);
        String id = UUID.randomUUID().toString();
        CompoundTag entry = new CompoundTag();
        entry.putUUID("owner", player.getUUID());
        entry.putInt("slot", slot);
        entry.putInt("amp", amp);
        entry.put("mob", tag);
        store.records.put(id, entry);
        mob.getPersistentData().putString(MARK, id);
        mob.setPersistenceRequired();
        if (!level.addFreshEntity(mob)) {
            store.live.remove(id);
            store.records.remove(id);
            return "space";
        }
        store.setDirty();
        ItemStack released = jar.stack().copyWithCount(1);
        var extra = jar.contents().extraDataTag();
        if (extra.isPresent()) released.set(DataComponentRegistry.MOB_JAR, new MobJarData(Optional.empty(), extra));
        else released.remove(DataComponentRegistry.MOB_JAR);
        jar.replace(player, released);
        poof(level, mob.position());
        if (split > 0) store.pending.add(new Pending(player, level, id, tag.copy(), mob.position(),
                SpiritRules.copyCost(mob.getMaxHealth()), split, amp));
        return null;
    }

    // Instant casts can resolve before Ars charges their base cost.
    private record Pending(ServerPlayer player, ServerLevel level, String original, CompoundTag template,
                           Vec3 origin, double cost, int count, int amp) {}
    private final List<Pending> pending = new ArrayList<>();

    @SubscribeEvent
    public static void afterCast(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        var store = event.getServer().overworld().getDataStorage().get(FACTORY, DATA_NAME);
        if (store == null || store.pending.isEmpty()) return;
        var work = List.copyOf(store.pending);
        store.pending.clear();
        for (Pending request : work) {
            ServerPlayer player = request.player;
            if (player.hasDisconnected() || !player.isAlive() || !store.records.contains(request.original)) continue;
            var mana = CapabilityRegistry.getMana(player);
            for (int i = 0; i < request.count; i++) {
                if (mana == null || !SpiritRules.canPay(mana.getCurrentMana(), request.cost)) {
                    message(player, "mana", i, request.count, request.cost);
                    break;
                }
                if (!store.spawnCopy(request, i)) {
                    message(player, "space");
                    break;
                }
                mana.removeMana(request.cost);
            }
        }
    }

    private boolean spawnCopy(Pending request, int index) {
        CompoundTag tag = request.template.copy();
        tag.putUUID("UUID", UUID.randomUUID());
        if (!(EntityType.loadEntityRecursive(tag, request.level, e -> e) instanceof Mob copy)) return false;
        copy.setDeltaMovement(Vec3.ZERO);
        copy.fallDistance = 0;
        copy.setCanPickUpLoot(false);
        copy.setPersistenceRequired();
        // Spread copies around the impact point, falling back to the original position in tight spaces.
        double step = Math.max(1, copy.getBbWidth() + 0.25);
        boolean placed = false;
        for (int i = 0; i <= 8; i++) {
            double angle = (index * 3 + i) * Math.PI / 4;
            double radius = i == 8 ? 0 : step;
            Vec3 pos = request.origin.add(radius * Math.cos(angle), 0, radius * Math.sin(angle));
            if (!request.level.hasChunkAt(BlockPos.containing(pos))) continue;
            copy.moveTo(pos.x, pos.y, pos.z, request.player.getYRot(), 0);
            if (request.level.getWorldBorder().isWithinBounds(copy.getBoundingBox())
                    && request.level.noCollision(copy, copy.getBoundingBox())
                    && (i == 8 || !request.level.noCollision(copy, copy.getBoundingBox().move(0, -.1, 0)))) {
                placed = true;
                break;
            }
        }
        if (!placed) return false;
        String token = UUID.randomUUID().toString();
        CompoundTag entry = new CompoundTag();
        entry.putUUID("owner", request.player.getUUID());
        entry.putBoolean("copy", true);
        entry.putInt("amp", request.amp);
        records.put(token, entry);
        copy.getPersistentData().putString(MARK, token);
        copy.getPersistentData().putBoolean(COPY, true);
        if (!request.level.addFreshEntity(copy)) {
            forget(token);
            return false;
        }
        setDirty();
        poof(request.level, copy.position());
        return true;
    }

    public static boolean isCopy(Entity entity) {
        return entity instanceof Mob && entity.getPersistentData().getBoolean(COPY);
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent event) {
        if (isCopy(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void xp(LivingExperienceDropEvent event) {
        if (isCopy(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void convert(LivingConversionEvent.Pre event) {
        if (isCopy(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (isCopy(event.getTarget())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void interactAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (isCopy(event.getTarget())) event.setCanceled(true);
    }

    private static void strengthen(Mob mob, int amp) {
        if (amp <= 0) return;
        var armor = mob.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.addOrUpdateTransientModifier(new AttributeModifier(
                AdamsArsPlus.prefix("spirit_armor"), SpiritRules.armor(amp), AttributeModifier.Operation.ADD_VALUE));
        // Use vanilla Strength's scaling without serializing a permanent potion or overriding existing effects.
        MobEffects.DAMAGE_BOOST.value().createModifiers(SpiritRules.strength(amp) - 1, (attribute, modifier) -> {
            var instance = mob.getAttribute(attribute);
            if (instance != null) instance.addOrUpdateTransientModifier(new AttributeModifier(
                    AdamsArsPlus.prefix("spirit_strength"), modifier.amount(), modifier.operation()));
        });
    }


    // One deployment token per release. A recalled, unloaded copy cannot rejoin when its chunk loads.
    private final Map<String, WeakReference<Mob>> live = new HashMap<>();

    private static CompoundTag snapshot(Mob mob, CompoundTag entry) {
        CompoundTag tag = new CompoundTag();
        if (!mob.saveAsPassenger(tag)) return null;
        tag.remove("Passengers");
        tag.remove("leash");
        tag.getCompound("NeoForgeData").remove(MARK);
        tag.putBoolean("PersistenceRequired", entry.getCompound("mob").getBoolean("PersistenceRequired"));
        return tag;
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Mob mob)) return;
        String id = mob.getPersistentData().getString(MARK);
        if (id.isEmpty()) return;
        var store = data(level);
        if (!store.records.contains(id) || !store.records.getCompound(id).hasUUID("owner")) {
            event.setCanceled(true);
            return;
        }
        var entry = store.records.getCompound(id);
        var existing = store.live.get(id);
        Mob previous = existing == null ? null : existing.get();
        if (previous != null && previous != mob && !previous.isRemoved() && previous.isAddedToLevel()) {
            event.setCanceled(true);
            return;
        }
        store.live.put(id, new WeakReference<>(mob));
        SpiritAlly.bind(mob, entry.getUUID("owner"));
        strengthen(mob, entry.getInt("amp"));
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Mob mob)) return;
        String id = mob.getPersistentData().getString(MARK);
        if (id.isEmpty()) return;
        var store = data(level);
        if (!store.records.contains(id)) return;
        var ref = store.live.get(id);
        if (ref != null && ref.get() != mob) return;
        if (mob.isDeadOrDying() || mob.getRemovalReason() != null && mob.getRemovalReason().shouldDestroy()) {
            store.forget(id);
        } else {
            CompoundTag entry = store.records.getCompound(id);
            if (entry.getBoolean("copy")) return;
            var tag = snapshot(mob, entry);
            if (tag != null) entry.put("mob", tag);
            store.setDirty();
        }
    }

    private void forget(String id) {
        records.remove(id);
        live.remove(id);
        setDirty();
    }

    public static void recall(ServerPlayer player) {
        var store = data(player.serverLevel());
        int missing = 0, returned = 0;
        // Use original Ender Chest jars first, then use spare inventory jars.
        for (int pass = 0; pass < 2; pass++) {
            for (String id : List.copyOf(store.records.getAllKeys())) {
                CompoundTag entry = store.records.getCompound(id);
                if (!entry.hasUUID("owner") || !player.getUUID().equals(entry.getUUID("owner"))) continue;
                if (entry.getBoolean("copy")) {
                    var reference = store.live.get(id);
                    Mob copy = reference == null ? null : reference.get();
                    store.forget(id);
                    if (copy != null && !copy.isRemoved()) {
                        poof((ServerLevel) copy.level(), copy.position());
                        copy.discard();
                    }
                    continue;
                }
                int slot = entry.getInt("slot");
                Jar jar = pass == 0 ? (slot < 0 ? null : find(player, slot, false)) : find(player, -1, false);
                var ref = store.live.get(id);
                Mob mob = ref == null ? null : ref.get();
                if (mob != null && !mob.isRemoved() && mob.isDeadOrDying()) continue;
                if ((mob == null || mob.isRemoved()) && entry.getCompound("mob").getFloat("Health") <= 0) {
                    store.forget(id);
                    continue;
                }
                if (jar == null) {
                    if (pass == 1) missing++;
                    continue;
                }
                CompoundTag tag = entry.getCompound("mob");
                if (mob != null && !mob.isRemoved()) {
                    tag = snapshot(mob, entry);
                    if (tag == null) continue;
                }
                if (tag.getFloat("Health") <= 0) continue;
                ItemStack result = filled(jar, tag);
                store.forget(id);
                if (mob != null && !mob.isRemoved()) {
                    poof((ServerLevel)mob.level(), mob.position());
                    mob.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
                }
                if (slot >= 0 && player.getEnderChestInventory().getItem(slot).isEmpty()) {
                    jar.inventory.removeItem(jar.index, 1);
                    player.getEnderChestInventory().setItem(slot, result);
                } else {
                    jar.replace(player, result);
                }
                returned++;
            }
        }
        if (missing > 0) message(player, "missing", returned, missing);
        else message(player, "returned", returned);
    }
}
