package villagermod.mixin;

import MOD.KnightProfessionRegistry;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.VillagerEntityRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BannerPatternsComponent;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.village.VillagerProfession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import villagermod.manager.VillagerSwingManager;

import java.util.HashMap;
import java.util.Map;

@SuppressWarnings({"unchecked", "rawtypes"})
@Mixin(VillagerEntityRenderer.class)
public abstract class VillagerEntityRendererMixin extends MobEntityRenderer<VillagerEntity, EntityModel<VillagerEntity>> {

    @Unique private static final int MAX_STEVE_SKINS = 25;
    @Unique private static final int MAX_ALEX_SKINS = 15;

    @Unique
    private PlayerEntityModel<VillagerEntity> steveModel;
    @Unique
    private PlayerEntityModel<VillagerEntity> alexModel;

    @Unique
    private ModelPart vanillaHat;
    @Unique
    private final Map<VillagerProfession, Identifier> professionHatTextures = new HashMap<>();

    public VillagerEntityRendererMixin(EntityRendererFactory.Context context, EntityModel entityModel, float f) {
        super(context, entityModel, f);
    }

    @Unique
    private boolean isKnight(VillagerEntity villager) {
        VillagerProfession profession = villager.getVillagerData().getProfession();
        return profession == KnightProfessionRegistry.KNIGHT 
            || "villagervjp:knight".equals(Registries.VILLAGER_PROFESSION.getId(profession).toString());
    }

