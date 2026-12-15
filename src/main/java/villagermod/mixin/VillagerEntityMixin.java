package villagermod.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagermod.access.VillagerTalentAccessor;
import villagermod.manager.VillagerSwingManager;

@Mixin(VillagerEntity.class)
public abstract class VillagerEntityMixin extends MerchantEntity implements VillagerTalentAccessor, villagermod.access.VillagerDataAccessor {
    public VillagerEntityMixin(EntityType<? extends MerchantEntity> entityType, World world) {
        super(entityType, world);
    }
    @Shadow
    private void prepareOffersFor(PlayerEntity player) {
        throw new UnsupportedOperationException();
    }
    @Unique
    private java.util.List<String> vjpTalents = null;

    @Unique
    private boolean receivedLv3Bonus = false;

    // [TÍCH HỢP HOẠT ẢNH]: Bộ đếm nhịp vung tay 10 ticks độc quyền
    @Unique
    private int customSwingTimer = 0;

    @Override
    public java.util.List<String> getVjpTalents() {
        initTalentsIfNeeded((VillagerEntity)(Object)this);
        return this.vjpTalents;
    }



    @Unique
    private void initTalentsIfNeeded(VillagerEntity villager) {
        if (this.vjpTalents != null) return;

        this.vjpTalents = new java.util.ArrayList<>();
        double roll = villager.getRandom().nextDouble();
        // 100% dân làng đều có ít nhất 1 thiên phú, 35% có 2 thiên phú
        int talentCount = (roll < 0.35) ? 2 : 1;

        java.util.List<String> pool = new java.util.ArrayList<>(java.util.Arrays.asList(
                "robust", "dexterous", "intelligent", "hard_working",
                "stingy", "generosity", "swift", "bravery", "feckless", "dull", "genius"
        ));
        for (int i = 0; i < talentCount; i++) {
            int idx = villager.getRandom().nextInt(pool.size());
            this.vjpTalents.add(pool.remove(idx));
        }

        applyTalentStats(villager);
    }

    /**
     * NÂNG CẤP TOÀN DIỆN THUỘC TÍNH THIÊN PHÚ
     */
    @Unique
    private void applyTalentStats(VillagerEntity villager) {
        if (this.vjpTalents == null) return;

        double healthModifier = 0.0D;
        double armorModifier = 0.0D;
        double knockbackRes = 0.0D;
        double speedBase = 0.5D;

        // 1. Máu & Chống chịu
        if (this.vjpTalents.contains("robust")) {
            healthModifier += 4.0D;  // +4 HP (2 tim)
            armorModifier += 2.0D;   // +2 Giáp tự nhiên
            knockbackRes += 0.15D;   // Kháng hất văng vừa phải
        }
        if (this.vjpTalents.contains("bravery")) {
            healthModifier += 4.0D;  // +4 HP (2 tim)
            armorModifier += 1.0D;   // +1 Giáp
            knockbackRes += 0.10D;   // Kháng hất văng
        }
        if (this.vjpTalents.contains("hard_working")) {
            healthModifier += 2.0D;  // +2 HP (dẻo dai)
        }
        if (this.vjpTalents.contains("feckless")) {
            healthModifier -= 6.0D;  // -6 HP (yếu ớt)
            knockbackRes -= 0.2D;
        }

        // 2. Tốc độ di chuyển
        if (this.vjpTalents.contains("swift")) {
            speedBase = 0.58D; // Nhanh nhẹn tự nhiên (+16%)
        } else if (this.vjpTalents.contains("dexterous")) {
            speedBase = 0.54D; // Hoạt bát (+8%)
        }

        // Áp dụng thuộc tính
        var maxHealthAttr = villager.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH);
        if (maxHealthAttr != null) {
            maxHealthAttr.setBaseValue(Math.max(8.0D, 20.0D + healthModifier));
        }

