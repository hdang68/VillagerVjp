package villagermod.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagermod.access.TroughSeeker;
import villagermod.block.EatFromTroughGoal;


@Mixin(MobEntity.class)
public abstract class AnimalEntityMixin implements TroughSeeker {

    @Shadow public GoalSelector goalSelector;

    @Unique private BlockPos troughTarget = null;

    @Override
    public void setTroughTarget(BlockPos pos) { this.troughTarget = pos; }

    @Override
    public BlockPos getTroughTarget() { return this.troughTarget; }

    // 🌟 SỬA TẠI ĐÂY: Tiêm thẳng vào hàm Khởi tạo (Constructor) của thực thể.
    // Đảm bảo 100% con thú nào đẻ ra cũng được cấy não!
    @Inject(method = "<init>", at = @At("TAIL"))
    private void injectTroughGoal(EntityType<? extends MobEntity> entityType, World world, CallbackInfo ci) {
        if ((Object) this instanceof AnimalEntity animal) {

            // 🌟 SỬA TẠI ĐÂY: Đặt mức ưu tiên = 1 (Rất cao).
            // Khi nghe gọi, nó sẽ bỏ đi dạo, bỏ ngó nghiêng để lao đi ăn ngay!
            this.goalSelector.add(1, new EatFromTroughGoal(animal));
        }
    }
}