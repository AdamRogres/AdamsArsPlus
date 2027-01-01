package adamsmods.adamsarsplus.client;

import adamsmods.adamsarsplus.AdamsArsPlus;
import adamsmods.adamsarsplus.event.Restriction;
import adamsmods.adamsarsplus.network.RestrictionMove;
import adamsmods.adamsarsplus.network.RestrictionMove.Action;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.EnumSet;

@EventBusSubscriber(modid = AdamsArsPlus.MODID, value = Dist.CLIENT)
public final class RestrictionInput {
    private static final EnumSet<Action> DOWN = EnumSet.noneOf(Action.class);
    private static LocalPlayer wearer;
    private static Action previous;
    private static int tapped;

    @SubscribeEvent public static void tick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null || !player.isAlive() || !Restriction.wearing(player)) {
            wearer = null;
            return;
        }
        boolean first = wearer != player;
        if (first) {
            wearer = player;
            DOWN.clear();
            previous = null;
        }
        var keys = mc.options;
        check(Action.JUMP, keys.keyJump.isDown(), first);
        check(Action.FORWARD, keys.keyUp.isDown(), first);
        check(Action.BACK, keys.keyDown.isDown(), first);
        check(Action.LEFT, keys.keyLeft.isDown(), first);
        check(Action.RIGHT, keys.keyRight.isDown(), first);
    }

    private static void check(Action action, boolean down, boolean first) {
        if (!down) {
            DOWN.remove(action);
            return;
        }
        if (!DOWN.add(action) || first) return;
        if (action == Action.JUMP) {
            if (!wearer.onGround() && !wearer.getAbilities().flying)
                PacketDistributor.sendToServer(new RestrictionMove(action));
        } else if (previous == action && wearer.tickCount - tapped <= 6) {
            previous = null;
            PacketDistributor.sendToServer(new RestrictionMove(action));
        } else {
            previous = action;
            tapped = wearer.tickCount;
        }
    }
}
