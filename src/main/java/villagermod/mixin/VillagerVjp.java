package villagermod.mixin; // NHỚ ĐỔI PACKAGE CỦA BẠN

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.potion.Potion;
import net.minecraft.potion.Potions;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.village.VillagerProfession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.entity.passive.IronGolemEntity;
import villagermod.access.VillagerTalentAccessor;
import villagermod.manager.VillagerSwingManager;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Mixin(VillagerEntity.class)
// [SỬA Ở ĐÂY]: Khai báo kế thừa MerchantEntity để có quyền sử dụng các hàm của Game
public abstract class VillagerVjp extends net.minecraft.entity.passive.MerchantEntity {

	// [THÊM ĐOẠN NÀY]: Bắt buộc phải có constructor này khi extends
	public VillagerVjp(net.minecraft.entity.EntityType<? extends net.minecraft.entity.passive.MerchantEntity> entityType, net.minecraft.world.World world) {
		super(entityType, world);
	}

	private int actionCooldown = 0;
	private int farmerCooldown = 0;
	private int fletcherAttackCooldown = 0;
	private int weaponsmithAttackCooldown = 0;
	private int clericAttackCooldown = 0;
	private int knightAttackCooldown = 0;
	private float knightDamageDealt = 0.0F;
	private long lastKnightDay = -1;
	private boolean knightDrankPotionToday = false;
	private int knightDismountTimer = 0; // Đếm ngược thời gian ngồi trên ngựa sau khi hết quái (200 ticks = 10s)
	// --- QUẢN LÝ CHĂN NUÔI / GIẾT MỔ THEO NGÀY ---
	private long lastAnimalDay = -1;
	private int animalBredToday = 0;
	private int animalKilledToday = 0;
	private int animalTaskState = 0; // 0 = Đang rảnh rỗi, 1 = Đi phối giống, 2 = Đi mổ thịt
	private long lastShepherdDay = -1;
	private int sheepShearedToday = 0;
	private int shepherdTaskState = 0;
	private long lastArmorerDay = -1;
	private int golemsRepairedToday = 0;
	private int armorerTaskState = 0;
	private int chestInteractTimer = 0; // Đồng hồ đếm ngược lúc mở rương
	private int chestCooldown = 0;
	private int clericHealsToday = 0;
	private long lastClericDay = -1;
	private java.util.UUID knightHorseId = null;
	private BlockPos activeChestPos = null; // Tọa độ cái rương đang mở
	private int sheepBredToday = 0;
	private net.minecraft.entity.passive.AnimalEntity shepherdTarget = null;
	private int sheepKilledToday=0;
	private int librarianAttackCooldown = 0;
	// =========================================================================
	// QUẢN LÝ NÔNG DÂN (FARMER SYSTEM)
	// =========================================================================
	private BlockPos farmTargetPos = null; // Tọa độ mảnh đất mục tiêu
	private int farmTaskType = 0; // 0: Rảnh, 1: Đi Thu hoạch, 2: Đi Trồng cây, 3: Đi Cuốc đất
	private net.minecraft.block.Block targetCropToPlant = null; // Ghi nhớ loại cây sẽ trồng
	private Item seedToPlant = null; // Ghi nhớ hạt giống cần tiêu hao
	private BlockPos fishingTargetPos = null; // Tọa độ mặt nước
	private int fishermanTaskState = 0; // 0: Rảnh, 1: Đi tới bờ sông, 2: Đang buông cần chờ cá, 3: Giật cá
	private int fishingWaitTimer = 0; // Đồng hồ chờ cá cắn câu
	private long lastFishermanDay = -1; // Reset theo ngày
	private int fishCaughtToday = 0;
	private BlockPos openedChestPos = null;  // Lưu tọa độ cái rương đang mở
	private int chestForceCloseTimer = 0;    // Đồng hồ đếm ngược 1.5 giây
    private net.minecraft.entity.LivingEntity currentCombatTarget;
	private int targetSearchCooldown = 0;
	private int foodPutInTroughToday = 0;
	private static final Set<Item> ANIMAL_FEED = Set.of(
			Items.WHEAT, Items.WHEAT_SEEDS, Items.CARROT,
			Items.POTATO, Items.BEETROOT, Items.BEETROOT_SEEDS
	);
	private static final Set<Item> NEW_ALLOWED_ITEMS = Set.of(
			Items.WHITE_WOOL, Items.PORKCHOP, Items.CARROT, Items.MUTTON,
			Items.POTATO, Items.BEETROOT, Items.BEEF, Items.LEATHER, Items.WHEAT, Items.WHEAT_SEEDS, Items.BEETROOT_SEEDS,
			Items.BREAD,
			Items.COD, Items.SALMON, Items.RABBIT, Items.RABBIT_HIDE, Items.RABBIT_FOOT);