        var speedAttr = villager.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(speedBase);
        }

        var armorAttr = villager.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ARMOR);
        if (armorAttr != null) {
            armorAttr.setBaseValue(armorModifier);
        }

        var knockbackAttr = villager.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE);
        if (knockbackAttr != null) {
            knockbackAttr.setBaseValue(Math.max(0.0D, knockbackRes));
        }

        if (villager.getHealth() > villager.getMaxHealth() || villager.getHealth() <= 0.0F) {
            villager.setHealth(villager.getMaxHealth());
        }
    }

    /**
     * Thăng cấp Level 3: Nhận thêm 1 Thiên phú bonus ngẫu nhiên không trùng lặp
     */
    @Inject(method = "setVillagerData", at = @At("TAIL"))
    private void checkLevel3BonusTalent(net.minecraft.village.VillagerData villagerData, CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;
        initTalentsIfNeeded(villager);
        villagermod.manager.VillagerDialogueController.onSetVillagerData(villager, villagerData);

        if (villagerData.getLevel() >= 3 && !this.receivedLv3Bonus) {
            java.util.List<String> pool = new java.util.ArrayList<>(java.util.Arrays.asList(
                    "robust", "dexterous", "intelligent", "hard_working",
                    "stingy", "generosity", "swift", "bravery", "feckless", "dull", "genius"
            ));
            pool.removeAll(this.vjpTalents);

            if (!pool.isEmpty()) {
                String bonusTalent = pool.get(villager.getRandom().nextInt(pool.size()));
                this.vjpTalents.add(bonusTalent);
                this.receivedLv3Bonus = true;
                applyTalentStats(villager);

                if (villager.getWorld() instanceof net.minecraft.server.world.ServerWorld sw) {
                    sw.spawnParticles(net.minecraft.particle.ParticleTypes.HAPPY_VILLAGER, villager.getX(), villager.getEyeY(), villager.getZ(), 20, 0.4, 0.4, 0.4, 0.0);
                }
            }
        }
    }

    @Unique
    private boolean isTalentMatchingProfession(String talent, String profession) {
        String safeProfession = profession.replace("minecraft:", ""); // Cắt chuỗi an toàn
        switch (talent) {
            case "robust":
                return safeProfession.equals("armorer") || safeProfession.equals("toolsmith") || safeProfession.equals("mason") || safeProfession.equals("weaponsmith");
            case "dexterous":
                return safeProfession.equals("cartographer") || safeProfession.equals("fletcher") || safeProfession.equals("shepherd") || safeProfession.equals("leatherworker");
            case "intelligent":
                return safeProfession.equals("librarian") || safeProfession.equals("cleric") || safeProfession.equals("cartographer");
            case "hard_working":
                return safeProfession.equals("farmer") || safeProfession.equals("butcher") || safeProfession.equals("fisherman") || safeProfession.equals("shepherd") || safeProfession.equals("leatherworker");
            default:
                return false;
        }
    }

    /**
     * Lưu trữ NBT dữ liệu hệ thống
     */
    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void saveTalentsToNbt(net.minecraft.nbt.NbtCompound nbt, CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;
        initTalentsIfNeeded(villager);

        if (this.vjpTalents != null) {
            net.minecraft.nbt.NbtList list = new net.minecraft.nbt.NbtList();
            for (String talent : this.vjpTalents) {
                list.add(net.minecraft.nbt.NbtString.of(talent));
            }
            nbt.put("vjp_talents", list);
            nbt.putBoolean("received_lv3_bonus", this.receivedLv3Bonus);
        }
    }

    /**
     * Phục hồi dữ liệu từ NBT
     */
    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void loadTalentsFromNbt(net.minecraft.nbt.NbtCompound nbt, CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;
        this.receivedLv3Bonus = nbt.getBoolean("received_lv3_bonus");

        if (nbt.contains("vjp_talents", 9)) {
            this.vjpTalents = new java.util.ArrayList<>();
            net.minecraft.nbt.NbtList list = nbt.getList("vjp_talents", 8);
            for (int i = 0; i < list.size(); i++) {
                this.vjpTalents.add(list.getString(i));
            }
            applyTalentStats(villager);
        } else {
            initTalentsIfNeeded(villager);
        }
    }

    @Inject(method = "afterUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/passive/VillagerEntity;canLevelUp()Z"))
    private void applyTalentExpModifier(net.minecraft.village.TradeOffer offer, CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;
        if (this.vjpTalents == null || this.vjpTalents.isEmpty()) return;

        // [TỐI ƯU 1]: Cắt bỏ tiền tố "minecraft:" (nếu có) để đảm bảo chuỗi luôn chuẩn xác 100%
        String profession = villager.getVillagerData().getProfession().toString().replace("minecraft:", "");
        if (profession.equals("none") || profession.equals("nitwit")) return;

        int matchCount = 0;
        int mismatchCount = 0;
        float expMultiplier = 1.0F;

        // Hiệu ứng Genius/Intelligent/Dull điều chỉnh hợp lý
        if (this.vjpTalents.contains("genius")) expMultiplier += 0.30F;
        if (this.vjpTalents.contains("intelligent")) expMultiplier += 0.18F;
        if (this.vjpTalents.contains("dull")) expMultiplier -= 0.40F;

        for (String talent : this.vjpTalents) {
            if (talent.equals("robust") || talent.equals("dexterous") || talent.equals("intelligent") || talent.equals("hard_working")) {
                if (isTalentMatchingProfession(talent, profession)) {
                    matchCount++;
                } else {
                    mismatchCount++;
                }
            }
        }

        // Thiên phú đúng nghề: Giảm 20% yêu cầu XP mỗi talent
        float reqModifier = 1.0F - (matchCount * 0.20F) + (mismatchCount * 0.25F);
        if (reqModifier <= 0.1F) reqModifier = 0.1F;

        int originalExp = offer.getMerchantExperience();
        float effectiveExp = (originalExp / reqModifier) * expMultiplier;
        int finalExp = (int) effectiveExp;

        if (villager.getRandom().nextFloat() < (effectiveExp - finalExp)) {
            finalExp++;
        }

        int extraExp = finalExp - originalExp;
        if (extraExp != 0) {
            villager.setExperience(villager.getExperience() + extraExp);
        }
        PlayerEntity customer = villager.getCustomer();
        if (customer != null && !villager.getWorld().isClient()) {
            // Hào phóng: Tăng điểm thiện cảm mỗi giao dịch (+2 thay vì 1)
            int affinityBonus = this.vjpTalents.contains("generosity") ? 2 : 1;
            villagermod.manager.AffinityManager.updateAffinity(
                    villager, customer, affinityBonus, villagermod.manager.AffinityManager.ActionType.TRADE
            );

            // 2. Lấy dữ liệu và bốc câu thoại Post-trade
            if (villager instanceof villagermod.access.VillagerDataAccessor accessor) {
                int score = accessor.getAffinity(customer.getUuid());
                villagermod.data.AffinityLevel level = villagermod.manager.AffinityManager.getLevel(score);

                String postTradeText = villagermod.manager.DialogueManager.getDialogue("post_trade", level, accessor.getPersonality());
                villagermod.manager.TextDisplayManager.showFloatingText(villager, postTradeText, 60, 3);
            }
        }
    }

    @Inject(method = "interactMob", at = @At("HEAD"), cancellable = true)
    private void forceOpenTradeUI(PlayerEntity player, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
        if (cir.isCancelled()) return;
        VillagerEntity villager = (VillagerEntity)(Object)this;

        if (player.getStackInHand(hand).isOf(net.minecraft.item.Items.VILLAGER_SPAWN_EGG)
                || !villager.isAlive() || villager.hasCustomer()) {
            return;
        }
        if (villager.isSleeping()) {
            if (!villager.getWorld().isClient() && hand == Hand.MAIN_HAND) {
                villagermod.manager.VillagerDialogueController.onPlayerRightClickSleeping(villager);
            }
            return;
        }
        if (villager.isBaby()) {
            if (!villager.getWorld().isClient() && hand == Hand.MAIN_HAND) {
                villagermod.manager.VillagerDialogueController.onPlayerRightClickBaby(villager);
            }
            return;
        }
// ==========================================================
        // [BỔ SUNG]: CHẶN GIAO DỊCH KHI BỊ GHÉT (HOSTILE)
        // ==========================================================
        int affinityScore = this.getAffinity(player.getUuid());
        // Điểm <= -50 thường là mốc HOSTILE (Kẻ thù)
        if (affinityScore <= -50) {
            if (!villager.getWorld().isClient()) {
                // Lắc đầu, hứ một cái rõ to
                villager.playSound(net.minecraft.sound.SoundEvents.ENTITY_VILLAGER_NO, 1.2F, villager.getSoundPitch());

                // Mượn luôn thoại chửi bới ở mục "greet -> hostile" để đuổi khách
                villagermod.data.AffinityLevel level = villagermod.manager.AffinityManager.getLevel(affinityScore);
                String rejectText = villagermod.manager.DialogueManager.getDialogue("greet", level, this.getPersonality());

                villagermod.manager.TextDisplayManager.showFloatingText(villager, rejectText, 60, 3);
            }

            // Ép game báo "Success" (để không vung tay đánh nhầm) nhưng thực chất là chặn không mở UI
            cir.setReturnValue(ActionResult.success(villager.getWorld().isClient));
            return;
        }
        if (hand == Hand.MAIN_HAND) {
            player.incrementStat(net.minecraft.stat.Stats.TALKED_TO_VILLAGER);
        }

        if (!villager.getWorld().isClient) {
            initTalentsIfNeeded(villager);

            if (villager.getOffers().isEmpty()) {
                if (this.vjpTalents != null && !this.vjpTalents.isEmpty()) {
                    net.minecraft.text.MutableText talentMsg = net.minecraft.text.Text.empty();
                    for (String talent : this.vjpTalents) {
                        talentMsg.append(net.minecraft.text.Text.literal(getTalentIcon(talent) + " "));
                    }
                    player.sendMessage(talentMsg, true);
                } else {
                    player.sendMessage(net.minecraft.text.Text.literal("None"), true);
                }
                if (hand == Hand.MAIN_HAND) {
                    villagermod.manager.VillagerDialogueController.onPlayerRightClickNoOffers(villager);
                }
                villager.playSound(net.minecraft.sound.SoundEvents.ENTITY_VILLAGER_NO, 1.0F, villager.getSoundPitch());
            }
            else {
                if (hand == Hand.MAIN_HAND) {
                    villagermod.manager.VillagerDialogueController.onPlayerOpenTrade(villager, player);
                }
                // Đã sửa thành this.prepareOffersFor để gọi hàm thông qua @Shadow
                this.prepareOffersFor(player);

                villager.setCustomer(player);
                net.minecraft.text.Text displayName = villager.getDisplayName();

                if (this.vjpTalents != null && !this.vjpTalents.isEmpty()) {
                    StringBuilder rawIcons = new StringBuilder();
                    for (String talent : this.vjpTalents) {
                        rawIcons.append(getTalentIcon(talent));
                    }
                    displayName = net.minecraft.text.Text.empty()
                            .append(displayName)
                            .append(net.minecraft.text.Text.literal(rawIcons.toString()));

                    // ==========================================================
                    // [NÂNG CẤP]: TÍNH GIÁ ĐỘNG TỔNG HỢP (THIÊN PHÚ + THÁI ĐỘ)
                    // ==========================================================
                    boolean isStingy = this.vjpTalents.contains("stingy");
                    boolean isGenerous = this.vjpTalents.contains("generosity");

                    for (net.minecraft.village.TradeOffer offer : villager.getOffers()) {
                        int originalPrice = offer.getOriginalFirstBuyItem().getCount();
                        float priceMultiplier = 0.0F;

                        // 1. Tác động giá từ Thiên phú (Cân bằng vừa phải)
                        if (isStingy && !isGenerous) {
                            priceMultiplier += 0.40F; // Keo kiệt: Tăng giá 40% (debuff giữ nguyên)
                        } else if (isGenerous && !isStingy) {
                            priceMultiplier -= 0.20F; // Hào phóng: Giảm giá 20%
                        }

                        // Thiên tài & Thông tuệ: Giảm giá nhẹ có lợi cho người mua
                        if (this.vjpTalents.contains("genius")) priceMultiplier -= 0.10F;
                        if (this.vjpTalents.contains("intelligent")) priceMultiplier -= 0.08F;
                        // Chăm chỉ: Ưu đãi 5%
                        if (this.vjpTalents.contains("hard_working")) {
                            priceMultiplier -= 0.05F;
                        }
                        // Đần độn: Bán đắt ngây ngô
                        if (this.vjpTalents.contains("dull")) priceMultiplier += 0.15F;

                        // 2. Tính giá dựa trên affinityScore
                        priceMultiplier -= (affinityScore / 100.0F) * 0.5F;

                        // Nếu không có bất kỳ thay đổi nào thì bỏ qua vòng lặp này cho nhẹ máy
                        if (priceMultiplier == 0.0F) continue;

                        // 3. Tính lượng chênh lệch giá (modifier)
                        int modifier = (int) Math.round(originalPrice * priceMultiplier);

                        // Lấy giá trị khuyến mãi gốc của Vanilla (Hero of the Village, Chữa bệnh...)
                        int vanillaSpecialPrice = offer.getSpecialPrice();
                        int finalPrice = originalPrice + vanillaSpecialPrice + modifier;
                        int maxAllowed = offer.getOriginalFirstBuyItem().getMaxCount();

                        // 4. Chốt chặn an toàn (Chống âm giá hoặc vượt Max Stack)
                        if (finalPrice > maxAllowed) {
                            modifier = maxAllowed - originalPrice - vanillaSpecialPrice;
                        } else if (finalPrice < 1) {
                            modifier = 1 - originalPrice - vanillaSpecialPrice;
                        }

                        // 5. Áp dụng giá mới (Cộng dồn với Vanilla)
                        offer.setSpecialPrice(vanillaSpecialPrice + modifier);

                    }
                }

                this.sendOffers(player, displayName, villager.getVillagerData().getLevel());
            }
        }

        if (hand == Hand.MAIN_HAND) {
            this.customSwingTimer = 10;
            this.swingHand(Hand.MAIN_HAND);
        }

        cir.setReturnValue(ActionResult.success(villager.getWorld().isClient));
    }


    // =====================================================================
    // [HƯỚNG ĐI MỚI]: BẮT SÓNG ĐỂ KÍCH HOẠT ĐỒNG HỒ VUNG TAY ĐỘC LẬP
    // =====================================================================
    @Inject(method = "handleStatus", at = @At("HEAD"))
    private void onCustomSwingStatus(byte status, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (status == 6 && this.getWorld().isClient) {
            VillagerEntity villager = (VillagerEntity)(Object)this;
            // ĐÃ SỬA: Trỏ về class VillagerSwingManager và gọi biến TIMERS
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
            // ĐÃ SỬA: Lấy dữ liệu từ class VillagerSwingManager
            Integer timer = VillagerSwingManager.TIMERS.get(villager);

            if (timer != null && timer > 0) {
                // ĐÃ SỬA: Lưu lại dữ liệu đếm ngược vào class VillagerSwingManager
                VillagerSwingManager.TIMERS.put(villager, timer - 1);
            }
        }
    }
    @Unique
    private String getTalentIcon(String talent) {
        switch (talent) {
            case "bravery": return "\uE001";
            case "dexterous": return "\uE002";
            case "dull": return "\uE003";
            case "generosity": return "\uE004";
            case "feckless": return "\uE005";
            case "genius": return "\uE006";
            case "hard_working": return "\uE007";
            case "intelligent": return "\uE008";
            case "robust": return "\uE009";
            case "stingy": return "\uE00A";
            case "swift": return "\uE00B";
            case "agile": return "\uE00B"; // Xử lý dự phòng nếu code cũ vẫn gọi là "agile"
            default: return "";
        }
    }
