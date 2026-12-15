package villagermod.mixin;

import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(IronGolemEntity.class)
public class IronGolemFriendlyFireMixin {

    // Can thiệp ngay vào hàm nhận sát thương của Golem
    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void ignoreVillagerAttacks(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {

        // Kiểm tra xem kẻ gây sát thương có phải là Dân làng không
        if (source.getAttacker() instanceof VillagerEntity) {

            // Nếu đúng là Dân làng -> Hủy bỏ sát thương ngay lập tức!
            cir.setReturnValue(false);
        }
    }
}