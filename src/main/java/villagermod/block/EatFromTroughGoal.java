package villagermod.block;


import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.util.math.BlockPos;
import villagermod.access.TroughSeeker;
import villagermod.block.TroughBlockEntity;

public class EatFromTroughGoal extends Goal {
    private final AnimalEntity animal;
    private final TroughSeeker seeker;
    private int eatTick = 0;

    // 🌟 Biến mới: Khoảng đệm thời gian để AI không bị quá tải
    private int movingTimer = 0;

    public EatFromTroughGoal(AnimalEntity animal) {
        this.animal = animal;
        this.seeker = (TroughSeeker) animal;
        // Khóa các AI khác (như đi lang thang), ép bò tập trung ăn
        this.setControls(EnumSet.of(Goal.Control.MOVE, Goal.Control.LOOK));
    }

    @Override
    public boolean canStart() {
        return seeker.getTroughTarget() != null && animal.getBreedingAge() == 0 && !animal.isInLove();
    }

    @Override
    public boolean shouldContinue() {
        // Đang đi ăn mà bị ai đó đánh, hoặc đã phát tình thì thôi không ăn nữa
        return seeker.getTroughTarget() != null && animal.getBreedingAge() == 0 && !animal.isInLove();
    }

    @Override
    public void start() {
        this.eatTick = 0;
        this.movingTimer = 0; // Bắt đầu chạy ngay lập tức
    }

    @Override
    public void stop() {
        seeker.setTroughTarget(null);
        this.eatTick = 0;
        this.animal.getNavigation().stop();
    }

    @Override
    public void tick() {
        BlockPos target = seeker.getTroughTarget();
        if (target == null) return;

        double dist = this.animal.squaredDistanceTo(target.toCenterPos());

        if (dist > 4.0D) {
            // 🌟 SỬA TẠI ĐÂY: Đếm ngược, chỉ tính lại đường đi sau mỗi 10 ticks (nửa giây)
            if (this.movingTimer <= 0) {
                this.animal.getNavigation().startMovingTo(target.getX(), target.getY(), target.getZ(), 1.15D);
                this.movingTimer = 10;
            } else {
                this.movingTimer--; // Trừ dần thời gian chờ
            }
        } else {
            // Đã đến máng, phanh gấp lại!
            this.animal.getNavigation().stop();

            // Xoay mặt nhìn thẳng vào trọng tâm máng
            this.animal.getLookControl().lookAt(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 10.0F, this.animal.getMaxLookPitchChange());

            // Bắt đầu nhai (Mất 2 giây)
            this.eatTick++;
            if (this.eatTick >= 40) {
                if (this.animal.getWorld().getBlockEntity(target) instanceof TroughBlockEntity trough) {
                    if (trough.hasValidFoodFor(this.animal)) {
                        trough.consumeOne(); // Nuốt 1 cục đồ ăn
                        this.animal.lovePlayer(null); // Lên tim!
                    }
                }
                seeker.setTroughTarget(null); // Ăn xong rồi, quên cái máng đi
            }
        }
    }
}