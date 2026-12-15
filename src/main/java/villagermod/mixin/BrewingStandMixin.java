package villagermod.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BrewingStandBlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import villagermod.item.ModItems; // Hãy trỏ đúng thư mục item của ông
import villagermod.util.PotionMixer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Mixin(BrewingStandBlockEntity.class)
public class BrewingStandMixin {

    // 1. CHẤP NHẬN VẬT PHẨM VÀO KHE CẮM
    @Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
    public void onIsValid(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (slot == 3 && stack.getItem().toString().contains("large_flask")) {
            cir.setReturnValue(true); // Cho phép nhét Flask lên trên
        }
        if (slot == 4 && stack.isOf(ModItems.MIXING_POWDER)) {
            cir.setReturnValue(true); // Cho phép nhét Bột vào khe nhiên liệu
        }
    }

    // 3. THỰC THI THUẬT TOÁN VÀ RÚT NĂNG LƯỢNG
    @Inject(method = "craft", at = @At("HEAD"), cancellable = true)
    private static void onCraft(World world, BlockPos pos, DefaultedList<ItemStack> slots, CallbackInfo ci) {
        ItemStack ingredient = slots.get(3);

        if (ingredient.getItem().toString().contains("large_flask")) {

            // ==========================================
            // THỬ THÁCH NHÂN PHẨM: 10% TỶ LỆ NỔ TUNG LÒ!
            // ==========================================
            // Lấy một số ngẫu nhiên từ 0.0 đến 1.0. Nếu nhỏ hơn 0.10 thì kích hoạt bẫy
            if (world.random.nextFloat() < 0.10f) {
                // Tạo một vụ nổ (Tâm nổ ở giữa block).
                // Sức mạnh 2.0f (Nhỏ hơn Creeper là 3.0f) đủ để phá nát cái bàn và bay màu số thuốc bên trong!
                world.createExplosion(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2.3f, World.ExplosionSourceType.BLOCK);

                ci.cancel(); // Hủy bỏ event craft nguyên bản
                return;      // Dừng thuật toán ngay lập tức, dọn xác cái máy đi là vừa!
            }

            // ==========================================
            // TẠI ĐÂY LÀ 90% THÀNH CÔNG (Thuật toán cũ)
            // ==========================================
            // 3.1. Gom nhặt 3 bình thuốc nhỏ
            List<ItemStack> smallBottles = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                if (slots.get(i).contains(DataComponentTypes.POTION_CONTENTS)) {
                    smallBottles.add(slots.get(i));
                }
            }

            // 3.2. Gọi thuật toán cân bằng siêu cấp!
            List<StatusEffectInstance> mixedEffects = PotionMixer.calculateMixedEffects(smallBottles);

            // 3.3. Bơm hỗn hợp vào Large Flask
            ingredient.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(
                    Optional.empty(), Optional.empty(), mixedEffects
            ));

            net.minecraft.nbt.NbtCompound nbt = ingredient.getOrDefault(DataComponentTypes.CUSTOM_DATA, net.minecraft.component.type.NbtComponent.DEFAULT).copyNbt();
            nbt.putInt("FlaskLevel", 3);
            ingredient.set(DataComponentTypes.CUSTOM_DATA, net.minecraft.component.type.NbtComponent.of(nbt));

            // 3.4. Trả lại vỏ chai thủy tinh rỗng
            for (int i = 0; i < 3; i++) {
                if (!slots.get(i).isEmpty()) {
                    slots.set(i, new ItemStack(Items.GLASS_BOTTLE));
                }
            }

            // 3.5. [QUAN TRỌNG] Reset năng lượng về 0
            net.minecraft.block.entity.BlockEntity entity = world.getBlockEntity(pos);
            if (entity instanceof BrewingStandBlockEntity blockEntity) {
                ((BrewingStandAccessor) blockEntity).setFuel(0);
                blockEntity.markDirty();
            }

