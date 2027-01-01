package adamsmods.adamsarsplus.client;

import adamsmods.adamsarsplus.AdamsArsPlus;
import adamsmods.adamsarsplus.network.ProjectionPacket;
import adamsmods.adamsarsplus.registry.ModPotions;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

@EventBusSubscriber(modid = AdamsArsPlus.MODID, value = Dist.CLIENT)
public final class ProjectionClient {
    private static final Map<Integer, Trail> TRAILS = new HashMap<>();
    private static final Map<PlayerSkin.Model, PlayerModel<AbstractClientPlayer>> MODELS = new EnumMap<>(PlayerSkin.Model.class);
    // Keep queued punches independent of the trail: CLEAR follows the final STEP immediately.
    private static final Map<Integer, Deque<InteractionHand>> PUNCHES = new HashMap<>();
    private static ClientLevel world;
    private static boolean pressed;

    private static final class Trail {
        final Deque<ProjectionPacket> frames = new ArrayDeque<>();
        long expires;
        boolean plotting = true;
        boolean offHand;
    }

    private static void receive(ProjectionPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        int id = packet.entity();
        if (packet.action() == ProjectionPacket.Action.CLEAR) {
            TRAILS.remove(id);
            return;
        }
        if (packet.action() == ProjectionPacket.Action.START) {
            TRAILS.put(id, new Trail());
            if (id == mc.player.getId()) pressed = false;
        }
        Trail trail = TRAILS.computeIfAbsent(id, ignored -> new Trail());
        trail.expires = mc.level.getGameTime() + 480;
        if (packet.action() == ProjectionPacket.Action.ADD) trail.frames.addLast(packet);
        if (packet.action() == ProjectionPacket.Action.DRIFT) {
            int size = trail.frames.size();
            for (int i = 0; i < size; i++) {
                ProjectionPacket frame = trail.frames.removeFirst();
                if ((packet.moving() & (1L << i)) != 0) {
                    frame = new ProjectionPacket(id, frame.action(), frame.pos().add(packet.pos()),
                            frame.yaw(), frame.pitch(), frame.attack(), 0);
                }
                trail.frames.addLast(frame);
            }
        }
        if (packet.action() == ProjectionPacket.Action.STEP) {
            trail.plotting = false;
            trail.frames.pollFirst();
            if (packet.attack()) {
                PUNCHES.computeIfAbsent(id, ignored -> new ArrayDeque<>()).addLast(
                        trail.offHand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
                trail.offHand = !trail.offHand;
            } else {
                trail.offHand = false;
            }
        }
    }

    @SubscribeEvent public static void input(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (world != mc.level) {
            world = mc.level;
            TRAILS.clear();
            MODELS.clear();
            PUNCHES.clear();
            pressed = false;
        }
        if (world == null || mc.player == null) return;
        if (!mc.isPaused()) PUNCHES.entrySet().removeIf(entry -> {
            if (!(world.getEntity(entry.getKey()) instanceof AbstractClientPlayer caster)) return true;
            // Interpolate one full swing between ticks. Vanilla swing() rejects rapid repeats.
            InteractionHand hand = entry.getValue().removeFirst();
            // Vanilla hides an empty offhand in first person.
            caster.swingingArm = caster == mc.player && mc.options.getCameraType().isFirstPerson()
                    && caster.getOffhandItem().isEmpty() ? InteractionHand.MAIN_HAND : hand;
            caster.oAttackAnim = 0;
            caster.attackAnim = .999f;
            return entry.getValue().isEmpty();
        });
        TRAILS.values().removeIf(t -> t.expires < world.getGameTime());
        // Mob models vary. Show the same moving path with blue sparks for non-player targets.
        TRAILS.forEach((id, path) -> {
            if (world.getEntity(id) instanceof Mob mob && !mob.isInvisibleTo(mc.player)) {
                for (ProjectionPacket frame : path.frames) {
                    Vec3 pos = frame.pos();
                    world.addParticle(frame.attack() ? ParticleTypes.CRIT : ParticleTypes.SOUL_FIRE_FLAME,
                            pos.x, pos.y + mob.getBbHeight() * .5, pos.z, 0, 0, 0);
                }
            }
        });
        Trail trail = TRAILS.get(mc.player.getId());
        boolean down = trail != null && trail.plotting && mc.screen == null && mc.options.keyAttack.isDown();
        if (down != pressed) {
            pressed = down;
            PacketDistributor.sendToServer(new ProjectionPacket.Attack(down));
        }
    }

    @SubscribeEvent public static void buttons(InputEvent.InteractionKeyMappingTriggered event) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        if (player.hasEffect(ModPotions.PROJECTION_STUN) || event.isAttack() && TRAILS.containsKey(player.getId())) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent public static void movement(MovementInputUpdateEvent event) {
        if (!event.getEntity().hasEffect(ModPotions.PROJECTION_STUN)) return;
        var input = event.getInput();
        input.forwardImpulse = input.leftImpulse = 0;
        input.up = input.down = input.left = input.right = input.jumping = false;
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || TRAILS.isEmpty() || world == null) return;
        Minecraft mc = Minecraft.getInstance();
        var buffers = mc.renderBuffers().bufferSource();
        Vec3 camera = event.getCamera().getPosition();
        var pose = event.getPoseStack();
        for (var entry : TRAILS.entrySet()) {
            if (!(world.getEntity(entry.getKey()) instanceof AbstractClientPlayer caster) || caster.isInvisibleTo(mc.player)) continue;
            var skin = caster.getSkin();
            var model = MODELS.computeIfAbsent(skin.model(), type -> {
                boolean slim = type == PlayerSkin.Model.SLIM;
                return new PlayerModel<>(mc.getEntityModels().bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim);
            });
            var layer = RenderType.entityTranslucent(skin.texture(), false);
            var vertices = buffers.getBuffer(layer);
            var frames = entry.getValue().frames.iterator();
            int index = 0;
            ProjectionPacket next = frames.hasNext() ? frames.next() : null;
            while (next != null) {
                ProjectionPacket frame = next;
                Vec3 p = frame.pos();
                // Render one silhouette per stack, preferring the first queued punch.
                do {
                    if (!frame.attack() && next.attack()) frame = next;
                    next = frames.hasNext() ? frames.next() : null;
                } while (next != null && next.pos().equals(p));
                if (camera.distanceToSqr(p) > 96*96) continue;
                pose.pushPose();
                pose.translate(p.x-camera.x, p.y-camera.y, p.z-camera.z);
                pose.mulPose(Axis.YP.rotationDegrees(180 - frame.yaw()));
                float size = caster.getScale() * .9375f;
                pose.scale(-size, -size, size);
                pose.translate(0, -1.501, 0);
                model.attackTime = 0;
                model.setupAnim(caster, index++ * 1.8f, .7f, 0, 0, frame.pitch());
                if (frame.attack()) {
                    boolean right = caster.getMainArm() == HumanoidArm.RIGHT;
                    var fist = right ? model.rightArm : model.leftArm;
                    var sleeve = right ? model.rightSleeve : model.leftSleeve;
                    fist.xRot = (float) Math.toRadians(frame.pitch() - 90);
                    fist.yRot = right ? -.16f : .16f;
                    fist.zRot = 0;
                    sleeve.copyFrom(fist);
                }
                model.renderToBuffer(pose, vertices, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                        frame.attack() ? 0x9960edff : 0x73448fff);
                pose.popPose();
            }
            buffers.endBatch(layer);
        }
    }

    static { ProjectionPacket.receive = ProjectionClient::receive; }
}
