package villagermod.manager;

import MOD.KnightProfessionRegistry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.village.VillagerData;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import villagermod.access.VillagerDataAccessor;
import villagermod.data.AffinityLevel;
import villagermod.data.Personality;
import villagermod.item.ModItems;

import java.util.*;

/**
 * Trung tâm điều phối các tình huống kích hoạt thoại và quản lý hồi chiêu chống spam.
 */
public class VillagerDialogueController {

    private static class VillagerDialogueState {
        long nextInteractTick = 0;
        long nextReactionTick = 0;
        long nextCombatTick = 0;
        long nextWorkTick = 0;
        long nextAmbientTick = 0;
        long nextSleepTalkTick = 0;
        long nextWakeUpTick = 0;
        long nextHurtTick = 0;
        long nextHealThanksTick = 0;
        long nextLootTick = 0;
        long nextInjuredTick = 0;
        long nextRaidCelebrateTick = 0;
        VillagerProfession lastKnownProfession = null;
    }

    private static final Map<VillagerEntity, VillagerDialogueState> STATES = new WeakHashMap<>();
    private static final Map<UUID, Long> GLOBAL_PLAYER_PRAISE_TICKS = new HashMap<>();
    private static final Map<World, Long> GLOBAL_WAKE_UP_TICKS = new WeakHashMap<>();
    private static final Map<World, Long> GLOBAL_RAID_CELEBRATE_TICKS = new WeakHashMap<>();

    private static VillagerDialogueState getState(VillagerEntity villager) {
        return STATES.computeIfAbsent(villager, v -> new VillagerDialogueState());
    }

    public static boolean isKnight(VillagerEntity villager) {
        VillagerProfession prof = villager.getVillagerData().getProfession();
        return prof == KnightProfessionRegistry.KNIGHT
                || "villagervjp:knight".equals(Registries.VILLAGER_PROFESSION.getId(prof).toString());
    }

    public static boolean isCombatProfession(VillagerEntity villager) {
        if (isKnight(villager)) return true;
        VillagerProfession prof = villager.getVillagerData().getProfession();
        return prof == VillagerProfession.FLETCHER
                || prof == VillagerProfession.CLERIC
                || prof == VillagerProfession.WEAPONSMITH
                || prof == VillagerProfession.LIBRARIAN;
    }

    public static boolean isActiveDefender(VillagerEntity villager) {
        if (isKnight(villager)) return true;
        return isCombatProfession(villager) && villager.getHealth() > villager.getMaxHealth() * 0.5F;
    }

    public static String getProfessionKey(VillagerEntity villager) {
        return Registries.VILLAGER_PROFESSION.getId(villager.getVillagerData().getProfession()).getPath();
    }

    public static boolean isInPanic(VillagerEntity villager) {
        return villager.getBrain().hasMemoryModule(MemoryModuleType.NEAREST_HOSTILE)
                || villager.getBrain().hasMemoryModule(MemoryModuleType.HURT_BY_ENTITY);
    }

    private static boolean hasNearbyPlayer(VillagerEntity villager, double radius) {
        World world = villager.getWorld();
        return !world.isClient() && world.getClosestPlayer(villager, radius) != null;
    }

    private static boolean isHoldingEmerald(PlayerEntity player) {
        return isEmeraldStack(player.getMainHandStack()) || isEmeraldStack(player.getOffHandStack());
    }

    private static boolean isEmeraldStack(ItemStack stack) {
        return !stack.isEmpty() && (stack.isOf(Items.EMERALD) || stack.isOf(Items.EMERALD_BLOCK));
    }

    private static boolean isHoldingWeapon(PlayerEntity player) {
        return isWeaponStack(player.getMainHandStack()) || isWeaponStack(player.getOffHandStack());
    }

    private static boolean isWeaponStack(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item instanceof SwordItem
                || item instanceof AxeItem
                || item instanceof BowItem
                || item instanceof CrossbowItem
                || item instanceof TridentItem
                || item instanceof MaceItem
                || stack.isOf(ModItems.LANCE);
    }

