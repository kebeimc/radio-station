package top.kebeimc.radiostation;

import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import top.kebeimc.radiostation.registry.ModBlockEntities;
import top.kebeimc.radiostation.registry.ModBlocks;
import top.kebeimc.radiostation.registry.ModItems;
import top.kebeimc.radiostation.registry.ModTabs;

/**
 * 电台（Radio Station）主类。
 */
@Mod(RadioStationMod.MODID)
public class RadioStationMod {

    public static final String MODID = "radiostation";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RadioStationMod(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();

        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModTabs.TABS.register(modEventBus);

        LOGGER.info("[电台] 模组加载完成");
    }
}
