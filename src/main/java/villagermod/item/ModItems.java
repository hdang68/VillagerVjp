package villagermod.item;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ToolMaterials;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModItems {

    // Đăng ký Item Thương (Lance / Spear) với tầm đánh ~3.8m và tốc độ đánh đâm dứt khoát
    public static final Item LANCE = Registry.register(
            Registries.ITEM,
            Identifier.of("villagervjp", "lance"),
            new LanceItem(ToolMaterials.IRON, new Item.Settings()
                    .maxDamage(ToolMaterials.IRON.getDurability())
                    .attributeModifiers(LanceItem.createLanceAttributeModifiers(ToolMaterials.IRON, 3, -2.6f, 0.8)))
    );

    // Khai báo và đăng ký Bột mix thuốc
    public static final Item MIXING_POWDER = Registry.register(
            Registries.ITEM,
            Identifier.of("villagervjp", "mixing_powder"),
            new Item(new Item.Settings())
    );

    public static void registerModItems() {
        System.out.println("Đăng ký Items cho Villager Mod!");

        // Đưa vũ khí vào kho đồ Creative
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            entries.add(LANCE);
        });
    }

    public static final Item LARGE_FLASK = net.minecraft.registry.Registry.register(
            net.minecraft.registry.Registries.ITEM,
            net.minecraft.util.Identifier.of("villagervjp", "large_flask"),
            new villagermod.item.LargeFlaskItem(new Item.Settings().maxCount(1)) // CHỈ 1 BÌNH/1 Ô ĐỒ
    );
}