    public static void onPlayerRightClickBaby(VillagerEntity villager) {
        World world = villager.getWorld();
        if (world.isClient()) return;
        long now = world.getTime();
        VillagerDialogueState state = getState(villager);
        if (now < state.nextInteractTick) return;

        String line = DialogueManager.getSimpleDialogue("child");
        TextDisplayManager.showFloatingText(villager, line, 60, 2);
        villager.playSound(SoundEvents.ENTITY_VILLAGER_AMBIENT, 1.0F, villager.getSoundPitch() + 0.5F);
        state.nextInteractTick = now + 40;
    }

    public static void onPlayerRightClickSleeping(VillagerEntity villager) {
        World world = villager.getWorld();
        if (world.isClient()) return;
        long now = world.getTime();
        VillagerDialogueState state = getState(villager);
        if (now < state.nextInteractTick) return;

        String line = DialogueManager.getGossip("interact_event", "sleep_disturbed");
        TextDisplayManager.showFloatingText(villager, line, 60, 2);
        villager.playSound(SoundEvents.ENTITY_VILLAGER_NO, 0.8F, villager.getSoundPitch() - 0.2F);
        state.nextInteractTick = now + 60;
    }

    public static void onPlayerRightClickNoOffers(VillagerEntity villager) {
        World world = villager.getWorld();
        if (world.isClient()) return;
        long now = world.getTime();
        VillagerDialogueState state = getState(villager);
        if (now < state.nextInteractTick) return;

        String line;
        VillagerProfession prof = villager.getVillagerData().getProfession();
        if (isKnight(villager)) {
            line = DialogueManager.getProfessionDialogue("gossip_profession", "knight");
        } else if (prof == VillagerProfession.NITWIT) {
            line = DialogueManager.getGossip("interact_event", "nitwit");
        } else if (prof == VillagerProfession.NONE) {
            line = DialogueManager.getGossip("interact_event", "unemployed");
        } else {
            line = DialogueManager.getGossip("interact_event", "no_offers_generic");
        }
        TextDisplayManager.showFloatingText(villager, line, 60, 2);
        state.nextInteractTick = now + 60;
    }

    public static void onPlayerOpenTrade(VillagerEntity villager, PlayerEntity player) {
        World world = villager.getWorld();
        if (world.isClient() || !(villager instanceof VillagerDataAccessor accessor)) return;
        if (TextDisplayManager.hasActiveDisplay(villager)) return;

        long now = world.getTime();
        VillagerDialogueState state = getState(villager);
        if (now < state.nextInteractTick) return;

        AffinityLevel level = AffinityManager.getLevel(accessor.getAffinity(player.getUuid()));
        String greet = DialogueManager.getDialogue("greet", level, accessor.getPersonality());
        TextDisplayManager.showFloatingText(villager, greet, 50, 2);
        state.nextInteractTick = now + 100;
    }

    public static void onKnightPromoted(VillagerEntity villager) {
        if (villager.getWorld().isClient()) return;
        String line = DialogueManager.getGossip("social_reactions", "knight_promoted");
        TextDisplayManager.showFloatingText(villager, line, 80, 3);
    }

    public static void onKnightLevelUp(VillagerEntity villager) {
        if (villager.getWorld().isClient()) return;
        String line = DialogueManager.getProfessionDialogue("level_up", "knight");
        TextDisplayManager.showFloatingText(villager, line, 100, 3);
    }

    public static void onKnightMount(VillagerEntity villager) {
        World world = villager.getWorld();
        if (world.isClient() || !hasNearbyPlayer(villager, 24.0D)) return;
        long now = world.getTime();
        VillagerDialogueState state = getState(villager);
        if (now < state.nextCombatTick) return;

        String line = DialogueManager.getGossip("combat_dialogue", "knight_mount");
        TextDisplayManager.showFloatingText(villager, line, 60, 2);
        villager.playSound(SoundEvents.ENTITY_VILLAGER_YES, 1.0F, villager.getSoundPitch());
        state.nextCombatTick = now + 220;
    }

