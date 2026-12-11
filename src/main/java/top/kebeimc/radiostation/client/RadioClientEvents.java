package top.kebeimc.radiostation.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.kebeimc.radiostation.RadioStationMod;

/** 客户端每 tick 维护 MP3 播放状态（距离衰减、自动停止）。 */
@Mod.EventBusSubscriber(modid = RadioStationMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RadioClientEvents {

    private RadioClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            RadioAudioManager.tick();
        }
    }
}
