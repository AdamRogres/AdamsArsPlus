package adamsmods.adamsarsplus.common.items;

import com.hollingsworth.arsnouveau.api.item.ArsNouveauCurio;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import java.util.List;
import static adamsmods.adamsarsplus.ConfigHandler.*;

public final class HeavenlyRestriction extends ArsNouveauCurio {
    public HeavenlyRestriction(Properties properties) {
        super(properties);
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("adamsarsplus.restriction.cost"));
        lines.add(Component.translatable("adamsarsplus.restriction.fall"));
        lines.add(Component.translatable("adamsarsplus.restriction.tools"));
        lines.add(Component.translatable("adamsarsplus.restriction.cooldown"));
        if (!SERVER_SPEC.isLoaded()) return;
        lines.add(Component.translatable("adamsarsplus.restriction.stats", RESTRICTION_STEP.get()));
        lines.add(Component.translatable("adamsarsplus.restriction.moves", RESTRICTION_JUMP.get(), RESTRICTION_DASH.get()));
    }
}
