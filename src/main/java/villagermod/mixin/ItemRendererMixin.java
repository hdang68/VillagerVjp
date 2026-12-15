package villagermod.mixin;

import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagermod.VillagerModClient;
import villagermod.item.ModItems;

@Mixin(ItemRenderer.class)
public class ItemRendererMixin {

    @Unique
    private static final ThreadLocal<LivingEntity> villagermod$CURRENT_ENTITY = new ThreadLocal<>();

    @Inject(
        method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/world/World;III)V",
        at = @At("HEAD")
    )
    private void villagermod$captureEntity(LivingEntity entity, ItemStack stack, ModelTransformationMode renderMode, boolean leftHand, MatrixStack matrices, VertexConsumerProvider vertexConsumers, World world, int light, int overlay, int seed, CallbackInfo ci) {
        villagermod$CURRENT_ENTITY.set(entity);
    }

    @Inject(
        method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/world/World;III)V",
        at = @At("RETURN")
    )
    private void villagermod$releaseEntity(LivingEntity entity, ItemStack stack, ModelTransformationMode renderMode, boolean leftHand, MatrixStack matrices, VertexConsumerProvider vertexConsumers, World world, int light, int overlay, int seed, CallbackInfo ci) {
        villagermod$CURRENT_ENTITY.remove();
    }

    @ModifyVariable(
        method = "renderItem(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IILnet/minecraft/client/render/model/BakedModel;)V",
        at = @At("HEAD"),
        argsOnly = true
    )
    private BakedModel villagermod$modifyLanceHeldModel(BakedModel model, ItemStack stack, ModelTransformationMode renderMode) {
        if (stack.isOf(ModItems.LANCE)) {
            // Khi không phải ở trong GUI (túi đồ/hotbar), trên mặt đất (ground), hoặc khung tranh (fixed) -> tức là đang cầm trên tay
            if (renderMode != ModelTransformationMode.GUI 
                && renderMode != ModelTransformationMode.GROUND 
                && renderMode != ModelTransformationMode.FIXED) {

                LivingEntity entity = villagermod$CURRENT_ENTITY.get();
                boolean isUsing = entity != null && entity.isUsingItem() && entity.getActiveItem() == stack;

                if (isUsing && (renderMode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND || renderMode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND)) {
                    BakedModel raisingModel = ((FabricBakedModelManager) MinecraftClient.getInstance().getBakedModelManager())
                        .getModel(VillagerModClient.LANCE_IN_HAND_RAISING_ID);
                    if (raisingModel != null && raisingModel != MinecraftClient.getInstance().getBakedModelManager().getMissingModel()) {
                        return raisingModel;
                    }
                }

                BakedModel heldModel = ((FabricBakedModelManager) MinecraftClient.getInstance().getBakedModelManager())
                    .getModel(VillagerModClient.LANCE_IN_HAND_ID);
                if (heldModel != null && heldModel != MinecraftClient.getInstance().getBakedModelManager().getMissingModel()) {
                    return heldModel;
                }
            }
        }
        return model;
    }
}
