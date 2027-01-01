package adamsmods.adamsarsplus.client;

import adamsmods.adamsarsplus.AdamsArsPlus;
import com.hollingsworth.arsnouveau.client.renderer.item.SpellBookModel;
import com.hollingsworth.arsnouveau.client.renderer.item.SpellBookRenderer;
import com.hollingsworth.arsnouveau.common.items.SpellBook;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;

public class SoulBookRenderer extends SpellBookRenderer {
    private final ResourceLocation[] textures = new ResourceLocation[DyeColor.values().length];

    public SoulBookRenderer(String design) {
        ((SpellBookModel) model).modelLoc = AdamsArsPlus.prefix("geo/spellbooks/" + design + "_open.geo.json");
        closedModel = new SpellBookModel(AdamsArsPlus.prefix("geo/spellbooks/" + design + "_closed.geo.json"));
        for (DyeColor dye : DyeColor.values()) {
            textures[dye.getId()] = AdamsArsPlus.prefix("textures/item/spellbooks/" + design + "_" + dye.getName() + ".png");
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SpellBook book) {
        return textures[currentItemStack.getOrDefault(DataComponents.BASE_COLOR, DyeColor.PURPLE).getId()];
    }
}
