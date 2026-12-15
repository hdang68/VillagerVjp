package villagermod.item; // [ĐÃ SỬA]: Chuẩn package của ông

import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public class LargeFlaskItem extends Item {
    public LargeFlaskItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        NbtComponent customData = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT);
        NbtCompound nbt = customData.copyNbt();
        int currentLevel = nbt.getInt("FlaskLevel");

        BlockHitResult hitResult = raycast(world, user, RaycastContext.FluidHandling.SOURCE_ONLY);

        if (hitResult.getType() == HitResult.Type.BLOCK) {
            net.minecraft.util.math.BlockPos blockPos = hitResult.getBlockPos();

            if (world.getFluidState(blockPos).isIn(net.minecraft.registry.tag.FluidTags.WATER)) {

                if (currentLevel < 3) {
                    world.playSound(user, user.getX(), user.getY(), user.getZ(), net.minecraft.sound.SoundEvents.ITEM_BOTTLE_FILL, net.minecraft.sound.SoundCategory.NEUTRAL, 1.0f, 1.0f);

                    // Code 3 tham số chuẩn của Vanilla
                    world.emitGameEvent(user, net.minecraft.world.event.GameEvent.FLUID_PICKUP, blockPos);

                    if (!world.isClient()) {
                        nbt.putInt("FlaskLevel", currentLevel + 1);

                        if (currentLevel == 0) {
                            stack.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(net.minecraft.potion.Potions.WATER));
                        }

                        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
                    }
                    return TypedActionResult.success(stack, world.isClient());
                }
            }
        }

        if (currentLevel > 0) {
            return ItemUsage.consumeHeldItem(world, user, hand);
        }

        return TypedActionResult.pass(stack);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        PlayerEntity player = user instanceof PlayerEntity ? (PlayerEntity)user : null;

        if (player instanceof ServerPlayerEntity serverPlayer) {
            Criteria.CONSUME_ITEM.trigger(serverPlayer, stack);
        }

        if (!world.isClient) {
            PotionContentsComponent potionContents = stack.getOrDefault(DataComponentTypes.POTION_CONTENTS, PotionContentsComponent.DEFAULT);
            potionContents.getEffects().forEach(effect -> {
                if (effect.getEffectType().value().isInstant()) {
                    effect.getEffectType().value().applyInstantEffect(player, player, user, effect.getAmplifier(), 1.0);
                } else {
                    user.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(effect));
                }
            });
        }

        if (player != null) {
            player.incrementStat(Stats.USED.getOrCreateStat(this));

            if (!player.getAbilities().creativeMode) {
                NbtComponent customData = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT);
                NbtCompound nbt = customData.copyNbt();
                int currentLevel = nbt.getInt("FlaskLevel");

                if (currentLevel > 0) {
                    nbt.putInt("FlaskLevel", currentLevel - 1);

                    if (currentLevel - 1 == 0) {
                        // Cạn bình -> Gỡ sạch thành phần Thuốc
                        stack.remove(DataComponentTypes.POTION_CONTENTS);
                    }

                    stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
                }
            }
        }

        // [ĐÃ SỬA]: Dùng hàm emitGameEvent trực tiếp từ thực thể người chơi (Đúng chuẩn 1.21.1)
        user.emitGameEvent(net.minecraft.world.event.GameEvent.DRINK);

        return stack;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 32;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.DRINK;
    }
}