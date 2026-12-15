package villagermod.mixin;

import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import villagermod.item.ModItems; // Trỏ đúng đến file đăng ký Item của ông

@Mixin(targets = "net.minecraft.screen.BrewingStandScreenHandler$FuelSlot")
public class BrewingStandFuelSlotMixin {

    @Inject(method = "canInsert", at = @At("HEAD"), cancellable = true)
    public void onCanInsert(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        // Nếu cầm Mixing Powder -> Cho phép nhét vào ô nhiên liệu
        if (stack.isOf(ModItems.MIXING_POWDER)) {
            cir.setReturnValue(true);
        }
    }
}