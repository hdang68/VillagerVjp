package villagermod.mixin;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.IronGolemEntityRenderer;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@SuppressWarnings({"unchecked", "rawtypes"})
@Mixin(IronGolemEntityRenderer.class)
public abstract class IronGolemEntityRendererMixin extends MobEntityRenderer {

    public IronGolemEntityRendererMixin(EntityRendererFactory.Context context, EntityModel entityModel, float f) {
        super(context, entityModel, f);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void onInit(EntityRendererFactory.Context ctx, CallbackInfo ci) {
        this.features.clear();
        this.model = new PlayerEntityModel(ctx.getPart(EntityModelLayers.PLAYER), false);
        this.addFeature(new HeldItemFeatureRenderer(this, ctx.getHeldItemRenderer()));
    }

    // [FIX TEO NHỎ]: Ghi đè trực tiếp hàm Scale của hệ thống đồ họa.
    // Cách này giúp Golem KHÔNG BAO GIỜ bị teo nhỏ dù nhận sát thương hay chết!
    @Override
    protected void scale(net.minecraft.entity.LivingEntity entity, MatrixStack matrices, float amount) {
        matrices.scale(1.2F, 1.2F, 1.2F); // Phóng to 1.5 lần
        super.scale(entity, matrices, amount);
    }

    // Vẫn giữ setupTransforms nhưng CHỈ để ép tư thế tay cầm kiếm/khiên
    @Inject(method = "setupTransforms", at = @At("TAIL"))
    private void setArmPose(CallbackInfo ci) {
        if (this.model instanceof PlayerEntityModel playerModel) {
            playerModel.rightArmPose = BipedEntityModel.ArmPose.ITEM;
            playerModel.leftArmPose = BipedEntityModel.ArmPose.ITEM;
        }
    }

    @Inject(method = "getTexture(Lnet/minecraft/entity/passive/IronGolemEntity;)Lnet/minecraft/util/Identifier;", at = @At("HEAD"), cancellable = true)
    private void onGetTexture(IronGolemEntity ironGolemEntity, CallbackInfoReturnable<Identifier> cir) {
        // Tính toán tỷ lệ phần trăm máu hiện tại (từ 0.0 đến 1.0)
        float healthRatio = ironGolemEntity.getHealth() / ironGolemEntity.getMaxHealth();

        String textureName;

        // Phân loại 4 giai đoạn tổn thương dựa trên % máu
        if (healthRatio < 0.25F) {
            // Dưới 25% máu: Hỏng nặng nhất (Gần chết)
            textureName = "golem_player_crack_3.png";
        } else if (healthRatio < 0.50F) {
            // Dưới 50% máu: Hỏng vừa
            textureName = "golem_player_crack_2.png";
        } else if (healthRatio < 0.75F) {
            // Dưới 75% máu: Nứt nhẹ
            textureName = "golem_player_crack_1.png";
        } else {
            // Trên 75% máu: Khỏe mạnh, nguyên vẹn
            textureName = "golem_player.png";
        }

        // Trả về skin tương ứng
        cir.setReturnValue(Identifier.of("villagervjp", "textures/entity/golem/" + textureName));
    }
}