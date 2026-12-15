package villagermod.mixin; // Đổi lại package nếu cần

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.VillagerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    // Ghi đè hệ thống tính toán thời gian vung tay gốc của Game
    @Inject(method = "getHandSwingDuration", at = @At("HEAD"), cancellable = true)
    private void slowDownVillagerSwing(CallbackInfoReturnable<Integer> cir) {
        // Nếu sinh vật đang chuẩn bị vung tay là Dân Làng
        if ((Object) this instanceof VillagerEntity) {
            // Ép thời gian vung kéo dài đúng 10 ticks (Thay vì 6 ticks quá nhanh)
            cir.setReturnValue(10);
        }
    }
}