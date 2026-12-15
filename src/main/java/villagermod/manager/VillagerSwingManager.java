package villagermod.manager;

import net.minecraft.entity.passive.VillagerEntity;
import java.util.WeakHashMap;

public class VillagerSwingManager {
    // Lưu trữ độc lập, không dính líu đến Mixin nên sẽ không bị crash
    public static final WeakHashMap<VillagerEntity, Integer> TIMERS = new WeakHashMap<>();
}
