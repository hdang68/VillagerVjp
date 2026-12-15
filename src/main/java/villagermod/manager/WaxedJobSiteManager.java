package villagermod.manager;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.PointOfInterestTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.poi.PointOfInterestType;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.util.Collections;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public class WaxedJobSiteManager extends PersistentState {
    private static final String IDENTIFIER = "villagervjp_waxed_job_sites";
    private final Set<BlockPos> waxedPositions = new HashSet<>();

    public WaxedJobSiteManager() {
    }

    public static Type<WaxedJobSiteManager> getPersistentStateType() {
        return new Type<>(
                WaxedJobSiteManager::new,
                WaxedJobSiteManager::fromNbt,
                DataFixTypes.LEVEL
        );
    }

    public static WaxedJobSiteManager get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(getPersistentStateType(), IDENTIFIER);
    }

    public static WaxedJobSiteManager fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        WaxedJobSiteManager manager = new WaxedJobSiteManager();
        if (nbt.contains("WaxedPositions", NbtElement.LONG_ARRAY_TYPE)) {
            long[] array = nbt.getLongArray("WaxedPositions");
            for (long val : array) {
                manager.waxedPositions.add(BlockPos.fromLong(val));
            }
        } else if (nbt.contains("WaxedPositions", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("WaxedPositions", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound posNbt = list.getCompound(i);
                NbtHelper.toBlockPos(posNbt, "pos").ifPresent(manager.waxedPositions::add);
            }
        }
        return manager;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        long[] array = new long[this.waxedPositions.size()];
        int idx = 0;
        for (BlockPos pos : this.waxedPositions) {
            array[idx++] = pos.asLong();
        }
        nbt.putLongArray("WaxedPositions", array);
        return nbt;
    }

    public boolean isWaxed(BlockPos pos) {
        return this.waxedPositions.contains(pos);
    }

    public boolean addWaxed(BlockPos pos) {
        boolean added = this.waxedPositions.add(pos.toImmutable());
        if (added) {
            this.markDirty();
        }
        return added;
    }

    public boolean removeWaxed(BlockPos pos) {
        boolean removed = this.waxedPositions.remove(pos);
        if (removed) {
            this.markDirty();
        }
        return removed;
    }

    public Set<BlockPos> getWaxedPositions() {
        return Collections.unmodifiableSet(this.waxedPositions);
    }

    /**
     * Kiểm tra xem một BlockState có phải là khối nghề nghiệp của dân làng hay không.
     */
    public static boolean isJobSite(BlockState state) {
        if (state == null || state.isAir()) {
            return false;
        }

        // 1. Kiểm tra qua hệ thống POI Tag của Minecraft
        Optional<RegistryEntry<PointOfInterestType>> typeOpt = PointOfInterestTypes.getTypeForState(state);
        if (typeOpt.isPresent() && typeOpt.get().isIn(PointOfInterestTypeTags.ACQUIRABLE_JOB_SITE)) {
            return true;
        }

        // 2. Danh sách cứng toàn bộ khối nghề nghiệp Vanilla để đảm bảo an toàn tuyệt đối
        Block b = state.getBlock();
        return b == Blocks.BARREL
                || b == Blocks.BLAST_FURNACE
                || b == Blocks.BREWING_STAND
                || b == Blocks.CARTOGRAPHY_TABLE
                || b == Blocks.CAULDRON
                || b == Blocks.WATER_CAULDRON
                || b == Blocks.LAVA_CAULDRON
                || b == Blocks.POWDER_SNOW_CAULDRON
                || b == Blocks.COMPOSTER
                || b == Blocks.FLETCHING_TABLE
                || b == Blocks.GRINDSTONE
                || b == Blocks.LECTERN
                || b == Blocks.LOOM
                || b == Blocks.SMITHING_TABLE
                || b == Blocks.SMOKER
                || b == Blocks.STONECUTTER;
    }
}
