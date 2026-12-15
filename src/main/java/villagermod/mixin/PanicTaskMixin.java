package villagermod.mixin;

import MOD.KnightProfessionRegistry;
import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.task.PanicTask;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.village.VillagerProfession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PanicTask.class)
public class PanicTaskMixin {

    @Inject(method = "shouldKeepRunning(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/passive/VillagerEntity;J)Z", at = @At("HEAD"), cancellable = true)
    private void stopCombatPanicKeepRunning(ServerWorld world, VillagerEntity villager, long time, CallbackInfoReturnable<Boolean> cir) {
        if (shouldPreventPanic(villager)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "run(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/passive/VillagerEntity;J)V", at = @At("HEAD"), cancellable = true)
    private void stopCombatPanicRun(ServerWorld world, VillagerEntity villager, long time, CallbackInfo ci) {
        if (shouldPreventPanic(villager)) {
            villager.getBrain().forget(MemoryModuleType.HURT_BY);
            villager.getBrain().forget(MemoryModuleType.HURT_BY_ENTITY);
            villager.getBrain().forget(MemoryModuleType.AVOID_TARGET);
            if (villager.getBrain().hasActivity(Activity.PANIC)) {
                villager.getBrain().forget(MemoryModuleType.NEAREST_HOSTILE);
                villager.getBrain().resetPossibleActivities();
            }
            ci.cancel();
        }
    }

    @Unique
    private static boolean shouldPreventPanic(VillagerEntity villager) {
        VillagerProfession prof = villager.getVillagerData().getProfession();
        // Hiệp sĩ không bao giờ hoảng sợ
        if (prof == KnightProfessionRegistry.KNIGHT 
            || "villagervjp:knight".equals(net.minecraft.registry.Registries.VILLAGER_PROFESSION.getId(prof).toString())) {
            return true;
        }

        // Dân chiến đấu khác (Cung thủ, Mục sư, Thợ rèn vũ khí) nếu còn trên 50% máu thì không hoảng loạn
        if (prof == VillagerProfession.FLETCHER || prof == VillagerProfession.CLERIC || prof == VillagerProfession.WEAPONSMITH) {
            return villager.getHealth() > villager.getMaxHealth() * 0.5F;
        }

        return false;
    }
}
