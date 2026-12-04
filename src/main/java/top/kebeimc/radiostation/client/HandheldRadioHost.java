package top.kebeimc.radiostation.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import top.kebeimc.radiostation.RadioHost;

/** 手持收音机的载体：没有方块坐标，播放位置跟随玩家。 */
public class HandheldRadioHost implements RadioHost {

    private final Player player;

    public HandheldRadioHost(Player player) {
        this.player = player;
    }

    @Nullable
    @Override
    public BlockPos anchorPos() {
        return null;
    }

    @Override
    public void setStation(String key) {
    }

    @Override
    public void setMp3(String name) {
    }

    @Override
    public void stop() {
        RadioAudioManager.stopAll();
    }
}
