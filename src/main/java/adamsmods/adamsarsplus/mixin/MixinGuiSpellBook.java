package adamsmods.adamsarsplus.mixin;

import adamsmods.adamsarsplus.common.items.ExpandedSpellBook;
import com.hollingsworth.arsnouveau.client.gui.book.GuiSpellBook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GuiSpellBook.class)
public abstract class MixinGuiSpellBook {
    // Ars displays ten cells and scrolls through any extra glyphs.
    @Inject(method = "getExtraGlyphSlots", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private void adamsarsplus$extraSlots(CallbackInfoReturnable<Integer> result) {
        if (((GuiSpellBook) (Object) this).bookStack.getItem() instanceof ExpandedSpellBook book) {
            result.setReturnValue(book.glyphSlots() - 10);
        }
    }
}