    public static void onCombatAttack(VillagerEntity villager, String combatKey, int cooldownTicks, float chance) {
        World world = villager.getWorld();
        if (world.isClient() || !hasNearbyPlayer(villager, 28.0D)) return;
        if (TextDisplayManager.hasActiveDisplay(villager)) return;

        long now = world.getTime();
        VillagerDialogueState state = getState(villager);
        if (now < state.nextCombatTick) return;
        if (villager.getRandom().nextFloat() >= chance) return;

        String line = DialogueManager.getGossip("combat_dialogue", combatKey);
        TextDisplayManager.showFloatingText(villager, line, 55, 2);
        state.nextCombatTick = now + cooldownTicks;
    }

    public static void onCombatLowHp(VillagerEntity villager) {
        World world = villager.getWorld();
        if (world.isClient() || !hasNearbyPlayer(villager, 28.0D)) return;
        long now = world.getTime();
        VillagerDialogueState state = getState(villager);
        if (now < state.nextCombatTick) return;

        String line = DialogueManager.getGossip("combat_dialogue", "combat_low_hp");
        TextDisplayManager.showFloatingText(villager, line, 60, 3);
        villager.playSound(SoundEvents.ENTITY_VILLAGER_HURT, 1.0F, villager.getSoundPitch());
        state.nextCombatTick = now + 160;
    }

    public static void onCombatVictory(VillagerEntity villager) {
        World world = villager.getWorld();
        if (world.isClient() || !hasNearbyPlayer(villager, 24.0D)) return;
        long now = world.getTime();
        VillagerDialogueState state = getState(villager);
        if (now < state.nextCombatTick) return;
        if (villager.getRandom().nextFloat() >= 0.45F) return;

        String line = DialogueManager.getGossip("combat_dialogue", "combat_victory");
        TextDisplayManager.showFloatingText(villager, line, 60, 2);
        villager.playSound(SoundEvents.ENTITY_VILLAGER_YES, 1.0F, villager.getSoundPitch());
        state.nextCombatTick = now + 200;
    }

    public static void onWorkAction(VillagerEntity villager, String workKey, int cooldownTicks, float chance, int priority) {
        World world = villager.getWorld();
        if (world.isClient() || !hasNearbyPlayer(villager, 22.0D)) return;
        if (priority <= 1 && TextDisplayManager.hasActiveDisplay(villager)) return;

        long now = world.getTime();
        VillagerDialogueState state = getState(villager);
        if (now < state.nextWorkTick) return;
        if (villager.getRandom().nextFloat() >= chance) return;

        String line = DialogueManager.getGossip("work_action", workKey);
        TextDisplayManager.showFloatingText(villager, line, 55, priority);
        state.nextWorkTick = now + cooldownTicks;
    }

    public static void onHealedByCleric(VillagerEntity target) {
        if (target == null) return;
        World world = target.getWorld();
        if (world.isClient() || !hasNearbyPlayer(target, 22.0D)) return;
        long now = world.getTime();
        VillagerDialogueState state = getState(target);
        if (now < state.nextHealThanksTick) return;
        if (target.getRandom().nextFloat() >= 0.55F) return;

        String line = DialogueManager.getGossip("work_action", "healed_thanks");
        TextDisplayManager.showFloatingText(target, line, 55, 2);
        target.playSound(SoundEvents.ENTITY_VILLAGER_YES, 0.9F, target.getSoundPitch());
        state.nextHealThanksTick = now + 160;
    }

    public static void onHurtByPlayer(VillagerEntity victim, PlayerEntity attacker) {
        World world = victim.getWorld();
        if (world.isClient() || !victim.isAlive()) return;
        long now = world.getTime();
        VillagerDialogueState state = getState(victim);
        if (now < state.nextHurtTick) return;

        String line;
        if (victim.isBaby()) {
            line = DialogueManager.getSimpleDialogue("child_hurt");
        } else if (victim instanceof VillagerDataAccessor accessor) {
            AffinityLevel level = AffinityManager.getLevel(accessor.getAffinity(attacker.getUuid()));
            line = DialogueManager.getDialogue("hurt_by_player", level, accessor.getPersonality());
        } else {
            line = DialogueManager.getPanicDialogue();
        }
        TextDisplayManager.showFloatingText(victim, line, 60, 3);
        state.nextHurtTick = now + 20;
    }

