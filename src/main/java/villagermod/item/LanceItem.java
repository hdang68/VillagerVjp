package villagermod.item;

import net.minecraft.block.BlockState;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

public class LanceItem extends ToolItem {

    public LanceItem(ToolMaterial material, Item.Settings settings) {
        super(material, settings);
    }

    /**
     * Thuộc tính chuẩn của Thương (Spear):
     * - Tầm đánh thực thể (Entity Reach): +1.5 blocks (Tổng 4.5m)
     * - Tầm với khối (Block Reach): +1.5 blocks
     * - Tốc độ đánh đâm dứt khoát (-2.6f)
     */
    public static AttributeModifiersComponent createLanceAttributeModifiers(
            ToolMaterial material,
            int baseAttackDamage,
            float attackSpeed,
            double extraReach
    ) {
        return AttributeModifiersComponent.builder()
                .add(
                        EntityAttributes.GENERIC_ATTACK_DAMAGE,
                        new EntityAttributeModifier(
                                BASE_ATTACK_DAMAGE_MODIFIER_ID,
                                (double) (baseAttackDamage + material.getAttackDamage()),
                                EntityAttributeModifier.Operation.ADD_VALUE
                        ),
                        AttributeModifierSlot.MAINHAND
                )
                .add(
                        EntityAttributes.GENERIC_ATTACK_SPEED,
                        new EntityAttributeModifier(
                                BASE_ATTACK_SPEED_MODIFIER_ID,
                                (double) attackSpeed,
                                EntityAttributeModifier.Operation.ADD_VALUE
                        ),
                        AttributeModifierSlot.MAINHAND
                )
                .add(
                        EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE,
                        new EntityAttributeModifier(
                                Identifier.of("villagervjp", "lance_entity_reach"),
                                extraReach,
                                EntityAttributeModifier.Operation.ADD_VALUE
                        ),
                        AttributeModifierSlot.MAINHAND
                )
                .add(
                        EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE,
                        new EntityAttributeModifier(
                                Identifier.of("villagervjp", "lance_block_reach"),
                                extraReach,
                                EntityAttributeModifier.Operation.ADD_VALUE
                        ),
                        AttributeModifierSlot.MAINHAND
                )
                .build();
    }

    @Override
    public boolean canMine(BlockState state, World world, BlockPos pos, PlayerEntity miner) {
        return !miner.isCreative();
    }

    @Override
    public void postDamageEntity(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.damage(1, attacker, EquipmentSlot.MAINHAND);
    }