    @Unique
    private PlayerEntityModel<VillagerEntity> createPlayerModel(EntityRendererFactory.Context ctx, boolean isSlim) {
        EntityModelLayer layer = isSlim ? EntityModelLayers.PLAYER_SLIM : EntityModelLayers.PLAYER;
        return new PlayerEntityModel<VillagerEntity>(ctx.getPart(layer), isSlim) {
            @Override
            public void setAngles(VillagerEntity entity, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch) {

                this.rightArmPose = BipedEntityModel.ArmPose.EMPTY;
                this.leftArmPose = BipedEntityModel.ArmPose.EMPTY;

                ItemStack mainHand = entity.getMainHandStack();
                if (mainHand.isOf(Items.BOW)) {
                    this.rightArmPose = BipedEntityModel.ArmPose.BOW_AND_ARROW;
                } else if (mainHand.isOf(Items.CROSSBOW)) {
                    this.rightArmPose = BipedEntityModel.ArmPose.CROSSBOW_HOLD;
                } else if (mainHand.isOf(Items.ENCHANTED_BOOK)) {
                    this.rightArmPose = BipedEntityModel.ArmPose.ITEM;
                    this.leftArmPose = BipedEntityModel.ArmPose.ITEM;
                } else if (mainHand.isOf(villagermod.item.ModItems.LANCE)) {
                    this.rightArmPose = BipedEntityModel.ArmPose.ITEM;
                } else if (!mainHand.isEmpty()) {
                    this.rightArmPose = BipedEntityModel.ArmPose.ITEM; // Nâng tay chuẩn bị
                }

                ItemStack offHand = entity.getOffHandStack();
                if (!offHand.isEmpty()) {
                    this.leftArmPose = BipedEntityModel.ArmPose.ITEM;
                }

                // Gọi Vanilla setup để chân bước đi mượt mà
                super.setAngles(entity, limbAngle, limbDistance, animationProgress, headYaw, headPitch);

                // Khóa dáng tay cho Lance (Hạ thấp tay và chĩa thẳng tới trước khi cưỡi ngựa)
                if (mainHand.isOf(villagermod.item.ModItems.LANCE) && isKnight(entity)) {
                    if (entity.hasVehicle()) {
                        this.rightArm.pitch = -0.55F; // Hạ thấp ngang sườn ngựa, kẹp thương chĩa thẳng tới trước
                        this.rightArm.yaw = -0.08F;   // Hơi khép nhẹ về trục giữa
                        this.rightArm.roll = 0.05F;   // Nghiêng nhẹ ra ngoài tránh cấn yên
                    }
                }

                // Khóa dáng tay cho sách
                if (mainHand.isOf(Items.ENCHANTED_BOOK)) {
                    this.rightArm.pitch = -2.2F;
                    this.leftArm.pitch = -2.2F;
                    this.rightArm.yaw = 0.3F;
                    this.leftArm.yaw = -0.3F;
                    this.rightArm.roll = 0.2F;
                    this.leftArm.roll = -0.2F;
                }

                // ==========================================================
                // [GHI ĐÈ TUYỆT ĐỐI]: HOẠT ẢNH VUNG TAY TOÁN HỌC TỰ CHẾ
                // ==========================================================
                Integer swingTick = VillagerSwingManager.TIMERS.getOrDefault(entity, 0);
                if (swingTick > 0) {
                    // Tiến trình chạy từ 0.0 -> 1.0 trong 10 ticks (0.5 giây)
                    float progress = (10.0F - swingTick) / 10.0F;
                    float swingAngle = MathHelper.sin(MathHelper.sqrt(progress) * 3.1415927F);

                    if (mainHand.isOf(villagermod.item.ModItems.LANCE)) {
                        // ĐÒN ĐÂM THƯƠNG: Đâm thẳng tới phía trước, không vung bổ qua đầu
                        float basePitch = entity.hasVehicle() ? -0.55F : -0.35F;
                        this.rightArm.pitch = basePitch - (swingAngle * 0.75F);
                        this.rightArm.yaw = -0.08F;
                        this.rightArm.roll = 0.0F;
                    } else {
                        // Bẻ khớp vai trực tiếp (Dùng dấu =, đè bẹp mọi khóa chặn của Vanilla)
                        this.rightArm.pitch = -0.5F - (swingAngle * 2.5F); // Chém gắt xuống
                        this.rightArm.yaw = swingAngle * 0.3F;             // Xoay nhẹ vai
                        this.rightArm.roll = 0.0F;                         // Không vặn cổ tay
                    }

                    // Học giả ném sách thì vung 2 tay
                    if (mainHand.isOf(Items.ENCHANTED_BOOK)) {
                        this.leftArm.pitch = -0.5F - (swingAngle * 2.5F);
                        this.leftArm.yaw = -swingAngle * 0.3F;
                        this.leftArm.roll = 0.0F;
                    }
                }

                // LUÔN LUÔN Bắt ống tay áo đi theo cánh tay vừa bị bẻ
                this.rightSleeve.copyTransform(this.rightArm);
                this.leftSleeve.copyTransform(this.leftArm);
            }
        };
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void onInit(EntityRendererFactory.Context ctx, CallbackInfo ci) {
        this.features.clear();
        this.steveModel = createPlayerModel(ctx, false);
        this.alexModel = createPlayerModel(ctx, true);
        this.model = this.steveModel;

        ModelPart villagerRoot = ctx.getPart(EntityModelLayers.VILLAGER);
        this.vanillaHat = villagerRoot.getChild("head").getChild("hat");

        BipedEntityModel innerArmor = new BipedEntityModel(ctx.getPart(EntityModelLayers.PLAYER_INNER_ARMOR));
        BipedEntityModel outerArmor = new BipedEntityModel(ctx.getPart(EntityModelLayers.PLAYER_OUTER_ARMOR));
        this.addFeature(new ArmorFeatureRenderer(this, innerArmor, outerArmor, ctx.getModelManager()) {
            @Override
            public void render(MatrixStack matrices, net.minecraft.client.render.VertexConsumerProvider vertexConsumers, int light, net.minecraft.entity.LivingEntity entity, float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
                if (entity instanceof VillagerEntity villager && isKnight(villager)) {
                    // Không render giáp 3D vanilla để lộ trọn vẹn skin hiệp sĩ theo level từ 1 đến 5
                    return;
                }
                super.render(matrices, vertexConsumers, light, entity, limbAngle, limbDistance, tickDelta, animationProgress, headYaw, headPitch);
            }
        });
        this.addFeature(new HeldItemFeatureRenderer(this, ctx.getHeldItemRenderer()));

        this.addFeature(new net.minecraft.client.render.entity.feature.FeatureRenderer<VillagerEntity, EntityModel<VillagerEntity>>(this) {
            private final ItemStack[] cachedClericCapes = new ItemStack[6];
            @Override
            public void render(MatrixStack matrices, net.minecraft.client.render.VertexConsumerProvider vertexConsumers, int light, VillagerEntity villager, float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
                VillagerProfession profession = villager.getVillagerData().getProfession();

                // 1. Phụ kiện nón/mũ/kính Vanilla trực tiếp theo nghề nghiệp (loại trừ Cleric và Hiệp sĩ)
                if (profession != VillagerProfession.NONE && profession != VillagerProfession.CLERIC && !isKnight(villager) && vanillaHat != null) {
                    Identifier texture = professionHatTextures.computeIfAbsent(profession, prof -> {
                        Identifier id = Registries.VILLAGER_PROFESSION.getId(prof);
                        return Identifier.of(id.getNamespace(), "textures/entity/villager/profession/" + id.getPath() + ".png");
                    });

                    float yOffset = 0.125F;
                    if (profession == VillagerProfession.FARMER) {
                        yOffset = 0.0625F; // Mũ nông dân hạ xuống 1 pixel (0.0F + 1/16 = 0.0625F)
                    } else if (profession == VillagerProfession.FISHERMAN 
                            || profession == VillagerProfession.FLETCHER 
                            || profession == VillagerProfession.CARTOGRAPHER) {
                        yOffset = 0.0F; // Nâng lên 2 pixel so với chuẩn
                    }

                    matrices.push();
                    ((PlayerEntityModel<VillagerEntity>) this.getContextModel()).head.rotate(matrices);
                    matrices.translate(0.0F, yOffset, 0.0F);
                    matrices.scale(1.03F, 1.03F, 1.03F);
                    VertexConsumer vertexConsumer = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(texture));
                    vanillaHat.render(matrices, vertexConsumer, light, OverlayTexture.DEFAULT_UV);
                    matrices.pop();
                }

                // 2. Mũ Phễu (Hopper + Basalt) đặc trưng cũ của Mục sư (Cleric)
                if (profession == VillagerProfession.CLERIC) {
                    matrices.push();
                    ((PlayerEntityModel<VillagerEntity>) this.getContextModel()).head.rotate(matrices);
                    matrices.translate(0.0f, -0.55f, 0.0f);
                    matrices.scale(0.6f, 0.6f, 0.6f);
                    matrices.translate(-0.5f, -0.7f, -0.5f);
                    net.minecraft.client.MinecraftClient.getInstance().getBlockRenderManager().renderBlockAsEntity(net.minecraft.block.Blocks.HOPPER.getDefaultState(), matrices, vertexConsumers, light, OverlayTexture.DEFAULT_UV);
                    matrices.pop();

                    matrices.push();
                    ((PlayerEntityModel<VillagerEntity>) this.getContextModel()).head.rotate(matrices);
                    matrices.translate(0.0f, -0.35f, 0.0f);
                    matrices.scale(0.9f, 0.05f, 0.9f);
                    net.minecraft.client.MinecraftClient.getInstance().getItemRenderer().renderItem(villager, new ItemStack(Items.BASALT), net.minecraft.client.render.model.json.ModelTransformationMode.HEAD, false, matrices, vertexConsumers, villager.getWorld(), light, OverlayTexture.DEFAULT_UV, villager.getId());
                    matrices.pop();
                }

                // 3. Áo choàng cờ đặc biệt dành riêng cho Học giả (Librarian)
                if (profession == VillagerProfession.LIBRARIAN) {
                    int level = villager.getVillagerData().getLevel();
                    if (level < 1 || level > 5) level = 1;

                    if (this.cachedClericCapes[level] == null) {
                        Item bannerItem;
                        DyeColor bannerColor;

                        switch (level) {
                            case 1:
                            case 2:
                                bannerItem = Items.WHITE_BANNER;
                                bannerColor = DyeColor.WHITE;
                                break;
                            case 3:
                                bannerItem = Items.BLUE_BANNER;
                                bannerColor = DyeColor.BLUE;
                                break;
                            case 4:
                                bannerItem = Items.RED_BANNER;
                                bannerColor = DyeColor.RED;
                                break;
                            case 5:
                                bannerItem = Items.PURPLE_BANNER;
                                bannerColor = DyeColor.PURPLE;
                                break;
                            default:
                                bannerItem = Items.WHITE_BANNER;
                                bannerColor = DyeColor.WHITE;
                        }

                        ItemStack cape = new ItemStack(bannerItem);

                        try {
                            var patternRegistry = villager.getWorld().getRegistryManager().getWrapperOrThrow(RegistryKeys.BANNER_PATTERN);

                            var saltireKey = net.minecraft.registry.RegistryKey.of(RegistryKeys.BANNER_PATTERN, net.minecraft.util.Identifier.of("minecraft", "cross"));
                            var crossKey = net.minecraft.registry.RegistryKey.of(RegistryKeys.BANNER_PATTERN, net.minecraft.util.Identifier.of("minecraft", "straight_cross"));
                            var borderKey = net.minecraft.registry.RegistryKey.of(RegistryKeys.BANNER_PATTERN, net.minecraft.util.Identifier.of("minecraft", "border"));

                            BannerPatternsComponent patterns = new BannerPatternsComponent.Builder()
                                    .add(patternRegistry.getOrThrow(saltireKey), DyeColor.BLACK)
                                    .add(patternRegistry.getOrThrow(crossKey), bannerColor)
                                    .add(patternRegistry.getOrThrow(borderKey), DyeColor.BLACK)
                                    .add(patternRegistry.getOrThrow(borderKey), DyeColor.BLACK)
                                    .build();

                            cape.set(DataComponentTypes.BANNER_PATTERNS, patterns);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }

                        this.cachedClericCapes[level] = cape;
                    }

                    matrices.push();
                    ((PlayerEntityModel<VillagerEntity>) this.getContextModel()).body.rotate(matrices);
                    matrices.translate(0.0f, 1.48f, 0.5f);
                    matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(.0f));
                    matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(187.0f));
                    matrices.scale(0.55f, 0.5f, 0.5f);
                    net.minecraft.client.MinecraftClient.getInstance().getItemRenderer().renderItem(villager, this.cachedClericCapes[level], net.minecraft.client.render.model.json.ModelTransformationMode.HEAD, false, matrices, vertexConsumers, villager.getWorld(), light, net.minecraft.client.render.OverlayTexture.DEFAULT_UV, villager.getId());
                    matrices.pop();
                }
            }
        });
    }

    @Override
    public void render(VillagerEntity villager, float f, float g, MatrixStack matrixStack, net.minecraft.client.render.VertexConsumerProvider vertexConsumerProvider, int i) {
        if (isKnight(villager)) {
            // Khi được phong hiệp sĩ: Dùng form người STEVE (tay to 4-pixel chuẩn chiến binh)
            this.model = this.steveModel;
        } else {
            long seed = villager.getUuid().getMostSignificantBits() ^ villager.getUuid().getLeastSignificantBits();
            boolean isAlex = new java.util.Random(seed).nextBoolean();
            this.model = isAlex ? this.alexModel : this.steveModel;
        }
        super.render(villager, f, g, matrixStack, vertexConsumerProvider, i);
    }

    @Inject(method = "getTexture(Lnet/minecraft/entity/passive/VillagerEntity;)Lnet/minecraft/util/Identifier;", at = @At("HEAD"), cancellable = true)
    private void onGetTexture(VillagerEntity villager, CallbackInfoReturnable<Identifier> cir) {
        if (isKnight(villager)) {
            // Lấy skin hiệp sĩ từ thư mục knight theo level từ 1 đến 5
            int level = villager.getVillagerData().getLevel();
            int clampedLevel = MathHelper.clamp(level, 1, 5);
            cir.setReturnValue(Identifier.of("villagervjp", "textures/entity/villager/knight/level" + clampedLevel + ".png"));
            return;
        }

        long seed = villager.getUuid().getMostSignificantBits() ^ villager.getUuid().getLeastSignificantBits();
        java.util.Random random = new java.util.Random(seed);
        boolean isAlex = random.nextBoolean();
        int skinIndex;
        String folderName;
        if (isAlex) {
            folderName = "alex";
            skinIndex = random.nextInt(MAX_ALEX_SKINS) + 1;
        } else {
            folderName = "steve";
            skinIndex = random.nextInt(MAX_STEVE_SKINS) + 1;
        }
        cir.setReturnValue(Identifier.of("villagervjp", "textures/entity/villager/" + folderName + "/villager_player_" + skinIndex + ".png"));
    }

    @Inject(method = "scale(Lnet/minecraft/entity/passive/VillagerEntity;Lnet/minecraft/client/util/math/MatrixStack;F)V", at = @At("TAIL"))
    private void updateHeight(VillagerEntity villager, MatrixStack matrices, float amount, CallbackInfo ci) {
        if (villager.hasVehicle()) {
            matrices.translate(0.0f, 0.6f, 0.0f);
        }
        if (villager.isBaby()) {
            matrices.scale(2.0F, 2.0F, 2.0F);
        }
    }
}
