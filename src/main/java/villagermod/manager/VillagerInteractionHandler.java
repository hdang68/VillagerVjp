package villagermod.manager;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.util.ActionResult;
import villagermod.access.VillagerDataAccessor;
import villagermod.data.AffinityLevel;

public class VillagerInteractionHandler {

    public static void registerEvents() {
        // Sự kiện CLICK CHUỘT PHẢI vào Entity
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() || !(entity instanceof VillagerEntity npc)) {
                return ActionResult.PASS;
            }

            // [BỔ SUNG]: NẾU LÀ TRẺ EM -> BỐC THOẠI TRẺ EM VÀ BỎ QUA TÍNH ĐIỂM
            if (npc.isBaby()) {
                String childText = DialogueManager.getSimpleDialogue("child");
                TextDisplayManager.showFloatingText(npc, childText, 60);
                return ActionResult.PASS; // Để Vanilla tự xử lý việc không mở UI Trade
            }
            if (npc instanceof VillagerDataAccessor accessor) {
                // Lấy điểm và quy đổi cấp độ
                int score = accessor.getAffinity(player.getUuid());
                AffinityLevel level = AffinityManager.getLevel(score);

                // Nếu là KẺ THÙ (-100 đến -50) -> Chặn Trade và chửi rủa
                if (level == AffinityLevel.HOSTILE) {
                    String rejectText = DialogueManager.getDialogue("greet", level, accessor.getPersonality());
                    TextDisplayManager.showFloatingText(npc, rejectText, 60); // Hiện 3 giây (60 ticks)

                    npc.playSound(net.minecraft.sound.SoundEvents.ENTITY_VILLAGER_NO, 1.0F, npc.getSoundPitch());

                    return ActionResult.FAIL; // Hủy lệnh mở UI Trade của Vanilla
                }

                // Nếu không phải Kẻ thù -> Hiện câu chào hỏi bình thường và Cho phép Trade
                // (Chỉ chào nếu chưa có bong bóng nào trên đầu để tránh spam)
                String greetText = DialogueManager.getDialogue("greet", level, accessor.getPersonality());
                TextDisplayManager.showFloatingText(npc, greetText, 60);
            }

            return ActionResult.PASS; // Cho phép Vanilla mở giao diện Trade
        });
    }
}