package villagermod.manager;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.text.Text;
import net.minecraft.world.World;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

public class TextDisplayManager {

    private static final Map<VillagerEntity, ActiveDisplay> activeDisplays = new WeakHashMap<>();

    private static class ActiveDisplay {
        DisplayEntity.TextDisplayEntity display;
        long expireTime;
        int priority;

        ActiveDisplay(DisplayEntity.TextDisplayEntity display, long expireTime, int priority) {
            this.display = display;
            this.expireTime = expireTime;
            this.priority = priority;
        }
    }

    public static boolean hasActiveDisplay(VillagerEntity npc) {
        if (npc == null || npc.isRemoved()) return false;
        ActiveDisplay active = activeDisplays.get(npc);
        return active != null
                && active.display != null
                && !active.display.isRemoved()
                && npc.getWorld().getTime() < active.expireTime;
    }

    public static void showFloatingText(VillagerEntity npc, String text, int durationTicks) {
        showFloatingText(npc, text, durationTicks, 2);
    }

    public static void showFloatingText(VillagerEntity npc, String text, int durationTicks, int priority) {
        if (npc == null || npc.isRemoved() || text == null || text.isBlank() || text.equals("...")) {
            return;
        }
        World world = npc.getWorld();
        if (world.isClient()) return;

        ActiveDisplay existing = activeDisplays.get(npc);
        if (existing != null && existing.display != null && !existing.display.isRemoved()
                && world.getTime() < existing.expireTime) {
            // Thoại nền/làm việc (priority <= 1) không đè thoại đang hiện; thoại thấp hơn không đè thoại cao hơn
            if (priority <= 1 || priority < existing.priority) {
                return;
            }
        }

        removeExistingTextDisplay(npc);

        DisplayEntity.TextDisplayEntity display = EntityType.TEXT_DISPLAY.create(world);
        if (display == null) return;

        display.refreshPositionAndAngles(npc.getX(), npc.getY() + 1.7, npc.getZ(), 0, 0);
        display.setText(Text.literal(text));
        display.setBillboardMode(DisplayEntity.BillboardMode.CENTER);
        display.setBackground(0x80000000);
        display.setLineWidth(125);

        // [QUAN TRỌNG]: Bật nội suy chuyển động để Client vuốt mượt tọa độ
        display.setTeleportDuration(2);

        world.spawnEntity(display);
        activeDisplays.put(npc, new ActiveDisplay(display, world.getTime() + durationTicks, priority));
    }

    public static void removeExistingTextDisplay(VillagerEntity npc) {
        ActiveDisplay existing = activeDisplays.remove(npc);
        if (existing != null && existing.display != null && !existing.display.isRemoved()) {
            existing.display.discard();
        }
    }

    public static void registerTickEvent() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Iterator<Map.Entry<VillagerEntity, ActiveDisplay>> iterator = activeDisplays.entrySet().iterator();

            while (iterator.hasNext()) {
                Map.Entry<VillagerEntity, ActiveDisplay> entry = iterator.next();
                VillagerEntity npc = entry.getKey();
                ActiveDisplay active = entry.getValue();

                if (npc == null || npc.isRemoved() || npc.getWorld().getTime() >= active.expireTime) {
                    if (active.display != null && !active.display.isRemoved()) {
                        active.display.discard();
                    }
                    iterator.remove();
                } else if (active.display != null) {
                    // [QUAN TRỌNG]: Dùng requestTeleport ép Server cập nhật ngay lập tức
                    active.display.requestTeleport(npc.getX(), npc.getY() + 2.7, npc.getZ());
                }
            }
        });
    }
}