package adamsmods.adamsarsplus.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.concurrent.CompletableFuture;

import static adamsmods.adamsarsplus.AdamsArsPlus.MODID;

@EventBusSubscriber(modid = MODID)
public class Setup {

    //use runData configuration to generate stuff, event.includeServer() for data, event.includeClient() for assets
    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator gen = event.getGenerator();
        PackOutput output = event.getGenerator().getPackOutput();
        CompletableFuture<HolderLookup.Provider> provider = event.getLookupProvider();
        ExistingFileHelper fileHelper = event.getExistingFileHelper();

        gen.addProvider(event.includeServer(), new ArsProviders.ImbuementProvider(gen));
        gen.addProvider(event.includeServer(), new ArsProviders.GlyphProvider(gen));
        gen.addProvider(event.includeServer(), new ArsProviders.EnchantingAppProvider(gen));
        gen.addProvider(event.includeServer(), new ArsProviders.CraftingTableProvider(output, provider));
        gen.addProvider(event.includeServer(), new AdamDyeRecipeDatagen(gen));
        gen.addProvider(event.includeServer(), new AdamsBlockTagsProvider(output, provider, fileHelper));
        gen.addProvider(event.includeServer(), new AdamsEntityTagProvider(output, provider, fileHelper));
        gen.addProvider(event.includeServer(), new AdamsItemTagsProvider(output, provider, fileHelper));
        gen.addProvider(event.includeServer(), new AdamsPotionEffectTagProvider(output, provider, fileHelper));
        gen.addProvider(event.includeServer(), new AdamPatchouliProvider(gen));
        gen.addProvider(event.includeServer(), new AdamsStructureTagProvider(output, provider, fileHelper));
        gen.addProvider(event.includeServer(), new AdamLangProvider(output, MODID,  "en_us"));
    }



}
