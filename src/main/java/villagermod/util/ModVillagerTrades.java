package villagermod.util;

import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;
import villagermod.item.ModItems; // Trỏ đúng file đăng ký Item của ông

public class ModVillagerTrades {

    public static void registerTrades() {
        // Can thiệp vào danh sách bán hàng của Cleric ở Cấp độ 5 (Master)
        TradeOfferHelper.registerVillagerOffers(VillagerProfession.CLERIC, 5, factories -> {
            factories.add((entity, random) -> {

                // Mức giá dao động: 8 + random từ 0 đến 4 -> Kết quả: 8, 9, 10, 11 hoặc 12 Ngọc Lục Bảo
                int emeraldCost = 8 + random.nextInt(5);

                return new TradeOffer(
                        new TradedItem(Items.EMERALD, emeraldCost), // Trả Ngọc Lục Bảo
                        new ItemStack(ModItems.MIXING_POWDER, 1),   // Nhận 1 Bột Mixing
                        3,      // Số lần trade tối đa trước khi bị khóa (Tương đương Chai EXP)
                        30,     // Kinh nghiệm dân làng nhận được
                        0.05f   // Hệ số nhân giá khi lạm phát (cung cầu)
                );
            });
        });
    }
}