    public static String getWitnessCrimeDialogue(VillagerEntity witness, AffinityManager.ActionType type) {
        if (isKnight(witness)) {
            return DialogueManager.getGossip("witness_crime", "knight_retaliate");
        }
        if (type == AffinityManager.ActionType.KILL_NPC) {
            return DialogueManager.getGossip("witness_crime", "kill_npc");
        }
        return DialogueManager.getGossip("witness_crime", "attack_npc");
    }

    public static void onGolemKilledNearby(ServerWorld world, LivingEntity golem) {
        List<VillagerEntity> witnesses = world.getEntitiesByClass(
                VillagerEntity.class,
                golem.getBoundingBox().expand(14.0D),
                v -> v.isAlive() && !v.isSleeping()
        );
        witnesses.sort(Comparator.comparingDouble(golem::squaredDistanceTo));
        int spoken = 0;
        for (VillagerEntity witness : witnesses) {
            if (spoken >= 2) break;
            String line = DialogueManager.getGossip("witness_crime", "golem_killed");
            TextDisplayManager.showFloatingText(witness, line, 75, 3);
            witness.playSound(SoundEvents.ENTITY_VILLAGER_NO, 1.0F, witness.getSoundPitch());
            spoken++;
        }
    }

    public static void onPlayerKilledMonsterNearby(ServerWorld world, LivingEntity monster, PlayerEntity player) {
        List<VillagerEntity> witnesses = world.getEntitiesByClass(
                VillagerEntity.class,
                monster.getBoundingBox().expand(14.0D),
                v -> v.isAlive() && !v.isSleeping()
        );
        if (witnesses.isEmpty()) return;

        witnesses.sort(Comparator.comparingDouble(monster::squaredDistanceTo));
        for (VillagerEntity witness : witnesses) {
            if (witness instanceof VillagerDataAccessor accessor) {
                AffinityLevel lvl = AffinityManager.getLevel(accessor.getAffinity(player.getUuid()));
                if (lvl != AffinityLevel.HOSTILE) {
                    AffinityManager.updateAffinity(witness, player, 1, AffinityManager.ActionType.KILL_MONSTER);
                }
            }
        }

        long now = world.getTime();
        long nextGlobal = GLOBAL_PLAYER_PRAISE_TICKS.getOrDefault(player.getUuid(), 0L);
        if (now < nextGlobal || world.random.nextFloat() >= 0.65F) return;

        for (VillagerEntity witness : witnesses) {
            if (witness.isBaby() || isInPanic(witness) || TextDisplayManager.hasActiveDisplay(witness)) continue;
            if (witness instanceof VillagerDataAccessor accessor) {
                if (AffinityManager.getLevel(accessor.getAffinity(player.getUuid())) == AffinityLevel.HOSTILE) continue;
            }
            VillagerDialogueState state = getState(witness);
            if (now < state.nextReactionTick) continue;

            String line = DialogueManager.getGossip("social_reactions", "praise_monster_kill");
            TextDisplayManager.showFloatingText(witness, line, 65, 2);
            witness.playSound(SoundEvents.ENTITY_VILLAGER_YES, 1.0F, witness.getSoundPitch());
            state.nextReactionTick = now + 240;
            GLOBAL_PLAYER_PRAISE_TICKS.put(player.getUuid(), now + 120);
            break;
        }
    }

    public static void onZombieVillagerCured(VillagerEntity villager, PlayerEntity player) {
        if (villager.getWorld().isClient()) return;
        AffinityManager.updateAffinity(villager, player, 25, AffinityManager.ActionType.HEAL_ZOMBIE);
        String line = DialogueManager.getGossip("social_reactions", "zombie_cured");
        TextDisplayManager.showFloatingText(villager, line, 90, 3);
        villager.playSound(SoundEvents.ENTITY_VILLAGER_CELEBRATE, 1.0F, villager.getSoundPitch());
    }

    public static void onJobLostWaxed(VillagerEntity villager) {
        if (villager.getWorld().isClient() || !hasNearbyPlayer(villager, 24.0D)) return;
        String line = DialogueManager.getGossip("social_reactions", "job_lost_waxed");
        TextDisplayManager.showFloatingText(villager, line, 70, 3);
        villager.playSound(SoundEvents.ENTITY_VILLAGER_NO, 0.9F, villager.getSoundPitch());
    }

