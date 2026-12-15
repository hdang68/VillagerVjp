package villagermod.manager;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.world.World;
import villagermod.access.VillagerDataAccessor;

import java.util.Comparator;
import java.util.List;

public class VillagerActionEventHandler {

    public static void registerEvents() {

        // ==========================================================
        // 1. SỰ KIỆN: NGƯỜI CHƠI ĐÁNH DÂN LÀNG (-5 ĐIỂM)
        // ==========================================================
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClient() && entity instanceof VillagerEntity victim) {

                // Trừ điểm con bị đánh
                AffinityManager.updateAffinity(victim, player, -5, AffinityManager.ActionType.ATTACK_NPC);

                // Nạn nhân lên tiếng phản ứng trực tiếp
                VillagerDialogueController.onHurtByPlayer(victim, player);

                // Kêu gọi nhân chứng (Bán kính 10 block)
                notifyWitnesses(world, victim, player, -5, AffinityManager.ActionType.ATTACK_NPC);
            }
            return ActionResult.PASS;
        });

        // ==========================================================
        // 2. SỰ KIỆN: NGƯỜI CHƠI GIẾT DÂN LÀNG / GOLEM / QUÁI VẬT
        // ==========================================================
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killedEntity) -> {
            if (world.isClient()) return;

            if (entity instanceof PlayerEntity player) {
                if (killedEntity instanceof VillagerEntity victim) {
                    // Con bị giết thì chết rồi không cần trừ điểm, nhưng cả làng sẽ phẫn nộ (Bán kính 16 block)
                    notifyWitnesses(world, victim, player, -20, AffinityManager.ActionType.KILL_NPC);
                } else if (killedEntity instanceof IronGolemEntity golem) {
                    VillagerDialogueController.onGolemKilledNearby(world, golem);
                } else if (killedEntity instanceof HostileEntity monster) {
                    VillagerDialogueController.onPlayerKilledMonsterNearby(world, monster, player);
                }
            }
        });
    }

    // ==========================================================
    // HÀM TIỆN ÍCH: THÔNG BÁO CHO CÁC NHÂN CHỨNG XUNG QUANH
    // ==========================================================
    private static void notifyWitnesses(World world, VillagerEntity victim, PlayerEntity player, int scoreChange, AffinityManager.ActionType type) {
        // Giết người thì tiếng vang xa hơn (16 block), đánh nhau thì 10 block
        double radius = (type == AffinityManager.ActionType.KILL_NPC) ? 16.0D : 10.0D;

        // Quét tìm các dân làng khác xung quanh
        List<VillagerEntity> witnesses = world.getEntitiesByClass(
                VillagerEntity.class,
                victim.getBoundingBox().expand(radius),
                v -> v != victim && v.isAlive() // Không tính con nạn nhân
        );
        witnesses.sort(Comparator.comparingDouble(victim::squaredDistanceTo));

        int bubblesShown = 0;
        for (VillagerEntity witness : witnesses) {
            // Nhân chứng thấy thế cũng trừ điểm ông
            AffinityManager.updateAffinity(witness, player, scoreChange, type);

            // Hiện bong bóng chat phản ứng tội ác (giới hạn tối đa 3 người gần nhất nói để tránh che màn hình)
            if (bubblesShown < 3 && witness instanceof VillagerDataAccessor && !witness.isSleeping()) {
                String crimeText = VillagerDialogueController.getWitnessCrimeDialogue(witness, type);
                TextDisplayManager.showFloatingText(witness, crimeText, 65, 3);

                // Cho nó kêu lên 1 tiếng
                witness.playSound(net.minecraft.sound.SoundEvents.ENTITY_VILLAGER_NO, 1.0F, witness.getSoundPitch() + 0.2F);
                bubblesShown++;
            }
        }
    }
}