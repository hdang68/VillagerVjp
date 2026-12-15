package villagermod.manager;

import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import villagermod.access.VillagerDataAccessor;
import villagermod.data.AffinityLevel;

public class AffinityManager {

    public enum ActionType {
        MINOR_OFFENSE, ATTACK_NPC, KILL_NPC, TRADE, KILL_MONSTER, HEAL_ZOMBIE, RAID_VICTORY
    }

    // Quy đổi Điểm (-100 đến 100) thành Cấp độ Thái độ
    public static AffinityLevel getLevel(int score) {
        if (score <= -50) return AffinityLevel.HOSTILE;
        if (score <= -10) return AffinityLevel.DISLIKED;
        if (score <= 20)  return AffinityLevel.NEUTRAL;
        if (score <= 60)  return AffinityLevel.FRIENDLY;
        return AffinityLevel.BEST_FRIEND;
    }

    // Lấy điểm hiện tại
    public static int getScore(VillagerEntity villager, PlayerEntity player) {
        if (villager instanceof VillagerDataAccessor accessor) {
            return accessor.getAffinity(player.getUuid());
        }
        return 0;
    }

    // CẬP NHẬT ĐIỂM CHÍNH THỨC
    public static void updateAffinity(VillagerEntity villager, PlayerEntity player, int amount, ActionType type) {
        if (!(villager instanceof VillagerDataAccessor accessor)) return;

        int currentScore = accessor.getAffinity(player.getUuid());
        int newScore = currentScore + amount;

        // Chống cày cuốc Trade/Đánh quái: Tối đa 50 điểm
        if ((type == ActionType.TRADE || type == ActionType.KILL_MONSTER) && amount > 0) {
            if (currentScore >= 50) return;
            newScore = Math.min(50, newScore);
        }

        // Đáy cho lỗi vặt (Phá lúa, xô đẩy): Tối thiểu -49 (Không bao giờ thành Hostile)
        if (type == ActionType.MINOR_OFFENSE && amount < 0) {
            if (currentScore <= -49) return;
            newScore = Math.max(-49, newScore);
        }

        // Giới hạn cứng tuyệt đối: -100 đến 100
        newScore = MathHelper.clamp(newScore, -100, 100);

        // Lưu vào não dân làng
        accessor.setAffinity(player.getUuid(), newScore);

        // (Tùy chọn) Bắn hạt xanh đỏ tùy theo lượng điểm cộng/trừ để người chơi dễ nhận biết
        // if (amount > 0) bắn Happy Villager
        // if (amount < 0) bắn Angry Villager
    }
}