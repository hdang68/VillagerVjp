package villagermod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import villagermod.block.ModBlocks;
import villagermod.item.ModItems;

public class VillagerModClient implements ClientModInitializer {
    public static final Identifier LANCE_IN_HAND_ID = Identifier.of("villagervjp", "item/lanceinhand");
    public static final Identifier LANCE_IN_HAND_RAISING_ID = Identifier.of("villagervjp", "item/lanceinhand_raising");

    @Override
    public void onInitializeClient() {
        // Đăng ký nạp model cầm trên tay cho cây thương (Lance)
        ModelLoadingPlugin.register(pluginContext -> {
            pluginContext.addModels(LANCE_IN_HAND_ID, LANCE_IN_HAND_RAISING_ID);
        });

        // Đăng ký predicate "throwing" khi người chơi giương thương
        ModelPredicateProviderRegistry.register(ModItems.LANCE, Identifier.ofVanilla("throwing"), (stack, world, entity, seed) -> {
            return (entity != null && entity.isUsingItem() && entity.getActiveItem() == stack) ? 1.0F : 0.0F;
        });

        // --- THÊM DÒNG NÀY ĐỂ KÍNH TRONG SUỐT ---
// Đổi từ getCutout() sang getTranslucent()
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getTranslucent(), ModBlocks.SMALL_FLASK_BLOCK, ModBlocks.LARGE_FLASK_BLOCK);
        ModelPredicateProviderRegistry.register(ModItems.LARGE_FLASK, Identifier.of("villagervjp", "fill_level"), (stack, world, entity, seed) -> {
            NbtComponent customData = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT);
            int level = customData.copyNbt().getInt("FlaskLevel");
            return level / 3.0F;
        });

        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> {
            if (tintIndex > 0) {
                NbtComponent customData = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT);
                if (customData.copyNbt().getInt("FlaskLevel") > 0) {
                    PotionContentsComponent contents = stack.getOrDefault(DataComponentTypes.POTION_CONTENTS, PotionContentsComponent.DEFAULT);
                    return contents.getColor();
                }
            }
            return -1;
        }, ModItems.LARGE_FLASK);

        // ĐĂNG KÝ BỘ TÔ MÀU CHO BLOCK
        ColorProviderRegistry.BLOCK.register((state, world, pos, tintIndex) -> {
            if (world != null && pos != null && tintIndex == 0) {
                net.minecraft.block.entity.BlockEntity be = world.getBlockEntity(pos);
                if (be instanceof villagermod.block.FlaskBlockEntity flaskEntity) {
                    ItemStack storedFlask = flaskEntity.getStoredFlask();
                    if (storedFlask.contains(DataComponentTypes.POTION_CONTENTS)) {
                        return storedFlask.get(DataComponentTypes.POTION_CONTENTS).getColor();
                    }
                }
            }
            return -1;
        }, villagermod.block.ModBlocks.SMALL_FLASK_BLOCK, villagermod.block.ModBlocks.LARGE_FLASK_BLOCK);
    }
}
