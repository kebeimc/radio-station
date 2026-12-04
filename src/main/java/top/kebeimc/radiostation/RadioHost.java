package top.kebeimc.radiostation;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/** 播放界面绑定的“载体”：放置的收音机方块，或手持收音机（跟随玩家）。 */
public interface RadioHost {

    /** 方块坐标；返回 null 表示手持，播放跟随玩家。 */
    @Nullable
    BlockPos anchorPos();

    void setStation(String key);

    void setMp3(String name);

    void stop();
}
