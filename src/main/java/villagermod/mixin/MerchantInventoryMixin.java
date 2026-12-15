package villagermod.mixin;

import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.*;
import net.minecraft.village.Merchant;
import net.minecraft.village.MerchantInventory;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

@Mixin(MerchantInventory.class)
public abstract class MerchantInventoryMixin {

    @Shadow @Final private Merchant merchant;
    @Shadow public abstract ItemStack getStack(int slot);

    @Inject(method = "updateOffers", at = @At("HEAD"))
    private void onDynamicAnvilRepair(CallbackInfo ci) {

        // 1. DỌN DẸP GIAO DỊCH ẢO CŨ
        this.merchant.getOffers().removeIf(offer -> offer.getMaxUses() == 100 && offer.getMerchantExperience() == 0);

        ItemStack slot0 = this.getStack(0);
        ItemStack slot1 = this.getStack(1);

        if (slot0.isEmpty() || !slot0.isDamaged() || !slot1.isOf(Items.EMERALD)) return;

        Item item = slot0.getItem();

        // 2. PHÂN LOẠI VẬT PHẨM (Rìu - AxeItem vừa là vũ khí vừa là công cụ)
        boolean isWeapon = item instanceof SwordItem || item instanceof AxeItem || item instanceof BowItem || item instanceof CrossbowItem || item instanceof TridentItem || item instanceof MaceItem;
        boolean isArmor = item instanceof ArmorItem || item instanceof ShieldItem;
        boolean isTool = item instanceof PickaxeItem || item instanceof ShovelItem || item instanceof AxeItem || item instanceof HoeItem || item instanceof ShearsItem || item instanceof FishingRodItem || item instanceof BrushItem || item instanceof FlintAndSteelItem;

        // 3. KIỂM TRA ĐÚNG NGHỀ - ĐÚNG VIỆC (VÀ ĐỒNG BỘ CLIENT/SERVER)
        int villagerLevel = 5;
        boolean validProfessionAndItem = false;

        if (this.merchant instanceof VillagerEntity villager) {
            VillagerProfession profession = villager.getVillagerData().getProfession();
            villagerLevel = villager.getVillagerData().getLevel();

            // Server: Kiểm tra nghiêm ngặt nghề nào sửa đồ nấy
            if (profession == VillagerProfession.WEAPONSMITH && isWeapon) validProfessionAndItem = true;
            else if (profession == VillagerProfession.ARMORER && isArmor) validProfessionAndItem = true;
            else if (profession == VillagerProfession.TOOLSMITH && isTool) validProfessionAndItem = true;

        } else {
            // Client: Nếu món đồ thuộc 1 trong 3 nhóm, cho phép hiển thị để vẽ đồ họa
            if (isWeapon || isArmor || isTool) validProfessionAndItem = true;
        }

        if (!validProfessionAndItem) return; // Không đúng nghề hoặc không phải đồ bọc thép/vũ khí/công cụ thì hủy

        // 4. TÍNH TOÁN HIỆU SUẤT THEO TIER VÀ LEVEL
        double baseDurabilityPerEmerald = 0;
        boolean canRepair = false;
        String itemName = net.minecraft.registry.Registries.ITEM.getId(item).toString().toLowerCase();

        // Level 1: Đồ Gỗ, Đá, Vàng, Da, Xích, Cung, Kéo, Cần câu, Bàn chải, Bật lửa...
        if (itemName.contains("wood") || itemName.contains("stone") || itemName.contains("gold") ||
                itemName.contains("leather") || itemName.contains("chainmail") ||
                (itemName.contains("bow") && !itemName.contains("crossbow")) ||
                itemName.contains("shears") || itemName.contains("fishing_rod") ||
                itemName.contains("brush") || itemName.contains("flint_and_steel")) {
            baseDurabilityPerEmerald = 20.0; canRepair = villagerLevel >= 1;
        }
        // Level 2: Đồ Sắt, Nỏ, Khiên
        else if (itemName.contains("iron") || itemName.contains("crossbow") || itemName.contains("shield")) {
            baseDurabilityPerEmerald = 20.0; canRepair = villagerLevel >= 2;
        }
        // Level 4: Đồ Kim Cương
        else if (itemName.contains("diamond") || itemName.contains("lance")) {
            baseDurabilityPerEmerald = 20.0; canRepair = villagerLevel >= 4;
        }
        // Level 5: Đồ Netherite, Đinh ba, Chùy, Mũ Rùa
        else if (itemName.contains("netherite") || itemName.contains("trident") || itemName.contains("mace") || itemName.contains("turtle")) {
            baseDurabilityPerEmerald = 20.0; canRepair = villagerLevel >= 5;
        }

        // ĐIỀU KIỆN MỚI: ÉP LEVEL 3 CHO ĐỒ CÓ PHÙ PHÉP (ENCHANTED)
        if (canRepair && slot0.hasEnchantments() && villagerLevel < 3) {
            canRepair = false;
        }

        if (!canRepair) return;

        // 5. ÁP DỤNG THUẾ ENCHANT
        int enchantCount = slot0.getEnchantments().getSize();
        double penalty = 1.0 + (enchantCount * 0.5);
        int finalDurabilityPerEmerald = (int) Math.max(1, baseDurabilityPerEmerald / penalty);

        // 6. CƠ CHẾ SỬA DẦN (PARTIAL REPAIR)
        int currentDamage = slot0.getDamage();
        int emeraldsProvided = slot1.getCount();

        int maxEmeraldsNeeded = (int) Math.ceil((double) currentDamage / finalDurabilityPerEmerald);
        int emeraldsToConsume = Math.min(emeraldsProvided, maxEmeraldsNeeded);

        int damageRestored = emeraldsToConsume * finalDurabilityPerEmerald;
        int newDamage = Math.max(0, currentDamage - damageRestored);

        ItemStack resultStack = slot0.copy();
        resultStack.setDamage(newDamage);

        // 7. TẠO GIAO DỊCH ẢO VÀ BƠM VÀO NÃO DÂN LÀNG/CLIENT
        TradeOffer dynamicOffer = new TradeOffer(
                new TradedItem(item, 1),
                Optional.of(new TradedItem(Items.EMERALD, emeraldsToConsume)),
                resultStack,
                100, 0, 0.0F
        );

        this.merchant.getOffers().add(dynamicOffer);
    }
}