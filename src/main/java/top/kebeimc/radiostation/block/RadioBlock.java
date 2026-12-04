package top.kebeimc.radiostation.block;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import top.kebeimc.radiostation.block.entity.RadioBlockEntity;
import top.kebeimc.radiostation.client.HandheldRadioHost;
import top.kebeimc.radiostation.client.RadioScreen;
import top.kebeimc.radiostation.registry.ModItems;

public class RadioBlock extends Block implements EntityBlock {

    public RadioBlock(Properties props) {
        super(props);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RadioBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            Minecraft mc = Minecraft.getInstance();
            // 拿着手持收音机点方块 = 用手持机遥控：播放跟随玩家，切走物品立刻停
            if (mc.player != null && (mc.player.getMainHandItem().is(ModItems.PORTABLE_RADIO.get())
                    || mc.player.getOffhandItem().is(ModItems.PORTABLE_RADIO.get()))) {
                mc.setScreen(new RadioScreen(new HandheldRadioHost(mc.player)));
                return InteractionResult.SUCCESS;
            }
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof RadioBlockEntity radio) {
                mc.setScreen(new RadioScreen(radio));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof RadioBlockEntity radio && radio.isPlaying() ? 15 : 0;
    }
}