            // Đóng nắp, phát tiếng xèo xèo và hủy craft mặc định
            world.syncWorldEvent(1035, pos, 0);
            ci.cancel();
        }
    }
    // 2. KIỂM TRA ĐIỀU KIỆN (Khi nào cho phép máy chạy)
    @Inject(method = "canCraft", at = @At("HEAD"), cancellable = true)
    private static void onCanCraft(net.minecraft.recipe.BrewingRecipeRegistry registry, DefaultedList<ItemStack> slots, CallbackInfoReturnable<Boolean> cir) {
        ItemStack ingredient = slots.get(3);

        // KIỂM TRA LUẬT CHƠI MỚI: Nếu nguyên liệu là Large Flask
        if (ingredient.getItem().toString().contains("large_flask")) {

            // Flask bắt buộc phải đang rỗng nước
            net.minecraft.component.type.NbtComponent customData = ingredient.getOrDefault(DataComponentTypes.CUSTOM_DATA, net.minecraft.component.type.NbtComponent.DEFAULT);
            if (customData.copyNbt().getInt("FlaskLevel") > 0) {
                cir.setReturnValue(false);
                return;
            }

            // [SỬA MỚI Ở ĐÂY]: Đếm chính xác số lượng bình thuốc nhỏ
            int potionCount = 0;
            for (int i = 0; i < 3; i++) {
                // Kiểm tra xem khe đó có đồ không, và đồ đó có chứa dữ liệu Potion không
                if (!slots.get(i).isEmpty() && slots.get(i).contains(DataComponentTypes.POTION_CONTENTS)) {
                    potionCount++;
                }
            }

            // Chỉ trả về TRUE (cho máy chạy) nếu đếm đủ đúng 3 bình
            cir.setReturnValue(potionCount == 3);
        }
        // KHÓA AN TOÀN: Không cho phép dùng Mixing Powder để pha chế thuốc Vanilla thông thường
        else if (slots.get(4).isOf(ModItems.MIXING_POWDER)) {
            cir.setReturnValue(false);
        }
    }
    // 4. TIÊU THỤ NHIÊN LIỆU (Chỉ trừ bột khi BẮT ĐẦU nấu)
    @Inject(method = "tick", at = @At("HEAD"))
    private static void onTick(World world, BlockPos pos, BlockState state, BrewingStandBlockEntity blockEntity, CallbackInfo ci) {
        BrewingStandAccessor accessor = (BrewingStandAccessor) blockEntity;
        ItemStack fuelSlot = blockEntity.getStack(4);
        ItemStack ingredient = blockEntity.getStack(3);

        // Nếu máy đang rỗng năng lượng và có nhét Mixing Powder
        if (accessor.getFuel() <= 0 && fuelSlot.isOf(ModItems.MIXING_POWDER)) {

            // CHỈ KIỂM TRA KHI NGUYÊN LIỆU LÀ LARGE FLASK
            if (ingredient.getItem().toString().contains("large_flask")) {

                // Flask bắt buộc phải đang rỗng nước
                net.minecraft.component.type.NbtComponent customData = ingredient.getOrDefault(DataComponentTypes.CUSTOM_DATA, net.minecraft.component.type.NbtComponent.DEFAULT);
                if (customData.copyNbt().getInt("FlaskLevel") > 0) return;

                // Đếm xem có đủ 3 bình thuốc không
                int potionCount = 0;
                for (int i = 0; i < 3; i++) {
                    if (!blockEntity.getStack(i).isEmpty() && blockEntity.getStack(i).contains(DataComponentTypes.POTION_CONTENTS)) {
                        potionCount++;
                    }
                }

                // NẾU HOÀN TOÀN ĐỦ 3 BÌNH VÀ FLASK RỖNG -> MỚI TRỪ 1 BỘT ĐỂ MÁY CHẠY
                if (potionCount == 3) {
                    accessor.setFuel(1); // Nạp đúng 1 vạch năng lượng để kích hoạt thanh tiến trình
                    fuelSlot.decrement(1); // Trừ đi 1 Bột
                    blockEntity.markDirty();
                }
            }
        }
    }
}