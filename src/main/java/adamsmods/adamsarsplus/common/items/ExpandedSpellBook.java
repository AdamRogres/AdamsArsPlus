package adamsmods.adamsarsplus.common.items;

import adamsmods.adamsarsplus.AdamsArsPlus;
import adamsmods.adamsarsplus.ConfigHandler;
import adamsmods.adamsarsplus.client.SoulBookRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import java.util.function.Consumer;
import com.hollingsworth.arsnouveau.api.event.SpellCastEvent;
import com.hollingsworth.arsnouveau.api.spell.SpellTier;
import com.hollingsworth.arsnouveau.common.items.SpellBook;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

@EventBusSubscriber(modid = AdamsArsPlus.MODID)
public class ExpandedSpellBook extends SpellBook {
    private final ModConfigSpec.IntValue slots;

    public ExpandedSpellBook(ModConfigSpec.IntValue slots) {
        super(SpellTier.THREE);
        this.slots = slots;
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private final SoulBookRenderer renderer = new SoulBookRenderer(
                    slots == ConfigHandler.KING_SLOTS ? "king" : "emperor");

            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                return renderer;
            }
        });
    }

    public int glyphSlots() {
        return ConfigHandler.SERVER_SPEC.isLoaded() ? slots.get() : slots.getDefault();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("adamsarsplus.book.glyph_slots", glyphSlots()));
    }

    // Enforce the limit on saved spells too, without deleting them if the pack lowers its limits.
    @SubscribeEvent
    public static void checkBook(SpellCastEvent event) {
        ItemStack tool = event.context.getCasterTool();
        if (tool == null || !(tool.getItem() instanceof ExpandedSpellBook book)) return;
        if (event.spell.size() > book.glyphSlots()) {
            event.setCanceled(true);
            return;
        }
        for (var part : event.spell.recipe()) {
            if (part.getConfigTier().value > SpellTier.THREE.value) {
                event.setCanceled(true);
                return;
            }
        }
    }
}
