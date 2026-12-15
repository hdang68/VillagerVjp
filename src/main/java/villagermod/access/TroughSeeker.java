package villagermod.access;

import net.minecraft.util.math.BlockPos;

public interface TroughSeeker {
    void setTroughTarget(BlockPos pos);
    BlockPos getTroughTarget();
}