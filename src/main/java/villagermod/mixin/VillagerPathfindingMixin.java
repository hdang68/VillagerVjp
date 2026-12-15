package villagermod.mixin;

import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.VillagerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Chúng ta Mixin vào MobEntity vì hàm khoảng cách rơi nằm ở class gốc này
@Mixin(MobEntity.class)
public class VillagerPathfindingMixin {

    @Inject(method = "getSafeFallDistance", at = @At("HEAD"), cancellable = true)
    private void fearOfHeights(CallbackInfoReturnable<Integer> cir) {
        // Chỉ áp dụng "chứng sợ độ cao" này nếu sinh vật đó là Dân làng
        if ((Object) this instanceof VillagerEntity) {
            cir.setReturnValue(1); // Ép giới hạn: Chỉ dám bước hụt tối đa 1 block!
        }
    }
}