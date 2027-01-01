package adamsmods.adamsarsplus.recipe;

import adamsmods.adamsarsplus.registry.ModRegistry;
import com.hollingsworth.arsnouveau.common.items.SpellBook;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;

/** Vanilla shaped matching with Ars Nouveau's spellbook component transfer. */
public final class BoundBookRecipe extends ShapedRecipe {
    private BoundBookRecipe(ShapedRecipe recipe) {
        super(recipe.getGroup(), recipe.category(), recipe.pattern, recipe.getResultItem(null),
                recipe.showNotification());
    }

    @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack result = super.assemble(input, registries);
        ItemStack book = input.getItem(input.size() / 2);
        if (book.getItem() instanceof SpellBook) result.applyComponents(book.getComponentsPatch());
        return result;
    }

    @Override public RecipeSerializer<?> getSerializer() {
        return ModRegistry.BOUND_BOOK.get();
    }

    public static final class Serializer implements RecipeSerializer<BoundBookRecipe> {
        @Override public MapCodec<BoundBookRecipe> codec() {
            return ShapedRecipe.Serializer.CODEC.xmap(BoundBookRecipe::new, recipe -> recipe);
        }

        @Override public StreamCodec<RegistryFriendlyByteBuf, BoundBookRecipe> streamCodec() {
            return ShapedRecipe.Serializer.STREAM_CODEC.map(BoundBookRecipe::new, recipe -> recipe);
        }
    }
}