    public static void onSetVillagerData(VillagerEntity villager, VillagerData newData) {
        if (villager.getWorld().isClient() || villager.age <= 20) return;
        VillagerDialogueState state = getState(villager);
        VillagerProfession prevProf = state.lastKnownProfession;
        VillagerProfession newProf = newData.getProfession();
        state.lastKnownProfession = newProf;

        if (prevProf == VillagerProfession.NONE
                && newProf != VillagerProfession.NONE
                && newProf != VillagerProfession.NITWIT
                && !isKnight(villager)
                && hasNearbyPlayer(villager, 22.0D)) {
            String line = DialogueManager.getGossip("social_reactions", "new_job_claimed");
            TextDisplayManager.showFloatingText(villager, line, 70, 2);
            villager.playSound(SoundEvents.ENTITY_VILLAGER_YES, 0.9F, villager.getSoundPitch());
        }
    }

    public static void onWakeUp(VillagerEntity villager) {
        World world = villager.getWorld();
        if (world.isClient() || villager.age <= 20 || !world.isDay()) return;
        if (!hasNearbyPlayer(villager, 20.0D)) return;

        long now = world.getTime();
        VillagerDialogueState state = getState(villager);
        long globalNext = GLOBAL_WAKE_UP_TICKS.getOrDefault(world, 0L);
        if (now < state.nextWakeUpTick || now < globalNext) return;
        if (villager.getRandom().nextFloat() >= 0.35F) return;

        String line = DialogueManager.getGossip("social_reactions", "wake_up");
        TextDisplayManager.showFloatingText(villager, line, 60, 1);
        villager.playSound(SoundEvents.ENTITY_VILLAGER_AMBIENT, 0.8F, villager.getSoundPitch());
        state.nextWakeUpTick = now + 1200;
        GLOBAL_WAKE_UP_TICKS.put(world, now + 50);
    }

    public static void onCreateChild(VillagerEntity parent) {
        if (parent.getWorld().isClient() || !hasNearbyPlayer(parent, 22.0D)) return;
        if (parent.getRandom().nextFloat() >= 0.70F) return;
        String line = DialogueManager.getGossip("social_reactions", "new_baby");
        TextDisplayManager.showFloatingText(parent, line, 75, 2);
        parent.playSound(SoundEvents.ENTITY_VILLAGER_YES, 1.0F, parent.getSoundPitch());
    }

    public static void onLootItem(VillagerEntity villager) {
        World world = villager.getWorld();
        if (world.isClient() || !hasNearbyPlayer(villager, 18.0D)) return;
        if (TextDisplayManager.hasActiveDisplay(villager)) return;

        long now = world.getTime();
        VillagerDialogueState state = getState(villager);
        if (now < state.nextLootTick) return;
        if (villager.getRandom().nextFloat() >= 0.35F) return;

        String line = DialogueManager.getGossip("work_action", "gather_loot");
        TextDisplayManager.showFloatingText(villager, line, 55, 1);
        state.nextLootTick = now + 240;
    }