// =====================================================================
    // [BỔ SUNG]: HỆ THỐNG TÍNH CÁCH VÀ ĐIỂM DANH TIẾNG (AFFINITY)
    // =====================================================================

    @Unique
    private villagermod.data.Personality personality;

    @Unique
    private final java.util.Map<java.util.UUID, Integer> playerAffinities = new java.util.HashMap<>();

    @Override
    public villagermod.data.Personality getPersonality() {
        if (this.personality == null) {
            VillagerEntity villager = (VillagerEntity)(Object)this;
            this.personality = villagermod.data.Personality.getRandom(villager.getRandom());
        }
        return this.personality;
    }

    @Override
    public void setPersonality(villagermod.data.Personality p) {
        this.personality = p;
    }

    @Override
    public int getAffinity(java.util.UUID playerUuid) {
        return this.playerAffinities.getOrDefault(playerUuid, 0);
    }

    @Override
    public void setAffinity(java.util.UUID playerUuid, int score) {
        this.playerAffinities.put(playerUuid, score);
    }

    @Override
    public java.util.Map<java.util.UUID, Integer> getAllAffinities() {
        return this.playerAffinities;
    }

    // LƯU GAME: Ghi dữ liệu Tính cách & Affinity vào NBT
    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void savePersonalityToNbt(net.minecraft.nbt.NbtCompound nbt, CallbackInfo ci) {
        // Gọi hàm getPersonality() để đảm bảo tính cách đã được khởi tạo trước khi lưu
        villagermod.data.Personality currentPersonality = this.getPersonality();
        nbt.putString("ModPersonality", currentPersonality.name());

        net.minecraft.nbt.NbtCompound affinityNbt = new net.minecraft.nbt.NbtCompound();
        for (java.util.Map.Entry<java.util.UUID, Integer> entry : this.playerAffinities.entrySet()) {
            affinityNbt.putInt(entry.getKey().toString(), entry.getValue());
        }
        nbt.put("ModAffinities", affinityNbt);
    }

    // TẢI GAME: Đọc dữ liệu Tính cách & Affinity từ NBT
    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void loadPersonalityFromNbt(net.minecraft.nbt.NbtCompound nbt, CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;

        if (nbt.contains("ModPersonality")) {
            try {
                this.personality = villagermod.data.Personality.valueOf(nbt.getString("ModPersonality"));
            } catch (IllegalArgumentException e) {
                this.personality = villagermod.data.Personality.getRandom(villager.getRandom());
            }
        } else {
            this.personality = villagermod.data.Personality.getRandom(villager.getRandom());
        }

        if (nbt.contains("ModAffinities")) {
            net.minecraft.nbt.NbtCompound affinityNbt = nbt.getCompound("ModAffinities");
            this.playerAffinities.clear();
            for (String key : affinityNbt.getKeys()) {
                try {
                    java.util.UUID uuid = java.util.UUID.fromString(key);
                    int score = affinityNbt.getInt(key);
                    this.playerAffinities.put(uuid, score);
                } catch (IllegalArgumentException ignored) {}
            }
        }
    }
    // =====================================================================
    // [BỔ SUNG CỐT LÕI]: CÁC CƠ CHẾ GIAO TIẾP (CHÀO HỎI, BÀ TÁM, LÊN CẤP)
    // =====================================================================

    @Unique private int greetCooldown = 0;
    @Unique private int gossipCooldown = 0;
    @Unique private long lastDecayDay = -1;

    // -----------------------------------------------------------------
    // 1. TỰ ĐỘNG CHÀO HỎI (KHI NGƯỜI CHƠI LIA CHUỘT VÀO - 70%)
    // -----------------------------------------------------------------
    @Inject(method = "mobTick", at = @At("TAIL"))
    private void onProximityGreet(CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;
        net.minecraft.world.World world = villager.getWorld();

        if (world.isClient()) return;
        if (villager.isSleeping()) return;
        // 1. Trừ dần thời gian hồi chiêu
        if (this.greetCooldown > 0) {
            this.greetCooldown--;
            return;
        }

        // 2. TỐI ƯU: Chỉ quét 1 giây 1 lần
        if (villager.age % 20 != 0) return;

        // 3. Quét tìm người chơi gần nhất trong bán kính 6 block
        PlayerEntity closestPlayer = world.getClosestPlayer(villager, 6.0D);

        if (closestPlayer != null && villager.canSee(closestPlayer)) {

            // [NÂNG CẤP]: Dùng Toán học Vector để tính góc nhìn của Người chơi
            net.minecraft.util.math.Vec3d playerEyePos = closestPlayer.getEyePos();
            net.minecraft.util.math.Vec3d villagerEyePos = villager.getEyePos();

            net.minecraft.util.math.Vec3d playerLookVec = closestPlayer.getRotationVec(1.0F).normalize();
            net.minecraft.util.math.Vec3d playerToVillager = villagerEyePos.subtract(playerEyePos).normalize();

            // Tích vô hướng (Dot Product) > 0.95 nghĩa là tâm ngắm (crosshair) đang lia rất sát vào Dân làng
            boolean isPlayerLookingAtMe = playerLookVec.dotProduct(playerToVillager) > 0.95;

            // 4. Nếu người chơi đang nhìn thẳng vào mặt Dân làng
            if (isPlayerLookingAtMe) {

                // 5. [ĐÃ SỬA]: 70% cơ hội sẽ chào
                if (villager.getRandom().nextFloat() < 0.7F) {

                    String greetText = "...";

                    if (villager.isBaby()) {
                        greetText = villagermod.manager.DialogueManager.getSimpleDialogue("child");
                        villager.playSound(net.minecraft.sound.SoundEvents.ENTITY_VILLAGER_AMBIENT, 1.0F, villager.getSoundPitch() + 0.5F);
                    } else {
                        int score = this.getAffinity(closestPlayer.getUuid());
                        villagermod.data.AffinityLevel level = villagermod.manager.AffinityManager.getLevel(score);
                        villagermod.data.Personality personality = this.getPersonality();

                        greetText = villagermod.manager.DialogueManager.getDialogue("greet", level, personality);

                        if (level == villagermod.data.AffinityLevel.HOSTILE) {
                            villager.playSound(net.minecraft.sound.SoundEvents.ENTITY_VILLAGER_NO, 1.0F, villager.getSoundPitch());
                        } else if (level == villagermod.data.AffinityLevel.BEST_FRIEND || level == villagermod.data.AffinityLevel.FRIENDLY) {
                            villager.playSound(net.minecraft.sound.SoundEvents.ENTITY_VILLAGER_YES, 1.0F, villager.getSoundPitch());
                        } else {
                            villager.playSound(net.minecraft.sound.SoundEvents.ENTITY_VILLAGER_AMBIENT, 1.0F, villager.getSoundPitch());
                        }
                    }

                    villagermod.manager.TextDisplayManager.showFloatingText(villager, greetText, 60);

                    // Chào xong thì im lặng 2 đến 3 phút
                    this.greetCooldown = 2400 + villager.getRandom().nextInt(1200);

                } else {
                    // Trượt 30% thì im lặng một lúc (10 giây) để tránh việc cứ lia chuột qua lại là nó xét liên tục gây giật lag
                    this.greetCooldown = 200;
                }
            }
        }
    }

    // -----------------------------------------------------------------
    // 2. CƠ CHẾ BÀ TÁM (GOSSIP) & THA THỨ THEO THỜI GIAN
    // -----------------------------------------------------------------
    @Inject(method = "mobTick", at = @At("TAIL"))
    private void onGossipAndDecay(CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;
        net.minecraft.world.World world = villager.getWorld();

        if (world.isClient()) return;
        if (villager.isSleeping()) return;
        // PHAI MỜ THÙ HẬN (TIME DECAY)
        long currentDay = world.getTimeOfDay() / 24000L;
        if (this.lastDecayDay != currentDay) {
            this.lastDecayDay = currentDay;
            for (java.util.Map.Entry<java.util.UUID, Integer> entry : this.playerAffinities.entrySet()) {
                if (entry.getValue() < 0) {
                    entry.setValue(entry.getValue() + 1);
                }
            }
        }

        // LOGIC BÀ TÁM (GOSSIP)
        if (this.gossipCooldown > 0) {
            this.gossipCooldown--;
            return;
        }

        if (villager.age % 20 != 0 || villager.isSleeping() || villager.hasCustomer()) return;

        java.util.List<VillagerEntity> partners = world.getEntitiesByClass(
                VillagerEntity.class,
                villager.getBoundingBox().expand(3.0D),
                v -> v != villager && !v.isSleeping() && !v.hasCustomer() && v.isAlive()
        );

        if (!partners.isEmpty()) {
            VillagerEntity partner = partners.get(0);

            // [NÂNG CẤP]: DÙNG TOÁN HỌC VECTOR ĐỂ KIỂM TRA GÓC NHÌN
            net.minecraft.util.math.Vec3d myPos = villager.getEyePos();
            net.minecraft.util.math.Vec3d partnerPos = partner.getEyePos();

            net.minecraft.util.math.Vec3d toPartner = partnerPos.subtract(myPos).normalize();
            net.minecraft.util.math.Vec3d toMe = myPos.subtract(partnerPos).normalize();

            net.minecraft.util.math.Vec3d myLook = villager.getRotationVec(1.0F).normalize();
            net.minecraft.util.math.Vec3d partnerLook = partner.getRotationVec(1.0F).normalize();

            // Tích vô hướng (Dot Product) > 0.7 nghĩa là góc nhìn chênh lệch dưới ~45 độ.
            // iAmLooking: Mình đang nhìn nó
            // partnerIsLooking: Nó cũng đang nhìn mình
            // Tích vô hướng (Dot Product)
            boolean iAmLooking = myLook.dotProduct(toPartner) > 0.7;
            boolean partnerIsLooking = partnerLook.dotProduct(toMe) > 0.7;

            if (iAmLooking && partnerIsLooking && villager.getRandom().nextFloat() < 0.3F) {

                String gossipText = "...";

                if (villager.isBaby()) {
                    gossipText = villagermod.manager.DialogueManager.getSimpleDialogue("child");
                } else if (world instanceof net.minecraft.server.world.ServerWorld sw
                        && sw.getRaidAt(villager.getBlockPos()) != null
                        && sw.getRaidAt(villager.getBlockPos()).isActive()) {
                    if (villagermod.manager.VillagerDialogueController.isActiveDefender(villager)) {
                        String prof = villagermod.manager.VillagerDialogueController.getProfessionKey(villager);
                        String combatKey = prof.equals("knight") ? "knight_attack"
                                : prof.equals("fletcher") ? "fletcher_attack"
                                : prof.equals("cleric") ? "cleric_attack"
                                : prof.equals("librarian") ? "librarian_attack"
                                : null;
                        gossipText = (combatKey != null)
                                ? villagermod.manager.DialogueManager.getGossip("combat_dialogue", combatKey)
                                : villagermod.manager.DialogueManager.getGossip("gossip_environment", "raid_panic");
                    } else {
                        gossipText = villagermod.manager.DialogueManager.getGossip("gossip_environment", "raid_panic");
                    }
                } else if (world.isRaining() || world.isThundering()) {
                    // [NÂNG CẤP]: ƯU TIÊN TUYỆT ĐỐI CHO THỜI TIẾT XẤU
                    // Trời mưa: Dẹp hết mọi chủ đề, chỉ lo giục nhau tránh mưa
                    gossipText = villagermod.manager.DialogueManager.getGossip("gossip_environment", "rain_thunder");

                } else {
                    // Trời không mưa: Bắt đầu bốc thăm chủ đề rảnh rỗi
                    int topic = villager.getRandom().nextInt(3);

                    if (topic == 2 && !this.playerAffinities.isEmpty()) {
                        java.util.List<java.util.UUID> knownPlayers = new java.util.ArrayList<>(this.playerAffinities.keySet());
                        java.util.UUID targetUuid = knownPlayers.get(villager.getRandom().nextInt(knownPlayers.size()));

                        int myScore = this.getAffinity(targetUuid);

                        if (partner instanceof villagermod.access.VillagerDataAccessor partnerData) {
                            int partnerScore = partnerData.getAffinity(targetUuid);
                            if (myScore < partnerScore) {
                                int drop = (int)((myScore - partnerScore) * 0.2f) - 1;
                                partnerData.setAffinity(targetUuid, Math.max(-100, partnerScore + drop));
                            } else if (myScore > partnerScore) {
                                int rise = (int)((myScore - partnerScore) * 0.05f) + 1;
                                partnerData.setAffinity(targetUuid, Math.min(100, partnerScore + rise));
                            }
                        }

                        villagermod.data.AffinityLevel level = villagermod.manager.AffinityManager.getLevel(myScore);
                        gossipText = villagermod.manager.DialogueManager.getGossip("gossip_player_reputation", level.name().toLowerCase());

                    } else if (topic == 1) {
                        String profession = net.minecraft.registry.Registries.VILLAGER_PROFESSION.getId(villager.getVillagerData().getProfession()).getPath();
                        gossipText = villagermod.manager.DialogueManager.getProfessionDialogue("gossip_profession", profession);
                    } else {
                        // Chủ đề môi trường theo thời gian trong ngày hoặc nhiệt độ biome
                        long timeOfDay = world.getTimeOfDay() % 24000L;
                        String envSub;
                        if (world.isNight()) {
                            envSub = "nighttime";
                        } else if (timeOfDay >= 11500 && timeOfDay < 13000) {
                            envSub = "sunset_dusk";
                        } else if (villager.getBrain().hasActivity(net.minecraft.entity.ai.brain.Activity.MEET)
                                || (timeOfDay >= 5000 && timeOfDay < 11000 && villager.getRandom().nextBoolean())) {
                            envSub = "noon_square";
                        } else {
                            net.minecraft.world.biome.Biome biome = world.getBiome(villager.getBlockPos()).value();
                            if (villager.getRandom().nextFloat() < 0.25F && (biome.isCold(villager.getBlockPos()) || biome.getTemperature() < 0.15F)) {
                                envSub = "weather_cold";
                            } else if (villager.getRandom().nextFloat() < 0.25F && biome.getTemperature() >= 1.5F) {
                                envSub = "weather_hot";
                            } else {
                                envSub = "morning";
                            }
                        }
                        gossipText = villagermod.manager.DialogueManager.getGossip("gossip_environment", envSub);
                    }
                }

                villagermod.manager.TextDisplayManager.showFloatingText(villager, gossipText, 80, 1);
                villager.playSound(net.minecraft.sound.SoundEvents.ENTITY_VILLAGER_TRADE, 1.0F, villager.getSoundPitch());
                this.gossipCooldown = 400 + villager.getRandom().nextInt(400);

            } else {
                this.gossipCooldown = 40;
            }
        }
    }

    // -----------------------------------------------------------------
    // 3. PHÁT NGÔN KHI THĂNG CẤP (LEVEL UP)
    // -----------------------------------------------------------------
    @Inject(method = "levelUp", at = @At("TAIL"))
    private void onVillagerLevelUp(CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;
        if (villager.isSleeping()) return;
        if (!villager.getWorld().isClient()) {
            String profession = net.minecraft.registry.Registries.VILLAGER_PROFESSION.getId(villager.getVillagerData().getProfession()).getPath();
            String levelUpText = villagermod.manager.DialogueManager.getProfessionDialogue("level_up", profession);

            if (!levelUpText.equals("...")) {
                villagermod.manager.TextDisplayManager.showFloatingText(villager, levelUpText, 100, 3);
            }
        }
    }
    // -----------------------------------------------------------------
    // 4. KÊU CỨU LIÊN TỤC KHI ĐANG HOẢNG LOẠN (PANIC) - ĐÃ VÁ LỖI
    // -----------------------------------------------------------------
    @Unique private int panicCooldown = 0;

    @Inject(method = "mobTick", at = @At("TAIL"))
    private void onPanicTalk(CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;
        net.minecraft.world.World world = villager.getWorld();

        if (world.isClient()) return;

        // Các nghề chiến đấu khi còn > 50% máu (và Hiệp sĩ mọi lúc) sẽ chiến đấu thay vì kêu cứu hoảng loạn
        if (villagermod.manager.VillagerDialogueController.isActiveDefender(villager)) {
            return;
        }

        if (this.panicCooldown > 0) {
            this.panicCooldown--;
            return;
        }

        if (villager.age % 10 != 0) return;

        // [ĐÃ SỬA]: Kiểm tra bộ nhớ chuẩn xác của Dân làng
        boolean seesMonster = villager.getBrain().hasMemoryModule(net.minecraft.entity.ai.brain.MemoryModuleType.NEAREST_HOSTILE);
        boolean wasHurt = villager.getBrain().hasMemoryModule(net.minecraft.entity.ai.brain.MemoryModuleType.HURT_BY_ENTITY);

        // Nếu thấy quái HOẶC vừa bị đánh -> Rơi vào trạng thái hoảng loạn bỏ chạy
        if (seesMonster || wasHurt) {
            if (villager.getRandom().nextFloat() < 0.6F) {
                String panicText;
                if (villagermod.manager.VillagerDialogueController.isCombatProfession(villager)
                        && villager.getHealth() <= villager.getMaxHealth() * 0.5F) {
                    panicText = villagermod.manager.DialogueManager.getGossip("combat_dialogue", "combat_low_hp");
                } else if (world instanceof net.minecraft.server.world.ServerWorld sw
                        && sw.getRaidAt(villager.getBlockPos()) != null
                        && sw.getRaidAt(villager.getBlockPos()).isActive()
                        && villager.getRandom().nextBoolean()) {
                    panicText = villagermod.manager.DialogueManager.getGossip("gossip_environment", "raid_panic");
                } else {
                    panicText = villagermod.manager.DialogueManager.getSimpleDialogue("panic");
                }
                villagermod.manager.TextDisplayManager.showFloatingText(villager, panicText, 40, 3);

                villager.playSound(net.minecraft.sound.SoundEvents.ENTITY_VILLAGER_NO, 1.5F, villager.getSoundPitch() + (villager.getRandom().nextFloat() * 0.4F));

                this.panicCooldown = 60 + villager.getRandom().nextInt(40);
            } else {
                this.panicCooldown = 20;
            }
        }
    }
    // -----------------------------------------------------------------
    // 5. BẢN NĂNG TỰ NHIÊN: TÌM CHỖ TRÚ MƯA (DƯỚI QUYỀN PANIC)
    // -----------------------------------------------------------------
    @Unique private int rainCheckCooldown = 0;
    @Unique private net.minecraft.util.math.BlockPos activeShelter = null;

    @Inject(method = "mobTick", at = @At("TAIL"))
    private void onRainShelterSeek(CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;
        net.minecraft.world.World world = villager.getWorld();

        if (world.isClient()) return;

        // ==========================================================
        // [ƯU TIÊN TỐI CAO]: KIỂM TRA TRẠNG THÁI HOẢNG LOẠN
        // ==========================================================
        boolean seesMonster = villager.getBrain().hasMemoryModule(net.minecraft.entity.ai.brain.MemoryModuleType.NEAREST_HOSTILE);
        boolean wasHurt = villager.getBrain().hasMemoryModule(net.minecraft.entity.ai.brain.MemoryModuleType.HURT_BY_ENTITY);

        // Nếu đang bị đánh hoặc thấy quái -> Dẹp mưa gió sang một bên, giữ mạng trước!
        if (seesMonster || wasHurt) {
            this.activeShelter = null; // Quên chỗ trú mưa đi
            return; // Kết thúc hàm ngay lập tức để AI hoảng loạn tự do chạy trốn (dù là chạy ra ngoài mưa)!
        }

        // ==========================================================
        // LOGIC TRÚ MƯA (CHỈ CHẠY KHI ĐANG AN TOÀN)
        // ==========================================================
        if (world.isRaining()) {

            // A. Kiểm tra cái "Chân"
            net.minecraft.entity.ai.pathing.Path path = villager.getNavigation().getCurrentPath();
            if (path != null) {
                net.minecraft.util.math.BlockPos pathTarget = path.getTarget();
                if (world.isSkyVisible(pathTarget)) {
                    villager.getNavigation().stop();
                }
            }

            // B. Kiểm tra cái "Não"
            java.util.Optional<net.minecraft.entity.ai.brain.WalkTarget> walkOpt = villager.getBrain().getOptionalRegisteredMemory(net.minecraft.entity.ai.brain.MemoryModuleType.WALK_TARGET);
            if (walkOpt.isPresent()) {
                net.minecraft.util.math.BlockPos walkTarget = walkOpt.get().getLookTarget().getBlockPos();
                if (world.isSkyVisible(walkTarget)) {
                    villager.getBrain().forget(net.minecraft.entity.ai.brain.MemoryModuleType.WALK_TARGET);
                    villager.getNavigation().stop();
                }
            }

            // C. Nếu đang ướt thì tìm chỗ trú
            if (world.isSkyVisible(villager.getBlockPos())) {

                if (this.rainCheckCooldown > 0) {
                    this.rainCheckCooldown--;
                } else {
                    this.activeShelter = null;

                    java.util.Optional<net.minecraft.util.math.GlobalPos> homeOpt = villager.getBrain().getOptionalRegisteredMemory(net.minecraft.entity.ai.brain.MemoryModuleType.HOME);
                    if (homeOpt.isPresent() && homeOpt.get().dimension() == world.getRegistryKey() && !world.isSkyVisible(homeOpt.get().pos())) {
                        this.activeShelter = homeOpt.get().pos();
                    } else {
                        net.minecraft.util.math.BlockPos myPos = villager.getBlockPos();
                        for (int i = 0; i < 20; i++) {
                            int dx = villager.getRandom().nextInt(21) - 10;
                            int dz = villager.getRandom().nextInt(21) - 10;
                            int dy = villager.getRandom().nextInt(7) - 3;
                            net.minecraft.util.math.BlockPos checkPos = myPos.add(dx, dy, dz);

                            if (!world.isSkyVisible(checkPos)
                                    && world.getBlockState(checkPos).isAir()
                                    && world.getBlockState(checkPos.up()).isAir()
                                    && !world.getBlockState(checkPos.down()).isAir()) {
                                this.activeShelter = checkPos;
                                break;
                            }
                        }
                    }
                    this.rainCheckCooldown = 20;
                }

                if (this.activeShelter != null) {
                    villager.getBrain().remember(net.minecraft.entity.ai.brain.MemoryModuleType.WALK_TARGET,
                            new net.minecraft.entity.ai.brain.WalkTarget(this.activeShelter, 0.7F, 1));
                    villager.getNavigation().startMovingTo(this.activeShelter.getX(), this.activeShelter.getY(), this.activeShelter.getZ(), 0.7D);
                }
            } else {
                this.activeShelter = null;
            }
        } else {
            this.rainCheckCooldown = 60;
        }
    }
    // -----------------------------------------------------------------
    // 6. LẨM BẨM KHI TRÊN ĐƯỜNG VỀ GIƯỜNG NGỦ (NIGHTTIME)
    // -----------------------------------------------------------------
    @Unique private int goBedCooldown = 0;

    @Inject(method = "mobTick", at = @At("TAIL"))
    private void onGoingToBedSpeak(CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;
        net.minecraft.world.World world = villager.getWorld();

        if (world.isClient()) return;

        if (this.goBedCooldown > 0) {
            this.goBedCooldown--;
            return;
        }

        // Tối ưu: Chỉ quét 1 giây 1 lần
        if (villager.age % 20 != 0) return;

        // ĐIỀU KIỆN 1: Trời phải tối VÀ nó chưa nằm lên giường
        if (world.isNight() && !villager.isSleeping()) {

            // [BẢO MẬT SINH TỒN]: Nếu đang bị Zombie rượt thì nhường quyền cho hàm Panic la hét!
            boolean seesMonster = villager.getBrain().hasMemoryModule(net.minecraft.entity.ai.brain.MemoryModuleType.NEAREST_HOSTILE);
            boolean wasHurt = villager.getBrain().hasMemoryModule(net.minecraft.entity.ai.brain.MemoryModuleType.HURT_BY_ENTITY);
            if (seesMonster || wasHurt) return;

            // ĐIỀU KIỆN 2: Lấy tọa độ Nhà (Giường) và Tọa độ đang đi tới
            java.util.Optional<net.minecraft.util.math.GlobalPos> homeOpt = villager.getBrain().getOptionalRegisteredMemory(net.minecraft.entity.ai.brain.MemoryModuleType.HOME);
            java.util.Optional<net.minecraft.entity.ai.brain.WalkTarget> walkOpt = villager.getBrain().getOptionalRegisteredMemory(net.minecraft.entity.ai.brain.MemoryModuleType.WALK_TARGET);

            if (homeOpt.isPresent() && walkOpt.isPresent() && homeOpt.get().dimension() == world.getRegistryKey()) {
                net.minecraft.util.math.BlockPos homePos = homeOpt.get().pos(); // Chuẩn Java 21+
                net.minecraft.util.math.BlockPos walkPos = walkOpt.get().getLookTarget().getBlockPos();

                // ĐIỀU KIỆN 3: Đích đến hiện tại chính là Giường của nó (Khoảng cách bình phương <= 4 block)
                if (homePos.getSquaredDistance(walkPos) <= 4.0D) {

                    // Có 40% cơ hội sẽ mở miệng lẩm bẩm để tránh việc bầy làng spam chữ liên tục
                    if (villager.getRandom().nextFloat() < 0.4F) {

                        // Gọi thoại "nighttime" từ file JSON
                        String nightText = villagermod.manager.DialogueManager.getGossip("gossip_environment", "nighttime");
                        villagermod.manager.TextDisplayManager.showFloatingText(villager, nightText, 60, 1);

                        // Phát âm thanh lầm bầm (Pitch thấp hơn bình thường một chút tạo cảm giác mệt mỏi/lo âu)
                        villager.playSound(net.minecraft.sound.SoundEvents.ENTITY_VILLAGER_AMBIENT, 0.8F, villager.getSoundPitch() - 0.2F);

                        // Đã nói xong thì nín lặng 10 đến 15 giây (Thường là đủ thời gian để leo lên giường rồi)
                        this.goBedCooldown = 200 + villager.getRandom().nextInt(100);
                    } else {
                        // Nếu lọt vào 60% im lặng, thử lại sau 3 giây
                        this.goBedCooldown = 60;
                    }
                }
            }
        }
    }

    // -----------------------------------------------------------------
    // 7. CÁC TÌNH HUỐNG MỞ RỘNG (CHỮA ZOMBIE, THỨC DẬY, SINH CON, NHẶT ĐỒ, ĐỜI THƯỜNG)
    // -----------------------------------------------------------------
    @Inject(method = "onInteractionWith", at = @At("TAIL"))
    private void onVillagerInteractionEvent(net.minecraft.entity.EntityInteraction interaction, net.minecraft.entity.Entity entity, CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;
        if (villager.getWorld().isClient()) return;

        if (interaction == net.minecraft.entity.EntityInteraction.ZOMBIE_VILLAGER_CURED && entity instanceof PlayerEntity player) {
            villagermod.manager.VillagerDialogueController.onZombieVillagerCured(villager, player);
        }
    }

    @Inject(method = "wakeUp", at = @At("TAIL"))
    private void onVillagerWakeUp(CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;
        villagermod.manager.VillagerDialogueController.onWakeUp(villager);
    }

    @Inject(
            method = "createChild(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/passive/PassiveEntity;)Lnet/minecraft/entity/passive/VillagerEntity;",
            at = @At("RETURN")
    )
    private void onVillagerCreateChild(net.minecraft.server.world.ServerWorld world, net.minecraft.entity.passive.PassiveEntity other, CallbackInfoReturnable<VillagerEntity> cir) {
        if (cir.getReturnValue() != null) {
            villagermod.manager.VillagerDialogueController.onCreateChild((VillagerEntity)(Object)this);
        }
    }

    @Inject(method = "loot", at = @At("TAIL"))
    private void onVillagerLootItem(net.minecraft.entity.ItemEntity item, CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;
        villagermod.manager.VillagerDialogueController.onLootItem(villager);
    }

    @Inject(method = "mobTick", at = @At("TAIL"))
    private void onAmbientDialogueTick(CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity)(Object)this;
        villagermod.manager.VillagerDialogueController.tickAmbientAndReactions(villager);
    }
}