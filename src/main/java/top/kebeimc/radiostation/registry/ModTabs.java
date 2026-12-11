package top.kebeimc.radiostation.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import top.kebeimc.radiostation.RadioStationMod;

public class ModTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RadioStationMod.MODID);

    public static final RegistryObject<CreativeModeTab> RADIO_TAB = TABS.register("radio_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("radiostation.creative_tab"))
                    .icon(() -> new ItemStack(ModItems.RADIO.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.RADIO.get());
                        output.accept(ModItems.PORTABLE_RADIO.get());
                        output.accept(ModItems.HEADPHONES.get());
                    })
                    .build());
}
