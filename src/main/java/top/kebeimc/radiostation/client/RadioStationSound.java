package top.kebeimc.radiostation.client;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * 内置电台的循环声音实例：位置固定在收音机方块上（MC 自带距离衰减），
 * 我们可以随时停止，暂停则通过把音量压到 0 实现（MC 的已播放声音不支持 seek）。
 */
public class RadioStationSound extends AbstractSoundInstance {

    private volatile boolean paused;
    private volatile boolean stopped;
    private volatile float baseVolume = 1.0F;

    public RadioStationSound(SoundEvent event, BlockPos pos) {
        this(event, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
    }

    public RadioStationSound(SoundEvent event, double x, double y, double z) {
        super(event, SoundSource.RECORDS, RandomSource.create());
        this.volume = 1.0F;
        this.looping = true;
        this.attenuation = SoundInstance.Attenuation.LINEAR;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public void setPaused(boolean value) {
        this.paused = value;
    }

    public boolean isPaused() {
        return paused;
    }

    public boolean isStopped() {
        return stopped;
    }

    public void markStopped() {
        this.stopped = true;
    }

    public void setBaseVolume(float value) {
        this.baseVolume = value;
    }

    /** 手持时每 tick 跟随玩家位置。 */
    public void setPos(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public float getVolume() {
        return paused ? 0.0F : this.baseVolume;
    }
}