	// =========================================================================
	// CƠ CHẾ PHONG TƯỚC HIỆP SĨ (TỐN 1 KIẾM SẮT & 2 LEVEL)
	// KNIGHTING MECHANIC (COSTS 1 IRON SWORD & 2 LEVELS)
	// =========================================================================
	@Inject(method = "interactMob", at = @At("HEAD"), cancellable = true)
	private void knightVillager(net.minecraft.entity.player.PlayerEntity player, net.minecraft.util.Hand hand, CallbackInfoReturnable<net.minecraft.util.ActionResult> cir) {
		VillagerEntity villager = (VillagerEntity) (Object) this;
		ItemStack itemInHand = player.getStackInHand(hand);

		// ĐÃ SỬA: Bổ sung điều kiện !villager.isBaby() để không phong tước cho dân làng con
		if (itemInHand.isOf(villagermod.item.ModItems.LANCE) && villager.getVillagerData().getProfession() == net.minecraft.village.VillagerProfession.NONE && !villager.isBaby()){

			if (player.experienceLevel >= 2 || player.getAbilities().creativeMode) {

				if (!villager.getWorld().isClient && villager.getWorld() instanceof ServerWorld world) {

					villager.setVillagerData(villager.getVillagerData()
							.withProfession(MOD.KnightProfessionRegistry.KNIGHT)
							.withLevel(1));
					villager.setExperience(1);

					if (!player.getAbilities().creativeMode) {
						itemInHand.decrement(1);
						player.addExperienceLevels(-2);
					}

					world.playSound(null, villager.getBlockPos(), SoundEvents.ITEM_ARMOR_EQUIP_IRON.value(), SoundCategory.NEUTRAL, 1.0F, 1.0F);
					world.playSound(null, villager.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.5F, 2.0F);
					world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, villager.getX(), villager.getBodyY(0.5D), villager.getZ(), 15, 0.5, 0.5, 0.5, 0.0);
					villagermod.manager.VillagerDialogueController.onKnightPromoted(villager);
				}

				cir.setReturnValue(net.minecraft.util.ActionResult.SUCCESS);
			} else {
				cir.setReturnValue(net.minecraft.util.ActionResult.FAIL);
			}
		}
	}

	// =========================================================================
	// CƠ CHẾ TỬ TRẬN: GIẢI PHÓNG CHIẾN MÃ KHI HIỆP SĨ HY SINH
	// =========================================================================
	@Inject(method = "onDeath", at = @At("HEAD"))
	private void onKnightDeath(net.minecraft.entity.damage.DamageSource damageSource, CallbackInfo ci) {
		VillagerEntity villager = (VillagerEntity) (Object) this;

		// Nếu đây là Hiệp sĩ và có ngựa
		if (villager.getWorld() instanceof ServerWorld world && this.knightHorseId != null) {
			net.minecraft.entity.Entity entity = world.getEntity(this.knightHorseId);

			if (entity instanceof net.minecraft.entity.passive.HorseEntity horse) {
				// 1. Nếu đang dắt bằng dây -> Tuột dây (Rớt dây xuống đất)
				if (horse.getLeashHolder() == villager) {
					horse.detachLeash(true, true);
				}

				// 2. Nếu đang cưỡi trên lưng -> Văng khỏi ngựa
				if (horse.hasPassenger(villager)) {
					villager.stopRiding();
				}

				// 3. Tháo giáp sắt (rớt ra đất làm chiến lợi phẩm) và xóa giáp trên người ngựa
				horse.equipStack(EquipmentSlot.BODY, ItemStack.EMPTY);

				// 4. Cắt đứt hoàn toàn quan hệ: Trở thành ngựa hoang
				horse.setTame(false);
				horse.removeCommandTag("knight_owned");

				// Ngựa hí lên thảm thiết khi chủ chết
				world.playSound(null, horse.getBlockPos(), SoundEvents.ENTITY_HORSE_DEATH, SoundCategory.NEUTRAL, 1.0F, 0.8F);
			}
		}
	}

	@Inject(method = "mobTick", at = @At("TAIL"))
	private void masterMobTick(CallbackInfo ci) {
		VillagerEntity villager = (VillagerEntity) (Object) this;
		if (!(villager.getWorld() instanceof ServerWorld world)) return;

		VillagerProfession profession = villager.getVillagerData().getProfession();
		String profId = net.minecraft.registry.Registries.VILLAGER_PROFESSION.getId(profession).toString();

		// --- NHÓM 1: CẬP NHẬT TRẠNG THÁI MỖI TICK (BẮT BUỘC) ---
		villager.setPathfindingPenalty(PathNodeType.WATER, -1.0F);
		tickCooldowns();

		// (ĐÃ KHÔI PHỤC) Quản lý việc đi làm tại trạm làm việc (Vanilla)
		Optional<GlobalPos> jobSitePos = villager.getBrain().getOptionalRegisteredMemory(net.minecraft.entity.ai.brain.MemoryModuleType.JOB_SITE);
		if (jobSitePos.isPresent()) {
			BlockPos targetPos = jobSitePos.get().pos();
			if (villagermod.manager.WaxedJobSiteManager.get(world).isWaxed(targetPos)) {
				villager.getBrain().forget(net.minecraft.entity.ai.brain.MemoryModuleType.JOB_SITE);
				villager.getBrain().forget(net.minecraft.entity.ai.brain.MemoryModuleType.POTENTIAL_JOB_SITE);
				villager.getBrain().forget(net.minecraft.entity.ai.brain.MemoryModuleType.WALK_TARGET);
				villagermod.manager.VillagerDialogueController.onJobLostWaxed(villager);
				if (villager.getExperience() == 0 && villager.getVillagerData().getLevel() <= 1) {
					villager.setVillagerData(villager.getVillagerData().withProfession(net.minecraft.village.VillagerProfession.NONE));
					villager.reinitializeBrain(world);
				}
			} else if (villager.getBlockPos().getSquaredDistance(targetPos) > 625.0D) {
				villager.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.WALK_TARGET, new net.minecraft.entity.ai.brain.WalkTarget(targetPos, 0.5f, 1));
			}
		}

		// --- NHÓM 2: CÁC NHIỆM VỤ KHÔNG THỂ TRÌ HOÃN (STATE MACHINE) ---
		if (chestForceCloseTimer > 0 || chestInteractTimer > 0) {
			handleChestLogic(villager, world, profession);
		}

		// --- NHÓM 3: QUÉT RADAR VÀ HÀNH ĐỘNG ---

		// 3.4. CHIẾN ĐẤU (CHẠY MỖI TICK để di chuyển mượt mà)
		handleCombatLogic(villager, world, profId);

		// 3.5. DÂN SỰ (CHẠY MỖI TICK để làm việc mượt, nhưng CHỈ LÀM BAN NGÀY)
		if (world.isDay()) {
			handleCivilianLogic(villager, world, profId, profession);
		}
	}

	private void manageKnightHorse(VillagerEntity villager, ServerWorld world) {
		if (knightHorseId != null) {
			net.minecraft.entity.Entity horseEntity = world.getEntity(knightHorseId);

			if (horseEntity == null || !horseEntity.isAlive()) {
				knightHorseId = null;
				return;
			}

			if (horseEntity instanceof net.minecraft.entity.passive.HorseEntity horse) {

				// --- BẢN VÁ MỚI: XÁC ĐỊNH CHỦ QUYỀN BẰNG UUID ---
				if (horse.getCommandTags().contains("knight_owned") && !horse.getCommandTags().contains("knight_owner_" + villager.getUuidAsString())) {
					knightHorseId = null;
					return;
				}

				// =========================================================================
				// [BẢN VÁ CHỐNG BUG LEAD KHI KẸT]: Xử lý khoảng cách tránh đứt dây dẫn rơi item
				// =========================================================================
				if (horse.getCommandTags().contains("knight_owned")) {
					// Luôn đảm bảo ngựa của hiệp sĩ có yên và giáp đúng theo level
					equipKnightHorseGear(villager, horse);

					double distToOwner = villager.squaredDistanceTo(horse);

					// Nếu khoảng cách vượt quá 8 block (8x8 = 64) -> Ngựa có dấu hiệu bị kẹt phía sau
					if (distToOwner > 64.0D) {
						// Cởi dây an toàn (Tham số thứ nhất: true = không rơi item dây dẫn ra đất)
						horse.detachLeash(true, false);

						// Dịch chuyển ngựa đến vị trí của Knight để giải thoát kẹt ngay lập tức
						horse.refreshPositionAfterTeleport(villager.getX(), villager.getY(), villager.getZ());

						// Buộc lại dây sau khi đã giải kẹt thành công
						horse.attachLeash(villager, true);
					}
					// Trường hợp dây tự nhiên bị tuột mất (do lỗi chunk hoặc load game) thì buộc lại
					else if (horse.getLeashHolder() != villager && !villager.hasVehicle()) {
						horse.attachLeash(villager, true);
					}
				}

				// Nếu chưa thu phục xong (chỉ mới đang rượt đuổi)
				if (!horse.getCommandTags().contains("knight_owned")) {
					double distSq = villager.squaredDistanceTo(horse);

					if (distSq > 4.0D) {
						if (villager.getNavigation().isIdle() || villager.age % 10 == 0) {
							villager.getNavigation().startMovingTo(horse, 0.6D);
						}
					} else {
						villager.getNavigation().stop();

						horse.removeCommandTag("knight_targeted");
						horse.addCommandTag("knight_owned");

						// ĐÓNG DẤU CHỦ QUYỀN CỨNG BẰNG UUID
						horse.addCommandTag("knight_owner_" + villager.getUuidAsString());

						horse.setTame(true);
						equipKnightHorseGear(villager, horse);

						// [FIX]: Buộc dây lần đầu an toàn
						if (horse.getLeashHolder() != villager) {
							horse.attachLeash(villager, true);
						}

						world.playSound(null, villager.getBlockPos(), SoundEvents.ENTITY_HORSE_ARMOR, SoundCategory.NEUTRAL, 1.0F, 1.0F);
						world.spawnParticles(ParticleTypes.HEART, horse.getX(), horse.getY() + 1.0D, horse.getZ(), 5, 0.5, 0.5, 0.5, 0.0);
						villagermod.manager.VillagerDialogueController.onKnightMount(villager);
					}
				}
			}
		} else {
			// QUY TẮC CHỌN NGỰA MỚI
			if (villager.age % 60 == 0) {
				List<net.minecraft.entity.passive.HorseEntity> horses = world.getEntitiesByClass(
						net.minecraft.entity.passive.HorseEntity.class,
						villager.getBoundingBox().expand(20.0D),
						h -> h.isAlive() && !h.hasPassengers()
								&& !h.getCommandTags().contains("knight_owned")
								&& !h.getCommandTags().contains("knight_targeted")
								&& !h.isTame()
				);

				if (!horses.isEmpty()) {
					net.minecraft.entity.passive.HorseEntity targetHorse = horses.get(0);
					knightHorseId = targetHorse.getUuid();
					targetHorse.addCommandTag("knight_targeted"); // Đặt cọc
				}
			}
		}
	}

	// =========================================================================
	// TRANG BỊ YÊN VÀ GIÁP CHO CHIẾN MÃ CỦA HIỆP SĨ THEO LEVEL
	// =========================================================================
	private void equipKnightHorseGear(VillagerEntity villager, net.minecraft.entity.passive.HorseEntity horse) {
		// 1. Ngựa của hiệp sĩ luôn có yên
		if (!horse.isSaddled()) {
			horse.saddle(new ItemStack(Items.SADDLE), SoundCategory.NEUTRAL);
		}

		// 2. Hiệp sĩ level 1-3 ngựa mặc giáp da, level > 3 (4-5) ngựa mặc giáp sắt
		int level = villager.getVillagerData().getLevel();
		Item targetArmorItem = (level > 3) ? Items.IRON_HORSE_ARMOR : Items.LEATHER_HORSE_ARMOR;

		ItemStack currentArmor = horse.getBodyArmor();
		if (!currentArmor.isOf(targetArmorItem)) {
			horse.equipStack(EquipmentSlot.BODY, new ItemStack(targetArmorItem));
		}
	}
	// =========================================================================
	// SAVE AND LOAD DATA (PREVENT AMNESIA WHEN EXITING THE GAME)
	// =========================================================================
	@Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
	private void saveKnightData(net.minecraft.nbt.NbtCompound nbt, CallbackInfo ci) {
		// Lưu ID của chiến mã vào ổ cứng / Save the warhorse's UUID to the hard drive
		if (this.knightHorseId != null) {
			nbt.putUuid("KnightHorseId", this.knightHorseId);
		}

		// Also save the accumulated damage so the level-up progress isn't lost
		nbt.putFloat("KnightDamageDealt", this.knightDamageDealt);
	}

	@Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
	private void loadKnightData(net.minecraft.nbt.NbtCompound nbt, CallbackInfo ci) {
		// Khôi phục ID chiến mã khi load thế giới / Restore the warhorse's UUID when loading the world
		if (nbt.containsUuid("KnightHorseId")) {
			this.knightHorseId = nbt.getUuid("KnightHorseId");
		}

		// Khôi phục tiến trình thăng cấp / Restore the level-up progress
		if (nbt.contains("KnightDamageDealt")) {
			this.knightDamageDealt = nbt.getFloat("KnightDamageDealt");
		}
	}
	private boolean performFishermanDuties(VillagerEntity villager, ServerWorld world) {
		// --- CƠ CHẾ SINH TỒN & RESET NGÀY ---
		if (villager.getHealth() <= villager.getMaxHealth() * 0.5F) {
			villager.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, net.minecraft.item.ItemStack.EMPTY);
			fishermanTaskState = 0;
			return false;
		}

		long currentDay = world.getTimeOfDay() / 24000L;
		if (lastFishermanDay != currentDay) {
			lastFishermanDay = currentDay;
			fishCaughtToday = 0;
			fishermanTaskState = 0;
		}

		// ==========================================================
		// TRẠNG THÁI 0: TÌM MẶT NƯỚC (Nghĩ chậm)
		// ==========================================================
		if (fishermanTaskState == 0) {
			if (!isTick(20)) return false;
			if (world.random.nextInt(10) != 0) return false;

			// [ĐÃ SỬA]: Sửa lại thành 10 con cho khớp với KPI quy định
			if (fishCaughtToday >= 5) return false;

			// Quét tìm nước trong bán kính 20 block, ưu tiên nơi thoáng đãng (có không khí phía trên)
			Optional<BlockPos> waterPos = BlockPos.findClosest(villager.getBlockPos(), 20, 4,
					pos -> world.getBlockState(pos).isOf(net.minecraft.block.Blocks.WATER) && world.isAir(pos.up()));

			if (waterPos.isPresent()) {
				fishingTargetPos = waterPos.get();
				fishermanTaskState = 1;
				return true;
			} else {
				actionCooldown = 100;
				return false;
			}
		}

		if (fishingTargetPos == null) { fishermanTaskState = 0; return false; }

		double distSq = villager.squaredDistanceTo(fishingTargetPos.toCenterPos());

		// ==========================================================
		// TRẠNG THÁI 1: DI CHUYỂN RA BỜ SÔNG
		// ==========================================================
		if (fishermanTaskState == 1) {
			if (distSq > 4.0D) {
				villager.getNavigation().startMovingTo(fishingTargetPos.getX(), fishingTargetPos.getY(), fishingTargetPos.getZ(), 0.5D);
			} else {
				villager.getNavigation().stop();
				villager.getLookControl().lookAt(fishingTargetPos.toCenterPos());

				// Lấy cần câu ra chuẩn bị & Quăng cần
				villager.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new net.minecraft.item.ItemStack(net.minecraft.item.Items.FISHING_ROD));
				villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
				villager.getWorld().sendEntityStatus(villager, (byte) 6);
				world.playSound(null, villager.getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_FISHING_BOBBER_THROW, net.minecraft.sound.SoundCategory.NEUTRAL, 0.5F, 1.0F);

				fishermanTaskState = 2;
				int wait = 200 + world.random.nextInt(200);
				if (hasTalent(villager, "hard_working")) {
					wait = (int) (wait * 0.8F); // Chăm chỉ: Cá cắn câu nhanh hơn 20%
				}
				fishingWaitTimer = wait;
			}
			return true;
		}

		// ==========================================================
		// TRẠNG THÁI 2: ĐỨNG ĐỢI CÁ CẮN (Làm nhanh - mỗi tick)
		// ==========================================================
		if (fishermanTaskState == 2) {
			villager.getNavigation().stop();
			villager.getLookControl().lookAt(fishingTargetPos.toCenterPos());

			fishingWaitTimer--;

			// [ĐÃ VÁ LỖI]: Bổ sung lệnh vung tay vào khối lệnh rỗng
			if (fishingWaitTimer > 0 && fishingWaitTimer % 40 == 0) {
				villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
				villager.getWorld().sendEntityStatus(villager, (byte) 6);
			}

			if (fishingWaitTimer <= 0) {
				fishermanTaskState = 3;
			}
			return true;
		}

		// ==========================================================
		// TRẠNG THÁI 3: GIẬT CẦN & THU HOẠCH
		// ==========================================================
		if (fishermanTaskState == 3) {
			villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
			villager.getWorld().sendEntityStatus(villager, (byte) 6);
			world.playSound(null, villager.getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_FISHING_BOBBER_RETRIEVE, net.minecraft.sound.SoundCategory.NEUTRAL, 1.0F, 1.0F);

			int rng = world.random.nextInt(100);
			net.minecraft.item.Item caughtItem = net.minecraft.item.Items.COD;
			if (rng > 95) caughtItem = net.minecraft.item.Items.PUFFERFISH;
			else if (rng > 70) caughtItem = net.minecraft.item.Items.SALMON;

			// Khéo léo (dexterous): 25% cơ hội câu được thêm 1 con cá tươi
			if (hasTalent(villager, "dexterous") && world.random.nextInt(4) == 0) {
				net.minecraft.item.ItemStack extraFish = villager.getInventory().addStack(new net.minecraft.item.ItemStack(caughtItem));
				if (!extraFish.isEmpty()) {
					villager.dropStack(extraFish);
				}
			}

			// [ĐÃ VÁ LỖI]: Chống bốc hơi vật phẩm. Nếu túi đầy, nhả cá ra mặt đất cho chức năng Loot tự nhặt!
			net.minecraft.item.ItemStack leftover = villager.getInventory().addStack(new net.minecraft.item.ItemStack(caughtItem));
			if (!leftover.isEmpty()) {
				villager.dropStack(leftover);
			}

			world.spawnParticles(net.minecraft.particle.ParticleTypes.HAPPY_VILLAGER, villager.getX(), villager.getEyeY() + 0.2, villager.getZ(), 10, 0.4, 0.4, 0.4, 0.0);

			fishCaughtToday++;
			fishermanTaskState = 0;
			villager.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, net.minecraft.item.ItemStack.EMPTY);
			actionCooldown = hasTalent(villager, "hard_working") ? 70 : 100;
			villagermod.manager.VillagerDialogueController.onWorkAction(villager, "fisherman_catch", 260, 0.45F, 1);

			return true;
		}

		return false;
	}


	// =========================================================================
	// HỆ THỐNG CHIẾN ĐẤU CỦA KNIGHT (KỴ BINH) - PHIÊN BẢN HOÀN CHỈNH TỐI ƯU
	// =========================================================================
	private void performKnightCombat(VillagerEntity villager, ServerWorld world) {
		// 1. Quản lý ngựa và trang bị
		manageKnightHorse(villager, world);
		equipKnightGear(villager, world);

		// 2. Quét mục tiêu ưu tiên (Bỏ qua đồng đội, đánh trả người chơi, ưu tiên quái vật)
		updateCombatTarget(villager, world, 22.0D);

		// 3. Reset số lần uống bình máu mỗi ngày
		long currentDay = world.getTimeOfDay() / 24000L;
		if (lastKnightDay != currentDay) {
			lastKnightDay = currentDay;
			knightDrankPotionToday = false;
		}

		// 4. Lấy dữ liệu Ngựa của kỵ sĩ
		net.minecraft.entity.passive.HorseEntity myHorse = null;
		if (knightHorseId != null) {
			net.minecraft.entity.Entity entity = world.getEntity(knightHorseId);
			if (entity instanceof net.minecraft.entity.passive.HorseEntity h && h.getCommandTags().contains("knight_owned")) {
				myHorse = h;
			}
		}

		// =========================================================================
		// TRẠNG THÁI COMBAT (CÓ MỤC TIÊU)
		// =========================================================================
		if (currentCombatTarget != null) {
			net.minecraft.entity.LivingEntity target = currentCombatTarget;

			// Đang trong trận chiến: Luôn làm mới thời gian ngồi trên ngựa
			knightDismountTimer = 200; // 200 ticks = 10 giây ngồi quan sát sau trận chiến

			// [BẢN VÁ TRIỆT TIÊU GIẬT KHI ĐI BỘ]: Ép quên mục tiêu đi dạo/về nhà mỗi khung hình
			villager.getBrain().forget(MemoryModuleType.WALK_TARGET);

			// Hiệp sĩ dũng cảm: Xóa bỏ ký ức sợ hãi/hoảng loạn mỗi tick
			villager.getBrain().forget(MemoryModuleType.HURT_BY);
			villager.getBrain().forget(MemoryModuleType.HURT_BY_ENTITY);
			villager.getBrain().forget(MemoryModuleType.AVOID_TARGET);
			if (villager.getBrain().hasActivity(Activity.PANIC)) {
				villager.getBrain().forget(MemoryModuleType.NEAREST_HOSTILE);
				villager.getBrain().resetPossibleActivities();
			}

			// [CHICKEN JOCKEY RULE 1]: Luôn nhìn chằm chằm vào quái vật
			villager.getLookControl().lookAt(target, 50.0F, 50.0F);

			// [CHICKEN JOCKEY RULE 2]: Khóa hệ thống đi bộ tự do khi đang ngồi trên yên ngựa
			if (villager.hasVehicle()) {
				villager.getNavigation().stop();
			}

			// Uống máu khi nguy cấp (Dưới 50% HP)
			if (villager.getHealth() <= villager.getMaxHealth() * 0.5F && !knightDrankPotionToday) {
				villager.getNavigation().stop();
				villager.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.POTION));
				world.playSound(null, villager.getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_GENERIC_DRINK, net.minecraft.sound.SoundCategory.NEUTRAL, 1.0F, world.random.nextFloat() * 0.1F + 0.9F);
				world.spawnParticles(net.minecraft.particle.ParticleTypes.HAPPY_VILLAGER, villager.getX(), villager.getBodyY(0.5D), villager.getZ(), 10, 0.3, 0.3, 0.3, 0.0);
				villager.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.REGENERATION, 200, 1));
				knightDrankPotionToday = true;
				knightAttackCooldown = 30;
				villagermod.manager.VillagerDialogueController.onCombatLowHp(villager);
				return;
			}

			// Logic gọi ngựa & leo lên ngựa
			if (myHorse != null && !villager.hasVehicle()) {
				if (myHorse.getLeashHolder() == villager) {
					myHorse.detachLeash(true, false);
				}

				double distToHorse = villager.squaredDistanceTo(myHorse);
				if (distToHorse < 9.0D) {
					villager.startRiding(myHorse, true);
					villagermod.manager.VillagerDialogueController.onKnightMount(villager);
				} else if (distToHorse > 256.0D) {
					myHorse.refreshPositionAfterTeleport(villager.getX(), villager.getY(), villager.getZ());
					villager.startRiding(myHorse, true);
					world.playSound(null, villager.getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_HORSE_ANGRY, net.minecraft.sound.SoundCategory.NEUTRAL, 1.0F, 1.0F);
					villagermod.manager.VillagerDialogueController.onKnightMount(villager);
				} else {
					if (villager.getNavigation().isIdle() || isTick(10)) villager.getNavigation().startMovingTo(myHorse, 0.8D);
					return;
				}
			}

			double distSq = villager.hasVehicle() ? villager.getVehicle().squaredDistanceTo(target) : villager.squaredDistanceTo(target);
			// Cầm thương có tầm đánh: ~4.2m khi cưỡi ngựa (18.0D), ~3.5m khi đi bộ (12.25D)
			double attackRange = villager.hasVehicle() ? 18.0D : 12.25D;

			// ================== GIAI ĐOẠN RƯỢT ĐUỔI / TÍCH ĐÀ XUNG PHONG ==================
			if (distSq > attackRange) {
				if (myHorse != null && villager.hasVehicle()) {
					// Cưỡi ngựa: Phi nước đại với tốc độ xung phong (swift: 2.0D vs 1.8D)
					if (myHorse.getNavigation().isIdle() || isTick(3)) {
						double horseSpeed = hasTalent(villager, "swift") ? 2.0D : 1.8D;
						myHorse.getNavigation().startMovingTo(target, horseSpeed);
					}
				} else {
					// Đi bộ: Tiếp cận dứt khoát (swift: 0.95D vs 0.8D)
					if (villager.getNavigation().isIdle() || isTick(4)) {
						double walkSpeed = hasTalent(villager, "swift") ? 0.95D : 0.8D;
						villager.getNavigation().startMovingTo(target, walkSpeed);
					}
				}
			}
			// ================== GIAI ĐOẠN ĐÂM THƯƠNG (TẦM XA 4-5 BLOCK) ==================
			else {
				if (myHorse != null && villager.hasVehicle()) {
					myHorse.getLookControl().lookAt(target, 30.0F, 30.0F);
					// Nếu đã quá sát mục tiêu (< 3m), hãm bớt để giữ cự ly đâm thương an toàn
					if (distSq < 9.0D) {
						myHorse.getNavigation().stop();
					}
				} else {
					villager.getNavigation().stop();
				}

				// Tung đòn đâm thương
				if (knightAttackCooldown <= 0) {
					villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
					villager.getWorld().sendEntityStatus(villager, (byte) 6);

					int level = villager.getVillagerData().getLevel();

					// Sát thương thương: Sát thương gốc 6 + mỗi cấp tăng 1
					float baseDamage = 6.0F + (level * 1.0F);

					// Tác động vừa phải từ thiên phú lên uy lực đòn đâm
					if (hasTalent(villager, "bravery")) {
						baseDamage += 1.5F; // Dũng cảm: Tăng sát thương xung trận
					}
					if (hasTalent(villager, "robust")) {
						baseDamage += 1.0F; // Cường tráng: Lực đâm nặng hơn
					}
					if (hasTalent(villager, "feckless")) {
						baseDamage = Math.max(2.0F, baseDamage - 2.5F); // Nhu nhược: Lực đâm yếu
					}

					boolean isMounted = villager.hasVehicle();
					double speed = (isMounted && myHorse != null) 
						? myHorse.getVelocity().horizontalLength() 
						: villager.getVelocity().horizontalLength();
					boolean isCharging = isMounted || speed > 0.1D;

					if (isCharging) {
						// Đòn đâm xung kích (Charge Attack) cộng thêm sát thương đà di chuyển
						baseDamage += (float) Math.min(speed * 10.0 + (isMounted ? 4.0F : 2.0F), 8.0F);
					}

					boolean isHit = target.damage(world.getDamageSources().mobAttack(villager), baseDamage);

					if (isHit) {
						knightDamageDealt += baseDamage;
						checkAndLevelUpKnight(villager, world);
						villagermod.manager.VillagerDialogueController.onCombatAttack(villager, "knight_attack", 180, 0.30F);

						// Hất văng quái vật ra xa theo hướng đâm (Knockback giữ an toàn cự ly)
						double dx = target.getX() - villager.getX();
						double dz = target.getZ() - villager.getZ();
						double kb = isMounted ? 1.0D : 0.6D;
						if (hasTalent(villager, "robust")) kb += 0.2D; // Cường tráng đẩy văng xa hơn
						target.takeKnockback(kb, -dx, -dz);

						// Âm thanh đâm thương xuyên giáp & hiệu ứng chí mạng (Bỏ hoàn toàn Sweep Attack)
						world.playSound(null, villager.getBlockPos(), net.minecraft.sound.SoundEvents.ITEM_TRIDENT_HIT, net.minecraft.sound.SoundCategory.NEUTRAL, 1.2F, 0.9F);
						world.playSound(null, villager.getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, net.minecraft.sound.SoundCategory.NEUTRAL, 1.0F, 0.8F);
						world.spawnParticles(net.minecraft.particle.ParticleTypes.CRIT, target.getX(), target.getBodyY(0.5D), target.getZ(), 8, 0.2, 0.2, 0.2, 0.1);

						// Level cao đâm thương ra lửa
						if (level >= 4) {
							float burnTime = (level == 5) ? 8.0F : 4.0F;
							target.setOnFireFor(burnTime);
						}

						// Nếu đòn đánh tiêu diệt quái: Dọn sạch ngay lập tức, triệt tiêu hoảng loạn
						if (!target.isAlive()) {
							villagermod.manager.VillagerDialogueController.onCombatVictory(villager);
							currentCombatTarget = null;
							knightDismountTimer = 200; // Đặt lại 10 giây ngồi trên ngựa sau khi hạ gục quái
							villager.getBrain().forget(MemoryModuleType.NEAREST_HOSTILE);
							villager.getBrain().forget(MemoryModuleType.HURT_BY);
							villager.getBrain().forget(MemoryModuleType.HURT_BY_ENTITY);
							villager.getBrain().forget(MemoryModuleType.AVOID_TARGET);
							if (villager.getBrain().hasActivity(Activity.PANIC)) {
								villager.getBrain().resetPossibleActivities();
							}
						}
					}
					int attackCd = 18;
					if (hasTalent(villager, "swift")) attackCd = 15; // Thần tốc: Đâm nhanh hơn
					else if (hasTalent(villager, "dexterous")) attackCd = 16; // Khéo léo: Động tác linh hoạt
					if (hasTalent(villager, "feckless")) attackCd += 4; // Nhu nhược: Vung thương chậm
					knightAttackCooldown = attackCd;
				}
			}
		}
		// =========================================================================
		// TRẠNG THÁI RẢNH RỖI (KHÔNG CÓ QUÁI THÚ) - RESET VÀ DỌN DẸP
		// =========================================================================
		else {
			// Triệt tiêu hoàn toàn trạng thái hoảng loạn khi vừa diệt quái xong
			villager.getBrain().forget(MemoryModuleType.HURT_BY);
			villager.getBrain().forget(MemoryModuleType.HURT_BY_ENTITY);
			villager.getBrain().forget(MemoryModuleType.NEAREST_HOSTILE);
			villager.getBrain().forget(MemoryModuleType.AVOID_TARGET);
			if (villager.getBrain().hasActivity(Activity.PANIC)) {
				villager.getBrain().resetPossibleActivities();
			}

			if (villager.hasVehicle()) {
				// Đánh xong không được xuống ngựa ngay mà phải ngồi trên ngựa quan sát một lúc (10 giây)
				if (knightDismountTimer > 0) {
					villager.getNavigation().stop();
					if (myHorse != null) {
						myHorse.getNavigation().stop();
					}
					villager.getBrain().forget(MemoryModuleType.WALK_TARGET);
				} else {
					villager.stopRiding(); // Hết 10 giây mới nhảy xuống ngựa
					villager.getNavigation().stop(); // Hãm phanh
					villager.getBrain().forget(MemoryModuleType.WALK_TARGET); // Quên sạch ý định chạy lăng xăng
				}
			}

			if (myHorse != null && !villager.hasVehicle()) {
				if (myHorse.getLeashHolder() != villager) {
					myHorse.attachLeash(villager, true); // Trói dây dắt đi dạo
					myHorse.getNavigation().stop(); // Ngựa cũng phanh lại đi từ từ theo chủ
				}
			}
		}
	}
		// --- PHÁP SƯ HỖ TRỢ (CLERIC) ---
	private void performClericHealing(VillagerEntity villager, ServerWorld world) {
		int level = villager.getVillagerData().getLevel();

		if (level < 2) {
			if (!villager.getMainHandStack().isEmpty()) villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			return;
		}

		// --- RESET SỐ LƯỢNG KHI QUA NGÀY MỚI / RESET COUNT ON A NEW DAY ---
		long currentDay = world.getTimeOfDay() / 24000L;
		if (lastClericDay != currentDay) {
			lastClericDay = currentDay;
			clericHealsToday = 0; // Sạc đầy lại túi thuốc / Refill potion bag
		}

		// --- GIỚI HẠN SỐ LẦN NÉM MỖI NGÀY / DAILY THROW LIMIT ---
		// Cấp càng cao mang càng nhiều thuốc (Ví dụ: Level 2 = 6 bình, Level 5 = 15 bình)

		int maxHealsPerDay = level * 3;
		if (hasTalent(villager, "generosity")) maxHealsPerDay += 2; // Hào phóng: Phát thuốc cứu người nhiều hơn (+2)
		if (hasTalent(villager, "genius")) maxHealsPerDay += 2; // Thiên tài: +2
		else if (hasTalent(villager, "intelligent")) maxHealsPerDay += 1; // Thông thái: +1
		if (hasTalent(villager, "stingy")) maxHealsPerDay = Math.max(1, maxHealsPerDay - 3); // Keo kiệt: Tiếc thuốc cứu người
		if (clericHealsToday >= maxHealsPerDay) {
			if (!villager.getMainHandStack().isEmpty()) villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			return; // Hết thuốc hôm nay, nghỉ làm / Out of potions today, stop working
		}

		// Quét tìm Dân làng bị thương / Scan for injured Villagers
		List<VillagerEntity> injuredAllies = world.getEntitiesByClass(VillagerEntity.class, villager.getBoundingBox().expand(12.0D),
				entity -> entity.isAlive()
						&& entity.getHealth() < entity.getMaxHealth()
						&& entity != villager
						&& villager.canSee(entity)
						// [QUAN TRỌNG] KHÔNG ném cho người ĐANG CÓ HIỆU ỨNG REGEN
						
						&& !entity.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.REGENERATION));

		if (!injuredAllies.isEmpty()) {
			VillagerEntity target = injuredAllies.stream()
					.min(java.util.Comparator.comparingDouble(net.minecraft.entity.LivingEntity::getHealth))
					.orElse(null);

			if (target != null) {
				villager.getLookControl().lookAt(target, 100.0F, 100.0F);

				if (villager.squaredDistanceTo(target) > 25.0D) {
					villager.getNavigation().startMovingTo(target, 0.5D);
				} else {
					villager.getNavigation().stop();

					if (clericAttackCooldown <= 0) {
						villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
						villager.getWorld().sendEntityStatus(villager, (byte) 6);
						RegistryEntry<Potion> pType;
						if (level >= 4) {
							pType = Potions.HEALING;
						} else {
							pType = Potions.REGENERATION;
						}

						ItemStack pStack = new ItemStack(Items.SPLASH_POTION);
						pStack.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(pType));
						villager.equipStack(EquipmentSlot.MAINHAND, pStack);

						PotionEntity pEntity = new PotionEntity(world, villager);
						pEntity.setItem(pStack);

						double dX = target.getX() - villager.getX();
						double dY = target.getBodyY(0.5D) - pEntity.getY();
						double dZ = target.getZ() - villager.getZ();

						pEntity.setVelocity(dX, dY + Math.sqrt(dX * dX + dZ * dZ) * 0.2D, dZ, 0.5F, 5.0F);

						world.spawnEntity(pEntity);
						world.playSound(null, villager.getBlockPos(), SoundEvents.ENTITY_WITCH_THROW, SoundCategory.NEUTRAL, 1.0F, 1.0F);
						villagermod.manager.VillagerDialogueController.onWorkAction(villager, "cleric_heal", 200, 0.65F, 2);
						villagermod.manager.VillagerDialogueController.onHealedByCleric(target);

						// --- CẬP NHẬT KẾT QUẢ / UPDATE RESULTS ---
						clericHealsToday++; // Trừ 1 bình thuốc trong kho / Deduct 1 potion from inventory
						clericAttackCooldown = 140; // Nghỉ 7 giây (140 tick) thay vì 3 giây / Rest for 7 seconds instead of 3
					}
				}
			}
		} else {
			if (!villager.getMainHandStack().isEmpty()) villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		}
	}

	private void performClericCombat(VillagerEntity villager, ServerWorld world) {
		if (villager.getHealth() <= villager.getMaxHealth() * 0.5F) {
			if (!villager.getMainHandStack().isEmpty()) villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			return;
		}

		// ĐÃ SỬA: Gọi Radar tối ưu
		updateCombatTarget(villager, world, 12.0D);

		if (currentCombatTarget != null) {
            net.minecraft.entity.LivingEntity target = currentCombatTarget;

			if (isTick(20)) {
				villager.getBrain().forget(MemoryModuleType.NEAREST_HOSTILE);
				villager.getBrain().forget(MemoryModuleType.AVOID_TARGET);
				villager.getBrain().forget(MemoryModuleType.WALK_TARGET);
			}

			villager.getLookControl().lookAt(target, 100.0F, 100.0F);
			villager.setYaw(villager.getHeadYaw());
			villager.setBodyYaw(villager.getHeadYaw());
			villager.getNavigation().stop();

			if (clericAttackCooldown <= 0) {
				net.minecraft.util.math.Box blastZone = target.getBoundingBox().expand(3.0D);
				List<VillagerEntity> alliesInBlastZone = world.getEntitiesByClass(VillagerEntity.class, blastZone, v -> v != villager && v.isAlive());

				if (!alliesInBlastZone.isEmpty() && world.random.nextInt(100) < 90) {
					clericAttackCooldown = 15;
					return;
				}

				villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
				villager.getWorld().sendEntityStatus(villager, (byte) 6);
				int level = villager.getVillagerData().getLevel();
				RegistryEntry<Potion> pType;

				if (level >= 3) {
					pType = Potions.HEALING;
				} else {
					pType = Potions.WEAKNESS;
				}

				ItemStack pStack = new ItemStack(Items.SPLASH_POTION);
				pStack.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(pType));
				villager.equipStack(EquipmentSlot.MAINHAND, pStack);

				PotionEntity pEntity = new PotionEntity(world, villager);
				pEntity.setItem(pStack);

				double dX = target.getX() - villager.getX();
				double dY = target.getBodyY(0.5D) - pEntity.getY();
				double dZ = target.getZ() - villager.getZ();

				pEntity.setVelocity(dX, dY + Math.sqrt(dX * dX + dZ * dZ) * 0.2D, dZ, 0.75F, 8.0F);

				world.spawnEntity(pEntity);
				world.playSound(null, villager.getBlockPos(), SoundEvents.ENTITY_WITCH_THROW, SoundCategory.NEUTRAL, 1.0F, 1.0F);
				villagermod.manager.VillagerDialogueController.onCombatAttack(villager, "cleric_attack", 200, 0.35F);
				clericAttackCooldown = 100;
			}
		} else {
			// Nếu Radar báo Không có quái -> Tự chuyển sang đi tuần tra bơm máu cho Dân Làng
			performClericHealing(villager, world);
		}
	}

	private void performFletcherCombat(VillagerEntity villager, ServerWorld world) {
		if (villager.getHealth() <= villager.getMaxHealth() * 0.5F) {
			if (!villager.getMainHandStack().isEmpty()) villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			return;
		}

		// ĐÃ SỬA: Gọi Radar tối ưu
		updateCombatTarget(villager, world, 16.0D);

		if (currentCombatTarget != null) {
            net.minecraft.entity.LivingEntity target = currentCombatTarget;
			double distSq = villager.squaredDistanceTo(target);

			if (isTick(20)) {
				villager.getBrain().forget(MemoryModuleType.NEAREST_HOSTILE);
				villager.getBrain().forget(MemoryModuleType.AVOID_TARGET);
				villager.getBrain().forget(MemoryModuleType.WALK_TARGET);
			}

			villager.getLookControl().lookAt(target, 100.0F, 100.0F);
			villager.setYaw(villager.getHeadYaw());
			villager.setBodyYaw(villager.getHeadYaw());

			if (fletcherAttackCooldown <= 0) {
				villager.getNavigation().stop();

				double dX2 = target.getX() - villager.getX();
				double dY2 = target.getBodyY(0.33D) - villager.getEyeY();
				double dZ2 = target.getZ() - villager.getZ();

				net.minecraft.util.math.Box lineOfSight = villager.getBoundingBox().stretch(dX2, dY2, dZ2).expand(0.3D);
				List<VillagerEntity> alliesInWay = world.getEntitiesByClass(VillagerEntity.class, lineOfSight, v -> v != villager && v.isAlive());

				if (!alliesInWay.isEmpty() && world.random.nextInt(100) < 90) {
					double length = Math.sqrt(dX2 * dX2 + dZ2 * dZ2);
					if (length > 0) {
						double perpX = -dZ2 / length;
						double perpZ = dX2 / length;

						if (world.random.nextBoolean()) {
							perpX = -perpX;
							perpZ = -perpZ;
						}

						double strafeX = villager.getX() + perpX * 3.0D;
						double strafeZ = villager.getZ() + perpZ * 3.0D;

						// ĐÃ SỬA: Chống Spam Tìm đường
						if (villager.getNavigation().isIdle() || isTick(10)) {
							villager.getNavigation().startMovingTo(strafeX, villager.getY(), strafeZ, 0.6D);
						}
					}
					fletcherAttackCooldown = 30;
					return;
				}

				ItemStack bow = new ItemStack(Items.BOW);
				int level = villager.getVillagerData().getLevel();

				villager.equipStack(EquipmentSlot.MAINHAND, bow);
				PersistentProjectileEntity arrow = ProjectileUtil.createArrowProjectile(villager, bow, 1.0F, bow);

				if (level >= 4) arrow.setDamage(arrow.getDamage() + 1.0D);
				if (level == 5) arrow.setOnFireFor(100);

				if (hasTalent(villager, "dexterous")) arrow.setDamage(arrow.getDamage() + 0.75D); // Khéo léo: Bắn chính xác hơn
				if (hasTalent(villager, "bravery")) arrow.setDamage(arrow.getDamage() + 0.5D); // Dũng cảm: Giương cung mạnh
				if (hasTalent(villager, "feckless")) arrow.setDamage(Math.max(1.0D, arrow.getDamage() - 1.0D));

				arrow.refreshPositionAndAngles(villager.getX(), villager.getEyeY(), villager.getZ(), villager.getYaw(), villager.getPitch());

				double dist = Math.sqrt(dX2 * dX2 + dZ2 * dZ2);
				arrow.setVelocity(dX2, dY2 + dist * 0.15D, dZ2, 1.6F, 1.0F);

				world.spawnEntity(arrow);
				world.playSound(null, villager.getBlockPos(), SoundEvents.ENTITY_ARROW_SHOOT, SoundCategory.NEUTRAL, 1.0F, 1.0F);
				villagermod.manager.VillagerDialogueController.onCombatAttack(villager, "fletcher_attack", 180, 0.30F);

				int fletchCd = 45;
				if (hasTalent(villager, "dexterous")) fletchCd = 38; // Khéo léo: Nạp tên nhanh
				else if (hasTalent(villager, "swift")) fletchCd = 40;
				if (hasTalent(villager, "feckless")) fletchCd = 60;
				fletcherAttackCooldown = fletchCd;
			}
			else {
				if (distSq > 144.0D) {
					if (villager.getNavigation().isIdle() || isTick(10)) villager.getNavigation().startMovingTo(target, 0.5D);
				} else if (distSq < 16.0D) {
					double dX = villager.getX() - target.getX();
					double dZ = villager.getZ() - target.getZ();
					if (villager.getNavigation().isIdle() || isTick(10)) villager.getNavigation().startMovingTo(villager.getX() + dX * 2, villager.getY(), villager.getZ() + dZ * 2, 0.6D);
				} else {
					if (fletcherAttackCooldown > 20) {
						villager.getNavigation().stop();
					}
				}
			}
		} else {
			if (!villager.getMainHandStack().isEmpty()) villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		}
	}


	// =========================================================================
	// HỆ THỐNG DÂN SỰ (NÔNG DÂN, CHĂN NUÔI)
	// =========================================================================
	// Kiểm tra xem Dân làng có sở hữu Thiên phú cụ thể hay không
	private boolean hasTalent(VillagerEntity villager, String talent) {
		if (villager instanceof VillagerTalentAccessor vta) {
			List<String> talents = vta.getVjpTalents();
			return talents != null && talents.contains(talent);
		}
		return false;
	}

	// Các phần dân sự bên dưới hầu như không bị ảnh hưởng bởi thay đổi của 1.21.1
	private boolean hasItemInInventory(VillagerEntity villager, Item item) {
		SimpleInventory inv = villager.getInventory();
		for (int i = 0; i < inv.size(); i++) {
			if (inv.getStack(i).isOf(item)) return true;
		}
		return false;
	}
	private boolean performArmorerDuties(VillagerEntity villager, ServerWorld world) {
		if (villager.getHealth() <= villager.getMaxHealth() * 0.5F) {
			villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			armorerTaskState = 0;
			return false;
		}

		// ĐÃ SỬA: Chỉ check quái vật mỗi 20 tick (1 giây) thay vì liên tục
		if (isTick(20)) {
			boolean isUnderAttack = !world.getEntitiesByClass(HostileEntity.class, villager.getBoundingBox().expand(16.0D), mob -> mob.isAlive()).isEmpty();
			if (isUnderAttack) {
				armorerTaskState = 0;
				if (!villager.getMainHandStack().isEmpty()) {
					villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
				}
				return false;
			}
		}

		long currentDay = world.getTimeOfDay() / 24000L;
		if (lastArmorerDay != currentDay) {
			lastArmorerDay = currentDay;
			golemsRepairedToday = 0;
			armorerTaskState = 0;
		}

		int maxGolemRepairs = hasTalent(villager, "hard_working") ? 4 : 3;
		if (armorerTaskState == 0) {
			if (world.random.nextInt(50) != 0) return false;

			if (golemsRepairedToday < maxGolemRepairs) {
				boolean hasDamagedGolem = world.getEntitiesByClass(IronGolemEntity.class, villager.getBoundingBox().expand(15.0D),
						g -> g.isAlive() && g.getHealth() < g.getMaxHealth()).size() > 0;

				if (hasDamagedGolem) {
					armorerTaskState = 1;
				} else {
					return false;
				}
			} else {
				return false;
			}
		}

		if (armorerTaskState == 1) {
			if (golemsRepairedToday >= maxGolemRepairs) {
				armorerTaskState = 0;
				return false;
			}

			IronGolemEntity targetGolem = world.getEntitiesByClass(IronGolemEntity.class, villager.getBoundingBox().expand(15.0D),
							g -> g.isAlive() && g.getHealth() < g.getMaxHealth())
					.stream()
					.min(java.util.Comparator.comparingDouble(net.minecraft.entity.LivingEntity::getHealth))
					.orElse(null);

			if (targetGolem != null) {
				villager.getLookControl().lookAt(targetGolem, 60.0F, 60.0F);
				villager.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_INGOT));

				double distSq = villager.squaredDistanceTo(targetGolem);

				if (distSq > 5.0D) {
					villager.getNavigation().startMovingTo(targetGolem, 0.5D);
				} else {
					if (actionCooldown <= 0) {
						villager.getNavigation().stop();
						villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
						villager.getWorld().sendEntityStatus(villager, (byte) 6);
						float repairAmount = 25.0F;
						if (hasTalent(villager, "dexterous")) repairAmount += 6.0F; // Khéo léo: Hàn sắt hồi 31 HP
						targetGolem.heal(repairAmount);
						world.playSound(null, villager.getBlockPos(), SoundEvents.BLOCK_ANVIL_USE, SoundCategory.NEUTRAL, 0.7F, 1.0F);
						world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, targetGolem.getX(), targetGolem.getBodyY(0.5), targetGolem.getZ(), 5, 0.5, 0.5, 0.5, 0.0);
						villagermod.manager.VillagerDialogueController.onWorkAction(villager, "armorer_repair_golem", 200, 0.75F, 2);

						golemsRepairedToday++;
						armorerTaskState = 0;
						actionCooldown = hasTalent(villager, "hard_working") ? 75 : 100;
					} else {
						villager.getNavigation().startMovingTo(targetGolem, 0.6D);
					}
				}
				return true;
			} else {
				armorerTaskState = 0;
			}
		}

		if (!villager.getMainHandStack().isEmpty() && !professionIsCombat(villager)) {
			villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		}
		return false;
	}

	// =========================================================================
	// HÀM NÔNG DÂN (CẬP NHẬT: FIX LỖI "LIỆT", ƯU TIÊN CÔNG VIỆC CHUẨN)
	// =========================================================================
	private boolean performFarmerDuties(VillagerEntity villager, ServerWorld world) {
		if (farmerCooldown > 0) return false;

		long timeOfDay = world.getTimeOfDay() % 24000L;
		if (timeOfDay < 2000 || timeOfDay > 9000) {
			farmTargetPos = null; farmTaskType = 0; return false;
		}

		if (farmTargetPos == null && farmTaskType != 6) {
			if (!isTick(60)) return false;
			if (world.random.nextInt(5) != 0) return false;

			BlockPos villagerPos = villager.getBlockPos();
			BlockPos bestHarvest = null;
			BlockPos bestPlant = null;
			BlockPos bestHoe = null;
			Item tempSeedToPlant = null;
			Block tempTargetCrop = null;
			boolean needsToFetchSeed = false;

			// [BẢN VÁ QUÉT RADAR]: Gom toàn bộ công việc xung quanh lại
			for (int x = -5; x <= 5; x++) {
				for (int y = -1; y <= 1; y++) {
					for (int z = -5; z <= 5; z++) {
						BlockPos pos = villagerPos.add(x, y, z);
						net.minecraft.block.BlockState state = world.getBlockState(pos);
						Block block = state.getBlock();

						// 1. Phân loại Thu Hoạch
						if (block instanceof CropBlock crop && crop.isMature(state)) {
							bestHarvest = pos;
						}
						// 2. Phân loại Trồng Cây
						else if (bestPlant == null && block == Blocks.FARMLAND && world.getBlockState(pos.up()).isAir()) {
							Block guessCrop = guessCropFromNeighbors(world, pos.up());
							if (guessCrop != null) {
								Item seed = getSeedItem(guessCrop);
								if (seed != null) {
									tempTargetCrop = guessCrop; tempSeedToPlant = seed; bestPlant = pos;
									needsToFetchSeed = !hasItemInInventory(villager, seed);
								}
							}
						}
						// 3. Phân loại Cuốc Đất
						else if (bestHoe == null && (block == Blocks.DIRT || block == Blocks.GRASS_BLOCK) && world.getBlockState(pos.up()).isAir()) {
							boolean isFarmArea = false;
							for (BlockPos n : new BlockPos[]{pos.north(), pos.south(), pos.east(), pos.west()}) {
								if (world.getBlockState(n).isOf(Blocks.FARMLAND) || world.getBlockState(n.up()).getBlock() instanceof CropBlock) {
									isFarmArea = true; break;
								}
							}
							if (isFarmArea) bestHoe = pos;
						}
					}
				}
			}

			// XẾP HẠNG ƯU TIÊN: Bất chấp tọa độ, luôn Thu Hoạch -> Trồng Cây -> Cuốc Đất
			if (bestHarvest != null) {
				farmTargetPos = bestHarvest; farmTaskType = 1; return true;
			} else if (bestPlant != null) {
				if (!needsToFetchSeed) {
					farmTargetPos = bestPlant; farmTaskType = 2; seedToPlant = tempSeedToPlant; targetCropToPlant = tempTargetCrop; return true;
				} else if (chestCooldown <= 0) {
					// Nhìn lén rương xem có hạt giống không
					Optional<BlockPos> chestOpt = BlockPos.findClosest(villager.getBlockPos(), 24, 4, p -> world.getBlockState(p).isOf(Blocks.TRAPPED_CHEST));
					boolean chestHasSeed = false;
					if (chestOpt.isPresent() && world.getBlockEntity(chestOpt.get()) instanceof ChestBlockEntity chest) {
						chestHasSeed = hasNeededItems(chest, Set.of(tempSeedToPlant));
					}

					if (chestHasSeed) {
						farmTaskType = 6; seedToPlant = tempSeedToPlant; return true;
					} else {
						chestCooldown = 300; // Không có hạt -> Bỏ qua ruộng này trong 15s để đi cuốc đất
					}
				}
			}

			if (bestHoe != null) {
				farmTargetPos = bestHoe; farmTaskType = 3; return true;
			}

			return false; // Hết việc
		}

		// ==========================================
		// GIAI ĐOẠN ĐI LẤY ĐỒ TỪ RƯƠNG (TASK 4, 5, 6)
		// ==========================================
		if (farmTaskType == 6) {
			if (seedToPlant == null) {
				farmTaskType = 0; return false;
			}

			Set<Item> neededItem = Set.of(seedToPlant);

			if (hasItemInInventory(villager, neededItem.iterator().next())) {
				farmTaskType = 2;
				chestCooldown = 60;
				return true;
			}

			if (!takeItemsFromNearestChest(villager, world, neededItem)) {
				farmTaskType = 0; farmerCooldown = 100;
			}
			return true;
		}

		// ==========================================
		// GIAI ĐOẠN 1: LÀM VIỆC ĐỒNG ÁNG
		// ==========================================
		if (farmTargetPos != null) {
			net.minecraft.block.BlockState targetState = world.getBlockState(farmTargetPos);
			Block targetBlock = targetState.getBlock();

			if (farmTaskType == 1 && (!(targetBlock instanceof CropBlock) || !((CropBlock)targetBlock).isMature(targetState))) { farmTargetPos = null; return false; }
			if (farmTaskType == 2 && (targetBlock != Blocks.FARMLAND || !world.getBlockState(farmTargetPos.up()).isAir() || !hasItemInInventory(villager, seedToPlant))) { farmTargetPos = null; return false; }
			if (farmTaskType == 3 && targetBlock != Blocks.DIRT && targetBlock != Blocks.GRASS_BLOCK) { farmTargetPos = null; return false; }

			double distSq = villager.squaredDistanceTo(farmTargetPos.toCenterPos());

			if (distSq > 3.0D) {
				villager.getBrain().forget(MemoryModuleType.WALK_TARGET);
				if (villager.getNavigation().isIdle() || villager.age % 10 == 0) {
					villager.getNavigation().startMovingTo(farmTargetPos.getX(), farmTargetPos.getY(), farmTargetPos.getZ(), 0.5D);

				}
			} else {
				villager.getNavigation().stop();
				villager.getLookControl().lookAt(farmTargetPos.toCenterPos());
				villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
				villager.getWorld().sendEntityStatus(villager, (byte) 6);
				if (farmTaskType == 1) {
					world.breakBlock(farmTargetPos, true);
					// Khéo léo (dexterous): 25% cơ hội thu hoạch được thêm 1 nông sản tươi
					if (hasTalent(villager, "dexterous") && world.random.nextInt(4) == 0) {
						if (targetBlock instanceof CropBlock) {
							Item droppedCrop = ((CropBlock) targetBlock).asItem();
							if (droppedCrop != null && droppedCrop != Items.AIR) {
								villager.dropStack(new ItemStack(droppedCrop, 1));
							}
						}
					}
				}
				else if (farmTaskType == 2) {
					if (consumeFood(villager, Set.of(seedToPlant))) {
						world.setBlockState(farmTargetPos.up(), targetCropToPlant.getDefaultState());
						world.playSound(null, farmTargetPos, SoundEvents.ITEM_CROP_PLANT, SoundCategory.BLOCKS, 1.0F, 1.0F);
					}
				}
				else if (farmTaskType == 3) {
					world.setBlockState(farmTargetPos, Blocks.FARMLAND.getDefaultState());
					world.playSound(null, farmTargetPos, SoundEvents.ITEM_HOE_TILL, SoundCategory.BLOCKS, 1.0F, 1.0F);
					villager.getWorld().sendEntityStatus(villager, (byte) 6);
				}
				villagermod.manager.VillagerDialogueController.onWorkAction(villager, "farmer_work", 320, 0.30F, 1);

				int fCd = 60;
				if (hasTalent(villager, "hard_working")) fCd = 45; // Chăm chỉ: Canh tác nhanh hơn 25%
				else if (hasTalent(villager, "feckless")) fCd = 90; // Lười nhác: Làm uể oải
				farmTargetPos = null; farmTaskType = 0; farmerCooldown = fCd;
			}
			return true;
		}
		return false;
	}
	private net.minecraft.util.math.BlockPos findNearestTrough(VillagerEntity villager, ServerWorld world, int radius) {
		net.minecraft.util.math.BlockPos villagerPos = villager.getBlockPos();
		net.minecraft.util.math.BlockPos closestTrough = null;
		double minDistance = Double.MAX_VALUE;

		// Quét khối hộp 3D xung quanh dân làng
		for (net.minecraft.util.math.BlockPos pos : net.minecraft.util.math.BlockPos.iterate(
				villagerPos.add(-radius, -3, -radius),
				villagerPos.add(radius, 3, radius))) {

			// Nếu cục block đó là cục Máng Ăn của mod ông
			if (world.getBlockEntity(pos) instanceof villagermod.block.TroughBlockEntity) {
				double dist = pos.getSquaredDistance(villagerPos);
				if (dist < minDistance) {
					minDistance = dist;
					closestTrough = pos.toImmutable(); // Lưu lại tọa độ cái máng gần nhất
				}
			}
		}
		return closestTrough;
	}
    // =========================================================================