    public static void tickAmbientAndReactions(VillagerEntity villager) {
        World world = villager.getWorld();
        if (world.isClient() || !villager.isAlive()) return;

        VillagerDialogueState state = getState(villager);
        if (state.lastKnownProfession == null && villager.age >= 1) {
            state.lastKnownProfession = villager.getVillagerData().getProfession();
        }

        if (villager.age <= 20 || villager.age % 20 != 0) return;
        if (villager.hasCustomer() || !hasNearbyPlayer(villager, 20.0D)) return;

        long now = world.getTime();

        // 1. Nói mớ khi đang ngủ (hiếm)
        if (villager.isSleeping()) {
            if (villager.age % 100 == 0 && now >= state.nextSleepTalkTick
                    && hasNearbyPlayer(villager, 10.0D)
                    && !TextDisplayManager.hasActiveDisplay(villager)
                    && villager.getRandom().nextFloat() < 0.05F) {
                String line = DialogueManager.getGossip("social_reactions", "sleep_talk");
                TextDisplayManager.showFloatingText(villager, line, 50, 1);
                state.nextSleepTalkTick = now + 700;
            }
            return;
        }

        boolean panic = isInPanic(villager);

        // 2. Phản ứng với trạng thái / vật phẩm trên tay người chơi gần đó
        if (!panic && now >= state.nextReactionTick && !TextDisplayManager.hasActiveDisplay(villager)) {
            PlayerEntity player = world.getClosestPlayer(villager, 7.0D);
            if (player != null && villager.canSee(player)) {
                if (tryPlayerReaction(villager, player, state, now)) {
                    return;
                }
            }
        }

        // 3. Ăn mừng thắng Raid (Activity.CELEBRATE)
        if (villager.getBrain().hasActivity(Activity.CELEBRATE)) {
            long globalCelebrate = GLOBAL_RAID_CELEBRATE_TICKS.getOrDefault(world, 0L);
            if (now >= state.nextRaidCelebrateTick && now >= globalCelebrate && villager.getRandom().nextFloat() < 0.35F) {
                String line = DialogueManager.getGossip("social_reactions", "raid_victory");
                TextDisplayManager.showFloatingText(villager, line, 70, 2);
                villager.playSound(SoundEvents.ENTITY_VILLAGER_CELEBRATE, 1.0F, villager.getSoundPitch());
                state.nextRaidCelebrateTick = now + 260;
                GLOBAL_RAID_CELEBRATE_TICKS.put(world, now + 50);
                return;
            }
        }

        // 4. Than đau khi máu thấp nhưng đang an toàn
        if (!panic && villager.getHealth() <= villager.getMaxHealth() * 0.5F
                && now >= state.nextInjuredTick && !TextDisplayManager.hasActiveDisplay(villager)) {
            if (villager.getRandom().nextFloat() < 0.25F) {
                String line = DialogueManager.getGossip("social_reactions", "injured_idle");
                TextDisplayManager.showFloatingText(villager, line, 60, 1);
                state.nextInjuredTick = now + 500;
                return;
            }
            state.nextInjuredTick = now + 100;
        }

        // 5. Không có giường vào ban đêm
        if (!panic && world.isNight() && !villager.isBaby() && !isKnight(villager)
                && !villager.getBrain().hasMemoryModule(MemoryModuleType.HOME)
                && now >= state.nextAmbientTick && !TextDisplayManager.hasActiveDisplay(villager)) {
            if (villager.getRandom().nextFloat() < 0.25F) {
                String line = DialogueManager.getGossip("social_reactions", "homeless_night");
                TextDisplayManager.showFloatingText(villager, line, 65, 1);
                state.nextAmbientTick = now + 500 + villager.getRandom().nextInt(300);
                return;
            }
        }

        // 6. Tự thoại sinh hoạt đời thường theo bối cảnh (mỗi 40 ticks check, cooldown 35-60 giây)
        if (!panic && villager.age % 40 == 0 && now >= state.nextAmbientTick && !TextDisplayManager.hasActiveDisplay(villager)) {
            if (villager.getRandom().nextFloat() < 0.16F) {
                String line = pickAmbientLine(villager, world);
                TextDisplayManager.showFloatingText(villager, line, 65, 1);
                state.nextAmbientTick = now + 700 + villager.getRandom().nextInt(500);
            } else {
                state.nextAmbientTick = now + 80;
            }
        }
    }

