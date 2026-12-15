package MOD;

import com.google.common.collect.ImmutableSet;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.village.VillagerProfession;

public class KnightProfessionRegistry {
    public static final String MOD_ID = "villagervjp";

    // Đăng ký Nghề nghiệp Knight (Không cần POI / Block nghề nghiệp)
    // Register the Knight Profession (No POI / Job block needed)
    public static final VillagerProfession KNIGHT = Registry.register(
            Registries.VILLAGER_PROFESSION,
            Identifier.of(MOD_ID, "knight"),
            new VillagerProfession(
                    "knight",
                    entry -> false, // Không có bàn làm việc / No workstation
                    entry -> false, // Không có điểm thu thập / No gatherable points
                    ImmutableSet.of(), // Không có item thu thập / No gatherable items
                    ImmutableSet.of(), // Không có block phụ trợ / No secondary blocks
                    SoundEvents.ITEM_ARMOR_EQUIP_IRON.value() // Âm thanh mặc giáp / Armor equip sound
            )
    );

    public static void register() {
        System.out.println("[VillagerVjp] Knight Profession Initialized (Sword-Knighting Mode Active)!");
    }
}