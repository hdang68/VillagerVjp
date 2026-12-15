package villagermod.manager;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.DebugInfoSender;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.World;
import net.minecraft.world.poi.PointOfInterestType;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.util.List;
import java.util.Optional;

public class WaxedJobSiteHandler {

    public static void registerEvents() {
        UseBlockCallback.EVENT.register((PlayerEntity player, World world, Hand hand, BlockHitResult hitResult) -> {
            // Chỉ kích hoạt khi người chơi đang Shift (crouch)
            if (!player.isSneaking()) {
                return ActionResult.PASS;
            }

            BlockPos pos = hitResult.getBlockPos();
            BlockState state = world.getBlockState(pos);

            // Kiểm tra xem khối được click có phải là khối nghề nghiệp không
            if (!WaxedJobSiteManager.isJobSite(state)) {
                return ActionResult.PASS;
            }

            ItemStack stack = player.getStackInHand(hand);

            // =========================================================================
            // 1. CẦM SÁP ONG (HONEYCOMB) + SHIFT CLICK -> PHỦ SÁP (WAX)
            // =========================================================================
            if (stack.isOf(Items.HONEYCOMB)) {
                if (world.isClient) {
                    return ActionResult.SUCCESS;
                }

                if (world instanceof ServerWorld serverWorld) {
                    WaxedJobSiteManager manager = WaxedJobSiteManager.get(serverWorld);

                    if (manager.isWaxed(pos)) {
                        player.sendMessage(Text.literal("§eKhối nghề nghiệp này đã được phủ sáp rồi!"), true);
                        return ActionResult.SUCCESS;
                    }

                    // A. Đánh dấu khối đã được phủ sáp
                    manager.addWaxed(pos);

                    // B. Gỡ bỏ POI khỏi hệ thống PointOfInterest của Minecraft
                    serverWorld.getPointOfInterestStorage().releaseTicket(pos);
                    serverWorld.getPointOfInterestStorage().remove(pos);
                    DebugInfoSender.sendPoiRemoval(serverWorld, pos);

                    // C. Giải phóng tất cả dân làng đang nhận hoặc đang nhắm tới khối này
                    releaseVillagersClaiming(serverWorld, pos);

                    // D. Phát âm thanh và hiệu ứng hạt sáp giống cơ chế Wax của Minecraft
                    world.playSound(null, pos, SoundEvents.ITEM_HONEYCOMB_WAX_ON, SoundCategory.BLOCKS, 1.0F, 1.0F);
                    serverWorld.spawnParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.1);

                    // E. Tiêu hao 1 sáp ong nếu không ở chế độ Sáng tạo (Creative)
                    if (!player.getAbilities().creativeMode) {
                        stack.decrement(1);
                    }

                    player.swingHand(hand, true);
                    player.sendMessage(Text.literal("§aĐã phủ sáp khối nghề nghiệp! (Dân làng sẽ không nhận khối này nữa)"), true);
                }

                return ActionResult.SUCCESS;
            }

            // =========================================================================
            // 2. CẦM RÌU (AXE) + SHIFT CLICK -> CẠO SÁP (UNWAX)
            // =========================================================================
            if (stack.getItem() instanceof AxeItem) {
                if (world.isClient) {
                    return ActionResult.SUCCESS;
                }

                if (world instanceof ServerWorld serverWorld) {
                    WaxedJobSiteManager manager = WaxedJobSiteManager.get(serverWorld);

                    if (!manager.isWaxed(pos)) {
                        return ActionResult.PASS;
                    }

                    // A. Xóa khỏi danh sách đã phủ sáp
                    manager.removeWaxed(pos);

                    // B. Đăng ký lại POI vào hệ thống để dân làng có thể nhận lại
                    Optional<RegistryEntry<PointOfInterestType>> poiOpt = PointOfInterestTypes.getTypeForState(state);
                    poiOpt.ifPresent(poi -> {
                        serverWorld.getPointOfInterestStorage().add(pos, poi);
                        DebugInfoSender.sendPoiAddition(serverWorld, pos);
                    });

                    // C. Phát âm thanh và hiệu ứng cạo sáp
                    world.playSound(null, pos, SoundEvents.ITEM_AXE_WAX_OFF, SoundCategory.BLOCKS, 1.0F, 1.0F);
                    serverWorld.spawnParticles(ParticleTypes.WAX_OFF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.1);

                    // D. Làm giảm 1 độ bền của rìu
                    if (!player.getAbilities().creativeMode) {
                        EquipmentSlot slot = (hand == Hand.MAIN_HAND) ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                        stack.damage(1, player, slot);
                    }

                    player.swingHand(hand, true);
                    player.sendMessage(Text.literal("§6Đã cạo sáp khỏi khối nghề nghiệp! (Dân làng có thể nhận việc lại)"), true);
                }

                return ActionResult.SUCCESS;
            }

            return ActionResult.PASS;
        });
    }

    /**
     * Tìm và giải phóng bất kỳ dân làng nào đang claim khối tại tọa độ pos.
     */
    private static void releaseVillagersClaiming(ServerWorld serverWorld, BlockPos pos) {
        List<VillagerEntity> villagers = serverWorld.getEntitiesByClass(
                VillagerEntity.class,
                new Box(pos).expand(64.0),
                v -> v.isAlive()
        );

        for (VillagerEntity villager : villagers) {
            Brain<VillagerEntity> brain = villager.getBrain();
            Optional<GlobalPos> jobSite = brain.getOptionalRegisteredMemory(MemoryModuleType.JOB_SITE);
            Optional<GlobalPos> potentialJobSite = brain.getOptionalRegisteredMemory(MemoryModuleType.POTENTIAL_JOB_SITE);

            boolean hasJobSite = jobSite.isPresent()
                    && jobSite.get().dimension() == serverWorld.getRegistryKey()
                    && jobSite.get().pos().equals(pos);

            boolean hasPotential = potentialJobSite.isPresent()
                    && potentialJobSite.get().dimension() == serverWorld.getRegistryKey()
                    && potentialJobSite.get().pos().equals(pos);

            if (hasJobSite || hasPotential) {
                brain.forget(MemoryModuleType.JOB_SITE);
                brain.forget(MemoryModuleType.POTENTIAL_JOB_SITE);
                brain.forget(MemoryModuleType.WALK_TARGET);

                VillagerDialogueController.onJobLostWaxed(villager);

                // Nếu dân làng chưa từng giao dịch (xp = 0), reset về vô nghề nghiệp
                if (villager.getExperience() == 0 && villager.getVillagerData().getLevel() <= 1) {
                    villager.setVillagerData(villager.getVillagerData().withProfession(VillagerProfession.NONE));
                    villager.reinitializeBrain(serverWorld);
                }
            }
        }
    }
}