    // =========================================================================
    // CƠ CHẾ GIƯƠNG THƯƠNG (HOLD RIGHT-CLICK TO RAISE & CHARGE)
    // =========================================================================

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.SPEAR; // Giương thương lên tư thế đâm/xung kích
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 72000; // Có thể giữ giương thương bao lâu tùy thích
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack itemStack = user.getStackInHand(hand);
        user.setCurrentHand(hand);
        return TypedActionResult.consume(itemStack);
    }

    /**
     * Khi đang giữ chuột phải giương thương:
     * Nếu đang phi ngựa hoặc chạy nhanh lao qua kẻ địch, ngọn thương tự động đâm xuyên mục tiêu (Couched Lance Charge)!
     */
    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (!world.isClient && world instanceof ServerWorld serverWorld) {
            int useTicks = this.getMaxUseTime(stack, user) - remainingUseTicks;

            double speed = user.hasVehicle() && user.getVehicle() != null
                    ? user.getVehicle().getVelocity().horizontalLength()
                    : user.getVelocity().horizontalLength();

            boolean isMounted = user.hasVehicle();
            boolean isCharging = isMounted || user.isSprinting() || speed > 0.12D;

            // Sau khi đã giương thương ít nhất 4 tick và đang có đà di chuyển:
            if (useTicks >= 4 && isCharging) {
                Vec3d lookVec = user.getRotationVector();
                Vec3d startPos = user.getEyePos();
                Vec3d endPos = startPos.add(lookVec.multiply(3.8D));
                Box attackBox = new Box(startPos, endPos).expand(1.1D);

                List<LivingEntity> targets = world.getEntitiesByClass(
                        LivingEntity.class,
                        attackBox,
                        e -> e != user && !e.isTeammate(user) && !(user.hasVehicle() && e == user.getVehicle()) && e.isAlive()
                );

                for (LivingEntity target : targets) {
                    Vec3d dirToTarget = target.getEyePos().subtract(startPos).normalize();
                    // Mục tiêu nằm ở phía trước mặt (góc nhìn > 0.6)
                    if (lookVec.dotProduct(dirToTarget) > 0.6D) {
                        float chargeDamage = (float) Math.min(7.0F + (speed * 18.0) + (isMounted ? 4.0F : 2.0F), 16.0F);

                        DamageSource damageSource = (user instanceof PlayerEntity player)
                                ? world.getDamageSources().playerAttack(player)
                                : world.getDamageSources().mobAttack(user);

                        target.timeUntilRegen = 0;
                        if (target.damage(damageSource, chargeDamage)) {
                            double dx = target.getX() - user.getX();
                            double dz = target.getZ() - user.getZ();
                            target.takeKnockback(1.0D + speed, -dx, -dz);

                            serverWorld.playSound(null, target.getBlockPos(), SoundEvents.ITEM_TRIDENT_HIT, SoundCategory.PLAYERS, 1.3F, 0.85F);
                            serverWorld.playSound(null, target.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 1.2F, 0.8F);
                            serverWorld.spawnParticles(ParticleTypes.CRIT, target.getX(), target.getBodyY(0.5D), target.getZ(), 12, 0.2, 0.2, 0.2, 0.15);

                            stack.damage(1, user, EquipmentSlot.MAINHAND);
                            user.stopUsingItem(); // Kết thúc cú đâm sau khi trúng đích
                            break;
                        }
                    }
                }
            }
        }
    }

    /**
     * Khi nhả chuột phải sau khi giương:
     * Tung cú đâm dứt khoát về phía trước (Thrust / Lunge)!
     */
    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        int useTicks = this.getMaxUseTime(stack, user) - remainingUseTicks;

        if (useTicks >= 5) { // Đã giương đủ ít nhất 0.25 giây
            if (!world.isClient && world instanceof ServerWorld serverWorld) {
                Vec3d lookVec = user.getRotationVector();
                Vec3d startPos = user.getEyePos();
                Vec3d endPos = startPos.add(lookVec.multiply(3.8D));
                Box attackBox = new Box(startPos, endPos).expand(1.0D);

                // Phóng nhẹ người về phía trước (Lunge) nếu đang đi bộ
                if (!user.hasVehicle()) {
                    user.addVelocity(lookVec.x * 0.4D, 0.1D, lookVec.z * 0.4D);
                    user.velocityModified = true;
                }

                List<LivingEntity> targets = world.getEntitiesByClass(
                        LivingEntity.class,
                        attackBox,
                        e -> e != user && !e.isTeammate(user) && !(user.hasVehicle() && e == user.getVehicle()) && e.isAlive()
                );

                boolean hitAny = false;
                for (LivingEntity target : targets) {
                    Vec3d dirToTarget = target.getEyePos().subtract(startPos).normalize();
                    if (lookVec.dotProduct(dirToTarget) > 0.6D) {
                        float thrustDamage = 9.0F; // Đòn đâm dứt điểm uy lực
                        DamageSource damageSource = (user instanceof PlayerEntity player)
                                ? world.getDamageSources().playerAttack(player)
                                : world.getDamageSources().mobAttack(user);

                        target.timeUntilRegen = 0;
                        if (target.damage(damageSource, thrustDamage)) {
                            double dx = target.getX() - user.getX();
                            double dz = target.getZ() - user.getZ();
                            target.takeKnockback(1.0D, -dx, -dz);

                            serverWorld.playSound(null, target.getBlockPos(), SoundEvents.ITEM_TRIDENT_HIT, SoundCategory.PLAYERS, 1.2F, 0.9F);
                            serverWorld.playSound(null, target.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 1.0F, 0.8F);
                            serverWorld.spawnParticles(ParticleTypes.CRIT, target.getX(), target.getBodyY(0.5D), target.getZ(), 10, 0.2, 0.2, 0.2, 0.1);
                            hitAny = true;
                        }
                    }
                }

                if (hitAny) {
                    stack.damage(1, user, EquipmentSlot.MAINHAND);
                } else {
                    serverWorld.playSound(null, user.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_NODAMAGE, SoundCategory.PLAYERS, 1.0F, 1.2F);
                }
            }
        }
    }

    // =========================================================================
    // ĐÒN ĐÂM THƯỜNG (LEFT-CLICK JAB ATTACK)
    // =========================================================================

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        double speed = 0.0;
        if (attacker.hasVehicle() && attacker.getVehicle() != null) {
            speed = attacker.getVehicle().getVelocity().horizontalLength();
        } else {
            speed = attacker.getVelocity().horizontalLength();
        }

        boolean isMounted = attacker.hasVehicle();
        boolean isCharging = isMounted || attacker.isSprinting() || speed > 0.12D;

        if (attacker.getWorld() instanceof ServerWorld world) {
            if (isCharging) {
                float chargeBonus = (float) Math.min(speed * 12.0 + (isMounted ? 4.0F : 2.0F), 8.0F);

                DamageSource source = (attacker instanceof PlayerEntity player)
                        ? world.getDamageSources().playerAttack(player)
                        : world.getDamageSources().mobAttack(attacker);

                target.timeUntilRegen = 0;
                target.damage(source, chargeBonus);

                double dx = target.getX() - attacker.getX();
                double dz = target.getZ() - attacker.getZ();
                target.takeKnockback(0.8D + speed, -dx, -dz);

                world.playSound(null, target.getBlockPos(), SoundEvents.ITEM_TRIDENT_HIT, SoundCategory.PLAYERS, 1.2F, 0.9F);
                world.playSound(null, target.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 1.0F, 0.8F);
                world.spawnParticles(ParticleTypes.CRIT, target.getX(), target.getBodyY(0.5D), target.getZ(), 10, 0.2, 0.2, 0.2, 0.15);
            } else {
                world.playSound(null, target.getBlockPos(), SoundEvents.ITEM_TRIDENT_HIT, SoundCategory.PLAYERS, 0.8F, 1.2F);
            }
        }

        return super.postHit(stack, target, attacker);
    }
}