// HÀM THỢ CHĂN CỪU (CẬP NHẬT: TIẾP TẾ MÁNG ĂN)
// =========================================================================
    private boolean performShepherdDuties(VillagerEntity villager, ServerWorld world) {
        // --- CƠ CHẾ SINH TỒN & RESET NGÀY ---
        if (villager.getHealth() <= villager.getMaxHealth() * 0.5F) {
            villager.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, net.minecraft.item.ItemStack.EMPTY);
            shepherdTaskState = 0;
            return false;
        }

        long currentDay = world.getTimeOfDay() / 24000L;
        if (lastShepherdDay != currentDay) {
            lastShepherdDay = currentDay;
            sheepShearedToday = 0;
            foodPutInTroughToday = 0; // Đổi sang KPI tiếp tế máng
            sheepKilledToday = 0;
            shepherdTaskState = 0;
        }

        // ==========================================================
        // TRẠNG THÁI 0: TÌM VIỆC LÀM (Ưu tiên Xén lông > Đổ máng > Giết)
        // ==========================================================
        if (shepherdTaskState == 0) {
            if (!isTick(20)) return false;
            if (world.random.nextInt(5) != 0) return false;

            List<net.minecraft.entity.passive.SheepEntity> flock = world.getEntitiesByClass(
                    net.minecraft.entity.passive.SheepEntity.class,
                    villager.getBoundingBox().expand(12.0D),
                    s -> true
            );

            // Các chỉ tiêu công việc
            boolean canShear = sheepShearedToday < 3;
            boolean canFeedTrough = foodPutInTroughToday < 10;
            boolean canKill  = sheepKilledToday < 1 && flock.size() > 5;

            // 1. LỌC MỤC TIÊU: ƯU TIÊN XÉN LÔNG (3 con/ngày)
            if (canShear) {
                shepherdTarget = flock.stream().filter(s -> s.isShearable() && !s.isBaby()).findFirst().orElse(null);
                if (shepherdTarget != null) { shepherdTaskState = 3; return true; }
            }

            // 2. LỌC MỤC TIÊU: TIẾP TẾ MÁNG ĂN (10 item/ngày)
            if (canFeedTrough) {
                if (hasItemInInventory(villager, net.minecraft.item.Items.WHEAT)) {
                    shepherdTaskState = 1; // Có lúa mì -> Đi đổ máng
                    return true;
                } else if (chestCooldown <= 0) {
                    shepherdTaskState = 4; // Hết lúa mì -> Đi tìm rương rút đồ
                    return true;
                }
            }

            // 3. LỌC MỤC TIÊU: LÀM THỊT (1 con/ngày)
            if (canKill) {
                shepherdTarget = flock.stream().filter(s -> !s.isBaby()).findFirst().orElse(null);
                if (shepherdTarget != null) { shepherdTaskState = 2; return true; }
            }

            return false;
        }

        // ==========================================================
        // TRẠNG THÁI 1: TIẾP TẾ MÁNG ĂN (Đổ 10 lúa mì)
        // ==========================================================
        if (shepherdTaskState == 1) {
            if (foodPutInTroughToday >= 4) {
                shepherdTaskState = 0;
                return false;
            }

            Set<Item> sheepFood = Set.of(net.minecraft.item.Items.WHEAT);
            ItemStack foodToHold = getFoodFromInventory(villager, sheepFood);

            if (!foodToHold.isEmpty()) {
                // Dùng radar tìm máng ăn gần nhất
                net.minecraft.util.math.BlockPos troughPos = findNearestTrough(villager, world, 10);

                if (troughPos != null) {
                    villager.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, foodToHold);
                    villager.getLookControl().lookAt(troughPos.getX() + 0.5, troughPos.getY(), troughPos.getZ() + 0.5, 30.0F, 30.0F);

                    if (villager.squaredDistanceTo(troughPos.toCenterPos()) > 4.0D) {
                        villager.getNavigation().startMovingTo(troughPos.getX(), troughPos.getY(), troughPos.getZ(), 0.5D);
                    } else {
                        if (actionCooldown <= 0) {
                            villager.getNavigation().stop();

                            if (world.getBlockEntity(troughPos) instanceof villagermod.block.TroughBlockEntity trough) {
                                ItemStack singleFood = new ItemStack(foodToHold.getItem(), 1);

                                // Ném lúa mì vào máng
                                if (trough.addFood(singleFood)) {
                                    consumeSpecificItem(villager.getInventory(), net.minecraft.item.Items.WHEAT, 1);
                                    foodPutInTroughToday++; // Tăng KPI

                                    villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
                                    world.playSound(null, troughPos, net.minecraft.sound.SoundEvents.ENTITY_ITEM_PICKUP, net.minecraft.sound.SoundCategory.NEUTRAL, 1.0F, 1.0F);
                                    villagermod.manager.VillagerDialogueController.onWorkAction(villager, "shepherd_trough", 300, 0.45F, 1);

                                    if (foodPutInTroughToday >= 10) {
                                        shepherdTaskState = 0;
                                        actionCooldown = 100;
                                    } else {
                                        actionCooldown = 10; // Đổ cái tiếp theo cực nhanh
                                    }
                                } else {
                                    shepherdTaskState = 0; // Máng đầy -> Đi làm việc khác
                                    actionCooldown = 100;
                                }
                            }
                        }
                    }
                    return true;
                } else {
                    shepherdTaskState = 0; // Không có máng nào quanh đây
                }
            } else {
                shepherdTaskState = 4; // Đang đổ dở thì hết lúa mì
            }
        }

        // --- BẢO VỆ MỤC TIÊU CHO TRẠNG THÁI 2 & 3 ---
        // (Nếu cừu mục tiêu đột nhiên chết hoặc mất tích thì hủy)
        if ((shepherdTaskState == 2 || shepherdTaskState == 3) && (shepherdTarget == null || !shepherdTarget.isAlive())) {
            shepherdTaskState = 0;
            villager.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, net.minecraft.item.ItemStack.EMPTY);
            return false;
        }

        // ==========================================================
        // TRẠNG THÁI 2: LÀM THỊT CỪU (Cầm vũ khí)
        // ==========================================================
        if (shepherdTaskState == 2) {
            double distSq = villager.squaredDistanceTo(shepherdTarget);
            villager.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new net.minecraft.item.ItemStack(net.minecraft.item.Items.STONE_AXE));

            if (distSq > 4.0D) {
                villager.getNavigation().startMovingTo(shepherdTarget, 0.6D); // Chạy nhanh bắt cừu
            } else {
                villager.getNavigation().stop();
                if (actionCooldown <= 0) {
                    villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
                    villager.getWorld().sendEntityStatus(villager, (byte) 6);
                    float sheepDmg = 10.0F;
                    if (hasTalent(villager, "robust")) sheepDmg += 2.0F;
                    shepherdTarget.damage(world.getDamageSources().mobAttack(villager), sheepDmg);

                    if (!shepherdTarget.isAlive()) {
                        if (hasTalent(villager, "dexterous") && world.random.nextBoolean()) {
                            villager.dropStack(new net.minecraft.item.ItemStack(net.minecraft.item.Items.MUTTON, 1));
                        }
                        sheepKilledToday++;
                        shepherdTaskState = 0;
                        actionCooldown = hasTalent(villager, "hard_working") ? 75 : 100;
                    } else {
                        actionCooldown = 20; // 1 giây chém 1 nhát nếu chưa chết
                    }
                }
            }
            return true;
        }

        // ==========================================================
        // TRẠNG THÁI 3: XÉN LÔNG CỪU (Chỉ cầm kéo tượng trưng)
        // ==========================================================
        if (shepherdTaskState == 3) {
            double distSq = villager.squaredDistanceTo(shepherdTarget);
            villager.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, new net.minecraft.item.ItemStack(net.minecraft.item.Items.SHEARS));

            if (distSq > 4.0D) {
                villager.getNavigation().startMovingTo(shepherdTarget, 0.5D);
            } else {
                villager.getNavigation().stop();
                villager.getLookControl().lookAt(shepherdTarget);

                net.minecraft.entity.passive.SheepEntity sheep = (net.minecraft.entity.passive.SheepEntity) shepherdTarget;
                if (actionCooldown <= 0 && sheep.isShearable()) {
                    villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
                    villager.getWorld().sendEntityStatus(villager, (byte) 6);
                    world.playSound(null, villager.getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_SHEEP_SHEAR, net.minecraft.sound.SoundCategory.NEUTRAL, 1.0F, 1.0F);

                    // Rớt lông cừu
                    sheep.sheared(net.minecraft.sound.SoundCategory.NEUTRAL);
                    villagermod.manager.VillagerDialogueController.onWorkAction(villager, "shepherd_shear", 240, 0.50F, 1);
                    if (hasTalent(villager, "dexterous") && world.random.nextBoolean()) {
                        // Khéo léo: Kỹ thuật xén lông điêu luyện thu được thêm 1 len (50%)
                        villager.dropStack(new net.minecraft.item.ItemStack(net.minecraft.item.Items.WHITE_WOOL, 1));
                    }

                    sheepShearedToday++;
                    shepherdTaskState = 0;
                    actionCooldown = hasTalent(villager, "hard_working") ? 45 : 60; // Nghỉ tay ngắn hơn nếu chăm chỉ
                } else if (!sheep.isShearable()) {
                    shepherdTaskState = 0; // Bị con khác xén mất rồi thì bỏ
                }
            }
            return true;
        }

        // ==========================================================
        // TRẠNG THÁI 4: ĐI RÚT LÚA MÌ TỪ RƯƠNG BẪY
        // ==========================================================
        if (shepherdTaskState == 4) {
            if (hasItemInInventory(villager, net.minecraft.item.Items.WHEAT)) {
                shepherdTaskState = 0;
                chestCooldown = 60;
                return true;
            }
            if (!takeItemsFromNearestChest(villager, world, Set.of(net.minecraft.item.Items.WHEAT))) {
                shepherdTaskState = 0;
                actionCooldown = 100;
            }
            return true;
        }

        // --- DỌN DẸP & KẾT THÚC ---
        if (!villager.getMainHandStack().isEmpty()) {
            villager.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, net.minecraft.item.ItemStack.EMPTY);
        }

        return false;
    }

    private boolean performButcherDuties(VillagerEntity villager, ServerWorld world) {
        // --- KIỂM TRA SINH TỒN ---
        if (villager.getHealth() <= villager.getMaxHealth() * 0.5F) {
            villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            animalTaskState = 0;
            return false;
        }

        List<PigEntity> pigs = world.getEntitiesByClass(PigEntity.class, villager.getBoundingBox().expand(10.0D), pig -> true);
        Set<Item> pigFood = Set.of(Items.CARROT, Items.POTATO, Items.BEETROOT);

        // --- RESET SỐ LƯỢNG KHI QUA NGÀY MỚI ---
        long currentDay = world.getTimeOfDay() / 24000L;
        if (lastAnimalDay != currentDay) {
            lastAnimalDay = currentDay;
            foodPutInTroughToday = 0; // Reset KPI tiếp tế máng
            animalKilledToday = 0;
            animalTaskState = 0;
        }

        // ==========================================================
        // TRẠNG THÁI 0: RẢNH RỖI (KPI MỚI: Tiếp 10 item / Giết 4 con)
        // ==========================================================
        if (animalTaskState == 0) {
            if (!isTick(60)) return false;
            if (world.random.nextInt(8) != 0) return false;

            // Điều kiện 1: Mỗi ngày đổ đúng 10 item vào máng
            boolean canFeedTrough = foodPutInTroughToday < 10;

            // Điều kiện 2: Kill tối đa 4 con/ngày VÀ chuồng phải đủ đông (>5 con)
            boolean canKill = pigs.size() > 5 && animalKilledToday < 4;

            if (canFeedTrough && canKill) {
                animalTaskState = world.random.nextBoolean() ? 1 : 2;
            } else if (canFeedTrough) {
                animalTaskState = 1;
            } else if (canKill) {
                animalTaskState = 2;
            } else {
                return false;
            }
        }

        // ==========================================================
        // TRẠNG THÁI 1: TIẾP TẾ MÁNG ĂN (TỪNG CÁI MỘT)
        // ==========================================================
        if (animalTaskState == 1) {
            if (foodPutInTroughToday >= 10) {
                animalTaskState = 0; // Đủ KPI trong ngày -> Nghỉ
                return false;
            }

            ItemStack foodToHold = getFoodFromInventory(villager, pigFood);
            if (!foodToHold.isEmpty()) {

                // Tìm Máng ăn trong bán kính 10 block
                net.minecraft.util.math.BlockPos troughPos = findNearestTrough(villager, world, 10);

                if (troughPos != null) {
                    villager.equipStack(EquipmentSlot.MAINHAND, foodToHold);
                    villager.getLookControl().lookAt(troughPos.getX() + 0.5, troughPos.getY(), troughPos.getZ() + 0.5, 30.0F, 30.0F);

                    // Đi lại gần máng
                    if (villager.squaredDistanceTo(troughPos.toCenterPos()) > 4.0D) {
                        villager.getNavigation().startMovingTo(troughPos.getX(), troughPos.getY(), troughPos.getZ(), 0.5D);
                    } else {
                        // Đã đến sát máng
                        if (actionCooldown <= 0) {
                            villager.getNavigation().stop();

                            if (world.getBlockEntity(troughPos) instanceof villagermod.block.TroughBlockEntity trough) {
                                // Lấy 1 củ cà rốt/khoai tây ảo để test thử máng
                                ItemStack singleFood = new ItemStack(foodToHold.getItem(), 1);

                                // Nếu máng nhận đồ (Máng chưa đầy 16 cái)
                                if (trough.addFood(singleFood)) {
                                    // Trừ 1 đồ thật trong túi dân làng
                                    consumeFood(villager, pigFood);
                                    foodPutInTroughToday++; // Tăng KPI

                                    villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
                                    world.playSound(null, troughPos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.NEUTRAL, 1.0F, 1.0F);
                                    villagermod.manager.VillagerDialogueController.onWorkAction(villager, "butcher_work", 300, 0.40F, 1);

                                    if (foodPutInTroughToday >= 10) {
                                        animalTaskState = 0; // Xong việc
                                        actionCooldown = 100; // Nghỉ tay 5 giây
                                    } else {
                                        actionCooldown = 10; // Chờ 0.5 giây rồi ném tiếp cái thứ 2 vào máng
                                    }
                                } else {
                                    // Máng đã đầy -> Thôi không đút nữa, chờ lợn ăn bớt
                                    animalTaskState = 0;
                                    actionCooldown = 100;
                                }
                            }
                        }
                    }
                    return true;
                } else {
                    // Không tìm thấy cái máng nào quanh đây -> Hủy Task
                    animalTaskState = 0;
                }
            } else {
                animalTaskState = 3; // Hết đồ ăn -> Đi rút rương
            }
        }

		// ==========================================================
		// TRẠNG THÁI 2: THỰC THI GIẾT MỔ (TRUY ĐUỔI GẮT GAO)
		// ==========================================================
		if (animalTaskState == 2) {
			if (pigs.size() <= 4) {
				animalTaskState = 0;
				return false;
			}

			PigEntity target = pigs.stream()
					.filter(p -> p.getBreedingAge() == 0 && !p.isInLove())
					.min(java.util.Comparator.comparingDouble(net.minecraft.entity.LivingEntity::getHealth)
							.thenComparingDouble(p -> villager.squaredDistanceTo(p)))
					.orElse(null);

			if (target != null) {
				villager.getLookControl().lookAt(target, 60.0F, 60.0F);
				villager.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
				if (pigFood.contains(villager.getMainHandStack().getItem())) {
					villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
				}

				double distSq = villager.squaredDistanceTo(target);

				if (distSq > 2.0D) {
					villager.getNavigation().startMovingTo(target, 0.5D);
				} else {
					if (actionCooldown <= 0) {
						villager.getNavigation().stop();
						villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
						villager.getWorld().sendEntityStatus(villager, (byte) 6);
						float butcherDmg = 3.0F;
						if (hasTalent(villager, "robust")) butcherDmg += 1.5F; // Cường tráng
						if (hasTalent(villager, "bravery")) butcherDmg += 1.0F;
						target.damage(world.getDamageSources().mobAttack(villager), butcherDmg);
						world.playSound(null, villager.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_WEAK, SoundCategory.NEUTRAL, 1.0F, 1.0F);
						world.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getBodyY(0.5), target.getZ(), 3, 0.1, 0.0, 0.1, 0.2);

						if (target.isDead() || target.getHealth() <= 0) {
							if (hasTalent(villager, "dexterous") && world.random.nextBoolean()) {
								villager.dropStack(new ItemStack(Items.PORKCHOP, 1)); // Khéo léo: Thịt xẻ lạng rơi thêm (50%)
							}
							animalKilledToday++;
							animalTaskState = 0; // Xong việc, quay lại rảnh rỗi
							actionCooldown = hasTalent(villager, "hard_working") ? 75 : 100; // Nghỉ tay ngắn hơn nếu chăm chỉ
						} else {
							actionCooldown = 15; // Cooldown giữa các nhát chém
						}
					} else {
						villager.getNavigation().startMovingTo(target, 0.5D);
					}
				}
				return true;
			} else {
				animalTaskState = 0;
			}
		}
		// ==========================================================
		// TRẠNG THÁI 3: HẾT ĐỒ ĂN -> ĐI RÚT ĐỒ TỪ RƯƠNG BẪY
		// ==========================================================
		if (animalTaskState == 3) {
			if (!getFoodFromInventory(villager, pigFood).isEmpty()) {
				animalTaskState = 0;
				chestCooldown = 60; // Tránh việc vừa cất xong lại đòi mở rương
				return true;
			}
			boolean isTaking = takeItemsFromNearestChest(villager, world, pigFood);

			if (!isTaking) {
				// Nếu isTaking = false (Tức là bốc đồ xong rồi, HOẶC rương không có Cà rốt/Khoai tây)
				animalTaskState = 0; // Trở lại trạng thái rảnh rỗi chờ lặp lại chu kỳ
				actionCooldown = 100; // Nghỉ một chút
			}
			return true; // Báo hiệu Dân làng đang bận, Vanilla AI không được can thiệp
		}

		// --- DỌN DẸP & KẾT THÚC ---
		if (!villager.getMainHandStack().isEmpty() && !professionIsCombat(villager)) {
			villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		}
		return false;
	}

	// =========================================================================
	// HÀM THỢ DA (CẬP NHẬT: NUÔI CẢ BÒ VÀ THỎ)
	// =========================================================================

    private boolean performLeatherWorkerDuties(VillagerEntity villager, ServerWorld world) {
        // --- KIỂM TRA SINH TỒN ---
        if (villager.getHealth() <= villager.getMaxHealth() * 0.5F) {
            villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            animalTaskState = 0;
            return false;
        }

        // 1. Quét tìm danh sách vật nuôi xung quanh
        List<net.minecraft.entity.passive.AnimalEntity> livestock = world.getEntitiesByClass(
                net.minecraft.entity.passive.AnimalEntity.class,
                villager.getBoundingBox().expand(10.0D),
                animal -> animal instanceof net.minecraft.entity.passive.CowEntity || animal instanceof net.minecraft.entity.passive.RabbitEntity
        );

        // 2. RADAR THÔNG MINH: Xác định "Thực đơn" dựa trên loài vật đang có trong chuồng
        boolean hasCows = livestock.stream().anyMatch(a -> a instanceof net.minecraft.entity.passive.CowEntity);
        boolean hasRabbits = livestock.stream().anyMatch(a -> a instanceof net.minecraft.entity.passive.RabbitEntity);

        Set<Item> neededFood = new java.util.HashSet<>();
        if (hasCows) neededFood.add(Items.WHEAT);
        if (hasRabbits) {
            neededFood.add(Items.CARROT);
            neededFood.add(Items.DANDELION);
        }
        // (Nếu chuồng trống không có gì, mặc định nó sẽ chuẩn bị cả 3 món)
        if (!hasCows && !hasRabbits) {
            neededFood.addAll(Set.of(Items.WHEAT, Items.CARROT, Items.DANDELION));
        }

        // --- RESET SỐ LƯỢNG KHI QUA NGÀY MỚI ---
        long currentDay = world.getTimeOfDay() / 24000L;
        if (lastAnimalDay != currentDay) {
            lastAnimalDay = currentDay;
            foodPutInTroughToday = 0; // Đổi sang dùng KPI tiếp tế máng
            animalKilledToday = 0;
            animalTaskState = 0;
        }

        // ==========================================================
        // TRẠNG THÁI 0: RẢNH RỖI (KPI: Tiếp 10 item / Giết 4 con)
        // ==========================================================
        if (animalTaskState == 0) {
            if (!isTick(60)) return false;
            if (world.random.nextInt(8) != 0) return false;

            boolean canFeedTrough = foodPutInTroughToday < 10;
            boolean canKill = livestock.size() > 5 && animalKilledToday < 4;

            if (canFeedTrough && canKill) {
                animalTaskState = world.random.nextBoolean() ? 1 : 2;
            } else if (canFeedTrough) {
                animalTaskState = 1;
            } else if (canKill) {
                animalTaskState = 2;
            } else {
                return false;
            }
        }

        // ==========================================================
        // TRẠNG THÁI 1: TIẾP TẾ MÁNG ĂN
        // ==========================================================
        if (animalTaskState == 1) {
            if (foodPutInTroughToday >= 10) {
                animalTaskState = 0;
                return false;
            }

            // Lấy thức ăn ra dựa trên Thực đơn (neededFood) đã phân tích ở trên
            ItemStack foodToHold = getFoodFromInventory(villager, neededFood);

            if (!foodToHold.isEmpty()) {
                // Tìm cái máng gần nhất
                net.minecraft.util.math.BlockPos troughPos = findNearestTrough(villager, world, 10);

                if (troughPos != null) {
                    villager.equipStack(EquipmentSlot.MAINHAND, foodToHold);
                    villager.getLookControl().lookAt(troughPos.getX() + 0.5, troughPos.getY(), troughPos.getZ() + 0.5, 30.0F, 30.0F);

                    if (villager.squaredDistanceTo(troughPos.toCenterPos()) > 4.0D) {
                        villager.getNavigation().startMovingTo(troughPos.getX(), troughPos.getY(), troughPos.getZ(), 0.65D); // Đi nhanh hơn chút
                    } else {
                        if (actionCooldown <= 0) {
                            villager.getNavigation().stop();

                            if (world.getBlockEntity(troughPos) instanceof villagermod.block.TroughBlockEntity trough) {
                                ItemStack singleFood = new ItemStack(foodToHold.getItem(), 1);

                                // Nếu thả thành công vào máng
                                if (trough.addFood(singleFood)) {
                                    consumeFood(villager, neededFood); // Trừ đồ trong túi
                                    foodPutInTroughToday++;

                                    villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
                                    world.playSound(null, troughPos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.NEUTRAL, 1.0F, 1.0F);
                                    villagermod.manager.VillagerDialogueController.onWorkAction(villager, "leatherworker_work", 300, 0.40F, 1);

                                    if (foodPutInTroughToday >= 10) {
                                        animalTaskState = 0;
                                        actionCooldown = 100;
                                    } else {
                                        actionCooldown = 10;
                                    }
                                } else {
                                    // Máng đã đầy, hoặc bị kẹt đồ của loài khác (vd: máng đang chứa lúa mì mà tay đang cầm cà rốt)
                                    animalTaskState = 0;
                                    actionCooldown = 100;
                                }
                            }
                        }
                    }
                    return true;
                } else {
                    animalTaskState = 0; // Không có máng thì nghỉ
                }
            } else {
                animalTaskState = 3; // Hết đồ ăn thì đi rút rương
            }
        }

        // ==========================================================
        // TRẠNG THÁI 2: THỰC THI GIẾT MỔ (ƯU TIÊN CON NÀO ĐÔNG HƠN)
        // ==========================================================
        if (animalTaskState == 2) {
            if (livestock.size() <= 4) {
                animalTaskState = 0;
                return false;
            }

            // Tìm nạn nhân
            net.minecraft.entity.passive.AnimalEntity target = livestock.stream()
                    .filter(a -> a.getBreedingAge() == 0 && !a.isInLove())
                    .min(java.util.Comparator.comparingDouble(net.minecraft.entity.LivingEntity::getHealth)
                            .thenComparingDouble(a -> villager.squaredDistanceTo(a)))
                    .orElse(null);

            if (target != null) {
                villager.getLookControl().lookAt(target, 60.0F, 60.0F);
                villager.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));

                double distSq = villager.squaredDistanceTo(target);
                if (distSq > 2.0D) {
                    villager.getNavigation().startMovingTo(target, 0.65D);
                } else {
                    if (actionCooldown <= 0) {
                        villager.getNavigation().stop();
                        villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
                        villager.getWorld().sendEntityStatus(villager, (byte) 6);
                        float lDmg = 3.0F;
                        if (hasTalent(villager, "robust")) lDmg += 1.5F; // Cường tráng
                        if (hasTalent(villager, "bravery")) lDmg += 1.0F;
                        target.damage(world.getDamageSources().mobAttack(villager), lDmg);
                        world.playSound(null, villager.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_WEAK, SoundCategory.NEUTRAL, 1.0F, 1.0F);
                        world.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getBodyY(0.5), target.getZ(), 3, 0.1, 0.0, 0.1, 0.2);

                        if (target.isDead() || target.getHealth() <= 0) {
                            if (hasTalent(villager, "dexterous") && world.random.nextBoolean()) {
                                villager.dropStack(new ItemStack(Items.LEATHER, 1)); // Khéo tay: Tách thêm 1 tấm da (50%)
                            }
                            animalKilledToday++;
                            animalTaskState = 0;
                            actionCooldown = hasTalent(villager, "hard_working") ? 75 : 100;
                        } else {
                            actionCooldown = 15;
                        }
                    } else {
                        villager.getNavigation().startMovingTo(target, 0.65D);
                    }
                }
                return true;
            } else {
                animalTaskState = 0;
            }
        }

        // ==========================================================
        // TRẠNG THÁI 3: HẾT ĐỒ ĂN -> ĐI RÚT ĐỒ TỪ RƯƠNG
        // ==========================================================
        if (animalTaskState == 3) {
            // Chỉ rút đúng loại đồ ăn của con vật đang có trong chuồng (neededFood)
            if (!getFoodFromInventory(villager, neededFood).isEmpty()) {
                animalTaskState = 0;
                chestCooldown = 60;
                return true;
            }

            boolean isTaking = takeItemsFromNearestChest(villager, world, neededFood);

            if (!isTaking) {
                animalTaskState = 0;
                actionCooldown = 100;
            }
            return true;
        }

        // --- DỌN DẸP & KẾT THÚC ---
        if (!villager.getMainHandStack().isEmpty() && !professionIsCombat(villager)) {
            villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
        return false;
    }
	// =========================================================================
	// CÁC HÀM PHỤ TRỢ (CẬP NHẬT CHO 1.21.1)
	// =========================================================================

	private Block guessCropFromNeighbors(ServerWorld world, BlockPos cropPos) {
		BlockPos[] neighbors = {cropPos.north(), cropPos.south(), cropPos.east(), cropPos.west()};
		for (BlockPos neighborPos : neighbors) {
			Block neighborBlock = world.getBlockState(neighborPos).getBlock();
			if (neighborBlock instanceof CropBlock) return neighborBlock;
		}
		return null;
	}

	private Item getSeedItem(Block block) {
		if (block == Blocks.WHEAT) return Items.WHEAT_SEEDS;
		if (block == Blocks.CARROTS) return Items.CARROT;
		if (block == Blocks.POTATOES) return Items.POTATO;
		if (block == Blocks.BEETROOTS) return Items.BEETROOT_SEEDS;
		return null;
	}

	private ItemStack getFoodFromInventory(VillagerEntity villager, Set<Item> validFoods) {
		SimpleInventory inv = villager.getInventory();
		for (int i = 0; i < inv.size(); i++) {
			ItemStack stack = inv.getStack(i);
			if (validFoods.contains(stack.getItem()) && !stack.isEmpty()) {
				ItemStack displayStack = stack.copy();
				displayStack.setCount(1);
				return displayStack;
			}
		}
		return ItemStack.EMPTY;
	}

	private boolean consumeFood(VillagerEntity villager, Set<Item> validFoods) {
		SimpleInventory inv = villager.getInventory();
		for (int i = 0; i < inv.size(); i++) {
			ItemStack stack = inv.getStack(i);
			if (validFoods.contains(stack.getItem())) {
				ItemStack visualFood = stack.copy();
				visualFood.setCount(1);
				villager.equipStack(EquipmentSlot.MAINHAND, visualFood);
				stack.decrement(1);
				return true;
			}
		}
		return false;
	}

	private boolean professionIsCombat(VillagerEntity villager) {
		VillagerProfession p = villager.getVillagerData().getProfession();
		return p == VillagerProfession.FLETCHER || p == VillagerProfession.WEAPONSMITH || p == VillagerProfession.CLERIC;
	}


	private boolean takeItemsFromNearestChest(VillagerEntity villager, ServerWorld world, Set<Item> neededItems) {
		// BƯỚC 1: TÌM RƯƠNG VÀ ĐI TỚI
		if (chestInteractTimer == 0) {
			Optional<BlockPos> chestOpt = BlockPos.findClosest(villager.getBlockPos(), 10, 4, pos -> world.getBlockState(pos).isOf(Blocks.TRAPPED_CHEST));
			if (chestOpt.isEmpty()) return false;

			BlockPos targetPos = chestOpt.get();
			if (!(world.getBlockEntity(targetPos) instanceof ChestBlockEntity chest)) return false;
			if (!hasNeededItems(chest, neededItems)) return false;

			if (villager.squaredDistanceTo(targetPos.toCenterPos()) >= 3.0D) {
				if (villager.getNavigation().isIdle() || villager.age % 10 == 0) {
					villager.getNavigation().startMovingTo(targetPos.getX(), targetPos.getY(), targetPos.getZ(), 0.5D);
				}
				chestCooldown = 5;
				return true;
			}

			// Vừa tới nơi -> Đóng băng di chuyển và mở rương
			villager.getBrain().forget(MemoryModuleType.WALK_TARGET);
			villager.getNavigation().stop();
			villager.getLookControl().lookAt(targetPos.toCenterPos());
			villager.setYaw(villager.getHeadYaw());

			world.addSyncedBlockEvent(targetPos, Blocks.TRAPPED_CHEST, 1, 1);
			world.playSound(null, targetPos, SoundEvents.BLOCK_CHEST_OPEN, SoundCategory.BLOCKS, 0.5F, 1.0F);
			chestInteractTimer = 30;
			chestForceCloseTimer = 30;
			openedChestPos = targetPos;
			return true;
		}

		// BƯỚC 2: RƯƠNG ĐÃ MỞ
		if (openedChestPos != null && world.getBlockEntity(openedChestPos) instanceof ChestBlockEntity chest) {
			if (chestInteractTimer == 15) {
				extractItemsFromChest(villager, chest, neededItems);
			}
		}

		// BƯỚC 3: KẾT THÚC
		if (chestInteractTimer == 1) {
			if (openedChestPos != null) {
				world.addSyncedBlockEvent(openedChestPos, Blocks.TRAPPED_CHEST, 1, 0);
				world.playSound(null, openedChestPos, SoundEvents.BLOCK_CHEST_CLOSE, SoundCategory.BLOCKS, 0.5F, 1.0F);
				openedChestPos = null;
			}
			chestCooldown = 40;
		}

		chestInteractTimer--;
		return true;
	}
	// --- HÀM KIỂM TRA VÀ LÊN CẤP ---
	private void checkAndLevelUpKnight(VillagerEntity villager, ServerWorld world) {
		int currentLevel = villager.getVillagerData().getLevel();
		int newLevel = currentLevel;

		if (knightDamageDealt >= 3000.0F) newLevel = 5;
		else if (knightDamageDealt >= 2000.0F) newLevel = 4;
		else if (knightDamageDealt >= 700.0F) newLevel = 3;
		else if (knightDamageDealt >= 250.0F) newLevel = 2;

		if (newLevel > currentLevel && newLevel <= 5) {
			villager.setVillagerData(villager.getVillagerData().withLevel(newLevel));
			world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, villager.getX(), villager.getY() + 2.0D, villager.getZ(), 15, 0.5, 0.5, 0.5, 0.0);
			world.playSound(null, villager.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.NEUTRAL, 0.8F, 1.0F);
			villagermod.manager.VillagerDialogueController.onKnightLevelUp(villager);

			// Cập nhật lại giáp cho chiến mã khi hiệp sĩ thăng cấp
			if (this.knightHorseId != null) {
				net.minecraft.entity.Entity entity = world.getEntity(this.knightHorseId);
				if (entity instanceof net.minecraft.entity.passive.HorseEntity horse && horse.getCommandTags().contains("knight_owned")) {
					equipKnightHorseGear(villager, horse);
				}
			}
		}
	}

	// --- HÀM TRANG BỊ VŨ KHÍ & GIÁP THEO CẤP ĐỘ ---
	// =========================================================================
	// HÀM TRANG BỊ VŨ KHÍ & GIÁP THEO CẤP ĐỘ
	// WEAPON & ARMOR EQUIP METHOD BASED ON LEVEL
	// =========================================================================
	private void equipKnightGear(VillagerEntity villager, ServerWorld world) {
		// ĐÃ SỬA: Nếu tay đang cầm Kiếm Sắt rồi nghĩa là đã mặc giáp xong, DỪNG NGAY LẬP TỨC để tránh spam packet.
		if (!villager.getMainHandStack().isEmpty() && villager.getMainHandStack().isOf(villagermod.item.ModItems.LANCE)) {
			return;
		}

		int level = villager.getVillagerData().getLevel();

		Item helmet = Items.LEATHER_HELMET;
		Item chestplate = Items.LEATHER_CHESTPLATE;
		ItemStack weapon = new ItemStack(villagermod.item.ModItems.LANCE);

		if (level == 2 || level == 3) {
			helmet = Items.CHAINMAIL_HELMET;
			chestplate = Items.CHAINMAIL_CHESTPLATE;
		} else if (level >= 4) {
			helmet = Items.IRON_HELMET;
			chestplate = Items.IRON_CHESTPLATE;
		}

		if (level >= 4) {
			var enchantRegistry = world.getRegistryManager().getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
			RegistryEntry<Enchantment> fireAspect = enchantRegistry.getOrThrow(Enchantments.FIRE_ASPECT);
			int enchantLevel = (level == 5) ? 2 : 1;
			weapon.addEnchantment(fireAspect, enchantLevel); // Vẫn áp dụng buff lửa cho Lance
		}

		villager.equipStack(EquipmentSlot.HEAD, new ItemStack(helmet));
		villager.equipStack(EquipmentSlot.CHEST, new ItemStack(chestplate));
		villager.equipStack(EquipmentSlot.MAINHAND, weapon);
	}





	// Hàm 1: Chuyên viên quét radar (Chỉ nhìn lướt qua xem có đồ không)
	private boolean hasNeededItems(ChestBlockEntity chest, Set<Item> neededItems) {
		for (int i = 0; i < chest.size(); i++) {
			ItemStack stack = chest.getStack(i);
			if (!stack.isEmpty() && neededItems.contains(stack.getItem())) {
				return true; // Thấy 1 món đúng yêu cầu là chốt đơn luôn
			}
		}
		return false;
	}

	// Hàm 2: Kẻ móc túi (Lấy đúng 1 cọc đồ nhét vào người)
	private void extractItemsFromChest(VillagerEntity villager, ChestBlockEntity chest, Set<Item> neededItems) {
		for (int j = 0; j < chest.size(); j++) {
			ItemStack chestStack = chest.getStack(j);

			if (!chestStack.isEmpty() && neededItems.contains(chestStack.getItem())) {
				// Bốc nguyên cọc đồ ra
				ItemStack takenStack = chestStack.copy();

				// Cố nhét vào túi Dân làng. Nếu đầy, addStack tự trả lại phần thừa
				ItemStack leftover = villager.getInventory().addStack(takenStack);

				// Trả phần thừa (hoặc ô trống) lại vị trí cũ trong rương
				chest.setStack(j, leftover);

				break; // Chỉ lấy 1 cọc mỗi lần để hoạt ảnh mở rương diễn ra nhiều lần cho tự nhiên
			}
		}
	}
	private boolean isTick(int interval) {
		VillagerEntity villager = (VillagerEntity) (Object) this;
		// Sử dụng age của entity để các dân làng không quét cùng một lúc (tránh lag spike)
		return villager.age % interval == 0;
	}
	private void updateCombatTarget(VillagerEntity villager, ServerWorld world, double radius) {
		// Chỉ giảm cooldown nếu đang chờ
		if (targetSearchCooldown > 0) {
			targetSearchCooldown--;
		}

		if (currentCombatTarget != null && !currentCombatTarget.isAlive()) {
			villagermod.manager.VillagerDialogueController.onCombatVictory(villager);
		}

		// Quét lại mục tiêu nếu: Chưa có mục tiêu, mục tiêu đã chết, hoặc hết cooldown (quét mỗi giây 1 lần)
		if (currentCombatTarget == null || !currentCombatTarget.isAlive() || targetSearchCooldown <= 0) {
			List<HostileEntity> targets = world.getEntitiesByClass(HostileEntity.class, villager.getBoundingBox().expand(radius),
					mob -> mob.isAlive() && !(mob instanceof CreeperEntity) && villager.canSee(mob));

			if (!targets.isEmpty()) {
				// Ưu tiên mục tiêu gần nhất
				currentCombatTarget = targets.stream()
						.min(java.util.Comparator.comparingDouble(villager::squaredDistanceTo))
						.orElse(targets.get(0));
			} else {
				currentCombatTarget = null;
			}

			targetSearchCooldown = 20; // 20 tick = 1 giây mới cho phép quét vùng (Scan Box) lại
		}
	}
	private void handleCombatLogic(VillagerEntity villager, ServerWorld world, String profId) {
		if (profId.equals("minecraft:fletcher")) performFletcherCombat(villager, world);
		else if (profId.equals("minecraft:cleric")) performClericCombat(villager, world);
		else if (profId.equals("villagervjp:knight")) performKnightCombat(villager, world);
		else if (profId.equals("minecraft:librarian")) performLibrarianCombat(villager, world);
	}
	private void handleCivilianLogic(VillagerEntity villager, ServerWorld world, String profId, VillagerProfession profession) {
		// --- BẢN VÁ LỖI CẤT ĐỒ ---
		// KHOÁ CỨNG AI: Nếu đang mở rương, không cho phép chuyển sang việc khác!
		if (chestInteractTimer > 0) {
			if (farmTaskType == 6 || shepherdTaskState == 4 || animalTaskState == 3) {
				// Đang lấy đồ (Rút lúa/hạt giống) -> Trả quyền cho các hàm Duties bên dưới tự xử lý
			} else {
				// Đang cất đồ (Loot) -> Bắt buộc chạy tiếp tiến trình cất đồ và BỎ QUA mọi việc khác
				storeItemsInNearestChest(villager, world, profession);
				return;
			}
		}

		boolean isBusy = false;

		if (profId.equals("minecraft:farmer")) {
			isBusy = performFarmerDuties(villager, world);
		} else if (profId.equals("minecraft:shepherd")) {
			isBusy = performShepherdDuties(villager, world);
		} else if (profId.equals("minecraft:butcher")) {
			isBusy = performButcherDuties(villager, world);
		} else if (profId.equals("minecraft:leatherworker")) {
			isBusy = performLeatherWorkerDuties(villager, world);
		} else if (profId.equals("minecraft:armorer")) {
			isBusy = performArmorerDuties(villager, world);
		} else if (profId.equals("minecraft:fisherman")) {
			isBusy = performFishermanDuties(villager, world);
		}

		// Nếu Rảnh rỗi và Không bị delay rương -> Đi cất đồ
		if (!isBusy && !profId.equals("villagervjp:knight") && chestCooldown <= 0) {
			storeItemsInNearestChest(villager, world, profession);
		}
	}

	private void tickCooldowns() {
		if (actionCooldown > 0) actionCooldown--;
		if (farmerCooldown > 0) farmerCooldown--;
		if (fletcherAttackCooldown > 0) fletcherAttackCooldown--;
		if (weaponsmithAttackCooldown > 0) weaponsmithAttackCooldown--;
		if (clericAttackCooldown > 0) clericAttackCooldown--;
		if (knightAttackCooldown > 0) knightAttackCooldown--;
		if (knightDismountTimer > 0) knightDismountTimer--;
		if (chestCooldown > 0) chestCooldown--;
		if (librarianAttackCooldown > 0) librarianAttackCooldown--;

	}
    private void handleChestLogic(VillagerEntity villager, ServerWorld world, VillagerProfession profession) {
        // --- HẸN GIỜ ĐÓNG NẮP RƯƠNG (Logic Fail-safe) ---
        if (chestForceCloseTimer > 0) {
            chestForceCloseTimer--;
            if (chestForceCloseTimer == 0 && openedChestPos != null) {
                BlockState state = world.getBlockState(openedChestPos);
                if (state.getBlock() instanceof net.minecraft.block.ChestBlock) {
                    world.addSyncedBlockEvent(openedChestPos, state.getBlock(), 1, 0);
                    world.playSound(null, openedChestPos, net.minecraft.sound.SoundEvents.BLOCK_CHEST_CLOSE, net.minecraft.sound.SoundCategory.BLOCKS, 0.5F, world.random.nextFloat() * 0.1F + 0.9F);
                }
                openedChestPos = null;
            }
        }
        // ĐÃ XÓA ĐOẠN "if (chestInteractTimer > 0) storeItemsInNearestChest..." Ở ĐÂY.
        // TUYỆT ĐỐI KHÔNG ĐỂ NÓ CAN THIỆP VÀO RƯƠNG NỮA!
    }
	// =========================================================================
	// HỆ THỐNG CHIẾN ĐẤU CỦA HỌC GIẢ (THỦ THƯ - LIBRARIAN)
	// =========================================================================
	private void performLibrarianCombat(VillagerEntity villager, ServerWorld world) {
		if (villager.getHealth() <= villager.getMaxHealth() * 0.5F) {
			if (!villager.getMainHandStack().isEmpty()) villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			return;
		}

		updateCombatTarget(villager, world, 20.0D);

		if (currentCombatTarget != null) {
            net.minecraft.entity.LivingEntity target = currentCombatTarget;

			if (isTick(20)) {
				villager.getBrain().forget(MemoryModuleType.NEAREST_HOSTILE);
				villager.getBrain().forget(MemoryModuleType.AVOID_TARGET);
				villager.getBrain().forget(MemoryModuleType.WALK_TARGET);
			}

			villager.getLookControl().lookAt(target, 100.0F, 100.0F);
			villager.setYaw(villager.getHeadYaw());
			villager.setBodyYaw(villager.getHeadYaw());

			if (!villager.getMainHandStack().isOf(Items.ENCHANTED_BOOK)) {
				villager.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.ENCHANTED_BOOK));
			}

			double distSq = villager.squaredDistanceTo(target);

			// DI CHUYỂN KITING (THẢ DIỀU 10 - 15 BLOCK)
			if (distSq > 225.0D) {
				if (villager.getNavigation().isIdle() || isTick(10)) villager.getNavigation().startMovingTo(target, 0.5D);
			} else if (distSq < 100.0D) {
				double dX = villager.getX() - target.getX();
				double dZ = villager.getZ() - target.getZ();
				if (villager.getNavigation().isIdle() || isTick(10)) {
					villager.getNavigation().startMovingTo(villager.getX() + dX * 2, villager.getY(), villager.getZ() + dZ * 2, 0.65D);
				}
			} else {
				villager.getNavigation().stop();
			}

			// =========================================================================
			// 4. THI TRIỂN PHÉP THUẬT (HỆ THỐNG AUTO-DOWNGRADE THÔNG MINH)
			// =========================================================================
			if (librarianAttackCooldown <= 0) {
				villager.swingHand(net.minecraft.util.Hand.MAIN_HAND);
				int level = villager.getVillagerData().getLevel();

				// Biến lưu trữ loại đòn đánh sẽ tung ra (Khởi đầu bằng level thực của Học giả)
				int attackType = level;

				double dX = target.getX() - villager.getX();
				double dY = target.getBodyY(0.5D) - villager.getEyeY();
				double dZ = target.getZ() - villager.getZ();

				// [LOGIC XỬ LÝ MÔI TRƯỜNG & ĐỒNG ĐỘI]
				// 1. Tránh ngộ sát: Nếu định dùng Sét (Lv5) mà có phe ta ở gần -> Giảm xuống dùng Cầu lửa (Lv4)
				if (attackType >= 5) {
					boolean hasAlliesNearby = !world.getEntitiesByClass(
							net.minecraft.entity.LivingEntity.class,
							target.getBoundingBox().expand(4.0D),
							e -> e instanceof net.minecraft.entity.passive.VillagerEntity || e instanceof net.minecraft.entity.passive.IronGolemEntity
					).isEmpty();
					if (hasAlliesNearby) attackType = 4;
				}

				// 2. Tránh kẹt trần nhà: Nếu định dùng skill từ trên trời (Lv4, Lv5) nhưng quái ở trong nhà/hang động
				if (attackType >= 4) {
					// isSkyVisible = Có nhìn thấy bầu trời không? (Không có block chắn trên đầu)
					boolean hasCeiling = !world.isSkyVisible(target.getBlockPos());
					// Nếu có trần nhà cản trở -> Ép dùng tia Laser ngang (Lv 3)
					if (hasCeiling) attackType = 3;
				}

				// -------------------------------------------------------------------------
				// THỰC THI ĐÒN ĐÁNH DỰA TRÊN attackType ĐÃ ĐƯỢC CHỌN LỌC
				// -------------------------------------------------------------------------

				// ================== SKILL LEVEL 5: GỌI SÉT AoE ==================
				if (attackType == 5) {
					net.minecraft.entity.LightningEntity lightning = net.minecraft.entity.EntityType.LIGHTNING_BOLT.create(world);
					if (lightning != null) {
						lightning.refreshPositionAfterTeleport(target.getX(), target.getY(), target.getZ());
						lightning.setCosmetic(true);
						world.spawnEntity(lightning);

						java.util.List<net.minecraft.entity.LivingEntity> aoeTargets = world.getEntitiesByClass(
								net.minecraft.entity.LivingEntity.class,
								target.getBoundingBox().expand(2.0D),
								e -> e.isAlive() && !(e instanceof net.minecraft.entity.passive.VillagerEntity) && !(e instanceof net.minecraft.entity.passive.IronGolemEntity)
						);

						for (net.minecraft.entity.LivingEntity aoeTarget : aoeTargets) {
							if (aoeTarget.squaredDistanceTo(target) <= 4.0D) {
								aoeTarget.damage(world.getDamageSources().lightningBolt(), 10.0F);
								aoeTarget.setOnFireFor(5.0F);
							}
						}
					}
					librarianAttackCooldown = 80;
				}

				// ================== SKILL LEVEL 4: THIÊN THẠCH TRUY KÍCH (ĐƠN MỤC TIÊU) ==================
				else if (attackType == 4) {
					// 1. Sinh đạn ở trên cao, ngay phía trên đầu Học giả (tạo quỹ đạo chéo từ trên xuống)
					double startX = villager.getX();
					double startY = villager.getY() + 13.0D; // Cao hơn đầu 13 block
					double startZ = villager.getZ();

					// Hướng bay ban đầu: Từ điểm sinh đạn chĩa thẳng xuống quái vật
					net.minecraft.util.math.Vec3d direction = new net.minecraft.util.math.Vec3d(
							target.getX() - startX,
							target.getBodyY(0.5D) - startY,
							target.getZ() - startZ
					).normalize();

					net.minecraft.entity.projectile.SmallFireballEntity fireball = new net.minecraft.entity.projectile.SmallFireballEntity(world, villager, direction) {

						// [HÀM BẺ LÁI HOMING GIỮ NGUYÊN TỪ CODE CỦA BẠN]
						@Override
						public void tick() {
							super.tick();
							if (target != null && target.isAlive() && !this.getWorld().isClient) {
								net.minecraft.util.math.Vec3d currentVel = this.getVelocity();
								net.minecraft.util.math.Vec3d desiredDir = new net.minecraft.util.math.Vec3d(
										target.getX() - this.getX(),
										target.getBodyY(0.5D) - this.getY(),
										target.getZ() - this.getZ()
								).normalize();

								double speed = currentVel.length();
								if (speed < 0.1) speed = 1.0D; // Đảm bảo đạn bay nhanh

								net.minecraft.util.math.Vec3d newVel = currentVel.normalize().multiply(0.85D)
										.add(desiredDir.multiply(0.15D))
										.normalize().multiply(speed);

								this.setVelocity(newVel);
							}
						}

						// [CHẠM ĐẤT]: Bốc hơi và xả khói bụi, không gây cháy
						@Override
						protected void onBlockHit(net.minecraft.util.hit.BlockHitResult blockHitResult) {
							if (!this.getWorld().isClient) {
								if (this.getWorld() instanceof ServerWorld serverWorld) {
									serverWorld.spawnParticles(net.minecraft.particle.ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY(), this.getZ(), 15, 0.2, 0.2, 0.2, 0.05);
									serverWorld.spawnParticles(net.minecraft.particle.ParticleTypes.LAVA, this.getX(), this.getY(), this.getZ(), 10, 0.2, 0.2, 0.2, 0.0);
								}
								this.discard();
							}
						}

						// [CHẠM QUÁI VẬT]: Gây sát thương ĐƠN MỤC TIÊU (Không nổ AoE)
						@Override
						protected void onEntityHit(net.minecraft.util.hit.EntityHitResult entityHitResult) {
							if (!this.getWorld().isClient) {
								net.minecraft.entity.Entity hitEntity = entityHitResult.getEntity();

								// Kiểm tra để tránh đập trúng Dân làng khác bay ngang qua
								if (!(hitEntity instanceof net.minecraft.entity.passive.VillagerEntity) &&
										!(hitEntity instanceof net.minecraft.entity.passive.IronGolemEntity)) {

									// Trừ 8 máu và tính công giết cho Học giả
									hitEntity.damage(this.getWorld().getDamageSources().mobAttack(villager), 8.0F);
									hitEntity.setOnFireFor(3.0F); // Cháy 3 giây
								}

								// Bung hạt dung nham vào mặt kẻ bị đập trúng
								if (this.getWorld() instanceof ServerWorld serverWorld) {
									serverWorld.spawnParticles(net.minecraft.particle.ParticleTypes.LAVA, this.getX(), this.getY(), this.getZ(), 10, 0.2, 0.2, 0.2, 0.0);
								}

								this.discard(); // Biến mất sau khi đập trúng 1 mục tiêu
							}
						}
					};

					fireball.setPosition(startX, startY, startZ);
					world.spawnEntity(fireball);

					world.playSound(null, villager.getBlockPos(), net.minecraft.sound.SoundEvents.ITEM_FIRECHARGE_USE, net.minecraft.sound.SoundCategory.NEUTRAL, 1.5F, 0.8F);

					librarianAttackCooldown = 70;
				}

				// ================== SKILL LEVEL 3: QUẢ CẦU NĂNG LƯỢNG NHỎ (ENERGY ORB) ==================
				else if (attackType == 3) {
					net.minecraft.entity.projectile.thrown.SnowballEntity energyOrb = new net.minecraft.entity.projectile.thrown.SnowballEntity(world, villager) {

						// [HIỆU ỨNG ĐƯỜNG BAY]: Vừa bay vừa rải hạt ma thuật đuôi sao chổi
						@Override
						public void tick() {
							super.tick();
							if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld serverWorld) {
								// Phun lửa linh hồn (xanh dương) và bụi sáng trắng dọc đường đi
								serverWorld.spawnParticles(net.minecraft.particle.ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY(), this.getZ(), 2, 0.05, 0.05, 0.05, 0.0);
								serverWorld.spawnParticles(net.minecraft.particle.ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
							}
						}

						// [CHẠM QUÁI VẬT]: Gây 3 sát thương và xẹt điện
						@Override
						protected void onEntityHit(net.minecraft.util.hit.EntityHitResult entityHitResult) {
							if (!this.getWorld().isClient) {
								net.minecraft.entity.Entity hitEntity = entityHitResult.getEntity();

								// Vẫn giữ cơ chế "Miễn nhiễm nội chiến"
								if (!(hitEntity instanceof net.minecraft.entity.passive.VillagerEntity) &&
										!(hitEntity instanceof net.minecraft.entity.passive.IronGolemEntity)) {

									// Trừ thẳng 3.0 máu và tính điểm kinh nghiệm cho Học giả
									hitEntity.damage(this.getWorld().getDamageSources().mobAttack(villager), 2.0F);
								}

								// Bắn tung tóe hạt tia lửa điện khi đập trúng đích
								if (this.getWorld() instanceof ServerWorld serverWorld) {
									serverWorld.spawnParticles(net.minecraft.particle.ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(), this.getZ(), 5, 0.2, 0.2, 0.2, 0.1);
								}
								this.discard(); // Biến mất sau khi trúng
							}
						}

						// [CHẠM TƯỜNG/ĐẤT]: Nổ xẹt điện và biến mất
						@Override
						protected void onBlockHit(net.minecraft.util.hit.BlockHitResult blockHitResult) {
							if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld serverWorld) {
								serverWorld.spawnParticles(net.minecraft.particle.ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(), this.getZ(), 5, 0.2, 0.2, 0.2, 0.1);
								this.discard();
							}
						}
					};

					// 1. [NGỤY TRANG]: Đổi ngoại hình viên đạn thành "Trái Tim Của Biển" lấp lánh
					energyOrb.setItem(new ItemStack(net.minecraft.item.Items.HEART_OF_THE_SEA));

					// 2. Bắn đi với TỐC ĐỘ CỰC CAO (2.5F) để đạn bay thẳng tắp như súng, triệt tiêu trọng lực rơi xuống đất
					// Độ lệch chuẩn = 0.0F (Bắn chính xác tuyệt đối không trượt phát nào)
					energyOrb.setVelocity(dX, dY + Math.sqrt(dX * dX + dZ * dZ) * 0.05D, dZ, 2F, 1.2F);
					world.spawnEntity(energyOrb);

					// 3. Âm thanh vung gậy phép thanh thoát của Evoker
					world.playSound(null, villager.getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_EVOKER_CAST_SPELL, net.minecraft.sound.SoundCategory.NEUTRAL, 1.0F, 1.5F);

					librarianAttackCooldown = 40; // Hồi chiêu 1.5 giây
				}

				// ================== SKILL LEVEL 1 & 2: CẦU TUYẾT LÀM CHẬM ==================
				else {
					net.minecraft.entity.projectile.thrown.SnowballEntity magicSnowball = new net.minecraft.entity.projectile.thrown.SnowballEntity(world, villager) {
						@Override
						protected void onEntityHit(net.minecraft.util.hit.EntityHitResult entityHitResult) {
							super.onEntityHit(entityHitResult);
							if (entityHitResult.getEntity() instanceof net.minecraft.entity.LivingEntity hitTarget) {
								hitTarget.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
										net.minecraft.entity.effect.StatusEffects.SLOWNESS, 60, 0
								));
							}
						}
					};
					magicSnowball.setItem(new ItemStack(Items.SNOWBALL));
					magicSnowball.setVelocity(dX, dY + Math.sqrt(dX * dX + dZ * dZ) * 0.2D, dZ, 1.6F, 1.0F);
					world.spawnEntity(magicSnowball);
					world.playSound(null, villager.getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_SNOWBALL_THROW, net.minecraft.sound.SoundCategory.NEUTRAL, 1.0F, 1.0F);
					librarianAttackCooldown = 25;
				}

				if (attackType >= 4) {
					villagermod.manager.VillagerDialogueController.onCombatAttack(villager, "librarian_ultimate", 160, 0.65F);
				} else {
					villagermod.manager.VillagerDialogueController.onCombatAttack(villager, "librarian_attack", 180, 0.35F);
				}

				// Tác động của thiên phú lên tốc độ niệm phép của Học giả
				if (hasTalent(villager, "genius")) {
					librarianAttackCooldown = (int)(librarianAttackCooldown * 0.80F); // Thiên tài: Niệm phép nhanh hơn 20%
				} else if (hasTalent(villager, "intelligent")) {
					librarianAttackCooldown = (int)(librarianAttackCooldown * 0.90F); // Thông thái: Niệm phép nhanh hơn 10%
				} else if (hasTalent(villager, "dull")) {
					librarianAttackCooldown = (int)(librarianAttackCooldown * 1.35F); // Đần độn: Niệm phép chậm
				}
			}
		}
		else {
			// =========================================================================
			// LÚC RẢNH RỖI: CẤT SÁCH VÀ ĐI BỘ BÌNH THƯỜNG
			// =========================================================================

			// 1. Nếu đang cầm sách trên tay -> Lập tức cất đi (chuyển thành tay không)
			if (villager.getMainHandStack().isOf(Items.ENCHANTED_BOOK)) {
				villager.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			}

			// 2. Dừng ngay việc chạy hoảng loạn/truy đuổi từ lúc nãy
			villager.getNavigation().stop();

			// 3. Xóa mục tiêu di chuyển trong não để tránh đi loanh quanh vô định
			villager.getBrain().forget(MemoryModuleType.WALK_TARGET);
		}
	}
    private void consumeSpecificItem(SimpleInventory inv, Item item, int amountNeeded) {
        int leftToRemove = amountNeeded;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (stack.isOf(item)) {
                int take = Math.min(stack.getCount(), leftToRemove);
                stack.decrement(take);
                leftToRemove -= take;
                if (leftToRemove <= 0) break;
            }
        }

    }
    // =========================================================================
    // HỆ THỐNG QUẢN LÝ TÚI ĐỒ THÔNG MINH (SMART INVENTORY 2.0)
    // =========================================================================

    // 1. Luật cất đồ thông minh
	private int getAmountToStore(VillagerEntity villager, ItemStack stack, VillagerProfession profession) {
		if (stack.isEmpty()) return 0;

		// ĐÃ SỬA: Giữ lại hạt giống/cà rốt/khoai tây làm vốn cho chu kỳ sau
		if (profession == VillagerProfession.FARMER) {
			if (stack.isOf(Items.WHEAT_SEEDS) || stack.isOf(Items.CARROT) || stack.isOf(Items.POTATO) || stack.isOf(Items.BEETROOT_SEEDS)) {
				return Math.max(0, stack.getCount() - 16); // Chỉ cất vào rương số lượng dư ra trên 16
			}
		} else if (profession == VillagerProfession.SHEPHERD || profession == VillagerProfession.LEATHERWORKER || profession == VillagerProfession.BUTCHER) {
			if (stack.isOf(Items.WHEAT) || stack.isOf(Items.CARROT) || stack.isOf(Items.DANDELION)) {
				return Math.max(0, stack.getCount() - 16);
			}
		}

		return stack.getCount(); // Cất toàn bộ nếu là thành phẩm thu hoạch
	}

    // 2. Chuyên viên Radar (Kiểm tra xem túi có rác cần đổ không)
    private boolean hasStorableItems(VillagerEntity villager, SimpleInventory inv, VillagerProfession profession) {
        for (int i = 0; i < inv.size(); i++) {
            if (getAmountToStore(villager, inv.getStack(i), profession) > 0) return true;
        }
        return false;
    }

    // 3. Chuyên viên bốc xếp (Trút đồ từ túi vào rương)
    private void transferItemsToChest(VillagerEntity villager, SimpleInventory inv, ChestBlockEntity chest, VillagerProfession profession) {
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stackToMove = inv.getStack(i);
            int amountToStore = getAmountToStore(villager, stackToMove, profession);

            if (amountToStore <= 0) continue;

            for (int j = 0; j < chest.size(); j++) {
                ItemStack chestStack = chest.getStack(j);

                if (chestStack.isEmpty()) {
                    ItemStack storingStack = stackToMove.copy();
                    storingStack.setCount(amountToStore);
                    chest.setStack(j, storingStack);
                    stackToMove.decrement(amountToStore);
                    break;
                } else if (chestStack.isOf(stackToMove.getItem()) && chestStack.getCount() < chestStack.getMaxCount()) {
                    int space = chestStack.getMaxCount() - chestStack.getCount();
                    int transfer = Math.min(amountToStore, space);

                    chestStack.increment(transfer);
                    stackToMove.decrement(transfer);
                    amountToStore -= transfer;

                    if (amountToStore <= 0) break;
                }
            }
        }
    }

	private boolean storeItemsInNearestChest(VillagerEntity villager, ServerWorld world, VillagerProfession profession) {
		if (chestCooldown > 0 && chestInteractTimer == 0) return false;

		SimpleInventory inv = villager.getInventory();
		if (!hasStorableItems(villager, inv, profession)) return false;

		// BƯỚC 1: TÌM RƯƠNG VÀ ĐI TỚI (Chỉ làm khi chưa bắt đầu mở rương)
		if (chestInteractTimer == 0) {
			Optional<BlockPos> chestOpt = BlockPos.findClosest(villager.getBlockPos(), 24, 3, pos -> world.getBlockState(pos).isOf(Blocks.TRAPPED_CHEST));
			if (chestOpt.isEmpty()) return false;

			BlockPos targetPos = chestOpt.get();
			if (!(world.getBlockEntity(targetPos) instanceof ChestBlockEntity)) return false;

			if (villager.squaredDistanceTo(targetPos.toCenterPos()) >= 3.0D) {
				villager.getBrain().forget(MemoryModuleType.WALK_TARGET);
				if (villager.getNavigation().isIdle() || villager.age % 10 == 0) {
					villager.getNavigation().startMovingTo(targetPos.getX(), targetPos.getY(), targetPos.getZ(), 0.5D);
				}
				chestCooldown = 5;
				return true;
			}

			// Vừa tới nơi -> Đóng băng di chuyển và Gài bom nắp rương
			villager.getBrain().forget(MemoryModuleType.WALK_TARGET);
			villager.getNavigation().stop();
			villager.getLookControl().lookAt(targetPos.toCenterPos());
			villager.setYaw(villager.getHeadYaw());

			world.addSyncedBlockEvent(targetPos, Blocks.TRAPPED_CHEST, 1, 1);
			world.playSound(null, targetPos, SoundEvents.BLOCK_CHEST_OPEN, SoundCategory.BLOCKS, 0.5F, 1.0F);
			chestInteractTimer = 30;
			chestForceCloseTimer = 30;
			openedChestPos = targetPos;
			return true;
		}

		// BƯỚC 2: RƯƠNG ĐÃ MỞ (Đồng hồ đang chạy lùi) - Không bị ngắt quãng bởi di chuyển nữa
		if (openedChestPos != null && world.getBlockEntity(openedChestPos) instanceof ChestBlockEntity chest) {
			if (chestInteractTimer == 15) {
				transferItemsToChest(villager, inv, chest, profession);
				villagermod.manager.VillagerDialogueController.onWorkAction(villager, "chest_store", 360, 0.25F, 1);
			}
		}

		// BƯỚC 3: KẾT THÚC VÀ ĐÓNG NẮP RƯƠNG
		if (chestInteractTimer == 1) {
			if (openedChestPos != null) {
				world.addSyncedBlockEvent(openedChestPos, Blocks.TRAPPED_CHEST, 1, 0);
				world.playSound(null, openedChestPos, SoundEvents.BLOCK_CHEST_CLOSE, SoundCategory.BLOCKS, 0.5F, 1.0F);
				openedChestPos = null;
			}
			if (hasStorableItems(villager, inv, profession)) {
				chestCooldown = 300; // Vẫn còn đồ chưa trút hết -> Nghỉ ngơi 15s rồi tìm rương khác
			} else {
				chestCooldown = 40;  // Đã trút sạch -> Chờ 2s
			}
		}

		chestInteractTimer--;
		return true;
	}
    // =====================================================================
    // BẮT SÓNG ĐỂ KÍCH HOẠT ĐỒNG HỒ VUNG TAY ĐỘC LẬP
    // =====================================================================
    @Inject(method = "handleStatus", at = @At("HEAD"))
    private void onCustomSwingStatus(byte status, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (status == 6 && this.getWorld().isClient) {
            VillagerEntity villager = (VillagerEntity)(Object)this;
            // Trỏ về class Manager mới tạo
            VillagerSwingManager.TIMERS.put(villager, 10);
        }
    }

    // =====================================================================
    // TRỪ DẦN ĐỒNG HỒ MỖI TICK (CHỈ CHẠY TRÊN CLIENT)
    // =====================================================================
    @Inject(method = "tick", at = @At("TAIL"))
    private void onCustomSwingTick(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (this.getWorld().isClient) {
            VillagerEntity villager = (VillagerEntity)(Object)this;
            Integer timer = VillagerSwingManager.TIMERS.get(villager);

            if (timer != null && timer > 0) {
                VillagerSwingManager.TIMERS.put(villager, timer - 1);
            }
        }
    }
	@Inject(method = "canGather", at = @At("HEAD"), cancellable = true)
	private void onCanGatherLoot(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		// Kiểm tra xem vật phẩm dưới đất có nằm trong danh sách chiến lợi phẩm không
		if (NEW_ALLOWED_ITEMS.contains(stack.getItem())) {
			// Cho phép Dân làng nhặt đồ bỏ vào túi (Inventory)
			cir.setReturnValue(true);
		}
	}
		    }