    private static boolean tryPlayerReaction(VillagerEntity villager, PlayerEntity player, VillagerDialogueState state, long now) {
        if (villager.isBaby()) return false;

        AffinityLevel level = AffinityLevel.NEUTRAL;
        Personality personality = Personality.CHEERFUL;
        if (villager instanceof VillagerDataAccessor accessor) {
            level = AffinityManager.getLevel(accessor.getAffinity(player.getUuid()));
            personality = accessor.getPersonality();
        }

        // A. Hero of the Village
        if (level != AffinityLevel.HOSTILE && player.hasStatusEffect(StatusEffects.HERO_OF_THE_VILLAGE)) {
            if (villager.getRandom().nextFloat() < 0.35F) {
                String line = DialogueManager.getGossip("social_reactions", "react_hero");
                TextDisplayManager.showFloatingText(villager, line, 70, 2);
                villager.playSound(SoundEvents.ENTITY_VILLAGER_CELEBRATE, 0.9F, villager.getSoundPitch());
                state.nextReactionTick = now + 600 + villager.getRandom().nextInt(300);
                return true;
            }
        }

        // B. Người chơi cầm Ngọc lục bảo (Emerald)
        VillagerProfession prof = villager.getVillagerData().getProfession();
        if (level != AffinityLevel.HOSTILE && !isKnight(villager) && prof != VillagerProfession.NITWIT && isHoldingEmerald(player)) {
            if (villager.getRandom().nextFloat() < 0.30F) {
                String line = DialogueManager.getPersonalityDialogue("react_emerald", personality);
                TextDisplayManager.showFloatingText(villager, line, 65, 2);
                villager.playSound(SoundEvents.ENTITY_VILLAGER_TRADE, 0.9F, villager.getSoundPitch());
                state.nextReactionTick = now + 500 + villager.getRandom().nextInt(300);
                return true;
            }
        }

        // C. Người chơi cầm vũ khí gây e ngại
        if (!isKnight(villager) && isHoldingWeapon(player)) {
            boolean shouldFear = (level == AffinityLevel.HOSTILE || level == AffinityLevel.DISLIKED)
                    || (personality == Personality.SHY && villager.getRandom().nextFloat() < 0.4F);
            if (shouldFear && villager.getRandom().nextFloat() < 0.35F) {
                String line = DialogueManager.getGossip("social_reactions", "react_weapon_threat");
                TextDisplayManager.showFloatingText(villager, line, 60, 2);
                villager.playSound(SoundEvents.ENTITY_VILLAGER_NO, 0.85F, villager.getSoundPitch());
                state.nextReactionTick = now + 500 + villager.getRandom().nextInt(250);
                return true;
            }
        }

        state.nextReactionTick = now + 80;
        return false;
    }

    private static String pickAmbientLine(VillagerEntity villager, World world) {
        if (villager.isBaby()) {
            return DialogueManager.getSimpleDialogue("child");
        }
        if (world.isRaining() && world.isSkyVisible(villager.getBlockPos())) {
            return DialogueManager.getGossip("gossip_environment", "rain_thunder");
        }
        if (villager.getBrain().hasActivity(Activity.MEET)) {
            return DialogueManager.getGossip("gossip_environment", "noon_square");
        }

        int roll = villager.getRandom().nextInt(100);
        if (roll < 20) {
            boolean nearGolem = !world.getEntitiesByClass(
                    IronGolemEntity.class,
                    villager.getBoundingBox().expand(5.5D),
                    IronGolemEntity::isAlive
            ).isEmpty();
            if (nearGolem) {
                return DialogueManager.getGossip("social_reactions", "admire_golem");
            }
        }
        if (roll < 35) {
            boolean nearCat = !world.getEntitiesByClass(
                    CatEntity.class,
                    villager.getBoundingBox().expand(5.5D),
                    CatEntity::isAlive
            ).isEmpty();
            if (nearCat) {
                return DialogueManager.getGossip("social_reactions", "admire_cat");
            }
        }
        if (roll < 55) {
            Biome biome = world.getBiome(villager.getBlockPos()).value();
            if (biome.isCold(villager.getBlockPos()) || biome.getTemperature() < 0.15F) {
                return DialogueManager.getGossip("gossip_environment", "weather_cold");
            }
            if (biome.getTemperature() >= 1.5F) {
                return DialogueManager.getGossip("gossip_environment", "weather_hot");
            }
        }

        long timeOfDay = world.getTimeOfDay() % 24000L;
        if (roll < 70 && timeOfDay >= 11500 && timeOfDay < 13000) {
            return DialogueManager.getGossip("gossip_environment", "sunset_dusk");
        }

        if (roll < 85) {
            return DialogueManager.getProfessionDialogue("gossip_profession", getProfessionKey(villager));
        }

        if (villager instanceof VillagerDataAccessor accessor) {
            return DialogueManager.getPersonalityDialogue("ambient_thought", accessor.getPersonality());
        }
        return DialogueManager.getGossip("gossip_environment", world.isNight() ? "nighttime" : "morning");
    }
}
