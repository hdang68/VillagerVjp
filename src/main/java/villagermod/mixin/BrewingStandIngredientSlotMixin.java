package villagermod.mixin; // Nhớ đổi tên package nếu của ông khác

import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Dùng targets = "..." để chọc vào class ẩn của giao diện Lò pha thuốc
@Mixin(targets = "net.minecraft.screen.BrewingStandScreenHandler$IngredientSlot")
public class BrewingStandIngredientSlotMixin {

    @Inject(method = "canInsert", at = @At("HEAD"), cancellable = true)
    public void onCanInsert(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        // Nếu cầm Large Flask -> Cho phép nhét vào ô trên cùng
        if (stack.getItem().toString().contains("large_flask")) {
            cir.setReturnValue(true);
        }
    }
}