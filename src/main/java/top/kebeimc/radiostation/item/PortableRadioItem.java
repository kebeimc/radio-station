package top.kebeimc.radiostation.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import top.kebeimc.radiostation.client.HandheldRadioHost;
import top.kebeimc.radiostation.client.RadioScreen;

/** 手持收音机：右键打开控制面板，播放跟随玩家，收起物品即停。 */
public class PortableRadioItem extends Item {

    public PortableRadioItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            net.minecraft.client.Minecraft.getInstance()
                    .setScreen(new RadioScreen(new HandheldRadioHost(player)));
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
}
