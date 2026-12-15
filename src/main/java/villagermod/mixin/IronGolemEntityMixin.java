package villagermod.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.passive.GolemEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IronGolemEntity.class)
public abstract class IronGolemEntityMixin extends GolemEntity {

    @Unique
    private int customAttackTimer = 0;

    protected IronGolemEntityMixin(EntityType<? extends GolemEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void onInit(EntityType<? extends IronGolemEntity> entityType, World world, CallbackInfo ci) {

        this.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0f);
        this.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.0f);
    }

    // [FIX 1]: Dùng tickMovement thay vì tick.
    // Iron Golem chắc chắn có hàm này, đảm bảo bộ đếm không bao giờ bị kẹt!
    @Inject(method = "tickMovement", at = @At("TAIL"))
    private void onTickMovement(CallbackInfo ci) {
        if (this.customAttackTimer > 0) {
            this.customAttackTimer--;
        }
    }

    @Inject(method = "handleStatus", at = @At("HEAD"))
    private void onHandleStatus(byte status, CallbackInfo ci) {
        if (status == 4) {
            // [FIX 2]: Kích hoạt bộ đếm chậm của chúng ta (10 ticks)
            this.customAttackTimer = 10;
            // ĐỒNG THỜI đánh thức hệ thống game, khai báo rõ là "Tôi vung TAY CHÍNH"
            this.swingHand(Hand.MAIN_HAND);
        }
    }

    @Override
    public float getHandSwingProgress(float tickDelta) {
        // [FIX 3]: Ghi đè tiến trình vung tay.
        // Thay vì vung cái vèo 6 ticks của Vanilla, ta ép nó chém một nhát thật nặng trong 10 ticks.
        if (this.customAttackTimer > 0) {
            return (10.0F - (float)this.customAttackTimer + tickDelta) / 10.0F;
        }
        return super.getHandSwingProgress(tickDelta);
    }
}