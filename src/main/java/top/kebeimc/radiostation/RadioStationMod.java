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
 * 为 1.20.1 Forge 加入一台可放置的收音机，支持收听内置电台频道，
 * 以及播放 config/radio/mp3 目录下的本地 MP3 文件。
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

        modEventBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) -> {
            e.enqueueWork(() -> {
                if (ModItems.HEADPHONES.isPresent()) {
                    LOGGER.info("[电台] 耳机已注册：{}", ModItems.HEADPHONES.getId());
                } else {
                    LOGGER.error("[电台] 耳机注册失败");
                }
                if (ModItems.PORTABLE_RADIO.isPresent()) {
                    LOGGER.info("[电台] 手持收音机已注册：{}", ModItems.PORTABLE_RADIO.getId());
                }
            });
        });
    }
}
