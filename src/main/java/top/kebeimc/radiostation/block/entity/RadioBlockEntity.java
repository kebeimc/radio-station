package top.kebeimc.radiostation.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import top.kebeimc.radiostation.registry.ModBlockEntities;

public class RadioBlockEntity extends BlockEntity implements top.kebeimc.radiostation.RadioHost {

    private String station = "";
    private String mp3File = "";
    private boolean playing = false;

    public RadioBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RADIO.get(), pos, state);
    }

    public String getStation() {
        return station;
    }

    public String getMp3File() {
        return mp3File;
    }

    public boolean isPlaying() {
        return playing;
    }

    public void setStation(String station) {
        this.station = station;
        this.mp3File = "";
        this.playing = true;
        setChanged();
    }

    public void setMp3(String mp3File) {
        this.mp3File = mp3File;
        this.station = "";
        this.playing = true;
        setChanged();
    }

    public void stop() {
        this.playing = false;
        setChanged();
    }

    @Override
    public net.minecraft.core.BlockPos anchorPos() {
        return this.getBlockPos();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("station", station);
        tag.putString("mp3File", mp3File);
        tag.putBoolean("playing", playing);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.station = tag.getString("station");
        this.mp3File = tag.getString("mp3File");
        this.playing = tag.getBoolean("playing");
    }
}
