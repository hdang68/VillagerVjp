package villagermod.util; // Nhớ sửa dòng này nếu thư mục của ông tên khác

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;

import java.util.*;

public class PotionMixer {

    // Hàm public duy nhất để gọi từ bên ngoài vào
    public static List<StatusEffectInstance> calculateMixedEffects(List<ItemStack> smallBottles) {

        // 1. Dùng HashMap để gom nhóm dữ liệu các hiệu ứng trùng nhau
        Map<RegistryEntry<StatusEffect>, List<StatusEffectInstance>> effectMap = new HashMap<>();

        for (ItemStack bottle : smallBottles) {
            if (bottle.isEmpty() || !bottle.contains(DataComponentTypes.POTION_CONTENTS)) continue;

            PotionContentsComponent contents = bottle.get(DataComponentTypes.POTION_CONTENTS);
            if (contents == null) continue;

            for (StatusEffectInstance effect : contents.getEffects()) {
                effectMap.computeIfAbsent(effect.getEffectType(), k -> new ArrayList<>()).add(effect);
            }
        }

        List<StatusEffectInstance> mixedEffects = new ArrayList<>();

        // 2. Xử lý logic cân bằng cho từng loại hiệu ứng
        for (Map.Entry<RegistryEntry<StatusEffect>, List<StatusEffectInstance>> entry : effectMap.entrySet()) {
            RegistryEntry<StatusEffect> effectType = entry.getKey();
            List<StatusEffectInstance> instances = entry.getValue();

            int count = instances.size(); // Đếm số bình chứa hiệu ứng này
            int maxAmp = instances.stream().mapToInt(StatusEffectInstance::getAmplifier).max().orElse(0); // Lấy cấp độ mạnh nhất

            if (effectType.value().isInstant()) {
                // XỬ LÝ THUỐC TỨC THỜI (Ví dụ: Hồi máu, Sát thương)
                int nerfedAmp = Math.max(0, maxAmp - 1);
                mixedEffects.add(new StatusEffectInstance(effectType, 1, nerfedAmp));

            } else {
                // XỬ LÝ THUỐC DUY TRÌ THỜI GIAN (Ví dụ: Chạy nhanh, Kháng lửa)
                int totalDuration = instances.stream().mapToInt(StatusEffectInstance::getDuration).sum();
                int baseDuration = (totalDuration / count) / 3;

                int finalDuration = baseDuration;
                if (count > 1) { // Thưởng cộng hưởng (Synergy)
                    finalDuration = baseDuration * count;
                }

                mixedEffects.add(new StatusEffectInstance(effectType, finalDuration, maxAmp));
            }
        }

        return mixedEffects;
    }
}