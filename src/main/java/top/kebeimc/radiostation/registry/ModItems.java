package top.kebeimc.radiostation.registry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import top.kebeimc.radiostation.RadioStationMod;

public class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, RadioStationMod.MODID);

    public static final RegistryObject<Item> RADIO = ITEMS.register("radio",
            () -> new BlockItem(ModBlocks.RADIO.get(), new Item.Properties()));

    public static final RegistryObject<Item> PORTABLE_RADIO = ITEMS.register("portable_radio",
            () -> new top.kebeimc.radiostation.item.PortableRadioItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> HEADPHONES = ITEMS.register("headphones",
            () -> new Item(new Item.Properties().stacksTo(1)));
}
