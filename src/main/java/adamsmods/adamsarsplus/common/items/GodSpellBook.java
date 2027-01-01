package adamsmods.adamsarsplus.common.items;

import adamsmods.adamsarsplus.ConfigHandler;
import adamsmods.adamsarsplus.client.GodBookRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;

import java.util.function.Consumer;

public final class GodSpellBook extends ExpandedSpellBook {
    public GodSpellBook() {
        super(ConfigHandler.GOD_SLOTS);
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private final GodBookRenderer renderer = new GodBookRenderer();

            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                return renderer;
            }
        });
    }
}
