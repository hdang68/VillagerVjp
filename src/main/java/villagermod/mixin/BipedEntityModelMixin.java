package villagermod.mixin;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagermod.item.ModItems;

@Mixin(BipedEntityModel.class)
public class BipedEntityModelMixin<T extends LivingEntity> {
    @Shadow public ModelPart rightArm;
    @Shadow public ModelPart leftArm;
    @Shadow public ModelPart head;

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void villagermod$setLanceArmPose(T entity, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, CallbackInfo ci) {
        if (entity.isUsingItem() && entity.getActiveItem().isOf(ModItems.LANCE)) {
            boolean isRightArm = (entity.getMainArm() == Arm.RIGHT && entity.getActiveHand() == Hand.MAIN_HAND)
                              || (entity.getMainArm() == Arm.LEFT && entity.getActiveHand() == Hand.OFF_HAND);
            ModelPart arm = isRightArm ? this.rightArm : this.leftArm;

            // Giơ thẳng tay về phía trước theo hướng nhìn của đầu (crosshair)
            arm.pitch = -1.5707964F + this.head.pitch;
            arm.yaw = this.head.yaw + (isRightArm ? -0.1F : 0.1F);
            arm.roll = 0.0F;
        }
    }
}
