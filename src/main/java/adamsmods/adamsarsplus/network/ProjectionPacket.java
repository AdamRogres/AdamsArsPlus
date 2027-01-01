package adamsmods.adamsarsplus.network;

import adamsmods.adamsarsplus.AdamsArsPlus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

public record ProjectionPacket(int entity, Action action, Vec3 pos, float yaw, float pitch, boolean attack, long moving)
        implements CustomPacketPayload {
    public enum Action { START, ADD, STEP, CLEAR, DRIFT }
    public static final Type<ProjectionPacket> TYPE = new Type<>(AdamsArsPlus.prefix("projection"));
    public static final StreamCodec<FriendlyByteBuf, ProjectionPacket> CODEC = StreamCodec.of((b,p) -> {
        b.writeVarInt(p.entity);
        b.writeEnum(p.action);
        b.writeVec3(p.pos);
        b.writeFloat(p.yaw);
        b.writeFloat(p.pitch);
        b.writeBoolean(p.attack);
        if (p.action == Action.DRIFT) b.writeLong(p.moving);
    }, b -> {
        int entity = b.readVarInt();
        Action action = b.readEnum(Action.class);
        return new ProjectionPacket(entity, action, b.readVec3(), b.readFloat(), b.readFloat(),
                b.readBoolean(), action == Action.DRIFT ? b.readLong() : 0);
    });

    @Override public Type<ProjectionPacket> type() { return TYPE; }

    // Installed by the client subscriber. The dedicated server never loads client classes.
    public static Consumer<ProjectionPacket> receive = packet -> {};

    public record Attack(boolean down) implements CustomPacketPayload {
        public static final Type<Attack> TYPE = new Type<>(AdamsArsPlus.prefix("projection_attack"));
        public static final StreamCodec<FriendlyByteBuf, Attack> CODEC = StreamCodec.of(
                (b,p) -> b.writeBoolean(p.down), b -> new Attack(b.readBoolean()));
        @Override public Type<Attack> type() { return TYPE; }
    }
}
