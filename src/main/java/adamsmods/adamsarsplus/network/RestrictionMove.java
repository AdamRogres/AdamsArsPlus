package adamsmods.adamsarsplus.network;

import adamsmods.adamsarsplus.AdamsArsPlus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RestrictionMove(Action action) implements CustomPacketPayload {
    public enum Action { JUMP, FORWARD, BACK, LEFT, RIGHT }
    public static final Type<RestrictionMove> TYPE = new Type<>(AdamsArsPlus.prefix("restriction_move"));
    public static final StreamCodec<FriendlyByteBuf, RestrictionMove> CODEC = StreamCodec.of(
            (buf, packet) -> buf.writeEnum(packet.action), buf -> new RestrictionMove(buf.readEnum(Action.class)));

    @Override public Type<RestrictionMove> type() { return TYPE; }
}
