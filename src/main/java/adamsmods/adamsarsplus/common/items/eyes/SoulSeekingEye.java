package adamsmods.adamsarsplus.common.items.eyes;

import adamsmods.adamsarsplus.AdamsArsPlus;
import adamsmods.adamsarsplus.common.entity.EyeOfSoulSeeking;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import com.mojang.logging.LogUtils;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;
import java.util.concurrent.TimeUnit;

@EventBusSubscriber(modid = AdamsArsPlus.MODID)
public abstract class SoulSeekingEye extends Item {
    private static final int REGION_RADIUS = 10;
    private static final int MAX_CANDIDATES = 512;
    private static final int MAX_PENDING = 32;
    private static final Deque<Search> QUEUE = new ArrayDeque<>();
    private static final Cache<Key, Optional<BlockPos>> RESULTS = CacheBuilder.newBuilder()
            .maximumSize(512).expireAfterWrite(30, TimeUnit.SECONDS).build();

    private final TagKey<Structure> tag;

    protected SoulSeekingEye(Properties properties, TagKey<Structure> tag) {
        super(properties);
        this.tag = tag;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        var hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        if (hit.getType() == HitResult.Type.BLOCK && level.getBlockState(hit.getBlockPos()).is(BlockRegistry.RITUAL_BLOCK.get())) {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel world && player instanceof ServerPlayer user) {
            if (QUEUE.stream().anyMatch(search -> search.player == user)) return InteractionResultHolder.consume(stack);
            if (QUEUE.size() >= MAX_PENDING) {
                message(user, "busy");
                return InteractionResultHolder.fail(stack);
            }
            user.getCooldowns().addCooldown(this, 20);
            Key key = new Key(world, tag, user.chunkPosition());
            Optional<BlockPos> cached = RESULTS.getIfPresent(key);
            if (cached != null) {
                finish(user, hand, cached);
            } else {
                QUEUE.addLast(new Search(user, hand, stack, key));
                message(user, "searching");
            }
        }
        return InteractionResultHolder.consume(stack);
    }

    private static void message(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("adamsarsplus.eye." + key), true);
    }

    private static void finish(ServerPlayer player, InteractionHand hand, Optional<BlockPos> result) {
        if (result.isEmpty()) {
            message(player, "missing");
            return;
        }
        ServerLevel level = player.serverLevel();
        ItemStack stack = player.getItemInHand(hand);
        EyeOfSoulSeeking eye = new EyeOfSoulSeeking(level, player.getX(), player.getY(0.5), player.getZ());
        eye.setItem(stack);
        eye.signalTo(result.get());
        if (!level.addFreshEntity(eye)) return;
        player.displayClientMessage(Component.empty(), true);
        level.gameEvent(GameEvent.PROJECTILE_SHOOT, eye.position(), GameEvent.Context.of(player));
        CriteriaTriggers.USED_ENDER_EYE.trigger(player, result.get());
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_EYE_LAUNCH,
                SoundSource.NEUTRAL, 0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        level.levelEvent(null, 1003, player.blockPosition(), 0);
        player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        stack.consume(1, player);
        player.swing(hand, true);
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        // Shared across players and dimensions. World access must stay on the server thread.
        long start = System.nanoTime();
        for (int i = 0; i < 6 && !QUEUE.isEmpty() && System.nanoTime() - start < 2_000_000L; i++) {
            Search search = QUEUE.removeFirst();
            if (!search.valid()) continue;
            Optional<BlockPos> result = RESULTS.getIfPresent(search.key);
            if (result == null) {
                try {
                    result = search.step();
                } catch (RuntimeException ex) {
                    LogUtils.getLogger().warn("Eye search failed for {}", search.key, ex);
                    result = Optional.empty();
                }
                if (result == null) {
                    QUEUE.addLast(search);
                    continue;
                }
                RESULTS.put(search.key, result);
            }
            if (search.valid()) finish(search.player, search.hand, result);
        }
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) {
        QUEUE.clear();
        RESULTS.invalidateAll();
    }

    private record Key(ServerLevel level, TagKey<Structure> tag, ChunkPos origin) {}
    private record Candidate(Structure structure, StructurePlacement placement, ChunkPos pos) {}

    private static final class Search {
        private final ServerPlayer player;
        private final InteractionHand hand;
        private final ItemStack stack;
        private final Key key;
        private final Deque<Candidate> candidates = new ArrayDeque<>();
        private boolean initialized;

        Search(ServerPlayer player, InteractionHand hand, ItemStack stack, Key key) {
            this.player = player;
            this.hand = hand;
            this.stack = stack;
            this.key = key;
        }

        boolean valid() {
            return player.isAlive() && !player.hasDisconnected() && player.level() == key.level
                    && player.getItemInHand(hand) == stack && !stack.isEmpty()
                    && player.chunkPosition().getChessboardDistance(key.origin) <= 4;
        }

        // null means pending, Optional.empty means the bounded search is exhausted.
        Optional<BlockPos> step() {
            if (!initialized) {
                initialized = true;
                collectCandidates();
            }
            Candidate candidate = candidates.pollFirst();
            if (candidate == null) return Optional.empty();
            ServerLevel level = key.level;
            ChunkPos pos = candidate.pos;
            var manager = level.structureManager();
            var presence = manager.checkStructurePresence(pos, candidate.structure, candidate.placement, false);
            if (presence == StructureCheckResult.START_NOT_PRESENT) return null;
            if (presence != StructureCheckResult.START_PRESENT) {
                // Match vanilla locate: only request structure starts when the saved data is inconclusive.
                var chunk = level.getChunk(pos.x, pos.z, ChunkStatus.STRUCTURE_STARTS);
                var start = manager.getStartForStructure(SectionPos.bottomOf(chunk), candidate.structure, chunk);
                if (start == null || !start.isValid()) return null;
            }
            return Optional.of(candidate.placement.getLocatePos(pos));
        }

        private void collectCandidates() {
            ServerLevel level = key.level;
            if (!level.getServer().getWorldData().worldGenOptions().generateStructures()) return;
            var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getTag(key.tag);
            if (structures.isEmpty()) return;
            var state = level.getChunkSource().getGeneratorState();
            List<Candidate> positions = new ArrayList<>();
            BlockPos origin = player.blockPosition();
            for (var holder : structures.get()) {
                for (var placement : state.getPlacementsForStructure(holder)) {
                    if (placement instanceof ConcentricRingsStructurePlacement rings) {
                        var chunks = state.getRingPositionsFor(rings);
                        if (chunks == null) continue;
                        for (ChunkPos pos : chunks) positions.add(new Candidate(holder.value(), rings, pos));
                    } else if (placement instanceof RandomSpreadStructurePlacement spread) {
                        for (int x = -REGION_RADIUS; x <= REGION_RADIUS; x++) {
                            for (int z = -REGION_RADIUS; z <= REGION_RADIUS; z++) {
                                ChunkPos pos = spread.getPotentialStructureChunk(state.getLevelSeed(),
                                        key.origin.x + x * spread.spacing(), key.origin.z + z * spread.spacing());
                                positions.add(new Candidate(holder.value(), spread, pos));
                            }
                        }
                    }
                }
            }
            positions.stream().filter(c -> level.getWorldBorder().isWithinBounds(c.pos))
                    .sorted(Comparator.comparingDouble(c -> origin.distSqr(c.placement.getLocatePos(c.pos))))
                    .limit(MAX_CANDIDATES).forEach(candidates::addLast);
        }
    }
}
